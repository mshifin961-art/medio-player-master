package com.medio.player.ui.screens.player

/**
 * Immutable state helper for the Video Player's Zoom Reset pill visibility
 * and independent auto-hide timer lifecycle.
 */
data class ZoomResetState(
    val zoomScale: Float = 1f,
    val isResetButtonVisible: Boolean = false,
    val interactionVersion: Int = 0
) {
    fun onZoomOrPan(newScale: Float): ZoomResetState {
        val clamped = newScale.coerceIn(1f, 4f)
        val zoomed = clamped > ZOOM_THRESHOLD
        return copy(
            zoomScale = clamped,
            isResetButtonVisible = zoomed,
            interactionVersion = if (zoomed) interactionVersion + 1 else interactionVersion
        )
    }

    fun onAutoHideTimeout(): ZoomResetState = copy(isResetButtonVisible = false)

    fun onReset(): ZoomResetState = ZoomResetState(
        zoomScale = 1f,
        isResetButtonVisible = false,
        interactionVersion = interactionVersion
    )

    companion object {
        const val ZOOM_THRESHOLD = 1.05f
        const val AUTO_HIDE_DELAY_MS = 2500L
    }
}
