# SoundScene API & Backend Configuration Guide

SoundScene keeps all secret API credentials (`GEMINI_API_KEY`, `TMDB_API_READ_ACCESS_TOKEN`, `AUDD_API_TOKEN`, `ACRCLOUD_HOST`, `ACRCLOUD_ACCESS_KEY`, `ACRCLOUD_ACCESS_SECRET`) strictly on the server inside `backend/`. The Android app never embeds private API keys.

---

## 1. Running the Backend Locally

1. Navigate to `backend/`:
   ```bash
   cd backend
   cp .env.example .env
   npm install
   ```
2. Populate `backend/.env`:
   - **Audio Music Recognition (Independent Fingerprinting)**:
     Choose an audio fingerprinting provider and set `MUSIC_RECOGNITION_PROVIDER`:
     - **Option A — AudD (`MUSIC_RECOGNITION_PROVIDER=audd`)**:
       - `AUDD_API_TOKEN`: API token from [audd.io](https://audd.io/).
     - **Option B — ACRCloud (`MUSIC_RECOGNITION_PROVIDER=acrcloud`)**:
       - `ACRCLOUD_HOST`: Project identify host (e.g., `identify-eu-west-1.acrcloud.com`)
       - `ACRCLOUD_ACCESS_KEY`: ACRCloud project access key
       - `ACRCLOUD_ACCESS_SECRET`: ACRCloud project access secret
   - **Movie & TV Recognition**:
     - `GEMINI_API_KEY`: Obtain from Google AI Studio for Gemini multimodal (`gemini-4-hydrogen`) and audio transcription (`gemini-3.5-transcribe`).
     - `TMDB_API_READ_ACCESS_TOKEN` (or `TMDB_API_KEY`): Obtain from [themoviedb.org/settings/api](https://www.themoviedb.org/settings/api).
3. Start the server:
   ```bash
   npm run dev
   ```
   The server listens on `http://0.0.0.0:8080`. Android Emulators reach your host machine at `http://10.0.2.2:8080/`.

If neither `AUDD_API_TOKEN` nor `ACRCLOUD_*` is configured yet, `POST /api/v1/recognize/music` returns HTTP `503` with a developer setup message rather than simulating or fabricating matches.

---

## 2. Deploying to Google Cloud Run

```bash
cd backend
gcloud run deploy soundscene-backend \
  --source . \
  --region europe-west2 \
  --allow-unauthenticated \
  --set-secrets GEMINI_API_KEY=GEMINI_API_KEY:latest,TMDB_API_READ_ACCESS_TOKEN=TMDB_TOKEN:latest,AUDD_API_TOKEN=AUDD_API_TOKEN:latest
```

Then update `local.properties` in the Android project:
```properties
SOUNDSCENE_BACKEND_URL=https://soundscene-backend-xxxx.a.run.app/
```

---

## 3. Firebase Configuration

A Firestore database (`ai-studio-b824eeca-d015-4bd2-a07d-4b94292c43cc`) and hardened security rules (`firestore.rules`) have been provisioned for project `gen-lang-client-0413124097`.

To enable Email/Password, Google Sign-In, App Check, and Cloud Sync on Android:
1. Open Firebase Console -> Project `gen-lang-client-0413124097` -> **Project Settings**.
2. Click **Add app > Android**, register package name `com.soundscene.app` (and your debug/release SHA-1 & SHA-256).
3. Download `google-services.json` into `app/google-services.json`.
4. Enable **Email/Password** and **Google** providers in **Authentication > Sign-in method**.
5. *(Optional)* Enable **App Check** with Play Integrity for release builds.

Guest mode works immediately without `google-services.json` using local Room persistence.
