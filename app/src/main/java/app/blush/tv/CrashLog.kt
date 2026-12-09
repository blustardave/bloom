package app.blush.tv

import android.content.Context
import android.util.Log
import java.io.File

/**
 * Saves the details of a crash so Blush can show them the next time it opens.
 * (There's no easy way to read crash logs on a TV, so this makes them easy to photograph and send.)
 * Crashes, and the failures [app.blush.tv.data.ErrorLog] keeps, also go to Android's log under [Tag], which
 * scripts/logs.sh reads over adb.
 */
object CrashLog {
    const val Tag = "Bloom"

    private fun file(context: Context) = File(context.filesDir, "last_crash.txt")

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val text = "Thread: ${thread.name}\n${error.stackTraceToString()}"
                file(context).writeText(text)
                log(Log.ERROR, "CRASH in ${BuildConfig.VERSION_NAME}\n$text")
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(context: Context): String? = runCatching { file(context).takeIf { it.exists() }?.readText() }.getOrNull()

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    /** Android's log cuts an entry at about 4,000 characters, so long texts go out in pieces, split at line ends. */
    fun log(priority: Int, text: String) {
        val chunk = StringBuilder()
        for (line in text.lines()) {
            if (chunk.isNotEmpty() && chunk.length + line.length > 3_500) {
                Log.println(priority, Tag, chunk.toString())
                chunk.clear()
            }
            if (chunk.isNotEmpty()) chunk.append('\n')
            chunk.append(line.take(3_500))
        }
        if (chunk.isNotEmpty()) Log.println(priority, Tag, chunk.toString())
    }
}
