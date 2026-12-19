package com.medio.player.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaSourceType
import com.medio.player.core.model.MediaType
import com.medio.player.data.local.datastore.SettingsDataStore
import com.medio.player.domain.repository.MediaRepository
import com.medio.player.domain.repository.PlaybackHistoryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioPlaybackManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val historyRepository: PlaybackHistoryRepository,
    private val settingsDataStore: SettingsDataStore,
    private val mediaRepository: MediaRepository
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var mediaController: MediaController? = null
    private var pendingPlayback: PendingPlayback? = null
    private var desiredSkipSilence = false
    private var desiredPitch = 1.0f
    private var desiredSpeed = 1.0f
    private var desiredVolume = 1.0f

    private val _currentTrack = MutableStateFlow<MediaItem?>(null)
    val currentTrack: StateFlow<MediaItem?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _queue = MutableStateFlow<List<MediaItem>>(emptyList())
    val queue: StateFlow<List<MediaItem>> = _queue.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _sleepTimerRemainingSec = MutableStateFlow<Int?>(null)
    val sleepTimerRemainingSec: StateFlow<Int?> = _sleepTimerRemainingSec.asStateFlow()

    private val _playerError = MutableStateFlow<String?>(null)
    val playerError: StateFlow<String?> = _playerError.asStateFlow()

    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var tickCounter = 0

    private data class PendingPlayback(val item: MediaItem, val queue: List<MediaItem>)

    init {
        hydrateSettingsAndEffects()
        connectToMediaService()
    }

    private fun hydrateSettingsAndEffects() {
        scope.launch {
            desiredSkipSilence = settingsDataStore.audioSkipSilence.first()
            desiredPitch = settingsDataStore.audioPitch.first()
            desiredSpeed = settingsDataStore.audioSpeed.first()
            desiredVolume = settingsDataStore.audioVolume.first()
            _playbackSpeed.value = desiredSpeed

            val eqEnabled = settingsDataStore.equalizerEnabled.first()
            val eqBands = settingsDataStore.equalizerBandLevelsDb.first()
            val bassEnabled = settingsDataStore.bassBoostEnabled.first()
            val bassStrength = settingsDataStore.bassBoostStrength.first()
            val virtEnabled = settingsDataStore.virtualizerEnabled.first()
            val virtStrength = settingsDataStore.virtualizerStrength.first()
            val loudEnabled = settingsDataStore.loudnessEnabled.first()
            val loudGain = settingsDataStore.loudnessGainMb.first()

            AudioEffectsRegistry.controller.apply {
                if (eqBands.isNotEmpty()) setAllBandLevelsDb(eqBands)
                setEqualizerEnabled(eqEnabled)
                setBassBoost(bassEnabled, bassStrength)
                setVirtualizer(virtEnabled, virtStrength)
                setLoudness(loudEnabled, loudGain)
            }
            applyPendingAudioSettings()
        }
    }

    private fun connectToMediaService() {
        val sessionToken = SessionToken(context, ComponentName(context, MedioMediaService::class.java))
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener({
            try {
                val controller = controllerFuture.get()
                mediaController = controller
                applyPendingAudioSettings()
                _isShuffle.value = controller.shuffleModeEnabled
                _repeatMode.value = controller.repeatMode
                _isPlaying.value = controller.isPlaying

                if (controller.mediaItemCount > 0) {
                    syncStateFromController(controller)
                    if (controller.isPlaying) {
                        startProgressUpdates()
                    }
                } else if (pendingPlayback == null) {
                    restoreLastSessionIfNeeded(controller)
                }

                controller.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                        if (isPlaying) {
                            startProgressUpdates()
                        } else {
                            stopProgressUpdates()
                            persistCurrentTrackProgress()
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            _duration.value = controller.duration.coerceAtLeast(0L)
                            _playerError.value = null
                        }
                    }

                    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                        if (controller.mediaItemCount > 0 && _queue.value.size != controller.mediaItemCount) {
                            syncStateFromController(controller)
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: Media3Item?, reason: Int) {
                        val uri = mediaItem?.localConfiguration?.uri?.toString()
                        if (uri != null) {
                            val matched = _queue.value.firstOrNull { it.uriString == uri }
                                ?: mediaItem.toDomainItem()
                            _currentTrack.value = matched
                            persistCurrentTrackProgress()
                        }
                        _duration.value = controller.duration.coerceAtLeast(0L)
                        _currentPosition.value = controller.currentPosition.coerceAtLeast(0L)
                    }

                    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                        _isShuffle.value = shuffleModeEnabled
                    }

                    override fun onRepeatModeChanged(repeatMode: Int) {
                        _repeatMode.value = repeatMode
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        _playerError.value = error.localizedMessage ?: "Audio playback error"
                    }
                })

                pendingPlayback?.let {
                    pendingPlayback = null
                    playTrackInternal(it.item, it.queue)
                }
            } catch (e: Exception) {
                mediaController = null
                _playerError.value = e.localizedMessage
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun syncStateFromController(controller: MediaController) {
        val items = (0 until controller.mediaItemCount).map { idx ->
            val m3 = controller.getMediaItemAt(idx)
            val uri = m3.localConfiguration?.uri?.toString().orEmpty()
            _queue.value.firstOrNull { it.uriString == uri } ?: m3.toDomainItem()
        }
        _queue.value = items
        val currentIdx = controller.currentMediaItemIndex
        if (currentIdx in items.indices) {
            _currentTrack.value = items[currentIdx]
        }
        _currentPosition.value = controller.currentPosition.coerceAtLeast(0L)
        _duration.value = controller.duration.coerceAtLeast(0L)
    }

    private fun restoreLastSessionIfNeeded(controller: MediaController) {
        scope.launch {
            val lastUri = settingsDataStore.lastAudioUri.first() ?: return@launch
            val lastQueueUris = settingsDataStore.lastAudioQueue.first()
            val lastPos = settingsDataStore.lastAudioPositionMs.first()
            val allAudio = mediaRepository.audioTracks.first()
            if (allAudio.isEmpty()) return@launch

            val byUri = allAudio.associateBy { it.uriString }
            val restoredQueue = lastQueueUris.mapNotNull { byUri[it] }
            val targetItem = byUri[lastUri] ?: restoredQueue.firstOrNull() ?: return@launch
            val finalQueue = if (restoredQueue.isNotEmpty()) restoredQueue else listOf(targetItem)

            _queue.value = finalQueue
            _currentTrack.value = targetItem
            _currentPosition.value = lastPos
            _duration.value = targetItem.duration

            val media3Items = finalQueue.map { it.toMedia3Item() }
            val startIndex = finalQueue.indexOfFirst { it.uriString == targetItem.uriString }.coerceAtLeast(0)
            controller.setMediaItems(media3Items, startIndex, lastPos)
            controller.prepare()
            controller.pause()
        }
    }

    private fun Media3Item.toDomainItem(): MediaItem {
        val uriStr = localConfiguration?.uri?.toString().orEmpty()
        val meta = mediaMetadata
        return MediaItem(
            id = uriStr.hashCode().toLong(),
            uriString = uriStr,
            title = meta.title?.toString() ?: "Audio Track",
            displayName = meta.title?.toString() ?: "Audio Track",
            artist = meta.artist?.toString(),
            album = meta.albumTitle?.toString(),
            mediaType = MediaType.AUDIO,
            sourceType = MediaSourceType.LOCAL
        )
    }

    private fun applyPendingAudioSettings() {
        mediaController?.let { controller ->
            controller.volume = desiredVolume.coerceIn(0f, 1f)
            controller.playbackParameters = PlaybackParameters(
                desiredSpeed.coerceIn(0.25f, 3.0f),
                desiredPitch.coerceIn(0.25f, 3.0f)
            )
            controller.sendCustomCommand(
                SessionCommand(MedioMediaService.COMMAND_SET_SKIP_SILENCE, Bundle.EMPTY),
                Bundle().apply { putBoolean(MedioMediaService.ARG_ENABLED, desiredSkipSilence) }
            )
        }
    }

    fun playTrack(item: MediaItem, newQueue: List<MediaItem> = listOf(item)) {
        _playerError.value = null
        if (mediaController == null) {
            pendingPlayback = PendingPlayback(item, newQueue)
            connectToMediaService()
            return
        }
        playTrackInternal(item, newQueue)
    }

    fun playExternalUri(uri: Uri, title: String?) {
        val externalItem = MediaItem(
            id = uri.hashCode().toLong(),
            uriString = uri.toString(),
            title = title ?: uri.lastPathSegment ?: "Audio Track",
            displayName = title ?: "Audio Track",
            mediaType = MediaType.AUDIO,
            sourceType = MediaSourceType.LOCAL
        )
        playTrack(externalItem, listOf(externalItem))
    }

    private fun playTrackInternal(item: MediaItem, newQueue: List<MediaItem>) {
        val controller = mediaController ?: return
        _currentTrack.value = item
        _queue.value = newQueue

        val media3Items = newQueue.map { queueItem -> queueItem.toMedia3Item() }
        val startIndex = newQueue.indexOfFirst { it.uriString == item.uriString }.coerceAtLeast(0)
        controller.setMediaItems(media3Items, startIndex, 0L)
        controller.prepare()
        controller.play()

        scope.launch {
            historyRepository.saveProgress(item, 0L, item.duration)
            settingsDataStore.saveLastAudioSession(item.uriString, newQueue.map { it.uriString }, 0L)
        }
    }

    private fun MediaItem.toMedia3Item(): Media3Item {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist ?: "Unknown Artist")
            .setAlbumTitle(album)
        albumArtUri?.let { metadataBuilder.setArtworkUri(it) }
        return Media3Item.Builder()
            .setUri(uri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    fun addToQueue(item: MediaItem) {
        val updated = _queue.value + item
        _queue.value = updated
        mediaController?.addMediaItem(item.toMedia3Item())
    }

    fun playNextInQueue(item: MediaItem) {
        val controller = mediaController ?: return
        val currentIdx = controller.currentMediaItemIndex
        val insertIdx = (currentIdx + 1).coerceIn(0, _queue.value.size)
        val updated = _queue.value.toMutableList().apply { add(insertIdx, item) }
        _queue.value = updated
        controller.addMediaItem(insertIdx, item.toMedia3Item())
    }

    fun removeFromQueue(index: Int) {
        val list = _queue.value
        if (index !in list.indices) return
        val updated = list.toMutableList().apply { removeAt(index) }
        _queue.value = updated
        mediaController?.removeMediaItem(index)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val list = _queue.value
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val updated = list.toMutableList()
        val moved = updated.removeAt(fromIndex)
        updated.add(toIndex, moved)
        _queue.value = updated
        mediaController?.moveMediaItem(fromIndex, toIndex)
    }

    fun playQueueIndex(index: Int) {
        val controller = mediaController ?: return
        val list = _queue.value
        if (index !in list.indices) return
        _currentTrack.value = list[index]
        controller.seekToDefaultPosition(index)
        controller.play()
    }

    fun clearQueue() {
        mediaController?.clearMediaItems()
        _queue.value = emptyList()
        _currentTrack.value = null
        _isPlaying.value = false
        scope.launch {
            settingsDataStore.saveLastAudioSession(null, emptyList(), 0L)
        }
    }

    fun togglePlayPause() {
        mediaController?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _currentPosition.value = positionMs.coerceAtLeast(0L)
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (_queue.value.isNotEmpty() && _repeatMode.value == Player.REPEAT_MODE_ALL) {
            controller.seekToDefaultPosition(0)
            controller.play()
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) {
            seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val newShuffle = !_isShuffle.value
        _isShuffle.value = newShuffle
        mediaController?.shuffleModeEnabled = newShuffle
    }

    fun toggleRepeat() {
        val nextMode = when (_repeatMode.value) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        _repeatMode.value = nextMode
        mediaController?.repeatMode = nextMode
    }

    fun setSkipSilenceEnabled(enabled: Boolean) {
        desiredSkipSilence = enabled
        mediaController?.sendCustomCommand(
            SessionCommand(MedioMediaService.COMMAND_SET_SKIP_SILENCE, Bundle.EMPTY),
            Bundle().apply { putBoolean(MedioMediaService.ARG_ENABLED, enabled) }
        )
    }

    fun setPitch(pitch: Float) {
        desiredPitch = pitch.coerceIn(0.25f, 3.0f)
        mediaController?.let { controller ->
            controller.playbackParameters = PlaybackParameters(controller.playbackParameters.speed, desiredPitch)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        desiredSpeed = speed.coerceIn(0.25f, 3.0f)
        _playbackSpeed.value = desiredSpeed
        mediaController?.let { controller ->
            controller.playbackParameters = PlaybackParameters(desiredSpeed, controller.playbackParameters.pitch)
        }
        scope.launch {
            settingsDataStore.setAudioSpeed(desiredSpeed)
        }
    }

    fun setPlayerVolume(volume: Float) {
        desiredVolume = volume.coerceIn(0f, 1f)
        mediaController?.volume = desiredVolume
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerRemainingSec.value = null
            return
        }
        sleepTimerJob = scope.launch {
            var remaining = minutes * 60
            while (remaining > 0 && isActive) {
                _sleepTimerRemainingSec.value = remaining
                delay(1000L)
                remaining--
            }
            if (isActive) {
                _sleepTimerRemainingSec.value = null
                mediaController?.pause()
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerRemainingSec.value = null
    }

    fun stop() {
        persistCurrentTrackProgress()
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _isPlaying.value = false
        _currentTrack.value = null
        _queue.value = emptyList()
        _currentPosition.value = 0L
        _duration.value = 0L
        stopProgressUpdates()
    }

    private fun persistCurrentTrackProgress() {
        val track = _currentTrack.value ?: return
        val pos = _currentPosition.value
        val dur = _duration.value.coerceAtLeast(track.duration)
        val queueUris = _queue.value.map { it.uriString }
        scope.launch {
            historyRepository.saveProgress(track, pos, dur)
            settingsDataStore.saveLastAudioSession(track.uriString, queueUris, pos)
        }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        tickCounter = 0
        progressJob = scope.launch {
            while (isActive) {
                mediaController?.let { controller ->
                    _currentPosition.value = controller.currentPosition.coerceAtLeast(0L)
                    _duration.value = controller.duration.coerceAtLeast(0L)
                }
                tickCounter++
                if (tickCounter % 15 == 0) {
                    persistCurrentTrackProgress()
                }
                delay(400L)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
    }
}
