package app.blush.tv.ui.player

import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.blush.tv.data.Repo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.TrickplayInfoDto

/**
 * The small pictures shown above the timeline while skipping through a video. Jellyfin stores them as sheets of frames (often
 * 10 × 10 to a sheet); a sheet is downloaded once and kept as its compressed bytes, and only the one frame wanted is decoded from it,
 * so a sheet never sits in memory as a large picture.
 */
class PreviewFrames private constructor(
    private val repo: Repo,
    private val item: BaseItemDto,
    private val sourceId: String?,
    private val width: Int,
    private val info: TrickplayInfoDto,
) {
    /** The last few sheets used, newest last. */
    private val sheets = object : LinkedHashMap<Int, ByteArray>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ByteArray>?) = size > 3
    }

    /** Width over height of one frame. */
    val aspect: Float = if (info.height > 0) info.width.toFloat() / info.height else 16f / 9f

    /** Which frame shows [ms] into the video. */
    fun frameAt(ms: Long): Int = (ms / info.interval.coerceAtLeast(1)).toInt().coerceIn(0, info.thumbnailCount - 1)

    /** The frame [n], or null if it couldn't be fetched. */
    suspend fun frame(n: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val perSheet = (info.tileWidth * info.tileHeight).coerceAtLeast(1)
            val sheet = n / perSheet
            val k = n % perSheet
            val bytes = synchronized(sheets) { sheets[sheet] } ?: download(sheet).also { b -> synchronized(sheets) { sheets[sheet] = b } }
            val x = (k % info.tileWidth) * info.width
            val y = (k / info.tileWidth) * info.height
            val decoder = if (android.os.Build.VERSION.SDK_INT >= 31) BitmapRegionDecoder.newInstance(bytes, 0, bytes.size)
                else @Suppress("DEPRECATION") BitmapRegionDecoder.newInstance(bytes, 0, bytes.size, false)
            try {
                val area = Rect(x, y, (x + info.width).coerceAtMost(decoder!!.width), (y + info.height).coerceAtMost(decoder.height))
                decoder.decodeRegion(area, BitmapFactory.Options()).asImageBitmap()
            } finally {
                decoder?.recycle()
            }
        }.onFailure { android.util.Log.w("BloomTrick", "frame $n", it) }.getOrNull()
    }

    private fun download(sheet: Int): ByteArray {
        val url = java.net.URL(repo.trickplaySheetUrl(item.id, width, sheet, sourceId))
        val conn = url.openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = 8_000
        conn.readTimeout = 15_000
        repo.mediaHeaders().forEach { (k, v) -> conn.setRequestProperty(k, v) }
        return try {
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        /** The preview pictures for [item] as played from [sourceId], or null when the server has none. */
        fun of(repo: Repo, item: BaseItemDto, sourceId: String?): PreviewFrames? {
            return repo.trickplay(item, sourceId)?.let { (w, info) -> PreviewFrames(repo, item, sourceId, w, info) }
        }
    }
}
