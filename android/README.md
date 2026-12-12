# KCHAT Android app

This is the native Android client project for KCHAT. It connects to the existing KCHAT FastAPI service and Supabase-backed accounts; it does not create a second account or database.

## Current foundation

- Native Kotlin + Jetpack Compose interface (not a WebView).
- Existing account login through `POST /api/login`.
- Session restoration through `GET /api/session`.
- Contacts and groups loading through the existing KCHAT API.
- Private messages through the existing KCHAT API and group chat through the existing WebSocket service.
- Session token stored with AndroidX encrypted shared preferences.
- HTTPS-only API base URL configured in `app/build.gradle.kts`.

## Build

Open this `android/` directory in Android Studio (Hedgehog or newer), use JDK 17, allow Gradle sync, then run the app or build **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

The current project is an integration preview, not the completed feature-equivalent Android release. Stories, calls, full notification handling, and remaining website features still require implementation and testing before release.

## Data and account safety

The Android client must continue using the existing KCHAT FastAPI service and Supabase-backed accounts. Do not add Firebase Authentication, Firestore, a second user directory, or a second production database to this project.
