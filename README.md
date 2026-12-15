<div align="center">

# 🎵 LYRA 

**A tactile, high-performance offline music player built with Kotlin, Jetpack Compose, and AndroidX Media3.**  
*Featuring an Orbital Vinyl Now Playing stage, automatic Landscape 10-Band Studio Equalizer, and zero-bloat local library management.*

[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029--35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Media3](https://img.shields.io/badge/AndroidX%20Media3-ExoPlayer%201.5.1-FF6F00?style=for-the-badge&logo=googleplay&logoColor=white)](https://developer.android.com/media/media3)
[![Build APK](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)](.github/workflows/build-apk.yml)

</div>

---

## ✨ Highlights & Features
<div align="center">
  
  <img src="https://github.com/White-Wolf-dv/White-Wolf-dv/blob/main/Gif/91.gif"  width="500" />
  
</div>

### 💿 Orbital Vinyl Player
- **Continuous Vinyl Rotation:** Hardware-accelerated disc spin using Compose `graphicsLayer` (zero frame recomposition overhead).
- **Circular Tick-Mark Seekbar:** Interactive 96-tick orbital progress ring with smooth touch/drag scrubbing.
- **Orbital Satellites:** Previous & next album covers orbit the main vinyl disc with swipe-to-skip gestures.
- **Dynamic Ambient Glow:** Real-time dominant color extraction from album art via `Palette API`.
- **Real Audio Quality Badges:** Reads actual file metadata (`HI-RES 24/96`, `FLAC`, `MP3 320K`, `ALAC`) and live output device status (`Headphones`, `Bluetooth`, `USB DAC`, `Speaker`).

### 🎛️ Studio 10-Band Equalizer (Auto-Landscape)
- **Seamless Orientation Switch:** Rotate your phone to landscape on the Now Playing screen to instantly enter the two-column **Studio Equalizer** without interrupting playback (also accessible in portrait via the Tune button).
- **Native Android DSP (`DynamicsProcessing`):** True 10-band EQ (`32Hz` to `10KHz`) with built-in anti-clipping limiter and automatic fallback to standard `Equalizer` on restricted ROMs.
- **Interactive Cubic Bezier Curve:** Smooth touch-and-drag frequency curve with live dB callouts and spectrum visualizer.
- **Tactile Controls:** Custom rotary **Bass** & **Treble** knobs, 5 presets (`Flat`, `Bass`, `Vocal`, `Night`, `Custom`), and **Spatial Audio** toggle.

### 📂 100% Offline, Smart & Fast
- **Smart Home Dashboard:** Time-aware greetings, auto-generated **Daily Mix** based on local listening habits, quick filters (`For you`, `Most Played`, `Favorites`, `Recent`, `Long Mix`), and a real **7-Day Listening Stats** widget (`THIS WEEK`).
- **Folder Browser & Library:** Direct folder-based playback, instant search, favorites, albums, artists, and custom offline playlists.
- **Synchronized Lyrics:** Automatically loads `.lrc` sidecar files and embedded lyrics tags.
- **Background Playback:** Full `MediaSessionService` integration for lock screen, notification controls, and Bluetooth headsets.

---

## 📸 Screenshots

> *Tip: Upload your app screenshots to a `docs/screenshots/` folder and replace the paths below.*

| Home Dashboard | Orbital Vinyl Player | Landscape Studio EQ | Library & Folders |
| :---: | :---: | :---: | :---: |
| ![Home](docs/screenshots/home.png) | ![Now Playing](docs/screenshots/player.png) | ![Equalizer](docs/screenshots/equalizer.png) | ![Library](docs/screenshots/library.png) |

---

## 🛠️ Tech Stack & Architecture

| Layer | Technology |
| :--- | :--- |
| **UI & Animations** | Jetpack Compose (BOM `2024.12.01`), Material 3, Custom `Canvas` |
| **Audio Playback** | AndroidX Media3 (`ExoPlayer`, `MediaSessionService`, `MediaController`) |
| **DSP & Audio Effects** | `DynamicsProcessing` (API 28+), `Virtualizer`, `Spatializer` (API 33+) |
| **Local Storage & Stats** | Lightweight `SQLiteOpenHelper` (zero KSP/annotation build overhead) |
| **Media Indexing** | Android `MediaStore.Audio.Media` + `AudioMetadataReader` |
| **Image Loading & Color** | `Coil 2.7.0` (20% RAM cap, 64MB disk cache) + `AndroidX Palette` |
| **Optimization** | R8 Minification, Resource Shrinking, `configChanges` orientation handling |

### Project Structure
```text
app/src/main/java/com/lyra/player/
├── data/
│   ├── db/            # SQLite database for stats, play counts & playlists
│   ├── media/         # MediaStore scanner, metadata/LRC reader & output monitor
│   ├── model/         # Domain data models
│   └── repository/    # Local music repository
├── playback/
│   ├── LyraAudioEngine.kt      # 10-band DSP, limiter & spatial audio engine
│   ├── LyraPlaybackService.kt  # Media3 foreground MediaSessionService
│   └── PlayerController.kt     # Reactive playback state & queue controller
└── ui/
    ├── components/    # OrbitalVinylStage, StudioEqualizerPanel, GlassComponents
    ├── screens/       # Home, NowPlaying, Library, Folders, Search, CollectionDetail
    ├── state/         # LyraViewModel & UI state
    └── theme/         # Dark glassmorphic color system & typography
```

---

<div align="center">
  
  <img src="https://github.com/White-Wolf-dv/White-Wolf-dv/blob/main/Gif/72.gif"  width="500" />
  
</div>

## 🚀 Building the App

### Requirements
- **Android Studio** Ladybug or newer
- **JDK 17**
- **Android SDK 35** (Minimum device requirement: **Android 10 / API 29**)

### Option 1: GitHub Actions (Automated CI)
This repository includes a ready-to-use workflow at `.github/workflows/build-apk.yml`.  
Push to `main` or trigger it manually from the **Actions** tab to automatically build and download both:
- `app-debug.apk` (`com.lyra.player.debug`) — for testing & debugging
- `app-release.apk` (`com.lyra.player`) — R8-optimized for daily use

### Option 2: Local Build
```bash
# Clone the repository
git clone https://github.com/White-Wolf-dv/LYRA.git
cd White-Wolf-dv

# Build Debug APK
./gradlew assembleDebug

# Build Optimized Release APK
./gradlew assembleRelease
```
Generated APKs will be located in `app/build/outputs/apk/`.

---

## 🔐 Permissions Used

| Permission | Purpose |
| :--- | :--- |
| `READ_MEDIA_AUDIO` *(Android 13+)* / `READ_EXTERNAL_STORAGE` *(Android 10–12)* | Scan and play local audio files stored on your device |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep music playing reliably in the background |
| `POST_NOTIFICATIONS` | Display media playback controls in the notification shade |
| `MODIFY_AUDIO_SETTINGS` | Attach the 10-band equalizer and audio effects to the playback session |

*LYRA is **100% offline** — it requests zero internet permissions and collects no analytics or telemetry.*

---

## 🤝 Contributing

Contributions, feature requests, and bug reports are welcome!  
Feel free to open an issue or submit a pull request.

## 📄 License

This project is licensed under the **PolyForm Noncommercial License 1.0.0**, with additional attribution requirements.

- Free for personal and non-commercial use.
- Modification and redistribution are permitted for non-commercial purposes.
- Commercial use, sale, or monetization is prohibited without prior written permission from the original author.
- Proper credit to the original author must be preserved in any project using this software or any part of it.

**Original Author:** White-Wolf-dv

**Original Repository:** https://github.com/White-Wolf-dv/LYRA

See the [LICENSE](./LICENSE) file for the complete license terms and additional attribution requirements.

© 2026 White-Wolf-dv. All rights reserved.
