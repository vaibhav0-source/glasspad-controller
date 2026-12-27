# GlassPad

Minimalist Android Wi-Fi game controller for Windows PC.

## Project Structure

- `android/` — Native Kotlin + Jetpack Compose Android controller app (`com.glasspad.app`), locked to fullscreen landscape with an OLED dark (`#0A0B0E`) interface.
- `server/` — Windows PC receiver server (to be implemented).

## Building the Android App

```bash
cd android
./gradlew assembleDebug
```

Debug APKs are also built automatically by GitHub Actions (`.github/workflows/build-apk.yml`) on every push to `main` and uploaded as the `app-debug` artifact (`app-debug.apk`).
