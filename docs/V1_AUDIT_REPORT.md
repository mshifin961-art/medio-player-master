# MEDIO Player V1 Audit & V2 Upgrade Report

Reference V1 Repository: `https://github.com/mshifin961-art/NexPlay-shifin-.git` (read-only inspection).

## Confirmed V1 Bugs & Weaknesses Fixed in V2

1. **Main Thread ANR in `AudioPlaybackManager.playTrackInternal`**:
   - *V1*: Looped over the entire queue synchronously on `Dispatchers.Main` calling `MediaMetadataRetriever().setDataSource(...)` for every track.
   - *V2 Fix*: Uses MediaStore `albumArtUri` (`content://media/external/audio/albumart/<albumId>`) directly in `MediaMetadata`, eliminating synchronous IPC loops on the main thread.
2. **Broken External Audio Intent Routing (`MainActivity.routeMediaUri`)**:
   - *V1*: External `ACTION_VIEW` / `ACTION_SEND` audio intents navigated to `Screen.AudioPlayer` without loading or playing the URI.
   - *V2 Fix*: Calls `audioPlaybackManager.playExternalUri(uri, title)` before navigating to `NowPlaying`.
3. **Inefficient Track Skipping (`AudioPlaybackManager.skipNext`/`skipPrevious`)**:
   - *V1*: Rebuilt and re-prepared the entire `MediaItem` list on every skip, ignoring `MediaController` shuffle state.
   - *V2 Fix*: Uses `controller.seekToNextMediaItem()` and `controller.seekToPreviousMediaItem()` and syncs `onShuffleModeEnabledChanged` / `onRepeatModeChanged` from `Player.Listener`.
4. **Audio Offload Bypassing Audio Effects (`NexPlayMediaService`)**:
   - *V1*: Forced `AUDIO_OFFLOAD_MODE_ENABLED`, which bypasses Android `AudioEffect` (`Equalizer`, `BassBoost`, `Virtualizer`) on many Android 12 devices.
   - *V2 Fix*: Keeps standard audio pipeline active so `AudioEffectsController` attaches reliably to `audioSessionId`.
5. **Incomplete `MediaStoreScanner`**:
   - *V1*: Swallowed all exceptions silently, omitted `ALBUM_ID`/`ARTIST_ID` and audio folders, and re-scanned all videos in memory for folder detail.
   - *V2 Fix*: Queries `ALBUM_ID`, `ARTIST_ID`, `TRACK`, `YEAR`, `BUCKET_ID`, `BUCKET_DISPLAY_NAME` for both audio and video, supports SQL `WHERE` folder filtering, hidden folder exclusion, and surfaces scan errors to UI.
6. **Build & Technical Debt**:
   - *V1*: Contained backup files (`.backup`, `.before-edgefix.backup`), `-Xmx4096m` (unsafe on 4GB RAM laptops), and required NDK 23.1.7779620 for `ffmpeg-decoder`.
   - *V2 Fix*: Clean repository, `-Xmx1536m` low-RAM Gradle configuration, `compileSdk = 34` / `targetSdk = 34`, zero backup clutter.
