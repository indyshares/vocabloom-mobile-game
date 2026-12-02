# VOCABLOOM — Test Plan (`TEST_PLAN.md`)

**Verification Commands:**
- Build & Compilation: `compile_applet`
- Full JVM + Robolectric Suite: `gradle :app:testDebugUnitTest`

---

## 1. Automated Test Coverage Matrix

| Suite | Focus & Assertions |
|---|---|
| `DatabaseAndBackupRobolectricTest` | Room `MIGRATION_1_2`..`MIGRATION_5_6` schema survival, `LearningJourneyNodeProgressEntity` & `MonthlyBadgeProgressEntity` persistence, Backup v1 & v2 export/import backwards compatibility. |
| `MascotCharacterSystemTest` | Canonical character `VOCABLOOM_MASCOT_001` species verified as **Chicken** (zero `"Owl"` / `"นกฮูก"` labels), 16 `CharacterAnchorId` bind poses (incl. `BOTTOM_ANCHOR`, `FOOTWEAR_ANCHOR`), z-order stack sorting, `PRODUCTION_READY` RGBA PNG (`colorType=6`) check on all base & extracted wearable sprites, `EquipmentCompatibilityService` equip/unequip/conflict resolution. |
| `ClayThemeAndLayoutTest` | Warm Light (`#FFF8EF` / `#F5A044`) & Dark (`#29232A` / `#39313A`) theme tokens, Welcome onboarding flow, 5-tab navigation (`nav_menu`, `nav_collection`, `nav_play`, `nav_progress`, `nav_profile`), `PlayHubScreen` modes + `"แนะนำ"` badge, and Profile/Settings theme switching. |
| `HomeJourneyAndPlayHubTest` (New) | Home vertical journey path rendering, unit header card, tapping node opens Node Detail Sheet, launching a journey node mode & completing updates node state + XP/Coins, Treasure Chest claim idempotency, Play Hub launches Sound Academy / Flashcards / Quiz / Pronunciation / SRS Review. |
| `SrsAndGamificationTest` | SM-2 SRS interval scheduling, Bangkok timezone streak rollovers, Level 1–100 progression, 12 Monthly Badges progression & unlock state. |
| `LocalizationTest` | Strict 100% key equality between `strings_th.json` and `strings_en.json`, zero blank strings, Thai default locale, zero `"Supabase"` occurrences. |
| `GpuCompatibilityAndGraphicsTest` | Adreno/Mali/PowerVR profile selection, honest `UNVERIFIED` PowerVR state on host JVM, `CharacterAssetCache` RGBA + trim-memory eviction, zero-PII diagnostics export. |
| `V220AudioSourceAndEconomyTest` | Profile hub navigation cards, Updates status card preservation, Audio Mixer settings, Coin spend & Wardrobe purchase/equip persistence. |
| `SoundAcademyTest` & `PhoneticPronunciationScorerTest` & `VocabularyAndCustomPlayTest` | Sound Academy 8 modules & exercises, pronunciation scoring, and custom play filtering. |

## 2. Manual / Streaming Emulator Verification Checklist
1. Cold start displays Chicken Splash Screen -> Welcome (first launch) or Home Journey Path.
2. Home 5-tab bar adapts to `NavigationRail` at tablet width (`>= 680.dp`).
3. Flashcard 4-way swipes + `TH` pill + `"แปลไทย:"` work unchanged.
4. Dressing Room renders full-body chicken with equip/unequip across tops, bottoms, shoes, hats, glasses, scarves, backpacks in both Light and Dark themes.
