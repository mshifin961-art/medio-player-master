# MEDIO Player V2 — Additional Feature Audit & Consolidated Remaining Work

**Repository**: `mshifin961-art/medio-player-master`  
**Audit Type**: Source-code audit only (no code changes, no APK build, no push).

---

## Part A: 6 Additional Audited Features

### 1. Subtitle Delay / Audio Delay
- **Status**: **Missing**
- **Exact Files**: `VideoPlayerViewModel.kt`, `VideoPlayerScreen.kt`, `SettingsDataStore.kt`, `AudioPlaybackManager.kt`
- **Currently Implemented**: Embedded subtitle track selection and external `.srt`/`.vtt`/`.ass` loading with `SubtitleEncodingUtils` UTF-8 normalization.
- **Missing / Broken**: No subtitle synchronization offset (`±ms`/`±s`) and no audio delay offset exist in UI, ViewModel, player, or DataStore.
- **Why It Occurs**: Media3 `ExoPlayer` has no built-in subtitle/audio delay setter on `Player`; it requires custom cue-timestamp shifting (for subtitles) and `AudioProcessor` buffering/offset (for audio).
- **Recommended Approach**: Add a subtitle cue-time offset wrapper (or normalized `.srt`/`.vtt` timestamp shifter) with `-5.0s` to `+5.0s` (`100ms` steps) in `VideoPlayerViewModel` + dialog in `VideoPlayerScreen`, and persist delay preferences in `SettingsDataStore`.
- **Priority**: **Medium**

### 2. Playback Speed
- **Status**: **Partially Working**
- **Exact Files**: `VideoPlayerViewModel.kt`, `VideoPlayerScreen.kt`, `AudioPlaybackManager.kt`, `NowPlayingScreen.kt`, `SettingsDataStore.kt`, `SettingsScreen.kt`
- **Currently Implemented**:
  - Video: `VideoPlayerViewModel` reads `defaultSpeed` on `init`, exposes `setPlaybackSpeed(0.25f..3.0f)` and long-press `2.0f` boost, and preserves speed across `playNextVideo()`/`playPreviousVideo()`.
  - Audio: `AudioPlaybackManager.setPlaybackSpeed(0.25f..3.0f)` updates `MediaController.playbackParameters` and preserves speed across track transitions.
- **Missing / Broken**:
  - `SettingsDataStore.audioSpeed` (`SettingsDataStore.kt:77,111`) is **never read or written** by `AudioPlaybackManager`, `NowPlayingScreen`, or `EqualizerViewModel`; audio speed resets to `1.0x` on app restart.
- **Why It Occurs**: `AudioPlaybackManager` uses an in-memory `desiredSpeed = 1.0f` instead of hydrating from and persisting to `SettingsDataStore.audioSpeed`.
- **Recommended Approach**: Inject/read `SettingsDataStore.audioSpeed` in `AudioPlaybackManager` (or hydrate on `MainViewModel`/`MedioMediaService` startup) and persist changes when `setPlaybackSpeed` is called.
- **Priority**: **Medium**

### 3. Lyrics Support
- **Status**: **Missing**
- **Exact Files**: `NowPlayingScreen.kt`, `AudioPlayerViewModel.kt`, `MediaItem.kt`, `MediaStoreScanner.kt`
- **Currently Implemented**: None (zero references to `lyrics` or `.lrc` in the codebase).
- **Missing / Broken**: No embedded lyrics extraction, no sibling `.lrc` file discovery, no LRC timestamp parser, and no lyrics UI in `NowPlayingScreen`.
- **Why It Occurs**: Lyrics parsing and display were not implemented in V1 or V2.
- **Recommended Approach**: Implement an `LrcParser` + embedded metadata lyrics reader on `Dispatchers.IO` and add a collapsible synced/static lyrics view in `NowPlayingScreen` driven by `currentPosition`.
- **Priority**: **Medium**

### 4. Audio Queue Management
- **Status**: **Partially Working**
- **Exact Files**: `AudioPlaybackManager.kt` (`addToQueue`, `playNextInQueue`, `removeFromQueue`, `moveQueueItem`, `playQueueIndex`, `clearQueue`, `toggleShuffle`, `toggleRepeat`), `CollectionsScreens.kt` (`QueueScreen`), `MusicLibraryScreen.kt`
- **Currently Implemented**: `QueueScreen` supports viewing the queue, moving items up/down, removing items, clearing the queue, jumping to an index, and saving the queue as a playlist. `MusicLibraryScreen` supports `Play Next` and `Add to Queue`.
- **Missing / Broken**:
  - `AudioPlaybackManager` stores `_queue` in memory independently of `MediaController`; if the UI reconnects to an active `MedioMediaService`, `_queue` and `_currentTrack` are not reconstructed from `MediaController`.
  - When `shuffleModeEnabled` is true, `ExoPlayer` plays in shuffled order while `QueueScreen` still displays unshuffled insertion order.
  - `QueueScreen` uses up/down arrow buttons instead of drag-and-drop reordering.
- **Why It Occurs**: `_queue` is only mutated by local `AudioPlaybackManager` methods rather than synced from `Player.Listener.onTimelineChanged` / `MediaController` media items.
- **Recommended Approach**: Sync `_queue` and `_currentTrack` from `MediaController` on connection and `onTimelineChanged`, and surface the active playback order.
- **Priority**: **High**

### 5. Background Audio Playback
- **Status**: **Partially Working (Not Device-Tested)**
- **Exact Files**: `MedioMediaService.kt`, `AndroidManifest.xml`, `AudioPlaybackManager.kt`
- **Currently Implemented**: `MedioMediaService` extends `MediaSessionService` with `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `AudioAttributes` (`USAGE_MEDIA`, `CONTENT_TYPE_MUSIC`), `setHandleAudioBecomingNoisy(true)`, and `onTaskRemoved` lifecycle handling.
- **Missing / Broken**:
  - In `AudioPlaybackManager.connectToMediaService()`, if `MedioMediaService` is already running and playing when the UI reconnects, `_currentTrack`, `_queue`, `_currentPosition`, and `_duration` are not restored from `controller`, and `startProgressUpdates()` is not started if `controller.isPlaying == true`.
  - External audio files without a MediaStore `albumArtUri` lack notification artwork because `toMedia3Item()` does not attach embedded artwork bytes asynchronously.
  - Not verified on a physical Android device (notification controls, lock screen, Bluetooth/headphone buttons).
- **Why It Occurs**: `connectToMediaService()` only attaches a `Player.Listener` for future events and initializes `isShuffle`/`repeatMode`/`isPlaying`, omitting current media item/timeline/position hydration.
- **Recommended Approach**: Hydrate `_currentTrack`, `_currentPosition`, `_duration`, and start progress updates inside `connectToMediaService()` when `controller.mediaItemCount > 0`.
- **Priority**: **Critical**

### 6. Playback Position Restoration
- **Status**: **Partially Working**
- **Exact Files**: `VideoPlayerViewModel.kt` (`loadVideo`, `saveHistory`, `onCleared`), `AudioPlaybackManager.kt` (`playTrackInternal`, `persistCurrentTrackProgress`, `stop`), `RepositoriesImpl.kt`
- **Currently Implemented**:
  - Video: `VideoPlayerViewModel.loadVideo` restores `historyRepository.getLastPosition(uriString)` when `autoResume` is enabled and saves position on pause and `onCleared()` (resetting at `>= 95%`).
- **Missing / Broken**:
  - **Audio position restoration is missing**: `AudioPlaybackManager.playTrackInternal` hardcodes `0L` start position (`controller.setMediaItems(media3Items, startIndex, 0L)`) and never queries `historyRepository.getLastPosition()`.
  - **Last audio session (track + queue + position) is not persisted across app restart / process death**: Reopening the app leaves `currentTrack = null` and `MiniPlayerBar` hidden.
  - **Video periodic save**: `VideoPlayerViewModel` only saves on pause/`onCleared()`, which is not guaranteed to run on OS process kill.
- **Why It Occurs**: No audio session snapshot (queue URIs, index, position) is persisted to DataStore/Room, and `playTrackInternal` ignores `PlaybackHistoryRepository`.
- **Recommended Approach**: Persist active audio session state (last URI, queue URIs, position) periodically and on pause, and restore/hydrate on `AudioPlaybackManager` initialization; add periodic 10s progress persistence during video playback.
- **Priority**: **High**

---

## Part B: Consolidated Prioritized List of All Remaining Issues

| Priority | Issue / Feature | Current Status |
|---|---|---|
| **Critical** | **1. Audio Background Playback & Home/MiniPlayer Sync** (`MedioMediaService` ↔ `AudioPlaybackManager` reconnection, Previous button on `MiniPlayerBar`, shuffle/repeat/artwork sync) | Partially Working / Broken |
| **Critical** | **2. Video Thumbnails Not Loading** (Register Coil `VideoFrameDecoder.Factory()` in `MedioApp` + placeholders/fallbacks) | Broken |
| **Critical** | **3. Telegram / External Media Opening Bug** (`ExternalPlayerActivity` + `UriHelper` cache fallback — implemented locally, uncompiled/unpushed) | Implemented, Not Tested |
| **Critical** | **4. FFmpeg Audio Decoding** (AC-3, E-AC-3, DTS, TrueHD, 5.1+ downmix via `media3-ffmpeg-decoder:1.3.1+2` — implemented locally, uncompiled/unpushed) | Implemented, Not Tested |
| **High** | **5. Audio Queue Management Sync** (Reconcile `_queue` with `MediaController`, shuffle order visibility, drag-to-reorder) | Partially Working |
| **High** | **6. Playback Position & Session Restoration** (Audio position + last queue/track restoration on restart; periodic video progress save) | Partially Working |
| **High** | **7. Audio & Video Delete Media** (`MediaStore.createDeleteRequest` / `RecoverableSecurityException` confirmation + library refresh) | Missing |
| **High** | **8. Video Playlist Support** (Add single/multi videos to playlists, rename playlists, ordered video playback from `PlaylistDetailScreen`) | Partially Implemented |
| **High** | **9. Video Pinch-to-Zoom & Configurable Swipe-to-Seek** (2-finger zoom/pan/reset + 5/10/15/30/60s swipe seek setting & HUD) | Missing / Partial |
| **High** | **10. Restored Video Player Controls & Subtitles** (Prev/Next, Long-Press 2x, Repeat, Auto-Hide, `SubtitleEncodingUtils` — implemented locally, uncompiled/unpushed) | Implemented, Not Tested |
| **Medium** | **11. Equalizer Startup Hydration & Unwired Settings** (`audioSpeed`, `subtitleFontSize`, `pipAutoEnter`, `defaultOrientation`, `autoPlayNext`, EQ cold-start attach) | Partially Working |
| **Medium** | **12. Subtitle Delay / Audio Delay** | Missing |
| **Medium** | **13. Lyrics Support** (Embedded + `.lrc` synced display) | Missing |
| **Low** | **14. Video Track (Resolution/Bitrate) Selection, Crossfade DSP, ReplayGain, Audio Metadata Editor** | Missing |

---

## Post-Implementation Verification Status

- **Resolved & Built (`testDebugUnitTest` 7/7 PASS, `assembleDebug` PASS)**:
  - Items **1–11**, **12 (Subtitle Delay `-5s..+5s`)**, **13 (Lyrics Support via `LrcParser`)**, and **14 (Video Track Selection)** have been implemented and compiled into `app/build/outputs/apk/debug/app-debug.apk`.
- **Deferred / Not Implemented (Phase 6 Technical Assessment)**:
  - **Audio Delay `AudioProcessor`**, **Audio Crossfade DSP**, **ReplayGain tag parser/gain stage**, and **Audio ID3 Tag Editor** (scoped-storage write restrictions / custom DSP requirements).
- **Pending Real-Device Verification**: No ADB device was connected (`adb devices` = 0), so physical-device smoke tests on the Redmi Note 9 Pro Max are still required.
