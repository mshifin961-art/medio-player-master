# MEDIO Player V2 — Restored & Implemented Features

## Phase 1–6 Implementation Summary

1. **FFmpeg Audio Decoding**: Added `org.jellyfin.media3:media3-ffmpeg-decoder:1.3.1+2` + `MedioRenderersFactory` (`EXTENSION_RENDERER_MODE_PREFER`) + `DefaultTrackSelector` (`maxAudioChannelCount = Int.MAX_VALUE`).
2. **External Media & Telegram Support**: Restored `ExternalPlayerActivity` with `ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE` intent filters + `UriHelper` (persistable grant check, `OpenableColumns.DISPLAY_NAME`, automatic `cacheDir/shared_media` fallback).
3. **Video Thumbnails**: Implemented `ImageLoaderFactory` in `MedioApp` registering `VideoFrameDecoder.Factory()` with 20% memory cache & 50 MB disk cache.
4. **Background Audio & MiniPlayer Controls**: Added Previous button to `MiniPlayerBar`, hydrated `AudioPlaybackManager` from active `MedioMediaService` on reconnect, and added cold-start session restoration (track, queue, position) + `audioSpeed` persistence + Equalizer cold-start hydration.
5. **Video Player Improvements**: Added 2-finger pinch-to-zoom (`1.0x–4.0x`) + pan + reset zoom, configurable swipe-to-seek (`5/10/15/30/60s`), long-press 2.0x speed boost, Previous/Next queue, Repeat mode, Auto-Hide controls, Video Track selection, `SubtitleEncodingUtils`, `SubtitleSyncUtils` (`-5s..+5s` external subtitle delay), and wired `subtitleFontSize`, `pipAutoEnter`, `defaultOrientation`, `autoPlayNext`.
6. **Library & Playlists**: Added `MediaDeleteHelper` (`MediaStore.createDeleteRequest` / `RecoverableSecurityException` confirmation), single & multi-select video-to-playlist support, Rename Playlist UI, ordered video playback from `PlaylistDetailScreen`, and drag-and-drop `QueueScreen` reordering.
7. **Lyrics Support**: Added `LrcParser` (synced `.lrc` + sibling `.lrc` + external `.lrc` picker + plain-text fallback) and synchronized lyrics view in `NowPlayingScreen`.
8. **Phase 6 Audit Decisions**:
   - *Implemented*: Video track selection, Subtitle synchronization (`-5s..+5s`).
   - *Documented as Not Implemented (requires custom DSP/tagger)*: Audio crossfade DSP, ReplayGain tag parser/gain stage, Audio delay `AudioProcessor`, Audio metadata/ID3 tag editor (Android 11+ scoped storage write restrictions).
