# Product Requirements Specification — English Flashcard
**Version:** 1.3

This document converts the PRD into testable requirements. Priority: **P0** = essential, **P1** = important, **P2** = enhancement.

| ID | Requirement | Priority | Acceptance criteria |
|---|---|---:|---|
| PR-001 | Native Android app | P0 | Builds as an Android application using Kotlin and Jetpack Compose; no WebView or React Native player shell |
| PR-002 | No registration | P0 | Fresh install can enter the app without email, password, or social login |
| PR-003 | Local profile | P0 | Local profile and settings persist after app restart |
| PR-004 | Game Menu | P0 | Home provides prominent Play and navigation to core modes |
| PR-005 | Casual / Cute visual style | P1 | UI uses friendly game-like visual language and avoids admin-dashboard styling |
| PR-006 | Light / Dark / System | P1 | Theme selection applies consistently and persists |
| PR-007 | Flashcard front | P0 | Before reveal, only headword and POS are shown as learning content |
| PR-008 | PICK reveal | P0 | PICK reveals all available configured learning details |
| PR-009 | POS-specific entries | P0 | Multiple POS forms are stored and learned as separate Word Entries |
| PR-010 | IPA | P0 | IPA is displayed per Word Entry when available |
| PR-011 | Thai pronunciation guide | P1 | Optional Thai-readable pronunciation guide is displayed without replacing IPA |
| PR-012 | Meanings | P0 | Meaning records can include language, definition, and sense ordering |
| PR-013 | Examples and translations | P0 | Example sentence and translation are displayed when available |
| PR-014 | Syllables and stress | P1 | Syllable segmentation and primary/secondary stress can be represented and displayed |
| PR-015 | UK / US audio | P0 | Audio variants are labeled; missing audio is not presented as available |
| PR-016 | Flashcards mode | P0 | Player can learn a selected set of entries |
| PR-017 | Quiz mode | P0 | Player can answer supported quiz question types and receive feedback |
| PR-018 | Pronunciation mode | P1 | Player can listen and perform supported pronunciation practice |
| PR-019 | Review mode | P0 | Due entries can be reviewed independently of new learning |
| PR-020 | SRS | P0 | Rating an entry updates local interval, due date, and review state |
| PR-021 | XP and levels | P1 | Eligible learning actions update XP and level locally |
| PR-022 | Streaks | P1 | Streak uses local date boundaries and is resilient to app restarts |
| PR-023 | Daily quests | P1 | Quest progress is updated from eligible local actions |
| PR-024 | Achievements | P1 | Achievement conditions are evaluated locally and unlocked once |
| PR-025 | Collection and favorites | P1 | Player can save entries and access them later |
| PR-026 | Personal statistics | P1 | Statistics summarize only the local player's own activity |
| PR-027 | No ranking | P0 | No leaderboard, ranking, PvP, multiplayer, friends, or competitive comparison is present |
| PR-028 | Offline dataset | P0 | Downloaded entries remain searchable and learnable without network |
| PR-029 | Offline progress | P0 | SRS and progression changes persist locally while offline |
| PR-030 | Supabase manifest | P0 | Online client can retrieve published dataset manifest using safe client access |
| PR-031 | Update screen | P1 | Player can see update version, release notes, size, and state |
| PR-032 | Download progress | P1 | Download UI reports progress and can recover from interruption |
| PR-033 | Integrity verification | P0 | Package checksum and compatibility are verified before activation |
| PR-034 | Safe activation | P0 | Failed update leaves previous dataset active |
| PR-035 | Wi-Fi-only option | P1 | When enabled, large dataset download does not begin on metered mobile data |
| PR-036 | Update notifications | P2 | Optional Android notification can be delivered when configured and permission granted |
| PR-037 | Settings | P0 | Theme, audio, accent, update, notification, storage, backup, and version settings are accessible |
| PR-038 | JSON backup | P0 | Player can export local data to a versioned JSON backup |
| PR-039 | JSON restore | P0 | Invalid backup is rejected without partial destructive import |
| PR-040 | Content provenance | P0 | Published content retains source, license, review, and provenance fields as applicable |
| PR-041 | Human content approval | P0 | AI-generated suggestions cannot publish without human approval |
| PR-042 | Oxford classification | P0 | Oxford list membership is accepted only from verified permitted source data |
| PR-043 | CEFR classification | P0 | A1–C1 level is stored with provenance/confidence and review state |
| PR-044 | No Admin Dashboard | P0 | No custom web admin application is delivered; content is managed by Supabase Dashboard and scripts |
| PR-045 | No cloud player save | P0 | Player SRS/progress/settings are not uploaded or synchronized to Supabase |
| PR-046 | Audio controls | P1 | Player can play, pause, replay, and choose available accent |
| PR-047 | Storage management | P1 | Player can view dataset/media storage and remove downloadable media safely |
| PR-048 | Version visibility | P1 | App version and installed dataset version are visible in settings |
| PR-049 | Database migrations | P0 | Room schema changes preserve existing player data or provide safe recovery |
| PR-050 | Privacy and secrets | P0 | Supabase service-role keys and other privileged secrets are never embedded in the APK |

## Verification approach
- Unit tests for domain logic, SRS, XP, streaks, quest conditions, and dataset compatibility.
- Room DAO and migration tests.
- Compose UI tests for Game Menu, flashcard reveal, settings, and update states.
- Integration tests for Supabase manifest retrieval and package download.
- Offline tests with network disabled.
- Backup/restore round-trip and malformed-file tests.
- Manual acceptance tests on representative Android devices.
