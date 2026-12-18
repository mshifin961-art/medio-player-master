package com.medio.player.di

import android.content.Context
import androidx.room.Room
import com.medio.player.data.local.database.MedioDatabase
import com.medio.player.data.local.database.dao.FavoritesDao
import com.medio.player.data.local.database.dao.HiddenFoldersDao
import com.medio.player.data.local.database.dao.PlaybackHistoryDao
import com.medio.player.data.local.database.dao.PlaylistsDao
import com.medio.player.data.repository.FavoritesRepositoryImpl
import com.medio.player.data.repository.MediaRepositoryImpl
import com.medio.player.data.repository.PlaybackHistoryRepositoryImpl
import com.medio.player.data.repository.PlaylistsRepositoryImpl
import com.medio.player.domain.repository.FavoritesRepository
import com.medio.player.domain.repository.MediaRepository
import com.medio.player.domain.repository.PlaybackHistoryRepository
import com.medio.player.domain.repository.PlaylistsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideMedioDatabase(@ApplicationContext context: Context): MedioDatabase =
        Room.databaseBuilder(context, MedioDatabase::class.java, "medio_player_v2.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun providePlaybackHistoryDao(db: MedioDatabase): PlaybackHistoryDao = db.playbackHistoryDao()

    @Provides
    fun provideFavoritesDao(db: MedioDatabase): FavoritesDao = db.favoritesDao()

    @Provides
    fun providePlaylistsDao(db: MedioDatabase): PlaylistsDao = db.playlistsDao()

    @Provides
    fun provideHiddenFoldersDao(db: MedioDatabase): HiddenFoldersDao = db.hiddenFoldersDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMediaRepository(impl: MediaRepositoryImpl): MediaRepository

    @Binds
    @Singleton
    abstract fun bindPlaybackHistoryRepository(impl: PlaybackHistoryRepositoryImpl): PlaybackHistoryRepository

    @Binds
    @Singleton
    abstract fun bindFavoritesRepository(impl: FavoritesRepositoryImpl): FavoritesRepository

    @Binds
    @Singleton
    abstract fun bindPlaylistsRepository(impl: PlaylistsRepositoryImpl): PlaylistsRepository
}
