# VOCABLOOM — System Design (`SYSTEM_DESIGN.md`)

**Project:** VOCABLOOM Android (`com.aistudio.englishflashcard.kxmpzq`)  
**Architecture Style:** Offline-First Clean Architecture / MVVM + Jetpack Compose + Unidirectional StateFlow

---

## 1. Layered Architecture Overview

```
Presentation Layer (Jetpack Compose Material 3 + AppTheme / ClayTokens)
 ├── Branded SplashScreen (DB / Settings / Mascot Readiness Check)
 ├── Onboarding WelcomeScreen (Language, UK/US Accent, Daily Goal)
 ├── 5 Top-Level Tabs (NavigationBar < 680.dp, NavigationRail >= 680.dp)
 │    ├── Home        (Player HUD + Course Banner + Vertical Winding Journey Path + Daily Reward)
 │    ├── Library     (Search, Wordbook/CEFR/POS Filters, Vocabulary Cards, Custom Decks, Favorites)
 │    ├── Play        (Mode Hub: Sound Academy [แนะนำ], Flashcards, Quiz, Pronunciation, SRS Review, Custom)
 │    ├── Progress    (Streak Calendar, Weekly XP Chart, 12 Monthly Badges, CEFR Mastery, Quests, Achievements)
 │    └── Profile     (Chicken Hero, Wardrobe Studio, Shop, Levels, Missions, Updates, Audio Credits, Settings)
 └── Fullscreen Learning Flows + Shared LessonResultCard/Overlay

Domain Layer (Pure Kotlin Models, Logic Engines & Repository Interfaces)
 ├── GamificationEngine, RewardConfig (Asia/Bangkok), DailyMissionGenerator, SrsScheduler
 ├── CharacterRig (16-anchor articulated rig), CharacterAnimationEngine, EquipmentCompatibilityService
 ├── QuizGenerator, PhoneticPronunciationScorer, SoundAcademyExerciseEvaluator
 └── Repository Contracts (Vocabulary, Review, Gamification, Collection, Dataset, Economy, SoundAcademy, Backup)

Data & Infrastructure Layer
 ├── Room AppDatabase v6 (28 existing tables + LearningJourneyNodeProgressEntity + MonthlyBadgeProgressEntity)
 ├── DataStore Preferences (SettingsDataStore: theme, language, accent, audio mixer, motion/GPU profiles)
 ├── BackupJsonSerializer v2 (backwards-compatible v1/v2 export/import + journey & monthly badges)
 ├── Content Sync & Assets (DatasetRepositoryImpl, SourceGamePackageManager, CharacterAssetCache)
 └── Audio & Hardware Coordinators (GameAudioManager + Focus, PronunciationPlayer TTS, OpenSourceSpeechRecognizer Vosk/STT)
```

---

## 2. Preserved Core Systems & Invariants
1. **Flashcards Mechanics:** 4-way swipe gestures (`Left=Next`, `Right=Previous`, `Up=Favorite`, `Down=Don't Remember`), `TH` pill + `"แปลไทย:"`, and 3D flip remain intact.
2. **Audio & Speech Pipeline:** TTS (`en-GB`/`en-US`), speech rate control, Vosk + Android STT pronunciation scoring, and `GameAudioManager` focus ducking remain active across all modes.
3. **SRS & Timezone Consistency:** All daily resets, streaks, weekly bars, 14-day calendars, daily rewards, and monthly badges normalize dates using `RewardConfig.BANGKOK_ZONE` (`Asia/Bangkok`).
4. **Offline-First & Local Progress:** Startup loads local bundled dataset, Sound Academy assets, and Room data immediately without requiring network or login.
5. **GPU Compatibility:** `GraphicsCapabilityService` (`HIGH` / `BALANCED` / `COMPATIBILITY`), draw-phase `State<Float>` mascot animation, and `CharacterAssetCache` downsampling remain active in `AppTheme` / `ClayTheme`.
6. **Non-Destructive Upgrades:** Room `MIGRATION_5_6` adds new tables with `CREATE TABLE IF NOT EXISTS` only; `BackupJsonSerializer` reads v1, v2, and extended payloads seamlessly.
