# Product Scope — English Flashcard
**Version:** 1.3

## 1. In scope
### 1.1 Android application
- Native Android app using Kotlin and Jetpack Compose.
- MVVM + Clean Architecture.
- Material 3 components with custom casual-game styling.
- Game Menu navigation.
- Light / Dark / System themes.
- Accessibility, readable typography, touch targets, and adaptable layouts.

### 1.2 Player onboarding and profile
- First-launch welcome and short interaction tutorial.
- Guest / local player profile created on-device.
- No email, password, social login, or account registration.
- Optional selection of learning preferences, accent, and daily target.

### 1.3 Vocabulary learning
- Flashcards with headword and POS on the front.
- PICK action to reveal details.
- Multiple POS entries for a headword, each represented as a distinct Word Entry.
- Quiz, Pronunciation, and Review modes.
- UK / US audio variants where available.
- Favorites and collections.
- SRS scheduling and review ratings.

### 1.4 Gamification
- XP, levels, streaks, daily quests, achievements, collection, and personal statistics.
- All progress stored locally.
- No global or friend ranking, leaderboard, PvP, or multiplayer.

### 1.5 Offline data
- Full supported dataset download.
- Local Room database.
- Local audio/media cache and storage controls.
- Offline access to downloaded learning content.
- Manual JSON backup and restore.

### 1.6 Cloud content delivery
- Supabase PostgreSQL for canonical vocabulary metadata, sources, and dataset versions.
- Supabase Storage for audio, images, and dataset packages.
- Version manifest and checksum verification.
- Update availability display and controlled installation.
- Optional notification through FCM where configured and permitted.

### 1.7 Content operations
- Supabase Dashboard for direct data administration where appropriate.
- CLI or scripts for bulk import, AI enrichment suggestions, validation, packaging, and publishing.
- Human review and approval.
- Audit metadata and source tracking.

## 2. Out of scope
- iOS, web, desktop player clients.
- Custom Admin Dashboard.
- Player accounts, authentication, cloud saves, or cross-device synchronization.
- Multiplayer, co-op, PvP, chat, friends, shared rooms, online competition, leaderboard, and ranking.
- Public user-generated vocabulary submissions.
- AI-generated content automatically becoming published content.
- Automatic claims that a word belongs to Oxford lists without verified source evidence.
- Cloudflare R2.
- Social feed or public profile.

## 3. External dependencies
- Android SDK and supported Android versions to be finalized in technical planning.
- Supabase project, schema, storage buckets, and access policies.
- FCM project and notification configuration.
- Valid vocabulary sources and rights to distribute data/audio.
- Reliable network access for initial download and later updates.

## 4. Constraints
- The app must not require connectivity for normal learning after the required content is downloaded.
- Local database migrations must preserve player progress.
- Update installation must be atomic or recoverable.
- Supabase client keys exposed in the app must be treated as public; security must rely on RLS and least privilege. Privileged service-role keys must never be embedded in the Android app.
- Content source and license metadata must be retained.

## 5. Future change candidates (not currently committed)
- Additional languages or language pairs.
- Additional Android form factors.
- Optional encrypted backup destination selected by the player.
- Additional learning modes, provided they remain single-player and do not introduce ranking.
