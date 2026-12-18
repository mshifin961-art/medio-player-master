# MEDIO Player V2 Architecture

## Package Structure (`com.medio.player`)

- `core/model`: Domain models (`MediaItem`, `MediaFolder`, `Album`, `Artist`, `Playlist`, `PlaybackHistory`) and enums (`ThemeMode`, `AccentColorOption`, `SortMode`, `AspectRatioMode`, `EqualizerPreset`).
- `core/utils`: `FormatUtils` for duration, file size, and bitrate formatting.
- `data/local/database`: Room database (`MedioDatabase`) with `PlaybackHistoryDao`, `FavoritesDao`, `PlaylistsDao`, and `HiddenFoldersDao`.
- `data/local/datastore`: `SettingsDataStore` persisting theme, accent color, playback preferences, and audio effects state.
- `data/datasource`: `MediaStoreScanner` querying Android `MediaStore.Video` and `MediaStore.Audio` with SQL-level folder filtering and album/artist grouping.
- `data/repository` & `domain/repository`: Clean repository abstractions and implementations bound via Hilt (`di/AppModule.kt`).
- `player`:
  - `MedioMediaService` (`MediaSessionService` owning `ExoPlayer` and `MediaSession`).
  - `AudioPlaybackManager` (Singleton `MediaController` facade with non-blocking metadata, queue manipulation, sleep timer, and history persistence).
  - `AudioEffectsController` & `AudioEffectsRegistry` (hardware `Equalizer`, `BassBoost`, `Virtualizer`, `LoudnessEnhancer`).
- `ui/theme` & `ui/components`: Stitch-derived `MedioTheme`, `GlassCard`, `MiniPlayerBar`, `EmptyStateView`, `ErrorStateView`, `MediaInfoSheet`.
- `ui/screens` & `ui/navigation`: Feature screens (`OnboardingScreen`, `HomeScreen`, `MusicLibraryScreen`, `VideoLibraryScreen`, `FoldersScreen`, `NowPlayingScreen`, `VideoPlayerScreen`, `EqualizerScreen`, `CollectionsScreens`, `SettingsScreen`) orchestrated by `MedioAppContent`.
