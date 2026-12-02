# VOCABLOOM — Implementation Plan (`IMPLEMENTATION_PLAN.md`)

**Execution Strategy:** 7 incremental phases verifying asset integrity, database migration safety, UI polish, and full Robolectric/unit test pass at completion.

---

## Phase Breakdown

1. **Phase 1 — Codebase Audit (`PROJECT_AUDIT.md`)** [Completed]
   - Verified existing Room v5 schema, 4-tab navigation, theme mismatch, owl-vs-chicken manifest bug, local font bundle, and test contracts.
2. **Phase 2 — Full-System Specifications** [Completed]
   - Authored architectural, UI/UX, design system, color/theme, navigation, mascot/dressing room, asset pipeline, gamification, data model, implementation, and test plans in `/docs/`.
3. **Phase 3 — Warm Theme System, Unified `App*` Components, Chicken Adaptive Icon & Splash Screen**
   - Update `Color.kt`, `ClayTokens.kt`, `Theme.kt`, `Type.kt` with warm Chicken Light & warm non-inverted Dark tokens + `AppTheme` compatibility.
   - Build modular `ui/components/designsystem/App*.kt` unified component library.
   - Regenerate adaptive chicken launcher icon (`mipmap-anydpi-v26/` + `mipmap-*/ic_launcher*.png`) from `app_icon_3e5d2b8e.png` and fix `strings.xml` mascot `contentDescription`.
   - Implement `SplashScreen.kt` + `AppRoutes.SPLASH`.
4. **Phase 4 — Chicken Asset Extraction, `BOTTOM`/`FOOTWEAR` Slots & Dressing Room Upgrade**
   - Extract clean transparent RGBA base chicken parts & standalone clothing/accessory PNGs from `app_icon_3e5d2b8e.png` and the 3 clean item grids (never slicing composite screenshots).
   - Update `MascotModels.kt`, `EconomyAndCosmeticModels.kt`, `CharacterRig.kt`, `EquipmentCompatibilityService.kt`, `CosmeticLayerDrawers.kt`, `character_manifest.json`, `anchor_manifest.json`, `equipment_manifest.json`, and `cosmetic_catalog_1200.json`.
   - Enhance `MascotDressingRoomScreen` + `MascotDressingRoomComponents` with full-body stage, bottom/footwear categories, and `Locked`/`Available`/`Owned`/`Equipped` badges.
5. **Phase 5 — Room `MIGRATION_5_6`, Journey Nodes, Monthly Badges & Timezone Fixes**
   - Add `LearningJourneyNodeProgressEntity`, `MonthlyBadgeProgressEntity`, DAOs, `MIGRATION_5_6`, `RewardConfig.BANGKOK_ZONE` fixes across `ProgressScreen`/`RepositoryImpls`/`GameMenuComponents`, and `BackupJsonSerializer` extension.
6. **Phase 6 — 5-Tab Navigation (`Home`, `Library`, `Play`, `Progress`, `Profile`) & Screen Refactoring**
   - Build `PlayHubScreen.kt` (Sound Academy `"แนะนำ"`, Flashcards, Quiz, Pronunciation, SRS Review, Custom Play).
   - Refactor `GameMenuScreen.kt` into Duolingo-inspired Home with HUD + Course Banner + Vertical Winding Journey Path (`HomeJourneyPathComponents.kt`) + Node Detail Sheet + Daily Reward.
   - Add shared `LessonResultCard` and 12-Month Badge Grid on `ProgressScreen.kt`.
   - Maintain 100% `strings_th.json` & `strings_en.json` key parity with zero `"Supabase"` copy.
7. **Phase 7 — Verification, Testing & `CHANGELOG.md`**
   - Update affected tests for 5-tab nav & chicken mascot, add new tests for Journey Path, Monthly Badges, Play Hub, MIGRATION_5_6, and `BOTTOM`/`FOOTWEAR` wardrobe slots.
   - Run `compile_applet` and `gradle :app:testDebugUnitTest` until 100% green, then finalize `/docs/CHANGELOG.md`.
