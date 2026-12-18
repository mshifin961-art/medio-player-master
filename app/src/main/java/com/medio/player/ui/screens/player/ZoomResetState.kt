package com.medio.player.ui.screens.player

/**
 * Manages only the Reset Zoom button visibility and auto-hide timer version,
 * kept strictly separate from the live pinch-to-zoom scale and pan offset state.
 */
data class ZoomResetState(
    val isResetButtonVisible: Boolean = false,
    val interactionVersion: Int = 0
) {
    fun onZoomInteraction(currentScale: Float): ZoomResetState {
        val zoomed = currentScale > ZOOM_THRESHOLD
        return copy(
            isResetButtonVisible = zoomed,
            interactionVersion = if (zoomed) interactionVersion + 1 else interactionVersion
        )
    }

    fun onAutoHideTimeout(): ZoomResetState = copy(isResetButtonVisible = false)

    fun onZoomReturnedToOneX(): ZoomResetState = copy(isResetButtonVisible = false)

    companion object {
        const val ZOOM_THRESHOLD = 1.05f
        const val AUTO_HIDE_DELAY_MS = 2500L
    }
}
