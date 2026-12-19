package com.medio.player.ui.screens.player

/**
 * Pure policy determining when the video player window should hold
 * [android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON].
 */
object KeepScreenOnPolicy {

    fun shouldKeepScreenOn(
        isScreenVisible: Boolean,
        isPlaying: Boolean
    ): Boolean = isScreenVisible && isPlaying
}
