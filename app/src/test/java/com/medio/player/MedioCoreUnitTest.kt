package com.medio.player

import android.media.AudioManager
import com.medio.player.core.model.EqualizerPreset
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaType
import com.medio.player.core.model.PlaybackHistory
import com.medio.player.core.utils.FormatUtils
import com.medio.player.core.utils.LrcParser
import com.medio.player.core.utils.SubtitleSyncUtils
import com.medio.player.player.AudioEffectsController
import com.medio.player.player.AudioEnhancementDetector
import com.medio.player.player.AudioEnhancementStatus
import com.medio.player.player.PlaybackInterruptionHandler
import com.medio.player.ui.screens.player.ZoomResetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MedioCoreUnitTest {

    @Test
    fun formatDuration_formatsMinutesAndHoursCorrectly() {
        assertEquals("0:00", FormatUtils.formatDuration(0L))
        assertEquals("0:00", FormatUtils.formatDuration(-500L))
        assertEquals("0:45", FormatUtils.formatDuration(45_000L))
        assertEquals("3:05", FormatUtils.formatDuration(185_000L))
        assertEquals("1:02:03", FormatUtils.formatDuration(3_723_000L))
    }

    @Test
    fun formatFileSize_formatsBytesKbMbGbCorrectly() {
        assertEquals("0 B", FormatUtils.formatFileSize(0L))
        assertEquals("512.0 B", FormatUtils.formatFileSize(512L))
        assertEquals("1.0 KB", FormatUtils.formatFileSize(1024L))
        assertEquals("1.5 MB", FormatUtils.formatFileSize((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun mediaItem_resolutionLabel_detects4k1080p720p() {
        val video4k = MediaItem(1L, "content://v/1", "4K", "4k.mp4", width = 3840, height = 2160, mediaType = MediaType.VIDEO)
        val video1080 = MediaItem(2L, "content://v/2", "HD", "hd.mp4", width = 1920, height = 1080, mediaType = MediaType.VIDEO)
        val video720 = MediaItem(3L, "content://v/3", "720", "720.mp4", width = 1280, height = 720, mediaType = MediaType.VIDEO)
        val unknown = MediaItem(4L, "content://a/1", "Song", "song.mp3", mediaType = MediaType.AUDIO)

        assertEquals("4K", video4k.resolutionLabel)
        assertEquals("1080p", video1080.resolutionLabel)
        assertEquals("720p", video720.resolutionLabel)
        assertNull(unknown.resolutionLabel)
    }

    @Test
    fun playbackHistory_progressFraction_isClamped() {
        val normal = PlaybackHistory("u1", "T1", null, MediaType.VIDEO, 50_000L, 100_000L)
        val over = PlaybackHistory("u2", "T2", null, MediaType.VIDEO, 150_000L, 100_000L)
        val zero = PlaybackHistory("u3", "T3", null, MediaType.VIDEO, 10_000L, 0L)

        assertEquals(0.5f, normal.progressFraction, 0.001f)
        assertEquals(1.0f, over.progressFraction, 0.001f)
        assertEquals(0.0f, zero.progressFraction, 0.001f)
    }

    @Test
    fun audioEffectsController_handlesUnattachedStateSafely() {
        val controller = AudioEffectsController()
        controller.setEqualizerEnabled(true)
        controller.setAllBandLevelsDb(EqualizerPreset.ROCK.bandOffsetsDb)
        controller.setBassBoost(true, 1500)
        controller.setVirtualizer(true, -50)
        controller.setLoudness(true, 800)

        val state = controller.state.value
        assertFalse(state.equalizerSupported)
        assertTrue(state.equalizerEnabled)
        assertEquals(1000, state.bassBoostStrength)
        assertEquals(0, state.virtualizerStrength)
        assertEquals(800, state.loudnessGainMb)
    }

    @Test
    fun lrcParser_parsesSyncedTimestampsAndFindsActiveLine() {
        val raw = """
            [ar:Test Artist]
            [00:05.50]First line
            [00:12.00]Second line
            [01:02.250]Third line
        """.trimIndent()

        val lines = LrcParser.parse(raw)
        assertEquals(3, lines.size)
        assertEquals(5_500L, lines[0].timestampMs)
        assertEquals("First line", lines[0].text)
        assertEquals(62_250L, lines[2].timestampMs)

        assertEquals(-1, LrcParser.findActiveLineIndex(lines, 1_000L))
        assertEquals(0, LrcParser.findActiveLineIndex(lines, 7_000L))
        assertEquals(1, LrcParser.findActiveLineIndex(lines, 15_000L))
        assertEquals(2, LrcParser.findActiveLineIndex(lines, 70_000L))
    }

    @Test
    fun subtitleSyncUtils_shiftsSrtAndVttTimestampsSafely() {
        val srt = "1\n00:00:02,000 --> 00:00:05,500\nHello world"
        val shiftedForward = SubtitleSyncUtils.shiftSubtitleText(srt, 1500L, isVtt = false)
        assertTrue(shiftedForward.contains("00:00:03,500 --> 00:00:07,000"))

        val shiftedClamped = SubtitleSyncUtils.shiftSubtitleText(srt, -3000L, isVtt = false)
        assertTrue(shiftedClamped.contains("00:00:00,000 --> 00:00:02,500"))

        val vtt = "00:00:10.000 --> 00:00:12.500\nVTT cue"
        val shiftedVtt = SubtitleSyncUtils.shiftSubtitleText(vtt, -500L, isVtt = true)
        assertTrue(shiftedVtt.contains("00:00:09.500 --> 00:00:12.000"))
    }

    @Test
    fun playbackInterruptionHandler_pausesOnCallAndDoesNotAutoResume() {
        val handler = PlaybackInterruptionHandler()
        var pauseCount = 0
        var focusAbandoned = false

        assertTrue(handler.onPlayRequested { true })
        assertTrue(handler.hasAudioFocus)

        // Incoming call triggers transient audio focus loss
        handler.onAudioFocusChanged(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, isCurrentlyPlaying = true) {
            pauseCount++
        }
        assertEquals(1, pauseCount)
        assertTrue(handler.pausedByInterruption)

        // Repeated loss during call transition must not pause again
        handler.onAudioFocusChanged(AudioManager.AUDIOFOCUS_LOSS, isCurrentlyPlaying = false) {
            pauseCount++
        }
        assertEquals(1, pauseCount)

        // Call ends: AUDIOFOCUS_GAIN restores focus availability without auto-resuming
        handler.onAudioFocusChanged(AudioManager.AUDIOFOCUS_GAIN, isCurrentlyPlaying = false) {
            pauseCount++
        }
        assertEquals(1, pauseCount)
        assertFalse(handler.pausedByInterruption)
        assertTrue(handler.hasAudioFocus)

        // Manual Play works after call ends
        assertTrue(handler.onPlayRequested { true })

        handler.onRelease { focusAbandoned = true }
        assertTrue(focusAbandoned)
        assertFalse(handler.hasAudioFocus)
    }

    @Test
    fun zoomResetState_handlesVisibilityAutoHideReappearAndReset() {
        var zoomScale = 1f
        var resetState = ZoomResetState()
        assertFalse(resetState.isResetButtonVisible)

        // Zooming above 1x shows Reset button and increments interactionVersion
        zoomScale = 2.0f
        resetState = resetState.onZoomInteraction(zoomScale)
        assertTrue(resetState.isResetButtonVisible)
        val firstVersion = resetState.interactionVersion

        // Auto-hide timeout hides button while zoomScale stays at 2.0f
        resetState = resetState.onAutoHideTimeout()
        assertFalse(resetState.isResetButtonVisible)
        assertEquals(2.0f, zoomScale, 0.001f)

        // Zooming again makes Reset button reappear and resets timer version
        zoomScale = 2.5f
        resetState = resetState.onZoomInteraction(zoomScale)
        assertTrue(resetState.isResetButtonVisible)
        assertTrue(resetState.interactionVersion > firstVersion)

        // Returning to 1x hides Reset button immediately
        zoomScale = 1.0f
        resetState = resetState.onZoomInteraction(zoomScale)
        assertFalse(resetState.isResetButtonVisible)

        // Explicit reset hides button
        resetState = resetState.onZoomInteraction(3.0f)
        assertTrue(resetState.isResetButtonVisible)
        resetState = resetState.onZoomReturnedToOneX()
        assertFalse(resetState.isResetButtonVisible)
    }

    @Test
    fun audioEnhancementDetector_classifiesSupportedAndUnsupportedDevices() {
        assertEquals(
            AudioEnhancementStatus.AVAILABLE,
            AudioEnhancementDetector.classify(listOf("Dolby DAX3 Audio"), spatializerAvailable = false)
        )
        assertEquals(
            AudioEnhancementStatus.AVAILABLE,
            AudioEnhancementDetector.classify(emptyList(), spatializerAvailable = true)
        )
        assertEquals(
            AudioEnhancementStatus.SYSTEM_MANAGED,
            AudioEnhancementDetector.classify(listOf("DynamicsProcessing"), spatializerAvailable = false)
        )
        assertEquals(
            AudioEnhancementStatus.NOT_AVAILABLE,
            AudioEnhancementDetector.classify(emptyList(), spatializerAvailable = false)
        )
    }
}
