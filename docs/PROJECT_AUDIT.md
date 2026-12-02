# VOCABLOOM — Project Audit (`PROJECT_AUDIT.md`)

**Target Codebase:** VOCABLOOM Android (`com.aistudio.englishflashcard.kxmpzq`, `namespace = "com.example"`, `versionName = "2.2.0"`, `versionCode = 3`)  
**Audit Date:** 2026-12-01  
**Scope:** Full-system audit prior to UI/UX, Navigation, Design System, Chicken Mascot & Dressing Room, Gamification, and Room Schema refactoring.

---

## 1. Current Project Structure & Stack
- **Language & UI:** Kotlin 2.x + Jetpack Compose Material 3 (`androidx.compose.material3`), Edge-to-Edge (`enableEdgeToEdge()`), adaptive layout (`BoxWithConstraints` switching between `NavigationBar` and `NavigationRail` at `680.dp`).
- **Persistence:** Room `2.7.0` (`AppDatabase` currently at `version = 5`, migrations `1->2`, `2->3`, `3->4`, `4->5`, 28 entities, zero destructive fallbacks) + Jetpack DataStore Preferences (`SettingsDataStore`) + manual JSON Backup/Restore (`BackupJsonSerializer` v1/v2).
- **Content & Audio:** Offline starter dataset + live Supabase vocabulary dataset sync (`DatasetRepositoryImpl` + `SourceGamePackageManager`), Vosk Offline STT + Android STT (`OpenSourceSpeechRecognizer`), Android TTS (`PronunciationPlayer`), and coordinated `GameAudioManager` (`AudioManager` focus + `SoundPool` + `MediaPlayer` BGM/Ambient + CC0 `.wav` bank).
- **Graphics & Performance:** Centralized `GraphicsCapabilityService` (`HIGH` / `BALANCED` / `COMPATIBILITY` profiles, Adreno/Mali/PowerVR compatibility), draw-phase `State<Float>` mascot animation (`VocabloomAnimatedMascot`), and `CharacterAssetCache` target-dimension downsampling + `onTrimMemory`.
- **Fonts:** Local `.ttf` files already bundled in `app/src/main/res/font/` (`fredoka.ttf`, `nunito.ttf`, `jetbrains_mono.ttf`, `dejavu_sans_ipa.ttf`, `dejavu_sans_ipa_bold.ttf`).
- **Existing Test Suite:** 12 unit & Robolectric test suites under `app/src/test/java/com/example/` covering Database/Backup, Mascot Character System, Clay Theme/Layout, GPU Compatibility, Sound Academy, Phonetics, SRS/Gamification, Vocabulary/Custom Play, Localization (`strings_en.json` & `strings_th.json`), and v2.2.0 Audio/Economy.

---

## 2. Critical Findings & Gaps

### 2.1 Navigation & Home / Play Hub Architecture Gap
- **Current state:** `AppNavHost.kt` defines only **4 bottom tabs** (`MENU`, `COLLECTION`, `PROGRESS`, `PROFILE`), and `GameMenuScreen.kt` mixes Player HUD, Continue Card, Daily Reward, Missions, Sound Academy (`แนะนำ`), 2x2 Modes, Custom Play, Horizontal Journey Realms, and Achievements all into one crowded vertical scroll.
- **Target requirement:** Evolve into a clean **5-tab bottom navigation**:
  1. `Home` (`หน้าหลัก` / `Home`) — Player header + Active Unit/Course card + Interactive Vertical Winding Learning Journey Path with Mascot companion & Treasure Chests.
  2. `Library` (`คลังคำศัพท์` / `Library`) — Word search, filterable vocabulary cards with UK/US audio & POS/CEFR pills, Custom Decks & Favorites.
  3. `Play` (`เล่น` / `Play`) — Dedicated Learning Mode Hub showcasing **Sound Academy** with prominent `"แนะนำ"` badge + Flashcards + Quiz + Pronunciation Studio + SRS Review + Custom Play.
  4. `Progress` (`ความคืบหน้า` / `Progress`) — Streak calendar, Weekly XP chart, **12 Monthly Badges (Jan–Dec)**, CEFR mastery breakdown, Daily Quests, and 1,162+ Achievements explorer.
  5. `Profile` (`โปรไฟล์` / `Profile`) — Chicken Mascot hero stage, Wardrobe/Dressing Room, Cosmetic Shop, Levels 1–100, Missions & Reward Ledger, Updates, Audio Credits, Asset Manager, Update History, Settings.

### 2.2 Mascot Species Mismatch (Owl Copy vs. Canonical Chicken)
- **Critical defect found during audit:**
  - `app/src/main/assets/source_game/character/character_manifest.json` identifies the character as `"name_th": "น้องนกฮูก VOCABLOOM"`, `"name_en": "Vocabloom Owl"`, `"species": "Chibi Owl Scholar-Explorer"`, and `base_clean` / `part_torso_head` descriptions refer to `"owl"`.
  - `app/src/main/res/values/strings.xml` line 13 declares `cd_mascot = "Friendly owl study mascot"`.
  - `EconomyAndCosmeticRepository.kt` line 259 comments `"Starter owl"`.
- **Target truth:** The canonical VOCABLOOM mascot is the **orange & cream chicken** (`app_icon_3e5d2b8e.png`), NOT an owl. All manifests, sprites, launcher icons, and strings must consistently represent the chicken mascot while preserving `VOCABLOOM_MASCOT_001` ID continuity.

### 2.3 Brand Color & Theme Mismatch
- **Current state:**
  - Light palette (`Color.kt` / `ClayTokens.kt`) uses cool oatmeal `#E9E4DA` / `#F26B3A` and crisp slate text `#1A1A2E`.
  - Dark palette uses cool midnight navy `#0B1020` / `#151E30`.
- **Target requirement:** Unified **Warm Chicken-Inspired Dual Palette**:
  - Light: `#FFF8EF` background, `#FFF1DF` secondary, `#FFFFFF` surface, `#FFFCF6` elevated, `#F5A044` primary, `#D97736` pressed, `#FFE0B2` soft, `#49372F` primary text, `#8D776B` secondary text, `#F0E1D3` border.
  - Dark: Warm plum-charcoal `#29232A` background, `#312832` secondary, `#39313A` surface, `#453A42` secondary surface, `#4E424A` elevated, `#FFF4E8` primary text, `#D1BEB4` secondary text, `#544650` border — maintaining WCAG contrast without pure `#000000` inversion.

### 2.4 Design System & Screen Fragmentation
- Screens currently mix raw Material 3 composables with `Clay*` components without a unified `AppTheme` / `App*` design system facade, and there is no dedicated branded `SplashScreen` during Room/Dataset/Mascot initialization (currently a raw `CircularProgressIndicator` in `AppNavHost.kt`), nor a shared structured **Lesson Result Screen** across modes.

### 2.5 Character Wardrobe & Asset Gaps
- `EquipmentSlot` currently has 18 slots (`OUTFIT`, `HEADWEAR`, `FACE`, `NECK`, `BACK`, `HANDHELD_LEFT`, `HANDHELD_RIGHT`, etc.) but lacks explicit **`BOTTOM`** and **`FOOTWEAR`** garment/shoe slots and `BOTTOM_ANCHOR` / `FOOTWEAR_ANCHOR` in `anchor_manifest.json` & `CharacterRig`.
- Standalone item artwork supplied in `/public/assets/aistudio/`:
  - `app_icon_3e5d2b8e.png` — Clean base chicken (no clothes/accessories).
  - `__________________________-6_e371b910.png` — 5 standalone items (Aviator Cap, Red Scarf, Blue Overalls, Red Sneakers, Brown Backpack).
  - `___________________________________-1_af37a496.png` & `_________________________-4_714a6fec.png` — Standalone accessory & clothing sprite sheets covering Headwear, Glasses, Scarves/Neckwear, Tops/Outfits, Bottoms, Footwear, Backpacks, and Layer Order diagram.
  - `..._7`, `..._2`, `..._5`, `..._3`, `..._8` — Composite dressed chicken references only (must NEVER be sliced for standalone equipment).

### 2.6 Timezone & Monthly Gamification Gaps
- `ProgressScreen.kt` (line 196) and `RepositoryImpls.kt` (line 543) and `GameMenuComponents.kt` (line 313) call `LocalDate.now()` using the system default timezone instead of `RewardConfig.BANGKOK_ZONE` (`Asia/Bangkok`), creating potential off-by-one-day streak/calendar discrepancies.
- No **12 Monthly Badges (Jan–Dec)** or **Journey Node Persistence** exists yet in Room (`AppDatabase` v5 -> requires additive `MIGRATION_5_6`) or `BackupJsonSerializer`.

### 2.7 Launcher Icon & Copy Hygiene
- Current launcher icons in `mipmap-*` must be regenerated as a true adaptive **chicken** launcher icon per `app-icon-generation` rules (`app_icon_3e5d2b8e.png` centered inside 66dp/108dp safe zone on warm brand fill).
- All user-facing i18n strings (`strings_en.json` & `strings_th.json`) must maintain 100% key parity and contain zero internal backend vendor names (`"Supabase"` forbidden in UI strings, enforced by `LocalizationTest`).
