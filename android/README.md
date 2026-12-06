# KCHAT Android app

This is the native Android client project for KCHAT. It connects to the existing KCHAT FastAPI service and Supabase-backed accounts; it does not create a second account or database.

## Current foundation

- Native Kotlin + Jetpack Compose interface (not a WebView).
- Existing account login through `POST /api/login`.
- Session restoration through `GET /api/session`.
- Contacts loading through `GET /api/contacts`.
- Logout through `POST /api/logout`.
- Session token stored with AndroidX encrypted shared preferences.
- HTTPS-only API base URL configured in `app/build.gradle.kts`.

## Build

Open this `android/` directory in Android Studio (Hedgehog or newer), use JDK 17, allow Gradle sync, then run the app or build **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

The first milestone is authentication and account connectivity. Private/group message screens, WebSocket events, calls, stories, push notifications, and the final signed release APK are not yet implemented.
