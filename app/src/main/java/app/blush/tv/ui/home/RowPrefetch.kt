package app.blush.tv.ui.home

import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListPrefetchScope
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.layout.LazyLayoutPrefetchState
import androidx.compose.foundation.lazy.layout.NestedPrefetchScope

/**
 * Builds the page's rows ahead of the remote: the next [ahead] rows in the direction the page is moving (the usual strategy builds
 * only one, so a quick run of Down presses reached rows that were still being built and stuttered). Building happens in the idle
 * time between frames; a row that is no longer ahead is let go. Each row also has its first [nested] tiles built with it.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal class RowsAhead(private val ahead: Int, private val nested: Int) : LazyListPrefetchStrategy {
    private val handles = HashMap<Int, LazyLayoutPrefetchState.PrefetchHandle>()
    private var forward = true

    override fun LazyListPrefetchScope.onScroll(delta: Float, layoutInfo: LazyListLayoutInfo) {
        if (delta != 0f) forward = delta < 0f
        plan(layoutInfo)
    }

    override fun LazyListPrefetchScope.onVisibleItemsUpdated(layoutInfo: LazyListLayoutInfo) = plan(layoutInfo)

    private fun LazyListPrefetchScope.plan(layoutInfo: LazyListLayoutInfo) {
        val visible = layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return
        val edge = if (forward) visible.last().index else visible.first().index
        val wanted = (1..ahead).map { if (forward) edge + it else edge - it }.filter { it in 0 until layoutInfo.totalItemsCount }.toSet()
        handles.keys.filter { it !in wanted }.forEach { handles.remove(it)?.cancel() }
        for (i in wanted) if (i !in handles) handles[i] = schedulePrefetch(i)
    }

    override fun NestedPrefetchScope.onNestedPrefetch(firstVisibleItemIndex: Int) {
        repeat(nested) { schedulePrefetch(firstVisibleItemIndex + it) }
    }
}
