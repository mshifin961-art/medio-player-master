package com.medio.player.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaType
import com.medio.player.core.model.PlaybackHistory
import com.medio.player.domain.repository.MediaRepository
import com.medio.player.domain.repository.PlaybackHistoryRepository
import com.medio.player.player.AudioPlaybackManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val continueWatching: List<PlaybackHistory> = emptyList(),
    val recentVideos: List<MediaItem> = emptyList(),
    val recentAudio: List<MediaItem> = emptyList(),
    val isScanning: Boolean = false,
    val scanError: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    historyRepository: PlaybackHistoryRepository,
    private val audioPlaybackManager: AudioPlaybackManager
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        historyRepository.observeRecentByType(MediaType.VIDEO, limit = 10),
        mediaRepository.videos,
        mediaRepository.audioTracks,
        mediaRepository.isScanning,
        mediaRepository.scanError
    ) { history, videos, audio, scanning, error ->
        HomeUiState(
            continueWatching = history,
            recentVideos = videos.take(10),
            recentAudio = audio.sortedByDescending { it.dateAdded }.take(10),
            isScanning = scanning,
            scanError = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun refresh() {
        viewModelScope.launch {
            mediaRepository.refreshMedia()
        }
    }

    fun playAudioTrack(item: MediaItem, queue: List<MediaItem>) {
        audioPlaybackManager.playTrack(item, queue)
    }
}
