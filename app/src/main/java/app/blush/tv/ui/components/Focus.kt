package app.blush.tv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.withFrameNanos

/**
 * Remembers which tile you were on, so coming back from a details page (or out of the side bar)
 * puts you back on the same tile.
 */
class FocusMemory {
    var key: String? = null
    var pending: Boolean = false
    internal val requesters = mutableMapOf<String, FocusRequester>()

    fun remember(key: String) {
        this.key = key
    }

    /** Call when leaving the screen. */
    fun leaving() {
        pending = key != null
    }

    /** Moves focus to the tile with this key, if it's on screen. */
    fun requestKey(key: String): Boolean {
        val requester = requesters[key] ?: return false
        return runCatching { requester.requestFocus() }.getOrDefault(false)
    }

    /** Moves focus straight back to the remembered tile, if it's on screen. */
    fun restoreNow(): Boolean {
        val requester = key?.let { requesters[it] } ?: return false
        return runCatching { requester.requestFocus() }.getOrDefault(false)
    }
}

@Composable
fun Modifier.restorableFocus(memory: FocusMemory, key: String, isDefault: Boolean = false): Modifier {
    val requester = remember { FocusRequester() }
    DisposableEffect(key) {
        memory.requesters[key] = requester
        onDispose { if (memory.requesters[key] === requester) memory.requesters.remove(key) }
    }
    // Only the one tile that has something to restore starts an effect; the rest cost nothing here.
    val restoreHere = memory.pending && memory.key == key
    val defaultHere = !memory.pending && memory.key == null && isDefault
    if (restoreHere || defaultHere) {
        LaunchedEffect(key) {
            if (requester.focusWhenReady("Focus.restorableFocus")) memory.pending = false
        }
    }
    return this.focusRequester(requester)
}

/** Asks for the remote once; false (rather than a crash) if the item isn't on screen yet. */
fun FocusRequester.tryFocus(): Boolean = runCatching { requestFocus() }.getOrDefault(false)

/**
 * Gives the remote to whatever [attempt] asks for as soon as it can take it: tries after the next drawn frame, then once per
 * frame, for up to [frames] frames (about a second), stopping early if [wanted] turns false. True if it took.
 *
 * This replaces the old "wait 30–80 ms, try, repeat" loops: their waits were guesses, too short on a busy Fire Stick and slower
 * than needed otherwise. Something that needed more than a few frames is noted in the TV's log (scripts/logs.sh); one that
 * never took goes in Settings → Recent errors as "Focus.<where>", so we can see which screens are slow to be ready.
 */
suspend fun awaitFocus(where: String, frames: Int = 60, wanted: () -> Boolean = { true }, attempt: () -> Boolean): Boolean {
    for (frame in 1..frames) {
        withFrameNanos { }
        if (!wanted()) return false
        if (attempt()) {
            if (frame > 6) app.blush.tv.CrashLog.log(android.util.Log.DEBUG, "$where: the remote took $frame frames to land")
            return true
        }
    }
    if (wanted()) app.blush.tv.data.ErrorLog.record(where, IllegalStateException("The remote couldn't be put on its item within $frames frames"))
    return false
}

/** [awaitFocus] for one item. */
suspend fun FocusRequester.focusWhenReady(where: String, frames: Int = 60, wanted: () -> Boolean = { true }): Boolean =
    awaitFocus(where, frames, wanted) { tryFocus() }
