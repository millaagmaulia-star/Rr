# r-music 🎧

[![Build & Release r-music APK](https://github.com/USER/REPO/actions/workflows/build-apk.yml/badge.svg)](https://github.com/USER/REPO/actions/workflows/build-apk.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-purple.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-blue.svg)](https://developer.android.com/jetpack/compose)
[![Media3](https://img.shields.io/badge/AndroidX-Media3%20ExoPlayer-orange.svg)](https://developer.android.com/guide/topics/media/media3)

A sleek, high-fidelity **Hi-Fi Music Player** for Android powered by Jetpack Compose, Media3 ExoPlayer, hardware DSP Equalizer, and YouTube integration.

---

## 🌟 Key Features

### 1. 🎚️ Hardware DSP Audio Studio
- **5-Band Graphic Equalizer**: Precise frequency tuning with ±15 dB range.
- **Deep Bass Boost**: Native sub-bass enhancement for headphones and sound systems.
- **3D Spatializer (Virtualizer)**: Immersive wide soundstage simulation.
- **Loudness Enhancer Preamp**: Clean gain boost up to +12 dB without distortion.
- **Audiophile Presets**: *Hi-Fi Studio*, *Bass Explosion*, *Vocal Clarity*, *Cyberpunk 3D*, and *Flat Master*.

### 2. 🔍 Explore & YouTube Search
- Real-time search for songs, artists, or video URLs powered by **NewPipeExtractor**.
- High-definition video thumbnails rendered asynchronously via **Coil Compose**.
- Direct extraction of lossless Opus/M4A audio streams for playback in ExoPlayer.

### 3. 🎵 Dual-Mode Player
- **Audio-Only Mode**: Background playback via AndroidX Media3 `MediaSessionService` with high-resolution cover art and an animated **Golden Waveform Visualizer**.
- **16:9 Video Mode**: Synchronized playback transition to embedded `YouTubePlayerView` without losing your elapsed time.

### 4. 📁 Local Device Library
- Scan and play local audio files (MP3, FLAC, WAV, AAC) directly from your device storage with full DSP processing.

---

## 🚀 Automatic CI/CD with GitHub Actions

The repository includes a fully automated GitHub Actions workflow (`.github/workflows/build-apk.yml`):

- **Automatic Trigger**: Runs on every `push` to `main`/`master`, on pull requests, and on new version tags (`v*`).
- **Java 17 & Android SDK**: Automatically handles SDK licenses, Gradle 8.11.1 provisioning, and temporary debug keystore generation via `keytool`.
- **Instant APK Download**:
  - Each build automatically uploads `app-debug.apk` to **GitHub Artifacts**.
  - Pushing a git tag (e.g., `git tag v1.0.0 && git push origin v1.0.0`) automatically publishes a **GitHub Release** with the APK attached.

---

## 🛠️ Local Build Instructions

```bash
# Clone the repository
git clone https://github.com/USER/REPO.git
cd REPO

# Build the debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest
```

The compiled APK will be located at:
`app/build/outputs/apk/debug/app-debug.apk`
