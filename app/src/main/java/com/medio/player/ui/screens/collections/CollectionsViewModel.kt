package com.medio.player.ui.screens.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.PlaybackHistory
import com.medio.player.core.model.Playlist
import com.medio.player.domain.repository.FavoritesRepository
import com.medio.player.domain.repository.MediaRepository
import com.medio.player.domain.repository.PlaybackHistoryRepository
import com.medio.player.domain.repository.PlaylistsRepository
import com.medio.player.player.AudioPlaybackManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CollectionsViewModel @Inject constructor(
    private val favoritesRepository: FavoritesRepository,
    private val historyRepository: PlaybackHistoryRepository,
    private val playlistsRepository: PlaylistsRepository,
    private val mediaRepository: MediaRepository,
    private val audioPlaybackManager: AudioPlaybackManager
) : ViewModel() {

    val favorites: StateFlow<List<MediaItem>> = favoritesRepository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<PlaybackHistory>> = historyRepository.observeRecent(40)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = playlistsRepository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val queue: StateFlow<List<MediaItem>> = audioPlaybackManager.queue
    val currentTrack: StateFlow<MediaItem?> = audioPlaybackManager.currentTrack

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    val searchResults: StateFlow<List<MediaItem>> = _searchResults.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = mediaRepository.searchMedia(query)
        }
    }

    fun playAudio(item: MediaItem, queueList: List<MediaItem>) = audioPlaybackManager.playTrack(item, queueList)
    fun playQueueIndex(index: Int) = audioPlaybackManager.playQueueIndex(index)
    fun removeFromQueue(index: Int) = audioPlaybackManager.removeFromQueue(index)
    fun moveQueueItem(from: Int, to: Int) = audioPlaybackManager.moveQueueItem(from, to)
    fun clearQueue() = audioPlaybackManager.clearQueue()

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch { favoritesRepository.toggleFavorite(item) }
    }

    fun clearHistory() {
        viewModelScope.launch { historyRepository.clearAllHistory() }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { playlistsRepository.createPlaylist(name) }
    }

    fun renamePlaylist(id: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { playlistsRepository.renamePlaylist(id, newName) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { playlistsRepository.deletePlaylist(id) }
    }

    fun observePlaylistItems(playlistId: Long) = playlistsRepository.observePlaylistItems(playlistId)

    fun removeItemFromPlaylist(playlistId: Long, uriString: String) {
        viewModelScope.launch { playlistsRepository.removeItemFromPlaylist(playlistId, uriString) }
    }

    fun saveQueueAsPlaylist(name: String) {
        val currentQueue = queue.value
        if (name.isBlank() || currentQueue.isEmpty()) return
        viewModelScope.launch {
            val id = playlistsRepository.createPlaylist(name)
            currentQueue.forEach { playlistsRepository.addItemToPlaylist(id, it) }
        }
    }
}
