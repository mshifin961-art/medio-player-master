package com.medio.player.player

import android.media.AudioManager

/**
 * Pure state-machine for handling audio-focus interruptions (incoming cellular calls,
 * VoIP calls such as WhatsApp, and other competing media) without auto-resuming
 * after a call ends.
 */
class PlaybackInterruptionHandler {

    var hasAudioFocus: Boolean = false
        private set

    var pausedByInterruption: Boolean = false
        private set

    fun onPlayRequested(requestFocus: () -> Boolean): Boolean {
        if (!hasAudioFocus) {
            hasAudioFocus = requestFocus()
        }
        if (hasAudioFocus) {
            pausedByInterruption = false
        }
        return hasAudioFocus
    }

    fun onAudioFocusChanged(
        focusChange: Int,
        isCurrentlyPlaying: Boolean,
        onPause: () -> Unit
    ) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                if (isCurrentlyPlaying && !pausedByInterruption) {
                    pausedByInterruption = true
                    onPause()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                // Intentionally do NOT auto-resume playback after a call/interruption ends.
                pausedByInterruption = false
            }
        }
    }

    fun onManualPause() {
        pausedByInterruption = false
    }

    fun onRelease(abandonFocus: () -> Unit) {
        if (hasAudioFocus) {
            abandonFocus()
        }
        hasAudioFocus = false
        pausedByInterruption = false
    }
}
