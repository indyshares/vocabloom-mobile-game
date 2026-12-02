# English Flashcard — Project Documentation
**Documentation version:** 1.3  
**Last updated:** 2026-11-24

## Included documents
1. `TOR.md` — Terms of Reference
2. `PROJECT.md` — Project definition and product identity
3. `FINAL_OBJECTIVE.md` — Final product objective and definition of done
4. `SCOPE.md` — In-scope and out-of-scope boundaries
5. `PRD.md` — Product Requirements Document
6. `PRODUCT_REQUIREMENTS.md` — Testable product requirements
7. `SOLUTION_ARCHITECTURE.md` — Native Android and cloud architecture
8. `DATABASE_SCHEMA.md` — Supabase and Room data model
9. `API_SPECIFICATION.md` — Cloud integration, repository contracts, and content pipeline
10. `USER_ROLE_AND_EPIC.md` — Roles and product epics
11. `BACKLOG.md` — Implementation backlog

## Locked decisions
- Native Android application.
- Kotlin + Jetpack Compose.
- Google AI Studio is the development assistant.
- Android Studio is used for native build, run, debug, and release.
- MVVM + Clean Architecture.
- Room / SQLite for local data.
- DataStore for preferences.
- Supabase PostgreSQL for canonical vocabulary content.
- Supabase Storage for dataset packages and media.
- WorkManager for background tasks.
- FCM for optional update notifications.
- No WebView, React Native, or web player app.
- Single-player only.
- No multiplayer, PvP, ranking, or leaderboard.
- No player login, account, cloud save, or cross-device sync.
- Player progress and settings are local-only.
- Offline learning after dataset download.
- No custom Admin Dashboard; use Supabase Dashboard and scripts.
- AI content enrichment is suggestion-only and requires human review.
- No Cloudflare R2.

## Important implementation notes
- Final Android SDK levels and dependency versions must be selected from current stable compatible releases at implementation time.
- Oxford 3000 / 5000 classification requires verified source evidence and appropriate usage rights.
- Never place Supabase service-role credentials in the Android app.
- Dataset updates must be checksum-verified and safely activated.
- Manual backup is separate from cloud synchronization.
- Milestones organize work on the full product; they do not imply an MVP.

## Suggested development order
Follow the milestones in `BACKLOG.md`. Start with project foundation and local data contracts, then implement the core learning loop before integrating the full content pipeline and update manager.
