# MEDIO Player V2 — FFmpeg Integration

## Implementation
- **Dependency**: `org.jellyfin.media3:media3-ffmpeg-decoder:1.3.1+2` (aligned with `androidx.media3:1.3.1`), with `coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")`.
- **Factory**: `MedioRenderersFactory` (`com.medio.player.player.MedioRenderersFactory`) extends `DefaultRenderersFactory` with `setEnableDecoderFallback(true)` and `setExtensionRendererMode(EXTENSION_RENDERER_MODE_PREFER)`.
- **Multichannel Configuration**: `DefaultTrackSelector` sets `maxAudioChannelCount = Int.MAX_VALUE` and `constrainAudioChannelCountToDeviceCapabilities = true`, allowing FFmpeg to decode multichannel streams (5.1+) and Media3 `DefaultAudioSink` / `AudioTrack` to downmix or output according to device capabilities.
- **Native Library**: `libffmpegJNI.so` is verified packaged in `app/build/outputs/apk/debug/app-debug.apk`.

## Supported Audio Codecs (via Media3 FFmpeg Extension)
- AC-3 (Dolby Digital)
- E-AC-3 (Dolby Digital Plus)
- DTS / DTS-HD (core)
- TrueHD
- MP2 / MP3 / AAC / Vorbis / Opus / FLAC / ALAC / AMR-NB / AMR-WB / PCM

*Note*: Live playback verification on physical Android 12 hardware (Redmi Note 9 Pro Max) with AC-3/E-AC-3/5.1 sample files is still required as no ADB device was connected during this build.
