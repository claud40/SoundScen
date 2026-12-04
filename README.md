# SoundScene — Native Android Music & Movie Recognition

**"Discover What You're Hearing. Identify What You're Watching."**

SoundScene is a genuine native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room**, **CameraX**, **Android AudioRecord**, **Retrofit**, **DataStore**, **Firebase Authentication & Firestore**, **TMDB**, and a secure **Node.js / Express + Gemini API + Audio Fingerprinting** backend.

---

## Key Features

- **Independent Music Recognition (`MusicRecognitionScreen`, `MusicResultScreen`)**:
  - Live microphone recording (`AudioSampleRecorder` powered by Android `AudioRecord`) with real-time RMS waveform visualization.
  - Modular recognition architecture separating recording (`AudioSampleRecorder`), network transport (`BackendMusicFingerprintEngine`), and response validation (`MusicRecognitionResultProcessor`).
  - Replaceable backend audio fingerprinting providers supporting **AudD** and **ACRCloud** with zero API credentials embedded in the Android APK.
  - Honest developer setup prompt when fingerprinting keys are not yet configured, and `"Song Not Found"` retry / manual search flow when no match is returned.
  - Complete match details: artwork, album, release date, genre, external listening links, share sheet, favourites, song search, and authorised VidMate download lookup.
- **Movie & TV Recognition (`MovieRecognitionScreen`, `MovieResultScreen`, `MovieDetailsScreen`)**:
  - **Visual Scene Mode (CameraX)**: Capture 1–4 frames from a live camera preview or select images from your gallery, review/retake frames, and analyze visual clues with Gemini multimodal vision + TMDB verification.
  - **Audio Dialogue Mode**: Capture an 8-second audio sample, transcribe dialogue (`gemini-3.5-transcribe`), analyze distinctive cues (`gemini-4-hydrogen`), and retrieve candidate films/shows from TMDB with honest confidence badges (`Confirmed Match`, `Probable Match`, `AI-Assisted Possible Match`, `Inconclusive`).
- **Discoveries & Favourites (`DiscoveriesScreen`, `FavouritesScreen`)**:
  - Offline-first Room persistence (`recognised_music`, `recognised_movies`, `favourite_media`, `search_history`).
  - Optional Firestore cloud sync for signed-in, email-verified accounts.
- **Search & Explore (`SearchExploreScreen`)**:
  - Search movies, TV shows, and music tracks; browse TMDB Popular and Trending feeds with recent search history.
- **Guest Mode & Optional Accounts (`ProfileScreen`, `SettingsScreen`)**:
  - Full guest access on first launch without forced sign-in.
  - Optional Email/Password and Google Sign-In (Credential Manager + Firebase Auth).
  - Dark Navy (`#080D18`) & Electric Blue (`#258BFF`) default theme with optional Light / System mode.

---

## Project Structure

```
.
├── app/                                # Native Android application (com.soundscene.app)
│   ├── build.gradle.kts
│   ├── google-services.json.template   # Template linked to provisioned Firebase project
│   └── src/
│       ├── main/java/com/soundscene/app/
│       │   ├── data/                   # Room DB, DataStore, Retrofit DTOs, Repositories
│       │   ├── di/                     # Hilt modules (Database, Network, Firebase, Repository, Download)
│       │   ├── domain/                 # Pure Kotlin models & repository interfaces
│       │   ├── downloads/              # Modular VidMate integration
│       │   ├── recognition/            # AudioRecord, BackendMusicFingerprintEngine, Movie recognizers
│       │   ├── ui/                     # Theme, Components, Navigation & 12 Compose Screens
│       │   └── utils/                  # PermissionHelper & NetworkMonitor
│       ├── test/                       # JVM Unit Tests (ViewModels, Processors, Repositories)
│       └── androidTest/                # Instrumented Room DB & Compose UI Navigation Tests
├── backend/                            # Secure Node.js / Express / TypeScript Cloud Run backend
│   ├── src/
│   │   ├── middleware/security.ts      # Rate limiting, safe logging, Firebase ID token check
│   │   ├── routes/apiRoutes.ts         # /api/v1/tmdb/*, /api/v1/recognize/*, /api/v1/music/*
│   │   └── services/                   # musicRecognition (AudD/ACRCloud), Gemini, TMDB, Music Search
│   ├── Dockerfile
│   └── .env.example
├── docs/
│   ├── API_CONFIGURATION.md
│   └── TESTING_GUIDE.md
├── gradle/libs.versions.toml
├── firebase-blueprint.json
├── firestore.rules
├── build.gradle.kts
└── settings.gradle.kts
```

---

## Opening in Android Studio

1. **Export Project**: Download/export this repository as a ZIP and extract it to a local folder.
2. **Open in Android Studio** (Ladybug / Meerkat or newer with JDK 17):
   - Choose **File > Open** and select the root folder containing `settings.gradle.kts`.
3. **Configure `local.properties`**:
   - Copy `local.properties.example` to `local.properties` (Android Studio will add `sdk.dir` automatically).
   - Set `SOUNDSCENE_BACKEND_URL` (default `http://10.0.2.2:8080/` for Android Emulator talking to your local backend, or your HTTPS Cloud Run URL).
4. **Configure Firebase (Optional — Guest Mode works without it)**:
   - See `app/google-services.json.template` (pre-referenced to Firebase project `gen-lang-client-0413124097`).
   - Download `google-services.json` for `com.soundscene.app` from Firebase Console and place it at `app/google-services.json`. `app/build.gradle.kts` detects it automatically.
5. **Sync & Run**:
   - Click **Sync Project with Gradle Files**, then run on an Android emulator or physical device (Android 8.0 / API 26+).

---

## Related Guides

- [API & Backend Configuration Guide](docs/API_CONFIGURATION.md)
- [Testing Guide](docs/TESTING_GUIDE.md)
