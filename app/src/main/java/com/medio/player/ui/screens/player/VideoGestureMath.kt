package com.medio.player.ui.screens.player

import androidx.compose.ui.geometry.Offset
import com.medio.player.core.utils.FormatUtils

enum class DoubleTapZone {
    LEFT_SKIP_BACK,
    CENTER_ZOOM_TOGGLE,
    RIGHT_SKIP_FORWARD
}

enum class DragAxis {
    NONE,
    HORIZONTAL_SEEK,
    VERTICAL_LEFT_BRIGHTNESS,
    VERTICAL_RIGHT_VOLUME
}

/**
 * Pure geometry and state-transition helpers for VideoPlayerScreen gestures,
 * ensuring zoom/pan never blocks double-tap skip, horizontal seek, or long-press 2x.
 */
object VideoGestureMath {

    fun classifyDoubleTapZone(tapX: Float, viewportWidth: Float): DoubleTapZone {
        if (viewportWidth <= 0f) return DoubleTapZone.CENTER_ZOOM_TOGGLE
        val fraction = tapX / viewportWidth
        return when {
            fraction < 1f / 3f -> DoubleTapZone.LEFT_SKIP_BACK
            fraction > 2f / 3f -> DoubleTapZone.RIGHT_SKIP_FORWARD
            else -> DoubleTapZone.CENTER_ZOOM_TOGGLE
        }
    }

    fun toggleCenterZoom(currentScale: Float): Float {
        return if (currentScale > ZoomResetState.ZOOM_THRESHOLD) 1f else 2f
    }

    fun clampZoomScale(scale: Float): Float {
        val clamped = scale.coerceIn(1f, 4f)
        return if (clamped <= 1.02f) 1f else clamped
    }

    fun clampPanOffset(
        currentOffset: Offset,
        panDelta: Offset,
        zoomScale: Float,
        viewportWidth: Float,
        viewportHeight: Float
    ): Offset {
        if (zoomScale <= 1.02f) return Offset.Zero
        val maxPanX = (viewportWidth * (zoomScale - 1f)) / 2f
        val maxPanY = (viewportHeight * (zoomScale - 1f)) / 2f
        return Offset(
            x = (currentOffset.x + panDelta.x).coerceIn(-maxPanX, maxPanX),
            y = (currentOffset.y + panDelta.y).coerceIn(-maxPanY, maxPanY)
        )
    }

    fun classifyDragAxis(
        totalDx: Float,
        totalDy: Float,
        startX: Float,
        viewportWidth: Float,
        touchSlop: Float
    ): DragAxis {
        val absX = kotlin.math.abs(totalDx)
        val absY = kotlin.math.abs(totalDy)
        if (absX < touchSlop && absY < touchSlop) return DragAxis.NONE
        return if (absX > absY) {
            DragAxis.HORIZONTAL_SEEK
        } else if (startX < viewportWidth / 2f) {
            DragAxis.VERTICAL_LEFT_BRIGHTNESS
        } else {
            DragAxis.VERTICAL_RIGHT_VOLUME
        }
    }
}

/**
 * Smooth, precision volume gesture math that prevents sudden jumps and avoids
 * redundant AudioManager updates when the discrete stream step has not changed.
 */
object VolumeGestureMath {
    private const val FULL_SWIPE_HEIGHT_RATIO = 0.65f

    fun computeVolumeFraction(
        startFraction: Float,
        cumulativeDy: Float,
        viewportHeight: Float
    ): Float {
        if (viewportHeight <= 0f) return startFraction.coerceIn(0f, 1f)
        val effectiveRangePx = viewportHeight * FULL_SWIPE_HEIGHT_RATIO
        val delta = -cumulativeDy / effectiveRangePx
        return (startFraction + delta).coerceIn(0f, 1f)
    }

    fun fractionToStreamIndex(fraction: Float, maxVolume: Int): Int {
        if (maxVolume <= 0) return 0
        return kotlin.math.round(fraction.coerceIn(0f, 1f) * maxVolume).toInt().coerceIn(0, maxVolume)
    }

    fun streamIndexToPercent(index: Int, maxVolume: Int): Int {
        if (maxVolume <= 0) return 0
        val clamped = index.coerceIn(0, maxVolume)
        return kotlin.math.round((clamped.toFloat() / maxVolume.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }
}

/**
 * Formats playback duration in either elapsed/total ("05:30 / 20:00")
 * or YouTube-style remaining time ("-14:30"), handling unknown-duration streams safely.
 */
object PlaybackDurationFormatter {
    fun format(
        positionMs: Long,
        durationMs: Long,
        showRemaining: Boolean
    ): String {
        val safePos = positionMs.coerceAtLeast(0L)
        if (durationMs <= 0L) {
            return FormatUtils.formatDuration(safePos)
        }
        return if (showRemaining) {
            val remainingMs = (durationMs - safePos).coerceAtLeast(0L)
            "-${FormatUtils.formatDuration(remainingMs)}"
        } else {
            "${FormatUtils.formatDuration(safePos)} / ${FormatUtils.formatDuration(durationMs)}"
        }
    }
}
