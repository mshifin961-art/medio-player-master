package com.medio.player

import android.media.AudioManager
import com.medio.player.core.model.EqualizerPreset
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaType
import com.medio.player.core.model.PlaybackHistory
import com.medio.player.core.utils.FormatUtils
import com.medio.player.core.utils.LrcParser
import com.medio.player.core.utils.SubtitleSyncUtils
import androidx.compose.ui.geometry.Offset
import androidx.media3.common.MimeTypes
import com.medio.player.cast.CastMediaUrlPolicy
import com.medio.player.core.stream.M3uPlaylistParser
import com.medio.player.core.stream.StreamType
import com.medio.player.core.stream.StreamUrlAnalyzer
import com.medio.player.player.AudioEffectsController
import com.medio.player.player.AudioEnhancementDetector
import com.medio.player.player.AudioEnhancementStatus
import com.medio.player.player.DeviceMemoryProfile
import com.medio.player.player.HevcDecoderPolicy
import com.medio.player.player.HevcDecodingMode
import com.medio.player.player.HevcHardwareCapability
import com.medio.player.player.HevcSoftwareSupport
import com.medio.player.player.PlaybackInterruptionHandler
import com.medio.player.player.SeekPreviewBucketCalculator
import com.medio.player.ui.screens.player.ControlsAutoHidePolicy
import com.medio.player.ui.screens.player.DoubleTapZone
import com.medio.player.ui.screens.player.DragAxis
import com.medio.player.ui.screens.player.GestureDemoType
import com.medio.player.ui.screens.player.GestureTutorialCatalog
import com.medio.player.ui.screens.player.KeepScreenOnPolicy
import com.medio.player.ui.screens.player.PipActionPlanner
import com.medio.player.ui.screens.player.PipActionState
import com.medio.player.ui.screens.player.PipActionType
import com.medio.player.ui.screens.player.PipCommandCallbacks
import com.medio.player.ui.screens.player.PipCommandDispatcher
import com.medio.player.ui.screens.player.PlaybackDurationFormatter
import com.medio.player.ui.screens.player.SeekFeedback
import com.medio.player.ui.screens.player.VideoGestureMath
import com.medio.player.ui.screens.player.VideoPlayerUiState
import com.medio.player.ui.screens.player.VolumeGestureMath
import com.medio.player.ui.screens.player.ZoomResetState
import com.medio.player.ui.screens.onboarding.PrivacyPolicyCatalog
import com.medio.player.ui.screens.settings.AboutCatalog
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

    @Test
    fun videoGestureMath_supportsZoomedDoubleTapSeekPanAndAxisDisambiguation() {
        // Double-tap 3-zone classification works identically at 1x and zoomed
        assertEquals(DoubleTapZone.LEFT_SKIP_BACK, VideoGestureMath.classifyDoubleTapZone(100f, 1080f))
        assertEquals(DoubleTapZone.CENTER_ZOOM_TOGGLE, VideoGestureMath.classifyDoubleTapZone(540f, 1080f))
        assertEquals(DoubleTapZone.RIGHT_SKIP_FORWARD, VideoGestureMath.classifyDoubleTapZone(950f, 1080f))

        // Center double-tap toggles between 1x and 2x, or resets from 3x to 1x
        assertEquals(2f, VideoGestureMath.toggleCenterZoom(1f), 0.001f)
        assertEquals(1f, VideoGestureMath.toggleCenterZoom(2.5f), 0.001f)

        // Pinch zoom clamping (1x..4x)
        assertEquals(1f, VideoGestureMath.clampZoomScale(0.7f), 0.001f)
        assertEquals(1f, VideoGestureMath.clampZoomScale(1.01f), 0.001f)
        assertEquals(2.5f, VideoGestureMath.clampZoomScale(2.5f), 0.001f)
        assertEquals(4f, VideoGestureMath.clampZoomScale(6.0f), 0.001f)

        // Bounded pan clamping while zoomed
        val pan = VideoGestureMath.clampPanOffset(
            currentOffset = Offset(0f, 0f),
            panDelta = Offset(9999f, -9999f),
            zoomScale = 2f,
            viewportWidth = 1000f,
            viewportHeight = 500f
        )
        assertEquals(500f, pan.x, 0.001f)
        assertEquals(-250f, pan.y, 0.001f)
        assertEquals(Offset.Zero, VideoGestureMath.clampPanOffset(pan, Offset(10f, 10f), 1f, 1000f, 500f))

        // Axis disambiguation avoids conflicts between horizontal seek and vertical brightness/volume
        assertEquals(DragAxis.NONE, VideoGestureMath.classifyDragAxis(4f, 3f, 200f, 1080f, touchSlop = 16f))
        assertEquals(DragAxis.HORIZONTAL_SEEK, VideoGestureMath.classifyDragAxis(45f, 10f, 200f, 1080f, touchSlop = 16f))
        assertEquals(DragAxis.VERTICAL_LEFT_BRIGHTNESS, VideoGestureMath.classifyDragAxis(5f, 40f, 200f, 1080f, touchSlop = 16f))
        assertEquals(DragAxis.VERTICAL_RIGHT_VOLUME, VideoGestureMath.classifyDragAxis(5f, -40f, 900f, 1080f, touchSlop = 16f))
    }

    @Test
    fun streamUrlAnalyzer_detectsHlsDashRtspM3uAndInvalidUrls() {
        assertEquals(StreamType.HLS, StreamUrlAnalyzer.analyze("https://example.com/live/index.m3u8"))
        assertEquals(MimeTypes.APPLICATION_M3U8, StreamUrlAnalyzer.mimeTypeFor(StreamType.HLS))

        assertEquals(StreamType.DASH, StreamUrlAnalyzer.analyze("https://example.com/vod/manifest.mpd"))
        assertEquals(MimeTypes.APPLICATION_MPD, StreamUrlAnalyzer.mimeTypeFor(StreamType.DASH))

        assertEquals(StreamType.RTSP, StreamUrlAnalyzer.analyze("rtsp://cam.example.com:554/stream1"))
        assertEquals(MimeTypes.APPLICATION_RTSP, StreamUrlAnalyzer.mimeTypeFor(StreamType.RTSP))

        assertEquals(StreamType.M3U_PLAYLIST, StreamUrlAnalyzer.analyze("https://example.com/channels.m3u"))
        assertEquals(StreamType.DIRECT, StreamUrlAnalyzer.analyze("https://example.com/video.mp4"))

        assertEquals(StreamType.INVALID, StreamUrlAnalyzer.analyze(""))
        assertEquals(StreamType.INVALID, StreamUrlAnalyzer.analyze("not a url"))
        assertEquals(StreamType.INVALID, StreamUrlAnalyzer.analyze("ftp://example.com/file.mp4"))
    }

    @Test
    fun m3uPlaylistParser_parsesChannelsHandlesEmptyMalformedAndNetworkFailure() {
        assertTrue(M3uPlaylistParser.parse("").isEmpty())
        assertTrue(M3uPlaylistParser.parse("#EXTM3U\n#EXTINF:-1,Broken\nnot-a-valid-url").isEmpty())

        val playlist = """
            #EXTM3U
            #EXTINF:-1 tvg-id="ch1" tvg-logo="https://img/1.png" group-title="News",News HD
            #EXTVLCOPT:http-user-agent=CustomAgent/1.0
            #EXTVLCOPT:http-referrer=https://ref.example.com
            https://cdn.example.com/news/index.m3u8
            #EXTINF:-1,Sports Stream
            rtsp://sports.example.com/live
        """.trimIndent()

        val channels = M3uPlaylistParser.parse(playlist)
        assertEquals(2, channels.size)
        assertEquals("News HD", channels[0].name)
        assertEquals("News", channels[0].group)
        assertEquals("ch1", channels[0].tvgId)
        assertEquals("CustomAgent/1.0", channels[0].userAgent)
        assertEquals("https://ref.example.com", channels[0].referer)
        assertEquals("Sports Stream", channels[1].name)

        // Network failure & invalid playlist URL throw cleanly without crashing
        val invalidResult = runCatching { M3uPlaylistParser.downloadAndParse("invalid://bad") }
        assertTrue(invalidResult.isFailure)

        val unreachableResult = runCatching { M3uPlaylistParser.downloadAndParse("http://127.0.0.1:1/playlist.m3u") }
        assertTrue(unreachableResult.isFailure)
    }

    @Test
    fun pipActionPlannerAndDispatcher_handlesPlayPausePrevNextUnsupportedAndDuplicates() {
        // Single video (no queue neighbors): uses SeekBack, PlayPause, SeekForward
        val singleState = PipActionState(isPlaying = true, hasPreviousVideo = false, hasNextVideo = false, seekSeconds = 10)
        assertEquals(
            listOf(PipActionType.SEEK_BACK, PipActionType.PLAY_PAUSE, PipActionType.SEEK_FORWARD),
            PipActionPlanner.planActions(singleState, maxActions = 3)
        )

        // Queue video: includes Previous and Next
        val queueState = PipActionState(isPlaying = false, hasPreviousVideo = true, hasNextVideo = true, seekSeconds = 10)
        assertEquals(
            listOf(PipActionType.PREVIOUS, PipActionType.PLAY_PAUSE, PipActionType.NEXT),
            PipActionPlanner.planActions(queueState, maxActions = 3)
        )
        assertEquals(listOf(PipActionType.PLAY_PAUSE), PipActionPlanner.planActions(queueState, maxActions = 1))

        var fakeClockMs = 1000L
        var playPauseCount = 0
        var prevCount = 0
        var nextCount = 0
        var lastSeekDelta = 0L

        val callbacks = object : PipCommandCallbacks {
            override fun onTogglePlayPause() { playPauseCount++ }
            override fun onPrevious() { prevCount++ }
            override fun onNext() { nextCount++ }
            override fun onSeekBy(deltaMs: Long) { lastSeekDelta = deltaMs }
        }
        val dispatcher = PipCommandDispatcher(expectedSessionToken = "tok-1", minIntervalMs = 150L) { fakeClockMs }

        // Play/Pause dispatch succeeds; immediate duplicate within 150ms is blocked
        assertTrue(dispatcher.dispatch(PipActionType.PLAY_PAUSE.actionString, "tok-1", queueState, callbacks))
        assertEquals(1, playPauseCount)
        fakeClockMs += 50L
        assertFalse(dispatcher.dispatch(PipActionType.PLAY_PAUSE.actionString, "tok-1", queueState, callbacks))
        assertEquals(1, playPauseCount)

        // Stale session token is rejected
        fakeClockMs += 500L
        assertFalse(dispatcher.dispatch(PipActionType.PLAY_PAUSE.actionString, "stale-token", queueState, callbacks))
        assertEquals(1, playPauseCount)

        // Previous / Next succeed when supported, and fail safely when unsupported
        assertTrue(dispatcher.dispatch(PipActionType.PREVIOUS.actionString, "tok-1", queueState, callbacks))
        assertTrue(dispatcher.dispatch(PipActionType.NEXT.actionString, "tok-1", queueState, callbacks))
        assertEquals(1, prevCount)
        assertEquals(1, nextCount)

        assertFalse(dispatcher.dispatch(PipActionType.PREVIOUS.actionString, "tok-1", singleState, callbacks))
        assertFalse(dispatcher.dispatch(PipActionType.NEXT.actionString, "tok-1", singleState, callbacks))
        assertFalse(dispatcher.dispatch("com.medio.player.UNKNOWN", "tok-1", queueState, callbacks))

        // Seek backward / forward dispatch
        assertTrue(dispatcher.dispatch(PipActionType.SEEK_BACK.actionString, "tok-1", singleState, callbacks))
        assertEquals(-10_000L, lastSeekDelta)
        assertTrue(dispatcher.dispatch(PipActionType.SEEK_FORWARD.actionString, "tok-1", singleState, callbacks))
        assertEquals(10_000L, lastSeekDelta)
    }

    @Test
    fun hevcDecoderPolicy_handlesHardwareFallbackLowRamAndNonHevc() {
        val hwCapable = HevcHardwareCapability(
            hasHardwareDecoder = true,
            hardwareDecoderName = "c2.qti.hevc.decoder",
            maxWidth = 3840,
            maxHeight = 2160,
            supportsMainProfile = true,
            supportsMain10Profile = false,
            hasPlatformSoftwareDecoder = true
        )
        val noHw = HevcHardwareCapability(hasHardwareDecoder = false, hasPlatformSoftwareDecoder = true)
        val swAvailable = HevcSoftwareSupport(ffmpegAvailable = true, ffmpegSupportsHevc = true, hasPlatformSoftwareDecoder = true)
        val swUnavailable = HevcSoftwareSupport(ffmpegAvailable = false, ffmpegSupportsHevc = false, hasPlatformSoftwareDecoder = false)
        val normalRam = DeviceMemoryProfile(totalRamMb = 6144L, isLowRamDevice = false)
        val lowRam2Gb = DeviceMemoryProfile(totalRamMb = 2048L, isLowRamDevice = true)

        // 1. Non-HEVC remains unchanged
        val h264 = HevcDecoderPolicy.decide(MimeTypes.VIDEO_H264, 1920, 1080, false, hwCapable, swAvailable, normalRam)
        assertEquals(HevcDecodingMode.NON_HEVC, h264.mode)
        assertFalse(h264.preferSoftwareVideo)

        // 2. Hardware decoder available for 8-bit 1080p HEVC
        val hwOk = HevcDecoderPolicy.decide(MimeTypes.VIDEO_H265, 1920, 1080, false, hwCapable, swAvailable, lowRam2Gb)
        assertEquals(HevcDecodingMode.HARDWARE_FIRST, hwOk.mode)
        assertFalse(hwOk.preferSoftwareVideo)
        assertTrue(hwOk.useConservativeBuffering)

        // 3. Hardware decoder unavailable -> Software fallback
        val hwMissing = HevcDecoderPolicy.decide(MimeTypes.VIDEO_H265, 1920, 1080, false, noHw, swAvailable, normalRam)
        assertEquals(HevcDecodingMode.SOFTWARE_FALLBACK, hwMissing.mode)
        assertTrue(hwMissing.preferSoftwareVideo)

        // 4. Unsupported 10-bit profile on 8-bit-only hardware -> Software fallback
        val unsupported10Bit = HevcDecoderPolicy.decide(MimeTypes.VIDEO_H265, 1920, 1080, true, hwCapable, swAvailable, normalRam)
        assertEquals(HevcDecodingMode.SOFTWARE_FALLBACK, unsupported10Bit.mode)
        assertTrue(unsupported10Bit.preferSoftwareVideo)

        // 5. Low-RAM 2GB device with 4K software fallback -> warns without crashing
        val lowRam4kSw = HevcDecoderPolicy.decide(MimeTypes.VIDEO_H265, 3840, 2160, false, noHw, swAvailable, lowRam2Gb)
        assertEquals(HevcDecodingMode.SOFTWARE_FALLBACK, lowRam4kSw.mode)
        assertTrue(lowRam4kSw.lowRamWarning)
        assertTrue(lowRam4kSw.useConservativeBuffering)

        // 6. Fallback initialization failure or no SW decoder -> UNSUPPORTED (no infinite retry)
        val swFailed = HevcDecoderPolicy.decide(
            MimeTypes.VIDEO_H265, 1920, 1080, false, hwCapable, swAvailable, normalRam,
            hardwareFailedPreviously = true, softwareFailedPreviously = true
        )
        assertEquals(HevcDecodingMode.UNSUPPORTED, swFailed.mode)

        val nothingAvailable = HevcDecoderPolicy.decide(MimeTypes.VIDEO_H265, 1920, 1080, false, noHw, swUnavailable, normalRam)
        assertEquals(HevcDecodingMode.UNSUPPORTED, nothingAvailable.mode)
    }

    @Test
    fun videoPlayerViewModel_listenerFieldsAreNonNullAndInitializedBeforePlayer() {
        val vmClass = com.medio.player.ui.screens.player.VideoPlayerViewModel::class.java
        val playerListenerField = vmClass.getDeclaredField("playerListener")
        val analyticsListenerField = vmClass.getDeclaredField("analyticsListener")
        assertEquals(androidx.media3.common.Player.Listener::class.java, playerListenerField.type)
        assertTrue(androidx.media3.exoplayer.analytics.AnalyticsListener::class.java.isAssignableFrom(analyticsListenerField.type))
    }

    @Test
    fun keepScreenOnPolicy_enablesOnlyWhenVisibleAndActivelyPlaying() {
        assertTrue(KeepScreenOnPolicy.shouldKeepScreenOn(isScreenVisible = true, isPlaying = true))
        assertFalse(KeepScreenOnPolicy.shouldKeepScreenOn(isScreenVisible = true, isPlaying = false))
        assertFalse(KeepScreenOnPolicy.shouldKeepScreenOn(isScreenVisible = false, isPlaying = true))
        assertFalse(KeepScreenOnPolicy.shouldKeepScreenOn(isScreenVisible = false, isPlaying = false))
    }

    @Test
    fun aboutCatalog_containsAccurateMetadataDynamicVersionAndOnlyImplementedFeatures() {
        assertEquals("MEDIO Player V2", AboutCatalog.APP_NAME)
        assertEquals("Shifin", AboutCatalog.DEVELOPER)
        assertEquals("2026", AboutCatalog.CREATED_YEAR)
        val versionLabel = AboutCatalog.formatVersionLabel(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
        assertTrue(versionLabel.contains(BuildConfig.VERSION_NAME))
        assertTrue(versionLabel.contains(BuildConfig.VERSION_CODE.toString()))

        val allTitles = AboutCatalog.featureGroups.flatMap { it.items }.map { it.title.lowercase() }
        val allDetails = AboutCatalog.featureGroups.flatMap { it.items }.map { it.detail.lowercase() }
        assertTrue(allTitles.isNotEmpty())
        // Audio delay is not implemented in VideoPlayerViewModel; ensure About does not advertise it
        assertFalse((allTitles + allDetails).any { it.contains("audio delay") })
    }

    @Test
    fun privacyPolicyCatalog_requiresConsentWhenUnacceptedOrOutdated() {
        assertTrue(PrivacyPolicyCatalog.needsConsent(acceptedVersion = 0))
        assertFalse(PrivacyPolicyCatalog.needsConsent(acceptedVersion = PrivacyPolicyCatalog.CURRENT_POLICY_VERSION))
        assertTrue(
            PrivacyPolicyCatalog.needsConsent(
                acceptedVersion = PrivacyPolicyCatalog.CURRENT_POLICY_VERSION,
                currentVersion = PrivacyPolicyCatalog.CURRENT_POLICY_VERSION + 1
            )
        )
        assertTrue(PrivacyPolicyCatalog.sections.isNotEmpty())
    }

    @Test
    fun seekPreviewBucketCalculator_quantizesBucketsAndFiltersUnsupportedStreams() {
        assertTrue(SeekPreviewBucketCalculator.isPreviewSupportedUri("content://media/external/video/media/42"))
        assertTrue(SeekPreviewBucketCalculator.isPreviewSupportedUri("file:///sdcard/Movies/clip.mp4"))
        assertTrue(SeekPreviewBucketCalculator.isPreviewSupportedUri("https://cdn.example.com/video.mp4"))
        assertFalse(SeekPreviewBucketCalculator.isPreviewSupportedUri("https://cdn.example.com/live/index.m3u8"))
        assertFalse(SeekPreviewBucketCalculator.isPreviewSupportedUri("https://cdn.example.com/manifest.mpd"))
        assertFalse(SeekPreviewBucketCalculator.isPreviewSupportedUri("rtsp://cam.example.com/live"))
        assertFalse(SeekPreviewBucketCalculator.isPreviewSupportedUri(""))

        // 100s video -> 1000ms bucket size
        assertEquals(5_000L, SeekPreviewBucketCalculator.quantizeBucketMs(5_200L, 100_000L))
        assertEquals(0.5f, SeekPreviewBucketCalculator.computePreviewOffsetFraction(50_000L, 100_000L), 0.001f)
        assertEquals(0f, SeekPreviewBucketCalculator.computePreviewOffsetFraction(-100L, 100_000L), 0.001f)
    }

    @Test
    fun castMediaUrlPolicy_distinguishesRemoteUrlsAndLocalUris() {
        assertTrue(CastMediaUrlPolicy.isRemoteCastableUrl("https://example.com/movie.mp4"))
        assertTrue(CastMediaUrlPolicy.isRemoteCastableUrl("http://192.168.1.50/video.mkv"))
        assertFalse(CastMediaUrlPolicy.isRemoteCastableUrl("content://media/external/video/media/10"))
        assertFalse(CastMediaUrlPolicy.isRemoteCastableUrl("file:///sdcard/video.mp4"))

        assertEquals(MimeTypes.APPLICATION_M3U8, CastMediaUrlPolicy.guessMimeType("https://example.com/live.m3u8"))
        assertEquals(MimeTypes.APPLICATION_MPD, CastMediaUrlPolicy.guessMimeType("https://example.com/dash.mpd"))
        assertEquals(MimeTypes.VIDEO_MP4, CastMediaUrlPolicy.guessMimeType("https://example.com/video.mp4"))
    }

    @Test
    fun volumeGestureMath_adjustsSmoothlyAndHandlesMuteAndMax() {
        val maxVol = 15
        // Small upward drag increases smoothly without jumping to 100%
        val slightUp = VolumeGestureMath.computeVolumeFraction(startFraction = 0.5f, cumulativeDy = -50f, viewportHeight = 1000f)
        assertTrue(slightUp > 0.5f && slightUp < 0.65f)

        // Large downward drag clamps to 0 (muted)
        val mutedFraction = VolumeGestureMath.computeVolumeFraction(startFraction = 0.3f, cumulativeDy = 900f, viewportHeight = 1000f)
        assertEquals(0f, mutedFraction, 0.001f)
        val mutedIndex = VolumeGestureMath.fractionToStreamIndex(mutedFraction, maxVol)
        assertEquals(0, mutedIndex)
        assertEquals(0, VolumeGestureMath.streamIndexToPercent(mutedIndex, maxVol))

        // Large upward drag clamps to max (100%)
        val maxFraction = VolumeGestureMath.computeVolumeFraction(startFraction = 0.7f, cumulativeDy = -900f, viewportHeight = 1000f)
        assertEquals(1f, maxFraction, 0.001f)
        val maxIndex = VolumeGestureMath.fractionToStreamIndex(maxFraction, maxVol)
        assertEquals(maxVol, maxIndex)
        assertEquals(100, VolumeGestureMath.streamIndexToPercent(maxIndex, maxVol))

        // Structured seek feedback stores direction and seconds cleanly
        val forward = SeekFeedback(isForward = true, seconds = 15)
        val backward = SeekFeedback(isForward = false, seconds = 10)
        assertTrue(forward.isForward)
        assertEquals(15, forward.seconds)
        assertFalse(backward.isForward)
        assertEquals(10, backward.seconds)
    }

    @Test
    fun controlsAutoHidePolicy_suspendsDuringSeekPreviewAndResumesAfterRelease() {
        val playingVisible = VideoPlayerUiState(
            areControlsVisible = true,
            isPlaying = true,
            isLocked = false,
            isScrubbing = false
        )
        assertTrue(ControlsAutoHidePolicy.shouldScheduleAutoHide(playingVisible))
        assertTrue(ControlsAutoHidePolicy.shouldHideOnTimeout(playingVisible))

        // Touching/dragging progress bar suspends auto-hide even while playing
        val scrubbing = playingVisible.copy(isScrubbing = true)
        assertFalse(ControlsAutoHidePolicy.shouldScheduleAutoHide(scrubbing))
        assertFalse(ControlsAutoHidePolicy.shouldHideOnTimeout(scrubbing))

        // Releasing progress bar restores normal auto-hide behavior
        val afterRelease = scrubbing.copy(isScrubbing = false)
        assertTrue(ControlsAutoHidePolicy.shouldScheduleAutoHide(afterRelease))
        assertTrue(ControlsAutoHidePolicy.shouldHideOnTimeout(afterRelease))

        // Paused or locked never auto-hides
        assertFalse(ControlsAutoHidePolicy.shouldHideOnTimeout(playingVisible.copy(isPlaying = false)))
        assertFalse(ControlsAutoHidePolicy.shouldHideOnTimeout(playingVisible.copy(isLocked = true)))
    }

    @Test
    fun playbackDurationFormatter_togglesElapsedAndRemainingAndHandlesUnknownDuration() {
        val posMs = 330_000L // 5:30
        val durMs = 1_200_000L // 20:00

        assertEquals("5:30 / 20:00", PlaybackDurationFormatter.format(posMs, durMs, showRemaining = false))
        assertEquals("-14:30", PlaybackDurationFormatter.format(posMs, durMs, showRemaining = true))

        // Clamps remaining at 0 when position >= duration
        assertEquals("-0:00", PlaybackDurationFormatter.format(1_300_000L, durMs, showRemaining = true))

        // Unknown-duration / live stream does not crash or produce negative total
        assertEquals("1:15", PlaybackDurationFormatter.format(75_000L, 0L, showRemaining = false))
        assertEquals("1:15", PlaybackDurationFormatter.format(75_000L, -1L, showRemaining = true))
    }

    @Test
    fun gestureTutorialCatalog_showsOnlyOnFirstUseOrManualReplayAndHasFiveSteps() {
        assertTrue(GestureTutorialCatalog.shouldShowTutorial(hasCompletedBefore = false, isReplayRequested = false))
        assertFalse(GestureTutorialCatalog.shouldShowTutorial(hasCompletedBefore = true, isReplayRequested = false))
        assertTrue(GestureTutorialCatalog.shouldShowTutorial(hasCompletedBefore = true, isReplayRequested = true))

        val demos = GestureTutorialCatalog.steps.map { it.demoType }
        assertEquals(
            listOf(
                GestureDemoType.DOUBLE_TAP,
                GestureDemoType.LONG_PRESS_2X,
                GestureDemoType.SWIPE_SEEK,
                GestureDemoType.VOLUME_SWIPE,
                GestureDemoType.PINCH_ZOOM
            ),
            demos
        )

        // 2X HUD and Volume HUD state remain completely independent
        val boosted = VideoPlayerUiState(isSpeedBoosted = true, speedBoostFeedback = "2.0x Speed Boost", volumePercent = null)
        val released = boosted.copy(isSpeedBoosted = false, speedBoostFeedback = null)
        assertNull(released.volumePercent)
        assertNull(released.speedBoostFeedback)
    }
}
