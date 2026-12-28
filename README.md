# LeadCloser (MVP)

Minimal Kotlin + Jetpack Compose Android app that listens for incoming business inquiries on Instagram, Telegram, WhatsApp, and WhatsApp Business, classifies them via an OpenAI-compatible endpoint configured at runtime, drafts 3 short Hinglish replies, and fires a high-priority local notification.

## Architecture
- Single `:app` module (`minSdk = 26`, `targetSdk = 34`, Material 3 Compose)
- Persistence: `SharedPreferences` (JSON array)
- Networking: `HttpURLConnection` + `org.json` + Kotlin Coroutines
- No Room, Hilt, Dagger, KSP, KAPT, Firebase, or AccessibilityService

## Setup
1. Open **Settings** tab in the app.
2. Grant **Notification Permission** (Android 13+) and enable **LeadCloser Listener** in Notification Listener settings.
3. Enter your **API Base URL**, **API Key**, **Model**, and **Demo URL** at runtime (nothing is hardcoded).
4. Tap **Save Settings**, then **Test Sample Lead** to verify the AI + notification pipeline.

## Build
```bash
./gradlew assembleDebug
```
CI builds and uploads `LeadCloser-debug-apk` via `.github/workflows/android.yml`.
