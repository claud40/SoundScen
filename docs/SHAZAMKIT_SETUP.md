# ShazamKit Android SDK Setup Guide

SoundScene uses Apple's **ShazamKit Android SDK** for live music audio fingerprinting via `ShazamKitBridge`. Because Apple distributes the ShazamKit Android SDK as a proprietary `.aar` archive (not on Maven Central) and requires an Apple Developer account for MusicKit tokens, SoundScene isolates the SDK in `app/libs/` so the project builds cleanly right away and activates live fingerprinting once configured.

---

## Step 1: Register in Apple Developer Portal

1. Sign in to [developer.apple.com](https://developer.apple.com/account).
2. Create an **App ID** (or Media Identifier) and enable the **ShazamKit** service capability.
3. Generate a **MusicKit Private Key** (`.p8` file) under **Certificates, Identifiers & Profiles > Keys**, and note your **Key ID** and **Team ID**.

---

## Step 2: Generate a ShazamKit Developer Token (Server-Side)

Sign an ES256 JWT using your `.p8` private key, Team ID (`iss`), and Key ID (`kid`), and set it as `APPLE_DEVELOPER_TOKEN` in `backend/.env` (or Google Cloud Secret Manager). Never store the `.p8` key inside the Android APK.

SoundScene fetches the developer token from:
`GET /api/v1/music/shazam-token`

---

## Step 3: Add the ShazamKit Android SDK `.aar`

1. Download the **ShazamKit for Android** SDK package from Apple's ShazamKit downloads page.
2. Copy the `.aar` file (for example, `shazamkit-android-2.x.x.aar`) into:
   ```
   app/libs/shazamkit-android-2.x.x.aar
   ```
3. `settings.gradle.kts` and `app/build.gradle.kts` already include:
   ```kotlin
   implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.aar", "*.jar"))))
   ```
4. Sync Gradle in Android Studio. `ShazamKitBridge` automatically detects `com.shazam.shazamkit.ShazamKit` on the classpath and runs live acoustic matching.
