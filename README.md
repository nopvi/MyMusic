# MyMusic

MyMusic is a native Android music player built with Kotlin and Jetpack Compose, inspired by the supplied music-player screenshots. Full-length playback comes from audio files imported from the user's device. Internet access is used only for optional lyrics and album-art metadata; the app does not stream online audio.

## Features

- **Offline playback:** import audio through Android's document picker. MyMusic keeps a persistent URI grant and library metadata; the original audio stays on the device.
- **Library management:** remove tracks from MyMusic without deleting their original device files.
- **Local search:** search imported track titles, artists, and albums without a network connection.
- **Playlists:** create and delete playlists, add the current local track, remove tracks, and play a playlist queue.
- **Online artwork:** look up cover art for local tracks through iTunes Search API; no online audio is played.
- **Lyrics:** retrieve plain or time-synced lyrics from LRCLIB. Retrieved lyrics are saved locally for later offline viewing.
- **Artwork caching:** Coil stores recently requested artwork in a bounded 64 MiB disk cache.
- **Background playback:** Media3 `MediaSessionService` supports playback outside the app and Android media controls.
- **Equalizer:** expose the device's Android `Equalizer` effect with bass, vocal, and flat presets. Availability depends on the active audio session and device implementation.
- **Hi-res source indication:** show a high-sample-rate label for local files when Android's metadata extractor reports at least 88.2 kHz.
- **Favorites:** persist favorite track metadata and IDs using Preferences DataStore.

## Online metadata limits

MyMusic uses iTunes Search API only to look up artwork for local tracks and LRCLIB for lyrics. It does not expose or play iTunes previews, download commercial recordings, or stream online audio. Full-length playback is for audio files the user already has access to on the device. First-time lyrics and artwork retrieval require an internet connection; cached lyrics/artwork may remain available offline.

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
- Local search stays on device. Artwork lookup sends a local track's artist and title to the iTunes Search API; lyrics lookup sends artist, title, album, and duration to LRCLIB.
- Favorites, the imported-file index, equalizer enabled state, and retrieved lyrics are stored locally with Preferences DataStore.
- Album art is cached locally using Coil.
- Android app backup is disabled so persisted document URIs are not restored without their original access grants.

## AI assistance disclosure

The application was developed with AI coding assistance. The source, build, and tests are included for review; device-specific behaviors such as high-resolution output and the system equalizer still need validation on the intended Android hardware before production distribution.
