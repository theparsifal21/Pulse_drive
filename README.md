# PULSE Drive 1.0.1

Standalone Android automotive music player for Android 10+ (Redmi Note 12 target). Kotlin, Compose, Media3, Room, DataStore, DownloadManager, WorkManager, Coil and bundled ML Kit Latin OCR. No account or paid API required. The 47 supplied songs are catalog metadata, not audio files.

## Build and install

1. Extract the ZIP. Upload the **contents** of the project directory (including hidden `.github`) to your `theparsifal21/Pulse_drive` repository. Do not upload a ZIP in place of its contents. GitHub web upload may omit dot-directories: create `.github/workflows/build-apk.yml` manually if necessary, using the supplied file.
2. In GitHub open Actions → Build PULSE Drive APK → Run workflow (or push to main/master). The workflow installs JDK 17, Android SDK 35 and Gradle 8.9, runs JVM tests and builds a debug APK. Download the `PULSE-Drive-1.0.1-debug` artifact from the successful run and unzip it.
3. Transfer `app-debug.apk` to the phone. Open it and allow installation from the file manager if prompted. Grant audio access when scanning and optionally notifications.
4. Local alternative: install Android Studio, SDK 35 and JDK 17; open the project root and use Gradle 8.9 (`gradle :app:testDebugUnitTest :app:assembleDebug`). This project deliberately uses a pinned CI Gradle distribution rather than bundling an unverified wrapper JAR. Dependencies are resolved from Google/Maven repositories at build time.
5. For a signed release, use Android Studio → Build → Generate Signed Bundle / APK → APK → create or select a private keystore → release. Keep the keystore private and retain it for updates. Debug and release signatures differ; switching may require uninstalling and exporting your library first.

## Usage

- Library → Scan reads MediaStore volumes. Files and Folder use Android's document picker, including supported SD cards. Imported files are referenced, not copied. Use a valid local audio file with matching title/artist tags to link a catalog song. Tap a playable track to start the queue.
- Drive provides large touch controls, portrait/landscape, artwork, seek, repeat, shuffle, favorites, volume, battery and charging status. Configure while parked. Media3 handles background playback, audio focus and audio becoming noisy (including AUX unplug when Android reports it).
- Song menu → Download authorized audio accepts direct HTTPS URLs ending in an audio extension. Downloads use app-specific external music storage and continue through Android DownloadManager. WorkManager validates completed audio using metadata before registering it. Remove cancels/deletes the managed download. Retry failed downloads with the correct URL. Direct authorized streaming is separate from downloads; Spotify links are not audio URLs.
- OCR: select multiple Spotify screenshots in Library → OCR, correct extracted title/artist pairs, remove unwanted rows and confirm. ML Kit runs locally. OCR is heuristic, so verify all rows. No screenshots were included with this request, so real screenshot accuracy has not been tested.
- Spotify: open song/artist searches or paste an official playlist URL to open Spotify. Playback and restrictions remain with Spotify. No Spotify Premium needed for the independent local player.
- Settings: enable charge-triggered Drive, resume and pause, keep awake, dim mode and Wi-Fi-only downloads. Export/restore song metadata as JSON; audio files are not included. Retain the originals separately.

## Xiaomi setup

MIUI/HyperOS menu names vary: Settings → Apps → Manage apps → PULSE Drive → Battery saver → No restrictions. Enable Background autostart where available, allow notifications and audio access. If the OS stops playback, check battery restrictions. Automatic charging events are handled while the activity process is active; Android can block foreground launch or playback from the background. For launching from a closed app, configure MacroDroid with Power Connected trigger → Launch Application → PULSE Drive, optionally a device-unlocked constraint. Configure a separate Power Disconnected macro to pause media if needed. Test on your specific firmware; do not disable device security. Never leave a charging phone in a hot parked car.

## Architecture

`Data.kt`: Room entities/DAO, metadata, deduplication and MediaStore. `PlaybackService.kt`: ExoPlayer and MediaSessionService, queue/position persistence. `Downloads.kt`: DownloadManager and WorkManager reconciliation. `Ocr.kt`: ML Kit and review parsing. `MainActivity.kt`: Compose screens, document pickers, preferences, car events and integration links. `assets/catalog.json`: initial catalog.

## Verification and limitations

**Source preview, not a verified release.** This environment had no Android SDK or Gradle; compilation, JVM tests and real-device tests were not run. GitHub Actions is supplied but has not been executed. Do not rely on this build for daily driving before testing while parked.

Not all requested features are implemented: no Bluetooth-triggered car detection, Spotify external media-session control/notification listener, playlist-link persistence, selectable download destination, full playlist/queue/settings backup, persistent orientation/speed/shuffle/repeat settings, accent selection, storage usage view, detailed license UI, or configurable AUX behavior. The artists/albums views sort rather than group. Song JSON backup is metadata only; URI permissions may not survive reinstall. Download validation currently relies on a direct URL extension and readable media metadata. Background startup and charging resume are not guaranteed when the app is closed. No audio files are bundled. Playback and download behavior, layout, OCR, app-specific storage and MIUI/HyperOS behavior need device testing. Catalog seeding is idempotent for existing entries but deleting a seeded entry can cause it to reappear on launch. Dependencies use their respective upstream open-source or SDK licenses; see AndroidX, Kotlin, Coil and Google ML Kit upstream terms. No third-party artwork is included.


### 1.0.1 limitations
Charging automation requires a running playback service; use MacroDroid for cold startup. Spotify controls require notification access and an active Spotify session, and remain subject to Spotify restrictions. Notification access is sensitive and optional. Bluetooth detection, custom download destinations and full-state backup are not implemented. Existing installations without the seed marker may reseed once. Build/device verification pending.
