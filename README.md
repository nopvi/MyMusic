# MyMusic

MyMusic is a native Android music player built with Kotlin and Jetpack Compose, inspired by the supplied Apple Music screenshots. It combines an offline library for audio files on the device with online catalog discovery, artwork, and lyrics.

## Features

- **Offline playback:** import audio through Android's document picker. MyMusic keeps a persistent URI grant and library metadata; the original audio stays on the device.
- **Online discovery:** search iTunes Search API for catalog details, album artwork, and playable previews where available.
- **Lyrics:** retrieve plain or time-synced lyrics from LRCLIB. Retrieved lyrics are saved locally for later offline viewing.
- **Artwork caching:** Coil stores recently requested artwork in a bounded 64 MiB disk cache.
- **Background playback:** Media3 `MediaSessionService` supports playback outside the app and Android media controls.
- **Equalizer:** expose the device's Android `Equalizer` effect with bass, vocal, and flat presets. Availability depends on the active audio session and device implementation.
- **Hi-res source indication:** show a high-sample-rate label for local files when Android's metadata extractor reports at least 88.2 kHz.
- **Favorites:** persist favorite track metadata and IDs using Preferences DataStore.

## Online catalog limits

The iTunes Search API is a free discovery API, not a full-length music streaming service. It provides short previews (usually around 30 seconds) for tracks that have a preview URL. MyMusic does not download, unlock, or claim to stream full commercial recordings. Full-length offline playback is for audio files the user already has access to on the device. Catalog search and first-time lyrics/artwork retrieval require an internet connection; cached lyrics/artwork may remain available offline.

Hi-res output is not guaranteed by the app. It depends on the source file, Android decoder/audio path, device, and connected DAC/headphones. The equalizer is also a platform effect and may be unavailable on some devices.

## Build

Requirements: JDK 17+, Android SDK Platform 36, and Android Build Tools 36.0.0.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Data and privacy

- Imported audio remains in its original location. MyMusic stores only the persisted document URI and extracted track metadata.
- Search terms are sent to the iTunes Search API. Lyrics requests send the selected track's artist, title, album, and duration to LRCLIB.
- Favorites, the imported-file index, equalizer enabled state, and retrieved lyrics are stored locally with Preferences DataStore.
- Album art is cached locally using Coil.

## AI assistance disclosure

The initial implementation was created with AI coding assistance and then compiled and tested in this repository. Treat it as a working baseline: review API-provider terms, test on target Android devices (especially equalizer and high-resolution output), and perform product/security review before release. Comments in the code are reserved for implementation details rather than authorship claims.
