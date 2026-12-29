# ArtVault Android

Native Android application for the ArtVault creator community.

## Stack
- Kotlin
- Jetpack Compose / Material 3
- Retrofit + OkHttp
- Android SDK 36, minimum SDK 26

## Backend
The app is configured to connect to the existing ArtVault backend:
`https://artvault-backend-w0nl.onrender.com/`

Authentication endpoint assumptions are documented in `PROJECT_STATUS.md`. Confirm the backend request and response DTOs before treating sign-in as production-ready.

## Open in Android Studio
1. Open this repository as a project.
2. Allow Gradle sync to complete.
3. Install Android SDK 36 and a JDK supported by the installed Android Gradle Plugin.
4. Run the app on an emulator or Android device.

## Current scope
The native app includes welcome, registration/login, dashboard navigation, a Manga Studio drawing workspace, team management UI, and Team Chat Pro development. Some areas remain previews or depend on backend contracts that still need end-to-end verification. See [PROJECT_STATUS.md](PROJECT_STATUS.md) for verified progress and remaining QA.
