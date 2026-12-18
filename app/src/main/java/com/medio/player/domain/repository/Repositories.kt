package com.medio.player.domain.repository

import com.medio.player.core.model.Album
import com.medio.player.core.model.Artist
import com.medio.player.core.model.MediaFolder
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaType
import com.medio.player.core.model.PlaybackHistory
import com.medio.player.core.model.Playlist
import com.medio.player.core.model.SortMode
import kotlinx.coroutines.flow.Flow

interface MediaRepository {
    val videos: Flow<List<MediaItem>>
    val audioTracks: Flow<List<MediaItem>>
    val albums: Flow<List<Album>>
    val artists: Flow<List<Artist>>
    val folders: Flow<List<MediaFolder>>
    val isScanning: Flow<Boolean>
    val scanError: Flow<String?>

    suspend fun refreshMedia(
        videoSort: SortMode = SortMode.DATE_DESC,
        audioSort: SortMode = SortMode.NAME_ASC
    )
    suspend fun getFolderItems(bucketId: String, mediaType: MediaType): List<MediaItem>
    suspend fun hideFolder(bucketId: String, displayName: String)
    suspend fun unhideFolder(bucketId: String)
    suspend fun searchMedia(query: String): List<MediaItem>
}

interface PlaybackHistoryRepository {
    fun observeRecent(limit: Int = 30): Flow<List<PlaybackHistory>>
    fun observeRecentByType(mediaType: MediaType, limit: Int = 15): Flow<List<PlaybackHistory>>
    suspend fun getLastPosition(uriString: String): Long
    suspend fun saveProgress(item: MediaItem, positionMs: Long, durationMs: Long)
    suspend fun removeEntry(uriString: String)
    suspend fun clearAllHistory()
}

interface FavoritesRepository {
    fun observeFavorites(): Flow<List<MediaItem>>
    fun observeIsFavorite(uriString: String): Flow<Boolean>
    suspend fun toggleFavorite(item: MediaItem): Boolean
}

interface PlaylistsRepository {
    fun observePlaylists(): Flow<List<Playlist>>
    fun observePlaylistItems(playlistId: Long): Flow<List<MediaItem>>
    suspend fun createPlaylist(name: String): Long
    suspend fun renamePlaylist(id: Long, name: String)
    suspend fun deletePlaylist(id: Long)
    suspend fun addItemToPlaylist(playlistId: Long, item: MediaItem)
    suspend fun removeItemFromPlaylist(playlistId: Long, uriString: String)
}
