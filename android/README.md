# Save Garage Mobile (unofficial companion)

An independent Android companion for local file import, backup, SHA-256 fingerprint display, and export. It does **not** parse, decrypt, edit, or re-sign game save data. No account sign-in, cloud upload, or network permission is used.

## Build

Open this `android/` directory in Android Studio, or run:

```bash
gradle wrapper --gradle-version 8.10.2
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Requirements: JDK 17 and Android SDK platform 35. Minimum Android version: Android 8.0 (API 26).

## Attribution and licence

This is an unofficial, independent Android companion/fork. It is not made, endorsed, or checked by NotHGM and is not an official Save Garage release.

The upstream Save Garage project is by NotHGM and contributors, including the copyright holders identified in the root `CREDITS.md` and `NOTICE`. Those files and the root GPL-3.0 `LICENSE` remain part of this repository and must be retained with redistributions. This Android companion is distributed under GPL-3.0; see the repository root `LICENSE`.

Official Save Garage releases and support remain at https://github.com/NotHGM/save-garage and https://savegarage.dev.
