# MEDIO Player V2

A next-generation, native Android audio & video media player built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Media3 (ExoPlayer)**, **Room**, and **Hilt**.

Designed with a custom **Obsidian & Electric Cyan** visual identity via **Stitch MCP** and engineered for smooth performance on low-RAM Android devices (including Android 12 ARM64).

## Key Features

### Audio Engine & Effects
- **Background Playback & MediaSession**: Persistent `MedioMediaService` (`MediaSessionService`) with lock-screen & notification controls and automatic pause on headphone/Bluetooth disconnect (`setHandleAudioBecomingNoisy(true)`).
- **Multi-Band Equalizer & DSP**: Hardware `Equalizer` with presets (Flat, Bass Boost, Rock, Pop, Jazz, Classical, Vocal, Custom), `BassBoost` strength slider, `Virtualizer` spatial strength, `LoudnessEnhancer`, Skip Silence, Playback Pitch (`0.5x–2.0x`), and Playback Speed (`0.5x–2.0x`).
- **Queue & Sleep Timer**: Full `Up Next` queue management (Play Next, Add to Queue, Reorder, Remove, Clear, Save as Playlist) and countdown Sleep Timer.

### Video Player
- **Hardware-Accelerated Media3 ExoPlayer** with automatic software decoder fallback.
- **Cinema Gestures**: Left-side vertical swipe for Brightness, right-side vertical swipe for Volume, configurable Double-Tap Seek, and Playback Lock.
- **Tracks & Subtitles**: Multiple audio track selection, embedded subtitle selection, and external `.srt` / `.vtt` subtitle file loading.
- **Display & Utility**: Aspect ratio cycling (`Fit`, `Fill`, `Zoom`, `16:9`, `4:3`), Picture-in-Picture (PiP), Orientation toggle, Auto-Resume from Room history, and Sleep Timer.

### Library & Experience
- **Unified MediaStore Scanner**: Videos, Audio Tracks, Albums (with artwork URI), Artists, and Audio+Video Folders with Hidden Folder support.
- **Collections**: Favorites, Recently Played history, Custom Playlists, and Instant Unified Search.
- **Themes & Accents**: Obsidian Dark, Pure AMOLED Black, Clean Light, System Default, plus 4 selectable accent colors (Electric Cyan, Coral Amber, Neon Violet, Studio Emerald).

## Build Instructions

### Prerequisites
- JDK 17
- Android SDK Platform 34 (`compileSdk = 34`, `targetSdk = 34`, `minSdk = 24`)
- Gradle 8.6+

### Build & Test Commands
```bash
gradle testDebugUnitTest assembleDebug
```
Debug APK output:
`app/build/outputs/apk/debug/app-debug.apk`
