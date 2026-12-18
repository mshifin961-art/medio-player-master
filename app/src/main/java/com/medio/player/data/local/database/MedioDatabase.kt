package com.medio.player.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.medio.player.data.local.database.dao.FavoritesDao
import com.medio.player.data.local.database.dao.HiddenFoldersDao
import com.medio.player.data.local.database.dao.PlaybackHistoryDao
import com.medio.player.data.local.database.dao.PlaylistsDao
import com.medio.player.data.local.database.entity.FavoriteEntity
import com.medio.player.data.local.database.entity.HiddenFolderEntity
import com.medio.player.data.local.database.entity.PlaybackHistoryEntity
import com.medio.player.data.local.database.entity.PlaylistEntity
import com.medio.player.data.local.database.entity.PlaylistItemEntity

@Database(
    entities = [
        PlaybackHistoryEntity::class,
        FavoriteEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        HiddenFolderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MedioDatabase : RoomDatabase() {
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun favoritesDao(): FavoritesDao
    abstract fun playlistsDao(): PlaylistsDao
    abstract fun hiddenFoldersDao(): HiddenFoldersDao
}
