package com.medio.player.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medio.player.core.model.Album
import com.medio.player.core.model.Artist
import com.medio.player.core.model.MediaFolder
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaType
import com.medio.player.core.model.Playlist
import com.medio.player.core.model.SortMode
import com.medio.player.domain.repository.FavoritesRepository
import com.medio.player.domain.repository.MediaRepository
import com.medio.player.domain.repository.PlaylistsRepository
import com.medio.player.player.AudioPlaybackManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val videos: List<MediaItem> = emptyList(),
    val audioTracks: List<MediaItem> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<MediaFolder> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val currentTrackUri: String? = null,
    val isScanning: Boolean = false
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val favoritesRepository: FavoritesRepository,
    private val playlistsRepository: PlaylistsRepository,
    private val audioPlaybackManager: AudioPlaybackManager
) : ViewModel() {

    private val _videoSort = MutableStateFlow(SortMode.DATE_DESC)
    val videoSort: StateFlow<SortMode> = _videoSort.asStateFlow()

    private val _audioSort = MutableStateFlow(SortMode.NAME_ASC)
    val audioSort: StateFlow<SortMode> = _audioSort.asStateFlow()

    private val _folderItems = MutableStateFlow<List<MediaItem>>(emptyList())
    val folderItems: StateFlow<List<MediaItem>> = _folderItems.asStateFlow()

    val uiState: StateFlow<LibraryUiState> = combine(
        mediaRepository.videos,
        mediaRepository.audioTracks,
        mediaRepository.albums,
        mediaRepository.artists,
        mediaRepository.folders,
        playlistsRepository.observePlaylists(),
        audioPlaybackManager.currentTrack,
        mediaRepository.isScanning
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        LibraryUiState(
            videos = values[0] as List<MediaItem>,
            audioTracks = values[1] as List<MediaItem>,
            albums = values[2] as List<Album>,
            artists = values[3] as List<Artist>,
            folders = values[4] as List<MediaFolder>,
            playlists = values[5] as List<Playlist>,
            currentTrackUri = (values[6] as MediaItem?)?.uriString,
            isScanning = values[7] as Boolean
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    fun setVideoSort(mode: SortMode) {
        _videoSort.value = mode
        viewModelScope.launch { mediaRepository.refreshMedia(videoSort = mode, audioSort = _audioSort.value) }
    }

    fun setAudioSort(mode: SortMode) {
        _audioSort.value = mode
        viewModelScope.launch { mediaRepository.refreshMedia(videoSort = _videoSort.value, audioSort = mode) }
    }

    fun refresh() {
        viewModelScope.launch { mediaRepository.refreshMedia(_videoSort.value, _audioSort.value) }
    }

    fun playAudio(item: MediaItem, queue: List<MediaItem>) {
        audioPlaybackManager.playTrack(item, queue)
    }

    fun shuffleAllAudio(tracks: List<MediaItem>) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        audioPlaybackManager.playTrack(shuffled.first(), shuffled)
    }

    fun playNextInQueue(item: MediaItem) = audioPlaybackManager.playNextInQueue(item)
    fun addToQueue(item: MediaItem) = audioPlaybackManager.addToQueue(item)

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch { favoritesRepository.toggleFavorite(item) }
    }

    fun addItemToPlaylist(playlistId: Long, item: MediaItem) {
        viewModelScope.launch { playlistsRepository.addItemToPlaylist(playlistId, item) }
    }

    fun createPlaylistAndAdd(name: String, item: MediaItem) {
        viewModelScope.launch {
            val id = playlistsRepository.createPlaylist(name)
            playlistsRepository.addItemToPlaylist(id, item)
        }
    }

    fun addItemsToPlaylist(playlistId: Long, items: List<MediaItem>) {
        viewModelScope.launch {
            items.forEach { playlistsRepository.addItemToPlaylist(playlistId, it) }
        }
    }

    fun createPlaylistAndAddAll(name: String, items: List<MediaItem>) {
        if (name.isBlank() || items.isEmpty()) return
        viewModelScope.launch {
            val id = playlistsRepository.createPlaylist(name)
            items.forEach { playlistsRepository.addItemToPlaylist(id, it) }
        }
    }

    fun loadFolderItems(bucketId: String, mediaType: MediaType) {
        viewModelScope.launch {
            _folderItems.value = mediaRepository.getFolderItems(bucketId, mediaType)
        }
    }

    fun hideFolder(bucketId: String, displayName: String) {
        viewModelScope.launch { mediaRepository.hideFolder(bucketId, displayName) }
    }

    fun unhideFolder(bucketId: String) {
        viewModelScope.launch { mediaRepository.unhideFolder(bucketId) }
    }
}
