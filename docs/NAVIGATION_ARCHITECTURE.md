# VOCABLOOM — Navigation Architecture (`NAVIGATION_ARCHITECTURE.md`)

---

## 1. App Entry & Root Flow
1. **`AppRoutes.SPLASH` (`"splash"`):** Branded chicken splash screen shown while `HomeUiState.isLoaded` initializes Room + DataStore + Dataset + Mascot. Automatically transitions to:
   - `AppRoutes.WELCOME` if `settings.hasCompletedOnboarding == false`
   - `AppRoutes.MENU` (Home tab) if `settings.hasCompletedOnboarding == true`
2. **`AppRoutes.WELCOME` (`"welcome"`):** Language (`TH`/`EN`), Accent (`UK`/`US`), and Daily Goal (`5/10/15/20`) onboarding -> navigates to `AppRoutes.MENU`.

## 2. Five Top-Level Persistent Tabs
On screens `< 680.dp` width, rendered via `NavigationBar`; on `>= 680.dp` (tablets/foldables), rendered via `NavigationRail`.

| Order | Route Constant | Thai Label (`th`) | English Label (`en`) | Test Tag | Purpose |
|---|---|---|---|---|---|
| 1 | `AppRoutes.MENU` (`"menu"`) | หน้าหลัก | Home | `nav_menu` | Player HUD, Active Unit, Daily Reward, Vertical Journey Path |
| 2 | `AppRoutes.COLLECTION` (`"collection"`) | คลังคำศัพท์ | Library | `nav_collection` | Vocabulary Explorer, Custom Decks, Favorites |
| 3 | `AppRoutes.PLAY_HUB` (`"play_hub"`) | เล่น | Play | `nav_play` | Mode Hub: Sound Academy (`แนะนำ`), Flashcards, Quiz, Pronunciation, SRS Review, Custom Play |
| 4 | `AppRoutes.PROGRESS` (`"progress"`) | ความคืบหน้า | Progress | `nav_progress` | Streaks, Weekly XP, 12 Monthly Badges, CEFR Mastery, Quests, Achievements |
| 5 | `AppRoutes.PROFILE` (`"profile"`) | โปรไฟล์ | Profile | `nav_profile` | Chicken Hero, Dressing Room, Shop, Levels, Missions, Updates, Credits, Assets, History, Settings |

## 3. Secondary / Sub-Screen Routes (Hide Bottom Nav, Support `BackHandler`)
- **Learning Flows:** `FLASHCARDS`, `QUIZ`, `PRONUNCIATION`, `REVIEW`, `CUSTOM_PLAY`, `SOUND_ACADEMY`, `SOUND_ACADEMY_MODULE/{moduleId}`, `SOUND_ACADEMY_LESSON/{lessonId}`
- **Profile & Customization Flows:** `WARDROBE` (Full-body Mascot Dressing Room), `SHOP` (Cosmetic Shop), `LEVELS`, `MISSIONS`, `UPDATES`, `AUDIO_CREDITS`, `ASSET_MANAGER`, `UPDATE_HISTORY`, `SETTINGS`

## 4. Deep-Linking Between Home Journey, Play Hub & Modes
- Clicking a Journey Node on `Home` opens its Node Detail sheet (`Vocabulary Intro`, `Flashcards`, `Quiz`, `Pronunciation`, `SRS Review`, `Boss Challenge`, or `Treasure Chest`), applies the node's CEFR level / focus filter into `MainViewModel`, and navigates straight to the target gameplay route with a `nodeId` parameter so completion updates both SRS/XP/Quests and `LearningJourneyNodeProgressEntity`.
- Clicking **Sound Academy** inside `Play` (`nav_play`) routes to `AppRoutes.SOUND_ACADEMY` without gating behind prior journey completion.
