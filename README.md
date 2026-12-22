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
The initial native scaffold includes a welcome screen, separate registration and login screens, a home dashboard, and preview navigation for Explore, Gallery, Tasks, and Profile. Features marked preview are not yet backed by live APIs.
