package com.medio.player.ui.screens.player

import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.mediacodec.MediaCodecRenderer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.session.MediaSession
import com.medio.player.core.stream.StreamSessionHeaders
import com.medio.player.core.stream.StreamUrlAnalyzer
import com.medio.player.core.model.AspectRatioMode
import com.medio.player.core.model.AudioTrackInfo
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaSourceType
import com.medio.player.core.model.MediaType
import com.medio.player.core.model.SubtitleTrackInfo
import com.medio.player.core.model.VideoTrackInfo
import com.medio.player.core.utils.FormatUtils
import com.medio.player.core.utils.SubtitleEncodingUtils
import com.medio.player.core.utils.SubtitleSyncUtils
import com.medio.player.core.utils.UriHelper
import com.medio.player.data.local.datastore.SettingsDataStore
import com.medio.player.domain.repository.MediaRepository
import com.medio.player.domain.repository.PlaybackHistoryRepository
import com.medio.player.player.AudioEnhancementDetector
import com.medio.player.player.AudioEnhancementStatus
import com.medio.player.player.DeviceMemoryProfile
import com.medio.player.player.HevcDecoderPolicy
import com.medio.player.player.HevcDecodingMode
import com.medio.player.player.MedioRenderersFactory
import com.medio.player.player.PlaybackInterruptionHandler
import com.medio.player.player.VideoDecoderDiagnostics
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SeekFeedback(
    val isForward: Boolean,
    val seconds: Int
)

object ControlsAutoHidePolicy {
    const val AUTO_HIDE_DELAY_MS = 4000L

    fun shouldScheduleAutoHide(state: VideoPlayerUiState): Boolean =
        state.areControlsVisible && state.isPlaying && !state.isLocked && !state.isScrubbing

    fun shouldHideOnTimeout(state: VideoPlayerUiState): Boolean =
        state.isPlaying && !state.isLocked && !state.isScrubbing
}

data class VideoPlayerUiState(
    val title: String = "Video",
    val currentMediaItem: MediaItem? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = true,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isSpeedBoosted: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val areControlsVisible: Boolean = true,
    val isScrubbing: Boolean = false,
    val showGestureTutorial: Boolean = false,
    val isLocked: Boolean = false,
    val gesturesEnabled: Boolean = true,
    val doubleTapSeekSec: Int = 10,
    val swipeSeekSec: Int = 15,
    val defaultOrientation: String = "AUTO",
    val subtitleFontSize: Float = 18f,
    val pipAutoEnter: Boolean = true,
    val subtitleDelayMs: Long = 0L,
    val hasExternalSubtitle: Boolean = false,
    val hasPreviousVideo: Boolean = false,
    val hasNextVideo: Boolean = false,
    val errorMessage: String? = null,
    val brightnessPercent: Int? = null,
    val volumePercent: Int? = null,
    val seekFeedback: SeekFeedback? = null,
    val speedBoostFeedback: String? = null,
    val sleepTimerRemainingSec: Int? = null,
    val audioTracks: List<AudioTrackInfo> = emptyList(),
    val subtitleTracks: List<SubtitleTrackInfo> = emptyList(),
    val videoTracks: List<VideoTrackInfo> = emptyList(),
    val audioSessionId: Int = 0,
    val audioEnhancementStatus: AudioEnhancementStatus = AudioEnhancementStatus.SYSTEM_MANAGED,
    val decoderDiagnostics: VideoDecoderDiagnostics = VideoDecoderDiagnostics(),
    val playerVersion: Int = 0
)

@HiltViewModel
class VideoPlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val historyRepository: PlaybackHistoryRepository,
    private val settingsDataStore: SettingsDataStore,
    private val mediaRepository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VideoPlayerUiState())
    val uiState: StateFlow<VideoPlayerUiState> = _uiState.asStateFlow()

    val pipSessionToken: String = System.identityHashCode(this).toString()

    private val memoryProfile: DeviceMemoryProfile = HevcDecoderPolicy.inspectMemoryProfile(context)
    private val hardwareCapability = HevcDecoderPolicy.inspectHardwareCapability()
    private val softwareSupport = HevcDecoderPolicy.inspectSoftwareSupport(hardwareCapability)

    private val trackSelector = DefaultTrackSelector(context).apply {
        parameters = buildUponParameters()
            .setMaxAudioChannelCount(Int.MAX_VALUE)
            .setConstrainAudioChannelCountToDeviceCapabilities(true)
            .build()
    }

    private var mediaSession: MediaSession? = null
    private lateinit var _exoPlayer: ExoPlayer
    val exoPlayer: ExoPlayer
        get() = _exoPlayer

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val interruptionHandler = PlaybackInterruptionHandler()
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        mainHandler.post {
            interruptionHandler.onAudioFocusChanged(
                focusChange = focusChange,
                isCurrentlyPlaying = exoPlayer.isPlaying || exoPlayer.playWhenReady,
                onPause = {
                    exoPlayer.pause()
                    saveHistory()
                }
            )
        }
    }
    private val audioFocusRequest: AudioFocusRequest? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(audioFocusListener, mainHandler)
            .build()
    } else {
        null
    }

    private var currentUriString: String = ""
    private var currentTitle: String = "Video"
    private var hasAttemptedCacheFallback = false
    private var hasAttemptedSoftwareHevcFallback = false
    private var currentVideoFormat: Format? = null
    private var preBoostSpeed = 1.0f
    private var videoQueue: List<MediaItem> = emptyList()
    private var currentQueueIndex = -1
    private var externalSubNormalizedUri: Uri? = null
    private var externalSubMimeType: String = MimeTypes.APPLICATION_SUBRIP

    private var progressJob: Job? = null
    private var controlsHideJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var hudClearJob: Job? = null
    private var progressTickCount = 0

    private fun createLoadControl(): DefaultLoadControl {
        return if (memoryProfile.useConservativeBuffering) {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(10_000, 20_000, 1_500, 3_000)
                .setTargetBufferBytes(16 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build()
        } else {
            DefaultLoadControl.Builder().build()
        }
    }

    private fun createAndAttachPlayer(preferSoftwareVideo: Boolean): ExoPlayer {
        val player = ExoPlayer.Builder(context, MedioRenderersFactory(context, preferSoftwareVideo))
            .setTrackSelector(trackSelector)
            .setLoadControl(createLoadControl())
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                false
            )
            .build()

        player.addListener(playerListener)
        player.addAnalyticsListener(analyticsListener)

        mediaSession?.release()
        mediaSession = runCatching {
            MediaSession.Builder(context, player)
                .setId("medio_video_${System.identityHashCode(this)}")
                .build()
        }.getOrNull()

        return player
    }

    private val analyticsListener = object : AnalyticsListener {
        override fun onVideoInputFormatChanged(
            eventTime: AnalyticsListener.EventTime,
            format: Format,
            decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?
        ) {
            currentVideoFormat = format
            val isHevc = HevcDecoderPolicy.isHevcMimeType(format.sampleMimeType)
            val is10Bit = (format.colorInfo?.lumaBitdepth ?: 8) >= 10 ||
                format.codecs?.contains("hev1.2", ignoreCase = true) == true ||
                format.codecs?.contains("hvc1.2", ignoreCase = true) == true

            val decision = HevcDecoderPolicy.decide(
                mimeType = format.sampleMimeType,
                width = format.width,
                height = format.height,
                is10Bit = is10Bit,
                hardware = hardwareCapability,
                software = softwareSupport,
                memory = memoryProfile,
                hardwareFailedPreviously = hasAttemptedSoftwareHevcFallback
            )

            val codecLabel = when {
                isHevc -> "HEVC / H.265"
                !format.sampleMimeType.isNullOrBlank() -> format.sampleMimeType!!.uppercase()
                else -> "Unknown"
            }
            val resLabel = if (format.width > 0 && format.height > 0) "${format.width} × ${format.height}" else null

            _uiState.update {
                it.copy(
                    decoderDiagnostics = it.decoderDiagnostics.copy(
                        videoCodec = codecLabel,
                        resolution = resLabel,
                        fallbackStatus = decision.statusLabel,
                        warningMessage = decision.warningMessage
                    )
                )
            }

            if (isHevc && decision.mode == HevcDecodingMode.SOFTWARE_FALLBACK && !hasAttemptedSoftwareHevcFallback) {
                hasAttemptedSoftwareHevcFallback = true
                mainHandler.post { switchToSoftwareHevcFallback(decision.statusLabel, decision.warningMessage) }
            }
        }

        override fun onVideoDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long
        ) {
            val isSoftware = HevcDecoderPolicy.isSoftwareDecoderName(decoderName)
            _uiState.update {
                it.copy(
                    decoderDiagnostics = it.decoderDiagnostics.copy(
                        activeDecoderName = decoderName,
                        isHardwareAccelerated = !isSoftware
                    )
                )
            }
        }
    }

    private val playerListener: Player.Listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                startProgressLoop()
                scheduleControlsHide()
            } else {
                progressJob?.cancel()
                saveHistory()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> _uiState.update { it.copy(isBuffering = true, errorMessage = null) }
                Player.STATE_READY -> _uiState.update {
                    it.copy(isBuffering = false, duration = _exoPlayer.duration.coerceAtLeast(0L), errorMessage = null)
                }
                Player.STATE_ENDED -> {
                    _uiState.update { it.copy(isBuffering = false, isPlaying = false, areControlsVisible = true) }
                    saveHistory()
                    viewModelScope.launch {
                        val autoPlayNext = settingsDataStore.autoPlayNext.first()
                        if (_uiState.value.repeatMode == Player.REPEAT_MODE_ALL || autoPlayNext) {
                            playNextVideo()
                        }
                    }
                }
                Player.STATE_IDLE -> _uiState.update { it.copy(isBuffering = false) }
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            extractTracks(tracks)
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            _uiState.update { it.copy(audioSessionId = audioSessionId) }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e("MedioVideoError", "Code=${error.errorCodeName}")
            val isDecoderFailure = error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
                error.cause is MediaCodecRenderer.DecoderInitializationException ||
                error.cause is OutOfMemoryError

            val isHevc = HevcDecoderPolicy.isHevcMimeType(currentVideoFormat?.sampleMimeType) ||
                HevcDecoderPolicy.isHevcMimeType(_uiState.value.currentMediaItem?.mimeType)

            if (isDecoderFailure && isHevc && !hasAttemptedSoftwareHevcFallback) {
                hasAttemptedSoftwareHevcFallback = true
                if (softwareSupport.hasAnySoftwareHevc) {
                    switchToSoftwareHevcFallback(
                        statusLabel = "Software Fallback (Hardware decoder failed)",
                        warning = if (memoryProfile.useConservativeBuffering) {
                            "Switched to software HEVC fallback on low-RAM device; high-bitrate streams may drop frames."
                        } else null
                    )
                    return
                }
            }

            val uri = Uri.parse(currentUriString)
            if (uri.scheme == "content" && !hasAttemptedCacheFallback) {
                hasAttemptedCacheFallback = true
                viewModelScope.launch {
                    try {
                        val cachedUri = UriHelper.copyUriToCache(context, uri)
                        currentUriString = cachedUri.toString()
                        _exoPlayer.setMediaItem(Media3Item.fromUri(cachedUri))
                        _exoPlayer.prepare()
                        playWithAudioFocus()
                    } catch (e: Exception) {
                        _uiState.update {
                            it.copy(
                                isBuffering = false,
                                errorMessage = "${error.errorCodeName}: ${error.localizedMessage ?: "Unable to play this video."}"
                            )
                        }
                    }
                }
            } else {
                val friendlyMsg = when {
                    isDecoderFailure && isHevc ->
                        "This device cannot decode this HEVC/H.265 profile or resolution reliably."
                    error.errorCode == PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED ->
                        "Cleartext HTTP is blocked by Android network security. Use an HTTPS stream URL."
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                        "Stream connection failed or timed out. Check the URL and your network."
                    error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                        "Stream server returned an HTTP error."
                    else -> "${error.errorCodeName}: ${error.localizedMessage ?: "Unable to play this media."}"
                }
                    _uiState.update {
                    it.copy(
                        isBuffering = false,
                        errorMessage = friendlyMsg
                    )
                }
            }
        }
    }

    init {
        _exoPlayer = createAndAttachPlayer(preferSoftwareVideo = false)
        viewModelScope.launch {
            val gestures = settingsDataStore.gesturesEnabled.first()
            val seekSec = settingsDataStore.doubleTapSeekSeconds.first()
            val swipeSec = settingsDataStore.swipeSeekSeconds.first()
            val defaultSpeed = settingsDataStore.defaultSpeed.first()
            val orientation = settingsDataStore.defaultOrientation.first()
            val subSize = settingsDataStore.subtitleFontSize.first()
            val pipAuto = settingsDataStore.pipAutoEnter.first()
            val tutorialDone = settingsDataStore.gestureTutorialCompleted.first()
            val enhancementStatus = AudioEnhancementDetector.detect(context)
            preBoostSpeed = defaultSpeed
            _uiState.update {
                it.copy(
                    gesturesEnabled = gestures,
                    doubleTapSeekSec = seekSec,
                    swipeSeekSec = swipeSec,
                    playbackSpeed = defaultSpeed,
                    defaultOrientation = orientation,
                    subtitleFontSize = subSize,
                    pipAutoEnter = pipAuto,
                    showGestureTutorial = !tutorialDone,
                    audioEnhancementStatus = enhancementStatus
                )
            }
            exoPlayer.playbackParameters = PlaybackParameters(defaultSpeed)
        }
    }

    private fun switchToSoftwareHevcFallback(statusLabel: String, warning: String?) {
        if (currentUriString.isBlank()) return
        val resumePosition = _exoPlayer.currentPosition.coerceAtLeast(0L)
        val speed = _uiState.value.playbackSpeed
        _exoPlayer.removeListener(playerListener)
        _exoPlayer.removeAnalyticsListener(analyticsListener)
        _exoPlayer.release()

        _exoPlayer = createAndAttachPlayer(preferSoftwareVideo = true).apply {
            playbackParameters = PlaybackParameters(speed)
        }
        _uiState.update {
            it.copy(
                playerVersion = it.playerVersion + 1,
                isBuffering = true,
                errorMessage = null,
                decoderDiagnostics = it.decoderDiagnostics.copy(
                    fallbackStatus = statusLabel,
                    warningMessage = warning
                )
            )
        }
        prepareCurrentUriOnPlayer(_exoPlayer, resumePosition)
    }

    private fun prepareCurrentUriOnPlayer(player: ExoPlayer, startPos: Long) {
        val uriString = currentUriString
        val parsedUri = Uri.parse(uriString)
        val isNetwork = StreamUrlAnalyzer.isNetworkStream(uriString)
        val streamType = if (isNetwork) StreamUrlAnalyzer.analyze(uriString) else null
        val mimeType = streamType?.let { StreamUrlAnalyzer.mimeTypeFor(it) }
        val media3Item = Media3Item.Builder()
            .setUri(parsedUri)
            .apply { if (mimeType != null) setMimeType(mimeType) }
            .build()

        val headers = if (isNetwork) StreamSessionHeaders.get(uriString) else emptyMap()
        if (isNetwork && headers.isNotEmpty()) {
            val httpFactory = DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(30_000)
                .setDefaultRequestProperties(headers)
            val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
            val mediaSource = DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(media3Item)
            player.setMediaSource(mediaSource, startPos)
        } else {
            player.setMediaItem(media3Item, startPos)
        }
        player.prepare()
        playWithAudioFocus()
    }

    fun loadVideo(uriString: String, title: String?, playlistUris: List<String> = emptyList()) {
        if (currentUriString == uriString && exoPlayer.mediaItemCount > 0) return
        currentUriString = uriString
        hasAttemptedCacheFallback = false
        hasAttemptedSoftwareHevcFallback = false
        currentVideoFormat = null
        externalSubNormalizedUri = null
        val parsedUri = Uri.parse(uriString)
        currentTitle = title?.takeIf { it.isNotBlank() } ?: UriHelper.resolveDisplayName(context, parsedUri)

        val fastItem = MediaItem(
            id = uriString.hashCode().toLong(),
            uriString = uriString,
            title = currentTitle,
            displayName = currentTitle,
            mimeType = runCatching { context.contentResolver.getType(parsedUri) }.getOrNull(),
            mediaType = MediaType.VIDEO,
            sourceType = MediaSourceType.LOCAL
        )
        _uiState.update {
            it.copy(
                title = currentTitle,
                currentMediaItem = fastItem,
                errorMessage = null,
                isBuffering = true,
                subtitleDelayMs = 0L,
                hasExternalSubtitle = false
            )
        }

        viewModelScope.launch {
            val isNetwork = StreamUrlAnalyzer.isNetworkStream(uriString)
            val streamType = if (isNetwork) StreamUrlAnalyzer.analyze(uriString) else null
            val mimeType = streamType?.let { StreamUrlAnalyzer.mimeTypeFor(it) }
            val media3Item = Media3Item.Builder()
                .setUri(parsedUri)
                .apply { if (mimeType != null) setMimeType(mimeType) }
                .build()

            val headers = if (isNetwork) StreamSessionHeaders.get(uriString) else emptyMap()
            val autoResume = if (isNetwork) false else settingsDataStore.autoResume.first()
            val startPos = if (autoResume) historyRepository.getLastPosition(uriString) else 0L

            if (isNetwork && headers.isNotEmpty()) {
                val httpFactory = DefaultHttpDataSource.Factory()
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(15_000)
                    .setReadTimeoutMs(30_000)
                    .setDefaultRequestProperties(headers)
                val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
                val mediaSource = DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(media3Item)
                exoPlayer.setMediaSource(mediaSource, startPos)
            } else {
                exoPlayer.setMediaItem(media3Item, startPos)
            }
            exoPlayer.prepare()
            playWithAudioFocus()

            if (!isNetwork) {
                val allVideos = runCatching { mediaRepository.videos.first() }.getOrDefault(emptyList())
                videoQueue = if (playlistUris.isNotEmpty()) {
                    val byUri = allVideos.associateBy { it.uriString }
                    playlistUris.mapNotNull { byUri[it] }
                } else {
                    allVideos
                }
                currentQueueIndex = videoQueue.indexOfFirst { it.uriString == uriString }
                updateQueueFlags()
                if (currentQueueIndex in videoQueue.indices) {
                    _uiState.update { it.copy(currentMediaItem = videoQueue[currentQueueIndex]) }
                }
            } else {
                videoQueue = emptyList()
                currentQueueIndex = -1
                updateQueueFlags()
            }
        }
    }

    private fun updateQueueFlags() {
        val hasPrev = currentQueueIndex > 0 || (_uiState.value.repeatMode == Player.REPEAT_MODE_ALL && videoQueue.size > 1)
        val hasNext = (currentQueueIndex in 0 until videoQueue.lastIndex) ||
            (_uiState.value.repeatMode == Player.REPEAT_MODE_ALL && videoQueue.size > 1)
        _uiState.update { it.copy(hasPreviousVideo = hasPrev, hasNextVideo = hasNext) }
    }

    fun playNextVideo() {
        if (videoQueue.isEmpty()) return
        val nextIdx = when {
            currentQueueIndex < videoQueue.lastIndex -> currentQueueIndex + 1
            _uiState.value.repeatMode == Player.REPEAT_MODE_ALL -> 0
            else -> return
        }
        currentQueueIndex = nextIdx
        val next = videoQueue[nextIdx]
        currentUriString = ""
        loadVideo(next.uriString, next.title, videoQueue.map { it.uriString })
    }

    fun playPreviousVideo() {
        if (videoQueue.isEmpty()) return
        val prevIdx = when {
            currentQueueIndex > 0 -> currentQueueIndex - 1
            _uiState.value.repeatMode == Player.REPEAT_MODE_ALL -> videoQueue.lastIndex
            else -> return
        }
        currentQueueIndex = prevIdx
        val prev = videoQueue[prevIdx]
        currentUriString = ""
        loadVideo(prev.uriString, prev.title, videoQueue.map { it.uriString })
    }

    fun attachExternalSubtitle(subtitleUri: Uri) {
        UriHelper.takePersistableUriPermission(context, subtitleUri)
        val displayName = UriHelper.resolveDisplayName(context, subtitleUri).lowercase()
        val normalizedUri = SubtitleEncodingUtils.normalizeToUtf8(context, subtitleUri, displayName)
        val mimeType = when {
            displayName.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            displayName.endsWith(".ass") || displayName.endsWith(".ssa") -> MimeTypes.TEXT_SSA
            else -> MimeTypes.APPLICATION_SUBRIP
        }
        externalSubNormalizedUri = normalizedUri
        externalSubMimeType = mimeType
        _uiState.update { it.copy(subtitleDelayMs = 0L, hasExternalSubtitle = true) }
        applyExternalSubtitleWithDelay(0L)
    }

    fun adjustSubtitleDelay(deltaMs: Long) {
        val next = (_uiState.value.subtitleDelayMs + deltaMs).coerceIn(-5000L, 5000L)
        _uiState.update { it.copy(subtitleDelayMs = next) }
        applyExternalSubtitleWithDelay(next)
    }

    fun resetSubtitleDelay() {
        _uiState.update { it.copy(subtitleDelayMs = 0L) }
        applyExternalSubtitleWithDelay(0L)
    }

    private fun applyExternalSubtitleWithDelay(delayMs: Long) {
        val baseUri = externalSubNormalizedUri ?: return
        val isVtt = externalSubMimeType == MimeTypes.TEXT_VTT
        val syncedUri = if (externalSubMimeType == MimeTypes.TEXT_SSA) {
            baseUri
        } else {
            SubtitleSyncUtils.applyDelayToSubtitleUri(context, baseUri, delayMs, isVtt)
        }
        val currentPos = exoPlayer.currentPosition
        val subConfig = Media3Item.SubtitleConfiguration.Builder(syncedUri)
            .setMimeType(externalSubMimeType)
            .setLanguage("und")
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val updatedItem = Media3Item.Builder()
            .setUri(Uri.parse(currentUriString))
            .setSubtitleConfigurations(listOf(subConfig))
            .build()

        exoPlayer.setMediaItem(updatedItem, currentPos)
        exoPlayer.prepare()
        playWithAudioFocus()
    }

    private fun extractTracks(tracks: Tracks) {
        val audioList = mutableListOf<AudioTrackInfo>()
        val subList = mutableListOf<SubtitleTrackInfo>()
        val videoList = mutableListOf<VideoTrackInfo>()

        tracks.groups.forEachIndexed { groupIdx, group ->
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        val chLabel = if (fmt.channelCount > 2) " (${fmt.channelCount}ch)" else ""
                        val base = fmt.label ?: fmt.language?.uppercase() ?: "Audio ${audioList.size + 1}"
                        audioList.add(
                            AudioTrackInfo(
                                groupIndex = groupIdx,
                                trackIndex = i,
                                label = "$base$chLabel",
                                language = fmt.language,
                                isSelected = group.isTrackSelected(i)
                            )
                        )
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        subList.add(
                            SubtitleTrackInfo(
                                groupIndex = groupIdx,
                                trackIndex = i,
                                label = fmt.label ?: fmt.language?.uppercase() ?: "Subtitle ${subList.size + 1}",
                                language = fmt.language,
                                isSelected = group.isTrackSelected(i)
                            )
                        )
                    }
                }
                C.TRACK_TYPE_VIDEO -> {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        val res = if (fmt.height > 0) "${fmt.height}p" else "Video ${videoList.size + 1}"
                        val br = if (fmt.bitrate > 0) " • ${FormatUtils.formatBitrate(fmt.bitrate)}" else ""
                        videoList.add(
                            VideoTrackInfo(
                                groupIndex = groupIdx,
                                trackIndex = i,
                                label = "$res$br",
                                width = fmt.width,
                                height = fmt.height,
                                bitrate = fmt.bitrate,
                                isSelected = group.isTrackSelected(i)
                            )
                        )
                    }
                }
            }
        }
        _uiState.update { it.copy(audioTracks = audioList, subtitleTracks = subList, videoTracks = videoList) }
    }

    fun selectAudioTrack(track: AudioTrackInfo) {
        val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        if (!group.isTrackSupported(track.trackIndex)) return
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            .build()
    }

    fun selectSubtitleTrack(track: SubtitleTrackInfo?) {
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        if (track == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
        }
        exoPlayer.trackSelectionParameters = builder.build()
    }

    fun selectVideoTrack(track: VideoTrackInfo?) {
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        if (track == null) {
            builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        } else {
            val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex) ?: return
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
        }
        exoPlayer.trackSelectionParameters = builder.build()
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            interruptionHandler.onManualPause()
            exoPlayer.pause()
        } else {
            playWithAudioFocus()
        }
        scheduleControlsHide()
    }

    private fun playWithAudioFocus() {
        if (interruptionHandler.onPlayRequested { requestAudioFocus() }) {
            exoPlayer.play()
        }
    }

    private fun requestAudioFocus(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
            audioManager.requestAudioFocus(audioFocusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
            audioManager.abandonAudioFocusRequest(audioFocusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusListener)
        }
    }

    fun seekTo(posMs: Long) {
        val clamped = posMs.coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(clamped)
        _uiState.update { it.copy(currentPosition = clamped) }
        scheduleControlsHide()
    }

    fun seekBy(deltaMs: Long) {
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(target)
        val seconds = kotlin.math.abs(deltaMs / 1000L).toInt().coerceAtLeast(1)
        _uiState.update {
            it.copy(
                currentPosition = target,
                seekFeedback = SeekFeedback(isForward = deltaMs >= 0L, seconds = seconds)
            )
        }
        scheduleHudClear()
    }

    fun pauseLocalForCast() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            saveHistory()
        }
    }

    fun setSpeedBoost(boosted: Boolean) {
        if (boosted) {
            preBoostSpeed = _uiState.value.playbackSpeed
            exoPlayer.playbackParameters = PlaybackParameters(2.0f)
            _uiState.update { it.copy(isSpeedBoosted = true, speedBoostFeedback = "2.0x Speed Boost") }
        } else {
            exoPlayer.playbackParameters = PlaybackParameters(preBoostSpeed)
            _uiState.update { it.copy(isSpeedBoosted = false, speedBoostFeedback = null) }
        }
    }

    fun showBrightnessHud(percent: Int) {
        _uiState.update { it.copy(brightnessPercent = percent) }
        scheduleHudClear()
    }

    fun showVolumeHud(percent: Int) {
        _uiState.update { it.copy(volumePercent = percent) }
        scheduleHudClear()
    }

    private fun scheduleHudClear() {
        hudClearJob?.cancel()
        hudClearJob = viewModelScope.launch {
            delay(1000L)
            _uiState.update { it.copy(brightnessPercent = null, volumePercent = null, seekFeedback = null) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        preBoostSpeed = clamped
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
        scheduleControlsHide()
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        exoPlayer.repeatMode = if (next == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _uiState.update { it.copy(repeatMode = next) }
        updateQueueFlags()
        scheduleControlsHide()
    }

    fun cycleAspectRatio() {
        val modes = AspectRatioMode.entries
        val next = modes[(modes.indexOf(_uiState.value.aspectRatioMode) + 1) % modes.size]
        _uiState.update { it.copy(aspectRatioMode = next) }
        scheduleControlsHide()
    }

    fun toggleControls() {
        if (_uiState.value.isScrubbing) return
        val next = !_uiState.value.areControlsVisible
        _uiState.update { it.copy(areControlsVisible = next) }
        if (next && _uiState.value.isPlaying && !_uiState.value.isLocked) {
            scheduleControlsHide()
        }
    }

    fun setScrubbing(scrubbing: Boolean) {
        if (_uiState.value.isScrubbing == scrubbing) return
        if (scrubbing) {
            controlsHideJob?.cancel()
            _uiState.update { it.copy(isScrubbing = true, areControlsVisible = true) }
        } else {
            _uiState.update { it.copy(isScrubbing = false) }
            scheduleControlsHide()
        }
    }

    fun dismissGestureTutorial() {
        _uiState.update { it.copy(showGestureTutorial = false) }
        viewModelScope.launch {
            settingsDataStore.setGestureTutorialCompleted(true)
        }
    }

    fun toggleLock() {
        val nextLocked = !_uiState.value.isLocked
        _uiState.update { it.copy(isLocked = nextLocked, areControlsVisible = true) }
        if (!nextLocked) scheduleControlsHide()
    }

    private fun scheduleControlsHide() {
        controlsHideJob?.cancel()
        if (_uiState.value.isScrubbing) return
        controlsHideJob = viewModelScope.launch {
            delay(4000L)
            if (ControlsAutoHidePolicy.shouldHideOnTimeout(_uiState.value)) {
                _uiState.update { it.copy(areControlsVisible = false) }
            }
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        sleepTimerJob = viewModelScope.launch {
            var rem = minutes * 60
            while (rem > 0 && isActive) {
                _uiState.update { it.copy(sleepTimerRemainingSec = rem) }
                delay(1000L)
                rem--
            }
            if (isActive) {
                _uiState.update { it.copy(sleepTimerRemainingSec = null) }
                exoPlayer.pause()
            }
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressTickCount = 0
        progressJob = viewModelScope.launch {
            while (isActive) {
                _uiState.update {
                    it.copy(
                        currentPosition = exoPlayer.currentPosition.coerceAtLeast(0L),
                        duration = exoPlayer.duration.coerceAtLeast(0L)
                    )
                }
                progressTickCount++
                if (progressTickCount % 25 == 0) {
                    saveHistory()
                }
                delay(400L)
            }
        }
    }

    fun saveHistory() {
        if (currentUriString.isBlank()) return
        val pos = exoPlayer.currentPosition
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        viewModelScope.launch {
            val finalPos = if (dur > 0 && pos >= (dur * 0.95)) 0L else pos
            historyRepository.saveProgress(
                item = MediaItem(
                    id = currentUriString.hashCode().toLong(),
                    uriString = currentUriString,
                    title = currentTitle,
                    displayName = currentTitle,
                    duration = dur,
                    mediaType = MediaType.VIDEO,
                    sourceType = MediaSourceType.LOCAL
                ),
                positionMs = finalPos,
                durationMs = dur
            )
        }
    }

    override fun onCleared() {
        saveHistory()
        interruptionHandler.onRelease { abandonAudioFocus() }
        mediaSession?.release()
        mediaSession = null
        _exoPlayer.removeListener(playerListener)
        _exoPlayer.removeAnalyticsListener(analyticsListener)
        _exoPlayer.release()
        super.onCleared()
    }
}
