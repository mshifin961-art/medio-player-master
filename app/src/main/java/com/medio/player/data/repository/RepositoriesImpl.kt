package com.medio.player.data.repository

import com.medio.player.core.model.Album
import com.medio.player.core.model.Artist
import com.medio.player.core.model.MediaFolder
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaSourceType
import com.medio.player.core.model.MediaType
import com.medio.player.core.model.PlaybackHistory
import com.medio.player.core.model.Playlist
import com.medio.player.core.model.SortMode
import com.medio.player.data.datasource.MediaStoreScanner
import com.medio.player.data.local.database.dao.FavoritesDao
import com.medio.player.data.local.database.dao.HiddenFoldersDao
import com.medio.player.data.local.database.dao.PlaybackHistoryDao
import com.medio.player.data.local.database.dao.PlaylistsDao
import com.medio.player.data.local.database.entity.FavoriteEntity
import com.medio.player.data.local.database.entity.HiddenFolderEntity
import com.medio.player.data.local.database.entity.PlaybackHistoryEntity
import com.medio.player.data.local.database.entity.PlaylistEntity
import com.medio.player.data.local.database.entity.PlaylistItemEntity
import com.medio.player.data.local.datastore.SettingsDataStore
import com.medio.player.domain.repository.FavoritesRepository
import com.medio.player.domain.repository.MediaRepository
import com.medio.player.domain.repository.PlaybackHistoryRepository
import com.medio.player.domain.repository.PlaylistsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepositoryImpl @Inject constructor(
    private val scanner: MediaStoreScanner,
    private val hiddenFoldersDao: HiddenFoldersDao,
    private val settingsDataStore: SettingsDataStore
) : MediaRepository {

    private val _videos = MutableStateFlow<List<MediaItem>>(emptyList())
    override val videos: Flow<List<MediaItem>> = _videos.asStateFlow()

    private val _audioTracks = MutableStateFlow<List<MediaItem>>(emptyList())
    override val audioTracks: Flow<List<MediaItem>> = _audioTracks.asStateFlow()

    private val _albums = MutableStateFlow<List<Album>>(emptyList())
    override val albums: Flow<List<Album>> = _albums.asStateFlow()

    private val _artists = MutableStateFlow<List<Artist>>(emptyList())
    override val artists: Flow<List<Artist>> = _artists.asStateFlow()

    private val _folders = MutableStateFlow<List<MediaFolder>>(emptyList())
    override val folders: Flow<List<MediaFolder>> = _folders.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    override val isScanning: Flow<Boolean> = _isScanning.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    override val scanError: Flow<String?> = _scanError.asStateFlow()

    override suspend fun refreshMedia(videoSort: SortMode, audioSort: SortMode) {
        _isScanning.value = true
        _scanError.value = null
        try {
            val hiddenIds = hiddenFoldersDao.getHiddenBucketIds().toSet()
            val showHidden = settingsDataStore.showHiddenFolders.first()
            val activeHidden = if (showHidden) emptySet() else hiddenIds

            val scannedVideos = scanner.scanVideos(sortMode = videoSort, hiddenBucketIds = activeHidden)
            val scannedAudio = scanner.scanAudio(sortMode = audioSort, hiddenBucketIds = activeHidden)

            _videos.value = scannedVideos
            _audioTracks.value = scannedAudio
            _albums.value = scanner.groupAlbums(scannedAudio)
            _artists.value = scanner.groupArtists(scannedAudio)
            _folders.value = scanner.getAllFolders(hiddenBucketIds = hiddenIds, includeHidden = showHidden)
        } catch (e: SecurityException) {
            _scanError.value = "Storage permission is required to scan local media."
        } catch (e: Exception) {
            _scanError.value = e.localizedMessage ?: "Failed to scan device media."
        } finally {
            _isScanning.value = false
        }
    }

    override suspend fun getFolderItems(bucketId: String, mediaType: MediaType): List<MediaItem> {
        return when (mediaType) {
            MediaType.VIDEO -> scanner.scanVideos(bucketIdFilter = bucketId)
            MediaType.AUDIO -> scanner.scanAudio(bucketIdFilter = bucketId)
        }
    }

    override suspend fun hideFolder(bucketId: String, displayName: String) {
        hiddenFoldersDao.hideFolder(HiddenFolderEntity(bucketId = bucketId, displayName = displayName))
        refreshMedia()
    }

    override suspend fun unhideFolder(bucketId: String) {
        hiddenFoldersDao.unhideFolder(bucketId)
        refreshMedia()
    }

    override suspend fun searchMedia(query: String): List<MediaItem> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()
        val matchedVideos = _videos.value.filter {
            it.title.lowercase().contains(q) ||
                it.displayName.lowercase().contains(q) ||
                (it.bucketDisplayName?.lowercase()?.contains(q) == true)
        }
        val matchedAudio = _audioTracks.value.filter {
            it.title.lowercase().contains(q) ||
                (it.artist?.lowercase()?.contains(q) == true) ||
                (it.album?.lowercase()?.contains(q) == true)
        }
        return matchedVideos + matchedAudio
    }
}

@Singleton
class PlaybackHistoryRepositoryImpl @Inject constructor(
    private val dao: PlaybackHistoryDao
) : PlaybackHistoryRepository {

    override fun observeRecent(limit: Int): Flow<List<PlaybackHistory>> =
        dao.observeRecent(limit).map { list -> list.map { it.toModel() } }

    override fun observeRecentByType(mediaType: MediaType, limit: Int): Flow<List<PlaybackHistory>> =
        dao.observeRecentByType(mediaType.name, limit).map { list -> list.map { it.toModel() } }

    override suspend fun getLastPosition(uriString: String): Long =
        dao.getByUri(uriString)?.lastPositionMs ?: 0L

    override suspend fun saveProgress(item: MediaItem, positionMs: Long, durationMs: Long) {
        dao.upsert(
            PlaybackHistoryEntity(
                uriString = item.uriString,
                title = item.title,
                artist = item.artist,
                mediaType = item.mediaType.name,
                lastPositionMs = positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(0L),
                lastPlayedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun removeEntry(uriString: String) = dao.deleteByUri(uriString)
    override suspend fun clearAllHistory() = dao.clearAll()

    private fun PlaybackHistoryEntity.toModel() = PlaybackHistory(
        uriString = uriString,
        title = title,
        artist = artist,
        mediaType = runCatching { MediaType.valueOf(mediaType) }.getOrDefault(MediaType.VIDEO),
        lastPositionMs = lastPositionMs,
        durationMs = durationMs,
        lastPlayedAt = lastPlayedAt
    )
}

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val dao: FavoritesDao
) : FavoritesRepository {

    override fun observeFavorites(): Flow<List<MediaItem>> =
        dao.observeAll().map { list ->
            list.map { entity ->
                MediaItem(
                    id = entity.mediaId,
                    uriString = entity.uriString,
                    title = entity.title,
                    displayName = entity.title,
                    artist = entity.artist,
                    album = entity.album,
                    albumId = entity.albumId,
                    duration = entity.duration,
                    mediaType = runCatching { MediaType.valueOf(entity.mediaType) }.getOrDefault(MediaType.AUDIO),
                    sourceType = MediaSourceType.LOCAL
                )
            }
        }

    override fun observeIsFavorite(uriString: String): Flow<Boolean> = dao.observeIsFavorite(uriString)

    override suspend fun toggleFavorite(item: MediaItem): Boolean {
        val currentlyFav = dao.isFavorite(item.uriString)
        if (currentlyFav) {
            dao.delete(item.uriString)
            return false
        } else {
            dao.insert(
                FavoriteEntity(
                    uriString = item.uriString,
                    mediaId = item.id,
                    title = item.title,
                    artist = item.artist,
                    album = item.album,
                    albumId = item.albumId,
                    duration = item.duration,
                    mediaType = item.mediaType.name,
                    addedAt = System.currentTimeMillis()
                )
            )
            return true
        }
    }
}

@Singleton
class PlaylistsRepositoryImpl @Inject constructor(
    private val dao: PlaylistsDao
) : PlaylistsRepository {

    override fun observePlaylists(): Flow<List<Playlist>> =
        dao.observeAllPlaylists().map { list ->
            list.map { entity ->
                Playlist(
                    id = entity.id,
                    name = entity.name,
                    itemCount = dao.getItemCount(entity.id),
                    createdAt = entity.createdAt
                )
            }
        }

    override fun observePlaylistItems(playlistId: Long): Flow<List<MediaItem>> =
        dao.observePlaylistItems(playlistId).map { list ->
            list.map { entity ->
                MediaItem(
                    id = entity.mediaId,
                    uriString = entity.uriString,
                    title = entity.title,
                    displayName = entity.title,
                    artist = entity.artist,
                    album = entity.album,
                    albumId = entity.albumId,
                    duration = entity.duration,
                    mediaType = runCatching { MediaType.valueOf(entity.mediaType) }.getOrDefault(MediaType.AUDIO),
                    sourceType = MediaSourceType.LOCAL
                )
            }
        }

    override suspend fun createPlaylist(name: String): Long =
        dao.insertPlaylist(PlaylistEntity(name = name.trim()))

    override suspend fun renamePlaylist(id: Long, name: String) =
        dao.renamePlaylist(id, name.trim())

    override suspend fun deletePlaylist(id: Long) {
        dao.deletePlaylistItems(id)
        dao.deletePlaylist(id)
    }

    override suspend fun addItemToPlaylist(playlistId: Long, item: MediaItem) {
        val count = dao.getItemCount(playlistId)
        dao.insertPlaylistItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                uriString = item.uriString,
                mediaId = item.id,
                title = item.title,
                artist = item.artist,
                album = item.album,
                albumId = item.albumId,
                duration = item.duration,
                mediaType = item.mediaType.name,
                sortOrder = count
            )
        )
    }

    override suspend fun removeItemFromPlaylist(playlistId: Long, uriString: String) =
        dao.removePlaylistItem(playlistId, uriString)
}
