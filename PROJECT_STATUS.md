# ArtVault Android — project status

Last updated: 29 December 2026

## Repository and branch
- Native Android project: `Asish-codeing/ArtVault-Android`.
- Active development branch: `feature/team-chat-pro-phase2`.
- The existing ArtVault website/backend repository is separate.
- Team Chat Pro Android PR #19 and backend PR #15 remain open and unmerged.

## Verified build state
- GitHub Actions Android CI Build #197 completed successfully.
- The run generated the `ArtVault-Android-debug` APK artifact (about 16.75 MB).
- The successful build includes the cyan/amber theme cleanup and 350 ms screen/workspace easing changes.
- CI success verifies the automated build only; it does not establish physical-device QA or production readiness.

## Current visual direction
- Obsidian `#08080C`, charcoal `#14141E`, raised surface `#1C1C28`.
- Cyber cyan `#00F0FF` for primary actions and active/Explore states.
- Sunset amber `#FF5E3A` for challenges and rewards.
- Soft white `#F4F4F5`, muted grey `#9999A2`.
- No purple or violet brand accents. The Manga Studio's user-selectable drawing palette remains available for artwork.

## Implemented project areas
- Kotlin + Jetpack Compose native Android app foundation and navigation.
- Welcome, sign-in, registration, dashboard, profile and membership-related UI.
- Retrofit/OkHttp API client and session-cookie handling.
- Manga Studio core drawing workspace, tools, panel layouts, layers, zoom and PNG export (device QA and complete persistence still need verification).
- Team management UI and Team Chat Pro work on a separate feature branch/PR.
- Team Chat Pro backend work includes channel-aware messages, replies, reactions, attachment upload and server-sent event notifications; backend PR #15 is not merged or deployed.
- Visual/motion specification and cyan/amber theme updates.

## Remaining verification and production work
- Verify deployed backend DTOs, authentication and session persistence on a real device.
- Complete end-to-end testing of Explore, Gallery, uploads, likes, comments, admin workflows, team permissions and Team Chat.
- Verify offline behavior and sync/recovery.
- Complete Manga Studio device testing, save/restore, export quality and performance checks.
- Validate update-notification behavior and release packaging.
- Review security, error handling, accessibility, performance and payment verification before any production release.

## Backend contract notes
The app targets the current Render backend URL documented in the README. Authentication and feature contracts must be checked against the live backend before treating the app as production-ready. Points/XP must be server-authoritative and auditable; never trust a total supplied by the Android client.
