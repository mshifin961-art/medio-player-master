package com.medio.player.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import com.medio.player.core.stream.StreamSessionHeaders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

object SeekPreviewBucketCalculator {
    private const val MIN_BUCKET_MS = 1_000L
    private const val MAX_BUCKET_MS = 10_000L
    private const val TARGET_BUCKETS = 100L

    fun quantizeBucketMs(positionMs: Long, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        val clampedPos = positionMs.coerceIn(0L, durationMs)
        val bucketSize = (durationMs / TARGET_BUCKETS).coerceIn(MIN_BUCKET_MS, MAX_BUCKET_MS)
        return ((clampedPos.toDouble() / bucketSize).roundToLong() * bucketSize).coerceIn(0L, durationMs)
    }

    fun isPreviewSupportedUri(uriString: String): Boolean {
        val trimmed = uriString.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase()
        if (lower.startsWith("rtsp://") ||
            lower.contains(".m3u8") ||
            lower.contains(".mpd") ||
            lower.endsWith(".m3u")
        ) {
            return false
        }
        return lower.startsWith("content://") ||
            lower.startsWith("file://") ||
            lower.startsWith("/") ||
            lower.startsWith("http://") ||
            lower.startsWith("https://")
    }

    fun computePreviewOffsetFraction(positionMs: Long, durationMs: Long): Float {
        if (durationMs <= 0L) return 0f
        return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
}

/**
 * Memory-bounded, off-main-thread video frame extractor for YouTube-style seekbar previews.
 * Uses a small 16-entry RGB_565 LruCache (~1 MB max) and gracefully disables itself for
 * live/adaptive streams or formats where MediaMetadataRetriever cannot decode frames.
 */
class VideoSeekPreviewExtractor(private val context: Context) {

    private val mutex = Mutex()
    private val cache = LruCache<Long, Bitmap>(MAX_CACHED_FRAMES)
    private var retriever: MediaMetadataRetriever? = null
    private var activeUri: String? = null
    private var previewUnavailable: Boolean = false

    suspend fun getFrameForPosition(
        uriString: String,
        positionMs: Long,
        durationMs: Long
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (durationMs <= 0L || !SeekPreviewBucketCalculator.isPreviewSupportedUri(uriString)) {
            return@withContext null
        }

        val bucketMs = SeekPreviewBucketCalculator.quantizeBucketMs(positionMs, durationMs)

        mutex.withLock {
            if (activeUri != uriString) {
                resetLocked(uriString)
            }
            if (previewUnavailable) return@withContext null

            cache.get(bucketMs)?.let { cached ->
                if (!cached.isRecycled) return@withContext cached
                cache.remove(bucketMs)
            }

            val activeRetriever = ensureRetrieverLocked(uriString) ?: run {
                previewUnavailable = true
                return@withContext null
            }

            val decoded = runCatching {
                val timeUs = bucketMs * 1000L
                val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    activeRetriever.getScaledFrameAtTime(
                        timeUs,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        THUMB_WIDTH_PX,
                        THUMB_HEIGHT_PX
                    )
                } else {
                    activeRetriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { full ->
                        val scaled = Bitmap.createScaledBitmap(full, THUMB_WIDTH_PX, THUMB_HEIGHT_PX, true)
                        if (scaled !== full) full.recycle()
                        scaled
                    }
                }
                raw?.let { bmp ->
                    if (bmp.config != Bitmap.Config.RGB_565 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        bmp.copy(Bitmap.Config.RGB_565, false)?.also { bmp.recycle() } ?: bmp
                    } else {
                        bmp
                    }
                }
            }.getOrNull()

            if (decoded != null) {
                cache.put(bucketMs, decoded)
            } else if (cache.size() == 0) {
                previewUnavailable = true
            }
            decoded
        }
    }

    private fun ensureRetrieverLocked(uriString: String): MediaMetadataRetriever? {
        retriever?.let { return it }
        return runCatching {
            MediaMetadataRetriever().apply {
                when {
                    uriString.startsWith("http://", ignoreCase = true) ||
                        uriString.startsWith("https://", ignoreCase = true) -> {
                        val headers = StreamSessionHeaders.get(uriString)
                        setDataSource(uriString, headers)
                    }
                    uriString.startsWith("/") -> setDataSource(uriString)
                    else -> setDataSource(context, Uri.parse(uriString))
                }
            }.also { retriever = it }
        }.getOrNull()
    }

    private fun resetLocked(newUri: String?) {
        runCatching { retriever?.release() }
        retriever = null
        cache.evictAll()
        activeUri = newUri
        previewUnavailable = false
    }

    suspend fun release() {
        mutex.withLock {
            resetLocked(null)
        }
    }

    companion object {
        private const val MAX_CACHED_FRAMES = 16
        private const val THUMB_WIDTH_PX = 240
        private const val THUMB_HEIGHT_PX = 135
    }
}
