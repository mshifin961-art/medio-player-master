# MEDIO Player V1 vs V2 — Complete Feature Parity Audit

**V1 Reference Repository**: `https://github.com/mshifin961-art/NexPlay-shifin-` (read-only)  
**V2 Active Repository**: `https://github.com/mshifin961-art/medio-player-master`

## Feature Comparison Table

| Feature | V1 Status | V2 Status (Pre-Fix) | Audit Status | Required Action |
|---|---|---|---|---|
| FFmpeg Audio Decoding (AC-3, E-AC-3, DTS, TrueHD, MP2) | Working (`:ffmpeg-decoder` JNI) | Missing | **Lost** | **Restore** via `org.jellyfin.media3:media3-ffmpeg-decoder:1.3.1+2` + `MedioRenderersFactory` |
| Multichannel Audio (5.1+ / Stereo Downmix) | Working (`maxAudioChannelCount = MAX_VALUE`) | Partial (platform codecs only) | **Degraded** | **Restore** FFmpeg multichannel + `maxAudioChannelCount = Int.MAX_VALUE` |
| External Media Intents (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`) | Working (`ExternalPlayerActivity` + `UriHelper`) | Broken (Telegram shows "Something went wrong") | **Broken** | **Fix & Restore** `ExternalPlayerActivity` + `UriHelper` direct-then-cache fallback |
| Video Player: Play/Pause, Seekbar, -10s/+10s | Working | Working | **Preserved** | Keep & polish |
| Video Player: Previous / Next Video in Queue | Working | Missing | **Lost** | **Restore** video queue navigation & `autoPlayNext` |
| Video Player: Long-Press 2.0x Speed Boost | Working | Missing | **Lost** | **Restore** `detectTapGestures(onLongPress)` 2.0x boost |
| Video Player: Repeat Mode (Off / One / All) | Working | Missing | **Lost** | **Restore** repeat mode cycle |
| Video Player: Auto-Hide Controls (4s timeout) | Working | Missing | **Lost** | **Restore** auto-hide timer |
| Video Player: Brightness & Volume Vertical Gestures | Working | Working | **Preserved** | Keep & refine |
| Video Player: Horizontal Seek Gesture | Missing | Missing | **New** | **Add** horizontal drag seek with HUD |
| Video Player: External Subtitle Encoding Normalization (UTF-8 / Arabic / CJK) | Working (`SubtitleEncodingUtils`) | Missing | **Lost** | **Restore** `SubtitleEncodingUtils` |
| Video Player: Audio & Subtitle Track Selection | Working | Working | **Preserved** | Keep + guard `isTrackSupported` |
| Video Player: Aspect Ratio (Fit/Fill/Zoom/16:9/4:3) | Working | Working | **Preserved** | Keep |
| Video Player: Picture-in-Picture (PiP) & Lock | Working | Working | **Preserved** | Keep |
| Video Player: Auto-Resume from History | Working | Working | **Preserved** | Keep |
| Video Player: Detailed Error Diagnostics | Working | Generic ("Something went wrong") | **Degraded** | **Restore** detailed `PlaybackException` info |
| Audio Player: Background `MediaSessionService` | Working | Working | **Preserved** | Keep |
| Audio Player: Album Art (MediaStore + Embedded Fallback) | Working (`MediaMetadataRetriever`) | Partial (MediaStore `albumArtUri` only) | **Degraded** | **Restore** async `MediaMetadataRetriever` fallback for external files |
| Audio Player: Multi-Band Equalizer + Presets | Partial (toggle only in UI) | Working (sliders + presets) | **Improved** | Verify audio session attachment |
| Audio Player: Bass Boost, Virtualizer, Loudness Enhancer | Working (toggles) | Working (sliders + toggles) | **Improved** | Verify hardware capability reporting |
| Audio Player: Skip Silence, Pitch, Speed, Sleep Timer | Working | Working | **Preserved** | Keep + add Player Volume slider |
| Audio Player: Queue Management (Reorder, Remove, Save) | Partial | Working | **Improved** | Keep |
| Library: MediaStore Video & Audio Scanning | Working | Working (improved SQL + Albums/Artists) | **Improved** | Keep |
| Library: Audio + Video Folders & Hidden Folders | Video folders only | Both + Hidden Folders | **Improved** | Keep |
| Library: Favorites, Playlists, History, Search | Working | Working | **Preserved** | Keep |
| Settings: Themes & Accent Colors | Dark/AMOLED/System | Dark/AMOLED/Light/System + 4 Accents | **Improved** | Add `autoPlayNext` toggle |
| Onboarding & Permission Rationale | Missing | Working | **New** | Keep |
| Google Cast (`MediaRouter` / Cast) | Partial (`media3-cast`) | Removed | **Removed** | Documented: Cast requires GMS Cast receiver config; kept out to avoid bloat |
| Website Stream / M3U / Jsoup Downloader | Partial (`feature/stream`) | Removed | **Removed** | Documented: Out of scope for local-first V2; RTSP/HLS/DASH URI playback preserved |

---

## V2 User-Reported Issues & Additional Feature Audit

| Feature / Issue | Current V2 Status | Involved Files & Components | Root Cause / Audit Findings | Required Work |
|---|---|---|---|---|
| **1. Video Player – Pinch-to-Zoom** | **Missing** | `VideoPlayerScreen.kt`, `VideoPlayerViewModel.kt` | Only `PlayerView.resizeMode` aspect ratio cycling exists; no two-finger pinch/zoom `detectTransformGestures` or `graphicsLayer` scale/pan or zoom-reset gesture is implemented. | Add two-finger pinch-to-zoom (`scale` 1.0x–4.0x + pan when zoomed), double-tap or button zoom reset, preserve aspect ratio modes, and avoid conflicts with tap/swipe controls. |
| **2. Video Player – Configurable Swipe-to-Seek** | **Partially Implemented** | `VideoPlayerScreen.kt`, `VideoPlayerViewModel.kt`, `SettingsDataStore.kt`, `SettingsViewModel.kt`, `SettingsScreen.kt` | `VideoPlayerScreen` has `detectHorizontalDragGestures` with a hardcoded `90_000f` ms per screen width, and `SettingsDataStore` only configures `doubleTapSeekSeconds` (5/10/15/30s). No configurable swipe-seek interval (5/10/15/30/60s) exists. | Add `swipeSeekSeconds` (5, 10, 15, 30, 60s) to `SettingsDataStore`, `SettingsViewModel`, and `SettingsScreen`; update horizontal swipe gesture in `VideoPlayerScreen` to seek cleanly with clear direction/duration HUD and no conflict with vertical brightness/volume gestures. |
| **3. Video Thumbnails Not Loading** | **Broken** | `MedioApp.kt`, `HomeScreen.kt`, `VideoLibraryScreen.kt`, `FoldersScreen.kt` | `coil-video:2.6.0` is in `app/build.gradle.kts`, but `MedioApp` does not implement `ImageLoaderFactory` to register `VideoFrameDecoder.Factory()`. Without it, Coil cannot decode `content://media/external/video/...` URIs, causing all video thumbnails to fail silently. | Implement `ImageLoaderFactory` in `MedioApp` with `VideoFrameDecoder.Factory()`, memory/disk cache limits for low-RAM devices, and add loading/error placeholders in `HomeScreen`, `VideoLibraryScreen`, and `FoldersScreen`. |
| **4. Audio Player – Home Screen Controls** | **Broken / Partially Implemented** | `MedioComponents.kt` (`MiniPlayerBar`), `MedioNavigation.kt`, `MainViewModel.kt`, `AudioPlaybackManager.kt` | 1) `MiniPlayerBar` only has Play/Pause and Next buttons — **Previous track button is missing**. 2) `AudioPlaybackManager` does not sync current `MediaItem` or position reliably when `MediaController` reconnects or skips while paused, and `MiniPlayerBar` lacks embedded-art fallback. | Add Previous, Play/Pause, and Next controls to `MiniPlayerBar`; fix `AudioPlaybackManager` queue/index/position/metadata sync with `MediaSessionService` (respecting shuffle & repeat); ensure artwork & track info stay synchronized. |
| **5. Audio and Video – Delete Media** | **Missing** | `MediaRepository.kt`, `RepositoriesImpl.kt`, `MusicLibraryScreen.kt`, `VideoLibraryScreen.kt`, `LibraryViewModel.kt` | No delete action exists in `MusicLibraryScreen`, `VideoLibraryScreen`, or `MediaRepository`. Android 11+ requires `MediaStore.createDeleteRequest(contentResolver, uris)` `IntentSender` user confirmation. | Implement `MediaStore.createDeleteRequest` (API 30+) and `ContentResolver.delete` / `RecoverableSecurityException` (API 29) + confirmation dialog, refresh library after deletion, and handle permission denial/errors gracefully. |
| **6. Video Playlist Support** | **Partially Implemented** | `PlaylistsDao` (`MedioDaos.kt`), `PlaylistsRepositoryImpl`, `VideoLibraryScreen.kt`, `PlaylistDetailScreen.kt`, `PlaylistsScreen.kt`, `CollectionsViewModel.kt` | `PlaylistItemEntity` already stores `mediaType`, and `MusicLibraryScreen` supports adding audio to playlists. However: 1) `VideoLibraryScreen` has no "Add to Playlist" or multi-select option; 2) `PlaylistDetailScreen` routes all items to `playAudio` instead of routing `VIDEO` items to `VideoPlayerScreen`; 3) `PlaylistsScreen` has no Rename UI despite `PlaylistsDao.renamePlaylist` existing. | Add "Add to Playlist" & multi-video selection in `VideoLibraryScreen`; add Rename Playlist UI in `PlaylistsScreen`; route `VIDEO` items in `PlaylistDetailScreen` to `VideoPlayerScreen` (preserving playlist order); support removing items. |

---

## Complete Remaining Work List (Prioritized)

1. **Fix Video Thumbnails (`MedioApp` Coil `VideoFrameDecoder.Factory`)** + placeholders/error fallbacks.
2. **Fix Audio Home / MiniPlayer Controls** (add Previous button, fix `AudioPlaybackManager` queue/shuffle/repeat/artwork sync with `MedioMediaService`).
3. **Implement Video Pinch-to-Zoom** (`VideoPlayerScreen.kt`) with smooth 2-finger zoom, pan, and zoom reset.
4. **Implement Configurable Swipe-to-Seek** (5/10/15/30/60s setting + HUD + conflict-free horizontal drag).
5. **Implement Audio & Video Delete Media** (`MediaStore.createDeleteRequest` + confirmation + library refresh + error handling).
6. **Implement Video Playlist Support** (add videos single/multi to playlists, rename playlists, play videos directly from `PlaylistDetailScreen` in order).
7. **Complete & Verify Unbuilt Local Fixes**:
   - `org.jellyfin.media3:media3-ffmpeg-decoder:1.3.1+2` + `MedioRenderersFactory` (AC-3, E-AC-3, DTS, TrueHD, 5.1+ downmix).
   - `ExternalPlayerActivity` + `UriHelper` (Telegram `Open With` / `Share` fix).
   - Restored Video Player features (Prev/Next queue, Long-press 2x, Repeat, Auto-hide, `SubtitleEncodingUtils`).
   - Equalizer persistence hydration on startup + unwired settings (`subtitleFontSize`, `pipAutoEnter`, `defaultOrientation`, `autoPlayNext`).
8. **Compile, Run Unit Tests, Build Debug APK, Verify & Push to `medio-player-master`**.

---

## Post-Implementation Verification Status

- **Implemented & Built (`assembleDebug` PASS)**:
  - Video thumbnails (`MedioApp` `VideoFrameDecoder.Factory` + placeholders) — **Implemented**
  - Home/MiniPlayer controls & `MedioMediaService` sync (`MiniPlayerBar` Previous/Play/Next + `AudioPlaybackManager` reconnect hydration) — **Implemented**
  - Video pinch-to-zoom (`1x–4x`, pan, reset), configurable swipe-to-seek (`5/10/15/30/60s` + HUD), subtitle sync (`-5s..+5s`), video track selection, and wired settings (`subtitleFontSize`, `pipAutoEnter`, `defaultOrientation`, `autoPlayNext`) — **Implemented**
  - Audio & video deletion (`MediaDeleteHelper` with `MediaStore.createDeleteRequest` / `RecoverableSecurityException`) — **Implemented**
  - Video playlist support (single/multi-select add to playlist, rename playlist, ordered video playback in `PlaylistDetailScreen`) — **Implemented**
  - FFmpeg decoding (`org.jellyfin.media3:media3-ffmpeg-decoder:1.3.1+2` + `libffmpegJNI.so` packaged), `ExternalPlayerActivity` + `UriHelper`, and `LrcParser` lyrics — **Implemented & Unit-Tested (7/7 PASS)**
- **Pending Real-Device Verification**: `adb devices` reported 0 attached devices, so live playback on the Redmi Note 9 Pro Max (AC-3/E-AC-3, Telegram `Open With`, background notification controls, MediaStore delete prompt) remains to be tested on hardware.
