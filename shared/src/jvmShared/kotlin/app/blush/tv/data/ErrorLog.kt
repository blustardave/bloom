package app.blush.tv.data

import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.TimeoutCancellationException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Remembers things that went wrong but didn't crash the app (a server call that failed, a picture that wouldn't load...).
 *
 * Before this, those failures were caught and thrown away, so a row that stayed empty or a button that did nothing left no trace.
 * Now each one is kept here (the newest 200, repeats folded together with a count) and saved to a file so they survive a restart.
 * Settings → Recent errors shows them, so they can be photographed and sent, like the crash screen.
 */
object ErrorLog {
    class Entry(
        /** Where in Bloom it happened, e.g. "Repo.resume" or "HomeScreen.load". */
        val where: String,
        /** What went wrong: the error's type and message. */
        val what: String,
        /** The first few lines of Bloom's own code it went through (file and line), to find it again. */
        val trace: String,
        val firstAt: Long,
        var lastAt: Long,
        var count: Int,
    )

    private const val Max = 200
    private val entries = ArrayDeque<Entry>()
    private val lock = Any()
    private var file: File? = null
    // Saving happens off the calling thread (often the main one) and one at a time.
    private val writer = Executors.newSingleThreadExecutor { r -> Thread(r, "bloom-errorlog").apply { isDaemon = true } }
    @Volatile private var savePending = false

    /**
     * Also told about each new failure (one text per occurrence, with its trace). The TV app sends these to Android's log
     * under the tag "Bloom", so scripts/logs.sh can read them over adb instead of photographing Settings. Shared code can't
     * use Android's log itself, hence a hook; the Mac app leaves it unset.
     */
    @Volatile var echo: ((String) -> Unit)? = null

    /** Called once at start-up with the app's private folder. Without it, errors are still kept for this session. */
    fun init(dir: File) {
        val f = File(dir, "recent_errors.txt")
        synchronized(lock) {
            file = f
            entries.clear()
            runCatching { if (f.exists()) foldSaved(parse(f.readText())).forEach { entries.addLast(it) } }
        }
        if (f.exists()) scheduleSave() // writes the folded list back
    }

    /**
     * Lists saved before the port was taken out of [describe] hold one entry per connection attempt: tidy their text the same
     * way and fold matching ones together (counts added, first and last times kept), newest first as saved.
     */
    private fun foldSaved(saved: List<Entry>): List<Entry> {
        val byKey = LinkedHashMap<Pair<String, String>, Entry>()
        for (e in saved) {
            val what = tidy(e.what)
            val kept = byKey[e.where to what]
            if (kept == null) {
                byKey[e.where to what] = Entry(e.where, what, e.trace, e.firstAt, e.lastAt, e.count)
            } else {
                kept.count += e.count
                kept.lastAt = maxOf(kept.lastAt, e.lastAt)
            }
        }
        return byKey.values.sortedByDescending { it.lastAt }
    }

    fun record(where: String, error: Throwable) {
        // Being cancelled is normal (you moved on before something finished); a timeout is a real failure worth keeping.
        if (error is CancellationException && error !is TimeoutCancellationException) return
        val what = describe(error)
        val now = System.currentTimeMillis()
        echo?.let { out -> runCatching { out("Error in $where: $what\n${trace(error).prependIndent("    at ")}") } }
        synchronized(lock) {
            val same = entries.firstOrNull { it.where == where && it.what == what }
            if (same != null) {
                same.count++
                same.lastAt = now
                entries.remove(same)
                entries.addFirst(same)
            } else {
                entries.addFirst(Entry(where, what, trace(error), now, now, 1))
                while (entries.size > Max) entries.removeLast()
            }
        }
        scheduleSave()
    }

    /** Newest first. */
    fun entries(): List<Entry> = synchronized(lock) { entries.toList() }

    /**
     * The newest [limit] saved entries as plain text, oldest first so it reads top to bottom in a log (sent through [echo] at
     * start-up). Kept short, one line of trace each: the Fire Stick's log is small and drops the noisiest app's lines first.
     */
    fun summary(limit: Int = 30): String = entries().take(limit).asReversed().joinToString("\n") { e ->
        val time = java.text.SimpleDateFormat("d MMM HH:mm:ss", java.util.Locale.UK).format(java.util.Date(e.lastAt))
        "[$time] ${e.where} ×${e.count}: ${e.what}\n    at ${e.trace.lineSequence().firstOrNull().orEmpty()}"
    }

    fun clear() {
        synchronized(lock) { entries.clear() }
        scheduleSave()
    }

    private fun describe(e: Throwable): String {
        val parts = generateSequence(e) { it.cause.takeIf { c -> c !== it } }.take(3)
            .map { t -> t::class.java.simpleName + (t.message?.takeIf { it.isNotBlank() }?.let { ": " + it.take(300) } ?: "") }
        return tidy(parts.joinToString("\n  caused by "))
    }

    // Connection errors name this device's own address and a port that changes on every attempt ("failed to connect to
    // /server (port 8096) from /device (port 43066) after 6000ms"). That part says nothing useful and stopped repeats of the
    // same failure folding into one entry, so it's taken out. The server's address and port stay.
    private val ownEnd = Regex(""" from /[0-9A-Fa-f.:%\[\]]+ \(port \d+\)""")
    private fun tidy(what: String) = what.replace(ownEnd, "")

    private fun trace(e: Throwable): String {
        val ours = e.stackTrace.filter { it.className.startsWith("app.blush") }.take(4)
        val frames = ours.ifEmpty { e.stackTrace.take(3).toList() }
        return frames.joinToString("\n") { "${it.className.substringAfterLast('.')}.${it.methodName} (${it.fileName}:${it.lineNumber})" }
    }

    // Saving is folded: a burst of errors causes one write shortly after, not one per error.
    private fun scheduleSave() {
        if (file == null || savePending) return
        savePending = true
        writer.execute {
            Thread.sleep(1_000)
            savePending = false
            val f = file ?: return@execute
            val text = synchronized(lock) { entries.joinToString(Separator) { serialise(it) } }
            runCatching { f.writeText(text) }
        }
    }

    private const val Separator = "\n\u001E\n"
    private fun serialise(e: Entry) = listOf(e.where, e.firstAt, e.lastAt, e.count, e.what.replace("\u001F", " "), e.trace)
        .joinToString("\u001F")

    private fun parse(text: String): List<Entry> = text.split(Separator).mapNotNull { block ->
        val p = block.split("\u001F")
        if (p.size < 6) return@mapNotNull null
        Entry(p[0], p[4], p[5], p[1].toLongOrNull() ?: return@mapNotNull null, p[2].toLongOrNull() ?: 0L, p[3].toIntOrNull() ?: 1)
    }.take(Max)
}

/**
 * Like Kotlin's `runCatching`, with exactly the same result, except a failure is also written to [ErrorLog]
 * under [where] instead of disappearing.
 */
inline fun <T> logged(where: String, block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: Throwable) {
        ErrorLog.record(where, e)
        Result.failure(e)
    }
