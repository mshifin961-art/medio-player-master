package com.medio.player.ui.screens.player

import androidx.compose.ui.geometry.Offset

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
