package com.medio.player.ui.screens.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medio.player.core.model.MediaItem
import com.medio.player.domain.repository.FavoritesRepository
import com.medio.player.player.AudioPlaybackManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AudioPlayerViewModel @Inject constructor(
    private val audioPlaybackManager: AudioPlaybackManager,
    private val favoritesRepository: FavoritesRepository
) : ViewModel() {

    val currentTrack: StateFlow<MediaItem?> = audioPlaybackManager.currentTrack
    val isPlaying: StateFlow<Boolean> = audioPlaybackManager.isPlaying
    val currentPosition: StateFlow<Long> = audioPlaybackManager.currentPosition
    val duration: StateFlow<Long> = audioPlaybackManager.duration
    val isShuffle: StateFlow<Boolean> = audioPlaybackManager.isShuffle
    val repeatMode: StateFlow<Int> = audioPlaybackManager.repeatMode
    val playbackSpeed: StateFlow<Float> = audioPlaybackManager.playbackSpeed
    val sleepTimerRemainingSec: StateFlow<Int?> = audioPlaybackManager.sleepTimerRemainingSec
    val playerError: StateFlow<String?> = audioPlaybackManager.playerError
    val queue: StateFlow<List<MediaItem>> = audioPlaybackManager.queue

    val isFavorite: StateFlow<Boolean> = currentTrack
        .flatMapLatest { track ->
            if (track == null) flowOf(false)
            else favoritesRepository.observeIsFavorite(track.uriString)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun togglePlayPause() = audioPlaybackManager.togglePlayPause()
    fun seekTo(posMs: Long) = audioPlaybackManager.seekTo(posMs)
    fun skipNext() = audioPlaybackManager.skipNext()
    fun skipPrevious() = audioPlaybackManager.skipPrevious()
    fun toggleShuffle() = audioPlaybackManager.toggleShuffle()
    fun toggleRepeat() = audioPlaybackManager.toggleRepeat()
    fun setSpeed(speed: Float) = audioPlaybackManager.setPlaybackSpeed(speed)
    fun startSleepTimer(minutes: Int) = audioPlaybackManager.startSleepTimer(minutes)
    fun cancelSleepTimer() = audioPlaybackManager.cancelSleepTimer()

    fun toggleFavorite() {
        val track = currentTrack.value ?: return
        viewModelScope.launch { favoritesRepository.toggleFavorite(track) }
    }
}
