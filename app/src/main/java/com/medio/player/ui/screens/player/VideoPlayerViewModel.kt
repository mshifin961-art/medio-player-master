package com.medio.player.ui.screens.player

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import com.medio.player.core.model.AspectRatioMode
import com.medio.player.core.model.AudioTrackInfo
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaSourceType
import com.medio.player.core.model.MediaType
import com.medio.player.core.model.SubtitleTrackInfo
import com.medio.player.data.local.datastore.SettingsDataStore
import com.medio.player.domain.repository.PlaybackHistoryRepository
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

data class VideoPlayerUiState(
    val title: String = "Video",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = true,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val areControlsVisible: Boolean = true,
    val isLocked: Boolean = false,
    val gesturesEnabled: Boolean = true,
    val doubleTapSeekSec: Int = 10,
    val errorMessage: String? = null,
    val brightnessPercent: Int? = null,
    val volumePercent: Int? = null,
    val seekFeedbackText: String? = null,
    val sleepTimerRemainingSec: Int? = null,
    val audioTracks: List<AudioTrackInfo> = emptyList(),
    val subtitleTracks: List<SubtitleTrackInfo> = emptyList()
)

@HiltViewModel
class VideoPlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val historyRepository: PlaybackHistoryRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(VideoPlayerUiState())
    val uiState: StateFlow<VideoPlayerUiState> = _uiState.asStateFlow()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(
        context,
        DefaultRenderersFactory(context).setEnableDecoderFallback(true)
    ).build()

    private var currentUriString: String = ""
    private var currentTitle: String = "Video"
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var hudClearJob: Job? = null

    init {
        viewModelScope.launch {
            val gestures = settingsDataStore.gesturesEnabled.first()
            val seekSec = settingsDataStore.doubleTapSeekSeconds.first()
            val defaultSpeed = settingsDataStore.defaultSpeed.first()
            _uiState.update {
                it.copy(gesturesEnabled = gestures, doubleTapSeekSec = seekSec, playbackSpeed = defaultSpeed)
            }
            exoPlayer.playbackParameters = PlaybackParameters(defaultSpeed)
        }

        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startProgressLoop() else {
                    progressJob?.cancel()
                    saveHistory()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _uiState.update {
                    it.copy(
                        isBuffering = playbackState == Player.STATE_BUFFERING,
                        duration = exoPlayer.duration.coerceAtLeast(0L)
                    )
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                extractTracks(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                _uiState.update {
                    it.copy(
                        isBuffering = false,
                        errorMessage = error.localizedMessage ?: "Unable to play this video."
                    )
                }
            }
        })
    }

    fun loadVideo(uriString: String, title: String?) {
        if (currentUriString == uriString) return
        currentUriString = uriString
        currentTitle = title?.takeIf { it.isNotBlank() } ?: Uri.parse(uriString).lastPathSegment ?: "Video"
        _uiState.update { it.copy(title = currentTitle, errorMessage = null, isBuffering = true) }

        viewModelScope.launch {
            val autoResume = settingsDataStore.autoResume.first()
            val startPos = if (autoResume) historyRepository.getLastPosition(uriString) else 0L
            val mediaItem = Media3Item.fromUri(Uri.parse(uriString))
            exoPlayer.setMediaItem(mediaItem, startPos)
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    fun attachExternalSubtitle(subtitleUri: Uri) {
        val currentPos = exoPlayer.currentPosition
        val subConfig = Media3Item.SubtitleConfiguration.Builder(subtitleUri)
            .setMimeType(
                if (subtitleUri.toString().lowercase().endsWith(".vtt")) MimeTypes.TEXT_VTT
                else MimeTypes.APPLICATION_SUBRIP
            )
            .setLanguage("en")
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val updatedItem = Media3Item.Builder()
            .setUri(Uri.parse(currentUriString))
            .setSubtitleConfigurations(listOf(subConfig))
            .build()

        exoPlayer.setMediaItem(updatedItem, currentPos)
        exoPlayer.prepare()
        exoPlayer.play()
    }

    private fun extractTracks(tracks: Tracks) {
        val audioList = mutableListOf<AudioTrackInfo>()
        val subList = mutableListOf<SubtitleTrackInfo>()

        tracks.groups.forEachIndexed { groupIdx, group ->
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until group.length) {
                    val fmt = group.getTrackFormat(i)
                    audioList.add(
                        AudioTrackInfo(
                            groupIndex = groupIdx,
                            trackIndex = i,
                            label = fmt.label ?: fmt.language?.uppercase() ?: "Audio ${audioList.size + 1}",
                            language = fmt.language,
                            isSelected = group.isTrackSelected(i)
                        )
                    )
                }
            } else if (group.type == C.TRACK_TYPE_TEXT) {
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
        }
        _uiState.update { it.copy(audioTracks = audioList, subtitleTracks = subList) }
    }

    fun selectAudioTrack(track: AudioTrackInfo) {
        val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex) ?: return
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

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun seekTo(posMs: Long) {
        val clamped = posMs.coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(clamped)
        _uiState.update { it.copy(currentPosition = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(target)
        _uiState.update {
            it.copy(
                currentPosition = target,
                seekFeedbackText = if (deltaMs >= 0) "+${deltaMs / 1000}s" else "${deltaMs / 1000}s"
            )
        }
        scheduleHudClear()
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
            _uiState.update { it.copy(brightnessPercent = null, volumePercent = null, seekFeedbackText = null) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
    }

    fun cycleAspectRatio() {
        val modes = AspectRatioMode.entries
        val next = modes[(modes.indexOf(_uiState.value.aspectRatioMode) + 1) % modes.size]
        _uiState.update { it.copy(aspectRatioMode = next) }
    }

    fun toggleControls() {
        _uiState.update { it.copy(areControlsVisible = !it.areControlsVisible) }
    }

    fun toggleLock() {
        _uiState.update { it.copy(isLocked = !it.isLocked, areControlsVisible = true) }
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
        progressJob = viewModelScope.launch {
            while (isActive) {
                _uiState.update {
                    it.copy(
                        currentPosition = exoPlayer.currentPosition.coerceAtLeast(0L),
                        duration = exoPlayer.duration.coerceAtLeast(0L)
                    )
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
                positionMs = pos,
                durationMs = dur
            )
        }
    }

    override fun onCleared() {
        saveHistory()
        exoPlayer.release()
        super.onCleared()
    }
}
