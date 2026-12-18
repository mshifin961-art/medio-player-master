package com.medio.player.data.datasource

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.medio.player.core.model.Album
import com.medio.player.core.model.Artist
import com.medio.player.core.model.MediaFolder
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.MediaSourceType
import com.medio.player.core.model.MediaType
import com.medio.player.core.model.SortMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStoreScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun scanVideos(
        sortMode: SortMode = SortMode.DATE_DESC,
        hiddenBucketIds: Set<String> = emptySet(),
        bucketIdFilter: String? = null
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val videoList = mutableListOf<MediaItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection.add(MediaStore.Video.Media.BUCKET_ID)
            projection.add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            projection.add(MediaStore.Video.Media.RELATIVE_PATH)
        }

        val selectionParts = mutableListOf("${MediaStore.Video.Media.DURATION} > 0")
        val selectionArgs = mutableListOf<String>()
        if (bucketIdFilter != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selectionParts.add("${MediaStore.Video.Media.BUCKET_ID} = ?")
            selectionArgs.add(bucketIdFilter)
        }

        val sortOrderSql = buildSortOrderSql(sortMode, isVideo = true)

        context.contentResolver.query(
            collection,
            projection.toTypedArray(),
            selectionParts.joinToString(" AND "),
            selectionArgs.ifEmpty { null }?.toTypedArray(),
            sortOrderSql
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val dateModCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val bucketIdCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID) else -1
            val bucketNameCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME) else -1
            val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH) else -1

            while (cursor.moveToNext()) {
                val bucketId = if (bucketIdCol != -1) cursor.getString(bucketIdCol) else null
                if (bucketId != null && bucketId in hiddenBucketIds) continue

                val id = cursor.getLong(idCol)
                val contentUri = ContentUris.withAppendedId(collection, id)
                val displayName = cursor.getString(nameCol) ?: "Video_$id"
                val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: displayName
                val bucketDisplayName = if (bucketNameCol != -1) cursor.getString(bucketNameCol) else "Videos"
                val relPath = if (relPathCol != -1) cursor.getString(relPathCol) else null

                videoList.add(
                    MediaItem(
                        id = id,
                        uriString = contentUri.toString(),
                        title = title,
                        displayName = displayName,
                        duration = cursor.getLong(durationCol),
                        size = cursor.getLong(sizeCol),
                        dateAdded = cursor.getLong(dateAddedCol),
                        dateModified = cursor.getLong(dateModCol),
                        mimeType = cursor.getString(mimeCol),
                        width = cursor.getInt(widthCol),
                        height = cursor.getInt(heightCol),
                        bucketId = bucketId,
                        bucketDisplayName = bucketDisplayName ?: "Videos",
                        relativePath = relPath,
                        mediaType = MediaType.VIDEO,
                        sourceType = MediaSourceType.LOCAL
                    )
                )
            }
        }

        videoList
    }

    suspend fun scanAudio(
        sortMode: SortMode = SortMode.NAME_ASC,
        hiddenBucketIds: Set<String> = emptySet(),
        bucketIdFilter: String? = null
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val audioList = mutableListOf<MediaItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ARTIST_ID,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.MIME_TYPE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection.add(MediaStore.Audio.Media.BUCKET_ID)
            projection.add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            projection.add(MediaStore.Audio.Media.RELATIVE_PATH)
        }

        val selectionParts = mutableListOf("${MediaStore.Audio.Media.DURATION} > 0 AND ${MediaStore.Audio.Media.IS_MUSIC} != 0")
        val selectionArgs = mutableListOf<String>()
        if (bucketIdFilter != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selectionParts.add("${MediaStore.Audio.Media.BUCKET_ID} = ?")
            selectionArgs.add(bucketIdFilter)
        }

        val sortOrderSql = buildSortOrderSql(sortMode, isVideo = false)

        context.contentResolver.query(
            collection,
            projection.toTypedArray(),
            selectionParts.joinToString(" AND "),
            selectionArgs.ifEmpty { null }?.toTypedArray(),
            sortOrderSql
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val artistIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val dateModCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val bucketIdCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_ID) else -1
            val bucketNameCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME) else -1
            val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH) else -1

            while (cursor.moveToNext()) {
                val bucketId = if (bucketIdCol != -1) cursor.getString(bucketIdCol) else null
                if (bucketId != null && bucketId in hiddenBucketIds) continue

                val id = cursor.getLong(idCol)
                val contentUri = ContentUris.withAppendedId(collection, id)
                val displayName = cursor.getString(nameCol) ?: "Audio_$id"
                val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: displayName
                val rawArtist = cursor.getString(artistCol)
                val rawAlbum = cursor.getString(albumCol)
                val bucketDisplayName = if (bucketNameCol != -1) cursor.getString(bucketNameCol) else "Music"
                val relPath = if (relPathCol != -1) cursor.getString(relPathCol) else null

                audioList.add(
                    MediaItem(
                        id = id,
                        uriString = contentUri.toString(),
                        title = title,
                        displayName = displayName,
                        artist = rawArtist?.takeIf { it != "<unknown>" && it.isNotBlank() },
                        album = rawAlbum?.takeIf { it != "<unknown>" && it.isNotBlank() },
                        albumId = cursor.getLong(albumIdCol),
                        artistId = cursor.getLong(artistIdCol),
                        trackNumber = cursor.getInt(trackCol),
                        year = cursor.getInt(yearCol),
                        duration = cursor.getLong(durationCol),
                        size = cursor.getLong(sizeCol),
                        dateAdded = cursor.getLong(dateAddedCol),
                        dateModified = cursor.getLong(dateModCol),
                        mimeType = cursor.getString(mimeCol),
                        bucketId = bucketId,
                        bucketDisplayName = bucketDisplayName ?: "Music",
                        relativePath = relPath,
                        mediaType = MediaType.AUDIO,
                        sourceType = MediaSourceType.LOCAL
                    )
                )
            }
        }

        audioList
    }

    suspend fun getAllFolders(
        hiddenBucketIds: Set<String> = emptySet(),
        includeHidden: Boolean = false
    ): List<MediaFolder> = withContext(Dispatchers.IO) {
        val activeHidden = if (includeHidden) emptySet() else hiddenBucketIds
        val videos = scanVideos(hiddenBucketIds = activeHidden)
        val audio = scanAudio(hiddenBucketIds = activeHidden)

        val videoFolders = videos.groupBy { it.bucketId ?: it.bucketDisplayName ?: "Videos" }
            .map { (key, items) ->
                MediaFolder(
                    bucketId = key,
                    bucketDisplayName = items.firstOrNull()?.bucketDisplayName ?: key,
                    relativePath = items.firstOrNull()?.relativePath,
                    mediaCount = items.size,
                    totalDurationMs = items.sumOf { it.duration },
                    firstItemUri = items.firstOrNull()?.uriString,
                    mediaType = MediaType.VIDEO,
                    isHidden = key in hiddenBucketIds
                )
            }

        val audioFolders = audio.groupBy { it.bucketId ?: it.bucketDisplayName ?: "Music" }
            .map { (key, items) ->
                MediaFolder(
                    bucketId = key,
                    bucketDisplayName = items.firstOrNull()?.bucketDisplayName ?: key,
                    relativePath = items.firstOrNull()?.relativePath,
                    mediaCount = items.size,
                    totalDurationMs = items.sumOf { it.duration },
                    firstItemUri = items.firstOrNull()?.albumArtUri?.toString() ?: items.firstOrNull()?.uriString,
                    mediaType = MediaType.AUDIO,
                    isHidden = key in hiddenBucketIds
                )
            }

        (videoFolders + audioFolders).sortedByDescending { it.mediaCount }
    }

    fun groupAlbums(audioItems: List<MediaItem>): List<Album> =
        audioItems
            .groupBy { it.albumId ?: (it.album ?: "Unknown Album").hashCode().toLong() }
            .map { (albumId, tracks) ->
                val first = tracks.first()
                Album(
                    id = albumId,
                    name = first.album ?: "Unknown Album",
                    artist = first.artist ?: "Unknown Artist",
                    songCount = tracks.size,
                    artworkUri = first.albumArtUri?.toString()
                )
            }
            .sortedBy { it.name.lowercase() }

    fun groupArtists(audioItems: List<MediaItem>): List<Artist> =
        audioItems
            .groupBy { it.artist ?: "Unknown Artist" }
            .map { (artistName, tracks) ->
                Artist(
                    id = tracks.first().artistId ?: artistName.hashCode().toLong(),
                    name = artistName,
                    albumCount = tracks.mapNotNull { it.album }.distinct().size,
                    songCount = tracks.size
                )
            }
            .sortedBy { it.name.lowercase() }

    private fun buildSortOrderSql(sortMode: SortMode, isVideo: Boolean): String {
        val nameCol = if (isVideo) MediaStore.Video.Media.DISPLAY_NAME else MediaStore.Audio.Media.TITLE
        val dateCol = if (isVideo) MediaStore.Video.Media.DATE_MODIFIED else MediaStore.Audio.Media.DATE_MODIFIED
        val sizeCol = if (isVideo) MediaStore.Video.Media.SIZE else MediaStore.Audio.Media.SIZE
        val durCol = if (isVideo) MediaStore.Video.Media.DURATION else MediaStore.Audio.Media.DURATION

        return when (sortMode) {
            SortMode.NAME_ASC -> "$nameCol ASC"
            SortMode.NAME_DESC -> "$nameCol DESC"
            SortMode.DATE_DESC -> "$dateCol DESC"
            SortMode.DATE_ASC -> "$dateCol ASC"
            SortMode.SIZE_DESC -> "$sizeCol DESC"
            SortMode.DURATION_DESC -> "$durCol DESC"
            SortMode.ARTIST_ASC -> if (!isVideo) "${MediaStore.Audio.Media.ARTIST} ASC" else "$nameCol ASC"
            SortMode.ALBUM_ASC -> if (!isVideo) "${MediaStore.Audio.Media.ALBUM} ASC" else "$nameCol ASC"
        }
    }
}
