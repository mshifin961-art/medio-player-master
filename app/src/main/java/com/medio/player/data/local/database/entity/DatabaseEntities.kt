package com.medio.player.data.local.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playback_history")
data class PlaybackHistoryEntity(
    @PrimaryKey val uriString: String,
    val title: String,
    val artist: String?,
    val mediaType: String,
    val lastPositionMs: Long,
    val durationMs: Long,
    val lastPlayedAt: Long
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val uriString: String,
    val mediaId: Long,
    val title: String,
    val artist: String?,
    val album: String?,
    val albumId: Long?,
    val duration: Long,
    val mediaType: String,
    val addedAt: Long
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "uriString"]
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val uriString: String,
    val mediaId: Long,
    val title: String,
    val artist: String?,
    val album: String?,
    val albumId: Long?,
    val duration: Long,
    val mediaType: String,
    val sortOrder: Int
)

@Entity(tableName = "hidden_folders")
data class HiddenFolderEntity(
    @PrimaryKey val bucketId: String,
    val displayName: String,
    val hiddenAt: Long = System.currentTimeMillis()
)
