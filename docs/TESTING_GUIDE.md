# SoundScene Testing Guide

## 1. Android JVM Unit Tests

Covers ViewModels (`MusicRecognitionViewModelTest`, `MovieRecognitionViewModelTest`, `DiscoveriesViewModelTest`), Retrofit/TMDB integration with `MockWebServer` (`BackendApiAndTmdbRepositoryTest`), and runtime permission evaluation (`PermissionHelperTest`).

Run in Android Studio or terminal:
```bash
./gradlew testDebugUnitTest
```

---

## 2. Instrumented Room & Compose UI Tests

Covers Room entity/DAO CRUD persistence (`SoundSceneDatabaseTest`) and all 5 bottom navigation destinations (`MainNavigationUiTest`).

With an Android emulator or physical device connected:
```bash
./gradlew connectedDebugAndroidTest
```

---

## 3. Backend TypeScript Build & Health Check

```bash
cd backend
npm install
npm run build
npm run dev
# In another terminal:
curl http://localhost:8080/api/v1/health
```
