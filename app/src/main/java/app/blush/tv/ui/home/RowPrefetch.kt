package app.blush.tv.ui.home

import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListPrefetchScope
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.layout.LazyLayoutPrefetchState
import androidx.compose.foundation.lazy.layout.NestedPrefetchScope

/**
 * Builds the page's rows ahead of the remote: [ahead] rows below what's on screen and one or more above, each with its first
 * [nested] tiles, so a press finds the rows it slides into already built.
 *
 * Only while the page is still ([still]). Building ahead while it slides was what made the first move down from the banner (and
 * runs of quick presses) stutter: the first frames of a slide follow a key press after the screen has been idle, so the
 * builder took them for idle time with no deadline and built whole rows in one go (about 100 ms each on the stick), in the
 * middle of the slide. While the page moves nothing new is started; once it has been still a moment, [resume] catches up.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal class RowsAhead(private val ahead: Int, private val nested: Int, private val still: () -> Boolean) : LazyListPrefetchStrategy {
    private val handles = HashMap<Int, LazyLayoutPrefetchState.PrefetchHandle>()
    private var forward = true
    private var scope: LazyListPrefetchScope? = null

    override fun LazyListPrefetchScope.onScroll(delta: Float, layoutInfo: LazyListLayoutInfo) {
        if (delta != 0f) forward = delta < 0f
        scope = this
        if (still()) plan(layoutInfo)
    }

    override fun LazyListPrefetchScope.onVisibleItemsUpdated(layoutInfo: LazyListLayoutInfo) {
        scope = this
        if (still()) plan(layoutInfo)
    }

    /** Called once the page has come to rest: builds whatever is now ahead of it. */
    fun resume(layoutInfo: LazyListLayoutInfo) {
        val s = scope ?: return
        with(s) { plan(layoutInfo) }
    }

    private fun LazyListPrefetchScope.plan(layoutInfo: LazyListLayoutInfo) {
        val visible = layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return
        val first = visible.first().index
        val last = visible.last().index
        // Always [ahead] rows below (Home is mostly travelled downwards, and coming back up to the banner must still leave the
        // rows under it ready) and one above, or [ahead] above when the page was last going up.
        val wanted = ((1..ahead).map { last + it } + (1..(if (forward) 1 else ahead)).map { first - it })
            .filter { it in 0 until layoutInfo.totalItemsCount }.toSet()
        handles.keys.filter { it !in wanted }.forEach { handles.remove(it)?.cancel() }
        for (i in wanted) if (i !in handles) handles[i] = schedulePrefetch(i)
    }

    override fun NestedPrefetchScope.onNestedPrefetch(firstVisibleItemIndex: Int) {
        repeat(nested) { schedulePrefetch(firstVisibleItemIndex + it) }
    }
}
