# Product Requirements Document (PRD) — English Flashcard
**Version:** 1.3  
**Status:** Approved baseline

## 1. Product summary
English Flashcard is a Native Android casual vocabulary-learning game. It is designed for one player, requires no registration, and stores learning progress locally. Supabase distributes canonical vocabulary content and media; downloaded content is available offline.

## 2. Problem statement
Traditional vocabulary study can feel repetitive and fragmented. Learners need a simple way to encounter words, understand pronunciation and usage, practice recall, and revisit words at appropriate intervals without depending on a constant internet connection.

## 3. Goals
- Make vocabulary practice approachable and game-like.
- Improve recall through active retrieval and spaced repetition.
- Provide useful linguistic details in a consistent format.
- Work offline after content download.
- Keep player data private and local by default.
- Maintain a trustworthy, reviewable content pipeline.

## 4. Non-goals
- Social networking or community features.
- Multiplayer or competitive play.
- Leaderboards, ranking, or public score comparison.
- Player accounts and cloud synchronization.
- Custom content administration web application.

## 5. Personas
### Casual learner
Wants short, enjoyable learning sessions and clear explanations.

### Goal-oriented learner
Wants structured vocabulary by CEFR level, Oxford list membership where verified, review scheduling, and personal progress.

### Content operator
Maintains vocabulary through controlled data tools and scripts, without a dedicated Admin Dashboard.

## 6. Core user journey
1. Install and open the app.
2. View welcome and basic guidance.
3. Enter the Game Menu without registration.
4. Download the initial dataset when connected.
5. Select Play or a specific mode.
6. Learn and reveal word details.
7. Complete a practice interaction and rate recall.
8. Receive local XP and progression updates.
9. Return later for due reviews.
10. Check and install new vocabulary updates when available.

## 7. Functional requirements
### FR-01 — Immediate access
The player must be able to use the app without creating an account or signing in.

### FR-02 — Local player profile
The app must create and maintain a local profile identifier and local settings without requiring personally identifying information.

### FR-03 — Game Menu
The home screen must act as the central navigation hub and provide a prominent Play action and access to learning modes, progress, collection, updates, and settings.

### FR-04 — Flashcard front
The front of a flashcard must show only the headword and its part of speech, plus the PICK action. It must not expose the full answer before reveal.

### FR-05 — Flashcard reveal
After PICK, show available details: IPA, Thai pronunciation guide, meanings, audio controls, syllables, stress, examples, translations, and relevant highlighting.

### FR-06 — POS-specific word entries
A headword with multiple parts of speech must have separate Word Entries. Each entry may have its own IPA, meanings, examples, syllable/stress information, and learning state.

### FR-07 — Audio variants
Support UK and US pronunciation assets and clearly identify the accent being played. Missing variants must be represented honestly rather than fabricated.

### FR-08 — Learning modes
Provide Flashcards, Quiz, Pronunciation, and Review modes.

### FR-09 — SRS
After a learning/review interaction, allow the player to rate recall using the defined rating scale. Update the local due date and interval according to the SRS algorithm.

### FR-10 — Local progression
Award XP and update levels, streaks, quests, achievements, collection, and statistics locally.

### FR-11 — No competitive features
The product must not include multiplayer, PvP, online ranking, leaderboards, friend comparison, or competitive scoreboards.

### FR-12 — Offline learning
Downloaded vocabulary and required media must be available offline. Local learning actions and progress must persist without a network.

### FR-13 — Dataset version check
When online, the app must be able to retrieve the current published dataset manifest from Supabase.

### FR-14 — Update presentation
The app must show an available dataset update in an in-app Updates screen with version, size, release notes, and download state where available.

### FR-15 — Update download and installation
The app must download packages, report progress, verify checksum and compatibility, and install without corrupting the active dataset. Failed installation must leave the prior dataset usable.

### FR-16 — Update preferences
Allow the player to control automatic checks, automatic downloads, Wi-Fi-only downloads, and notifications.

### FR-17 — Android notifications
Where FCM and Android permissions are configured, the app may notify the player about a published update. Notifications must be optional and must not be required for update discovery.

### FR-18 — Settings
Provide theme, accent preference, audio preferences, notification preferences, update preferences, storage management, backup/restore, and app/dataset version information.

### FR-19 — Backup
Export local player data to a documented JSON format. The player must explicitly initiate export.

### FR-20 — Restore
Validate a selected backup before importing. Explain replacement/merge behavior and require confirmation before modifying local data.

### FR-21 — Content source metadata
Vocabulary content must retain source, license/permission status, review status, and provenance metadata where applicable.

### FR-22 — Human approval
AI enrichment must be a suggestion. Content must pass validation and human review before publication.

### FR-23 — Dataset classifications
Support CEFR A1–C1 and Oxford 3000 / Oxford 5000 metadata only when supported by verified source records and permitted usage.

## 8. UX requirements
- Friendly, colorful, casual-game presentation.
- Clear hierarchy and large touch targets.
- Avoid a conventional enterprise dashboard appearance.
- Keep the flashcard reveal interaction central and predictable.
- Provide visible feedback for audio, answers, SRS rating, XP, and download progress.
- Respect system theme and user accessibility settings.
- Never imply that personal XP or achievements are a competitive ranking.

## 9. Data requirements
### Local
- Local player profile.
- Word dataset and POS entries.
- Review state and SRS scheduling.
- XP, level, streak, quests, achievements, favorites, collections, statistics.
- Settings and update state.
- Dataset version installed.
- Backup metadata.

### Cloud
- Canonical word entries and linguistic fields.
- Source and license records.
- Dataset releases and manifests.
- Media asset metadata and storage references.
- Content review and publication status.

No player learning history is uploaded to the cloud.

## 10. Quality attributes
- Reliability: database transactions and migrations must protect player progress.
- Offline resilience: no core learning flow should fail solely because network is unavailable.
- Performance: lists, flashcards, and local searches should remain responsive on supported Android devices.
- Security: no service-role secret in the client; enforce Supabase RLS and least privilege.
- Privacy: do not collect player identity or transmit progress by default.
- Maintainability: modular code, testable domain logic, migration discipline.
- Accessibility: semantic labels, contrast, scalable text, and usable touch targets.

## 11. Analytics and telemetry
No personal learning history is required on the server. If crash diagnostics or anonymous operational telemetry are later introduced, they must be documented, minimized, disclosed, and controllable where applicable. Telemetry must not become a hidden ranking or progress-sync mechanism.

## 12. Release acceptance
A release is acceptable when critical user journeys, offline behavior, database migration, backup/restore, dataset update, permission handling, and single-player constraints pass their tests.
