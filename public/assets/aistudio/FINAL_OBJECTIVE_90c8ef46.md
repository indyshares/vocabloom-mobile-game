# Final Objective — English Flashcard
**Version:** 1.3

## 1. Final product statement
Deliver a complete Native Android single-player English vocabulary game built with Kotlin and Jetpack Compose. It must provide a playful learning experience, verified vocabulary content, offline-first gameplay, local progression, and controlled cloud content updates.

## 2. Required final capabilities
### Player experience
- Launch and play without account creation or login.
- Casual / Cute Game visual style.
- Game Menu home hub with a prominent Play action.
- Light, Dark, and System themes.
- Responsive Android layouts suitable for supported phone sizes and orientations as defined during implementation.

### Learning
- Flashcards, Quiz, Pronunciation, and Review modes.
- Word entries separated by part of speech.
- UK and US pronunciation support where assets exist.
- IPA, Thai pronunciation guide, meanings, examples, translations, syllable segmentation, and stress information where available.
- SRS-based review scheduling.
- Oxford 3000 / Oxford 5000 and CEFR A1–C1 labels only when verified.

### Progress and motivation
- Local XP and levels.
- Streaks and daily quests.
- Achievements and collection.
- Favorites and personal learning statistics.
- No ranking or competitive comparison.

### Offline and updates
- Download the complete supported vocabulary dataset to the device.
- Store vocabulary and player state locally using Room / SQLite.
- Learn and record progress offline.
- Check for new dataset versions when online.
- Show available updates in an in-app Updates area.
- Download with progress, verify integrity, and install safely.
- Support Android notifications for updates where the player has granted permission and delivery is configured.
- Provide Wi-Fi-only and update behavior preferences.

### Data and settings
- Local settings and progress.
- Manual JSON export/import backup.
- Storage usage and dataset version display.
- Audio, theme, notification, and update preferences.

### Content operations
- Supabase PostgreSQL and Supabase Storage.
- Import and validation scripts.
- AI enrichment as suggestions only.
- Human review and explicit approval before publishing.
- Dataset manifests and version history.
- No custom Admin Dashboard.

## 3. Non-negotiable constraints
1. Native Android, Kotlin, Jetpack Compose.
2. Google AI Studio is a development assistant, not the runtime framework.
3. No WebView or React Native.
4. No player account, login, or cloud save.
5. Single-player only; no multiplayer, leaderboard, ranking, or PvP.
6. Room / SQLite is the local database.
7. Supabase PostgreSQL and Supabase Storage are the cloud content services.
8. No Cloudflare R2.
9. Offline learning after content download.
10. AI cannot auto-publish or overwrite verified content.
11. Full product scope; implementation milestones are not MVP scope reductions.

## 4. Definition of done
The product is complete when all approved requirements have been implemented, tested, documented, and packaged; core offline and update recovery paths are validated; and the app can be installed and used without registration.
