# Project status — 22 December 2026

## Repository
Separate Android repository: `Asish-codeing/ArtVault-Android`.
The existing ArtVault website repository is not modified.

## Implemented in this first repository commit
- Kotlin + Jetpack Compose native Android foundation.
- Cinematic dark purple / blue / gold visual theme.
- Welcome, sign-in, registration and dashboard UI.
- Retrofit API client pointed at the current Render backend.
- In-memory cookie handling for session-based authentication.

## Not yet production-ready
- Backend request/response DTOs have not yet been verified against the deployed service.
- Session persistence across app restarts is not implemented.
- Live Explore/Gallery feed, uploads, likes, comments, manga editor, offline sync, tasks, submissions, XP ledger, leaderboard and admin workflows are not implemented.
- No build or physical-device test has been run in this environment.
- No payment or Play Store release integration is configured.

## Backend contracts to verify / add
The deployed backend must confirm the exact schemas for:
- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me`

For member work features, backend endpoints are still needed:
- `GET /api/tasks/my`
- `GET /api/activity/me`
- `GET /api/points/me`
- `POST /api/tasks/{taskId}/submissions`
- `GET /api/leaderboard`

Admin-only endpoints must support task creation/assignment, submission review and point adjustments. Points should be recorded server-side in an auditable ledger with actor, reason, timestamp and related task/submission. Never trust a points total supplied by the Android client.
