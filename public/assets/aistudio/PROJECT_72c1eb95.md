# Project Definition — English Flashcard
**Version:** 1.3

## 1. Vision
Create a friendly, game-like Android application that makes learning English vocabulary feel like playing a casual single-player game rather than using a conventional study dashboard.

## 2. Product identity
- **Product name:** English Flashcard
- **Product type:** Single-player vocabulary-learning game
- **Primary platform:** Native Android
- **Primary interaction:** Pick a flashcard, reveal its information, practice, and review later.
- **Visual direction:** Casual / Cute Game; colorful, friendly, readable, and inviting.
- **Navigation model:** Game Menu as the central hub with a prominent Play action.
- **Theme support:** Light, Dark, and System preference.

## 3. Target experience
A player opens the app and can start learning immediately. No registration or login is required. The app uses a local player profile stored on the device. Once content is downloaded, the player can study offline.

## 4. Core gameplay loop
1. Open the Game Menu.
2. Select a mode or press Play.
3. Receive a word entry.
4. See only the headword and part of speech on the front of a flashcard.
5. Press PICK to reveal details.
6. Listen, read, and practice.
7. Rate recall / difficulty.
8. Update local SRS schedule, XP, quests, achievements, and statistics.
9. Return to the Game Menu and continue or review.

## 5. Learning modes
- **Flashcards:** Learn new and selected vocabulary entries.
- **Quiz:** Answer questions using supported question formats.
- **Pronunciation:** Listen to UK / US audio and practice pronunciation.
- **Review:** Study entries due under the spaced-repetition schedule.

## 6. Game progression
Personal progression includes XP, levels, streaks, daily quests, achievements, collection, favorites, and personal learning statistics. These systems are for self-improvement only.

There is no leaderboard, ranking, multiplayer, PvP, social score, or comparison with other players.

## 7. Platform and technology baseline
| Layer | Decision |
|---|---|
| Android language | Kotlin |
| UI | Jetpack Compose |
| Design system | Material 3 |
| Architecture | MVVM + Clean Architecture |
| Local database | Room / SQLite |
| Preferences | DataStore |
| Dependency injection | Hilt |
| Background work | WorkManager |
| Cloud database | Supabase PostgreSQL |
| Cloud files | Supabase Storage |
| Push notifications | Firebase Cloud Messaging, subject to consent and configuration |
| Image loading | Coil |
| Audio | Android Media3 / suitable Android audio APIs |
| Development assistant | Google AI Studio |
| Native IDE/build | Android Studio |

## 8. Data ownership
Player progress, review schedules, settings, XP, achievements, and statistics are local-only. There is no player account or cloud synchronization. The player may export or import a manual JSON backup.

Vocabulary content is centrally maintained in Supabase and copied to the device for offline use.

## 9. Content operations
No custom Admin Dashboard will be built. Content operators use Supabase Dashboard and controlled scripts for importing, enrichment suggestions, validation, human review, versioning, and publication.

## 10. Success measures
- Players can start without registration.
- Core learning flows are usable offline.
- Local progress is reliable across app restarts.
- Vocabulary data has traceable sources and review status.
- Dataset updates are safe and understandable.
- The interface feels like a casual game, not an administrative or enterprise dashboard.
