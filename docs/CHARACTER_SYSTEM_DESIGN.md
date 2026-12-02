# VOCABLOOM 2D Mascot Character System Design (`VOCABLOOM_MASCOT_001`)

## 1. Architectural Decision & Single-Mascot Rule
- **Character Identity**: `VOCABLOOM_MASCOT_001` (canonical round orange owl companion & player persona).
- **Single Character Principle**: The Mascot *is* the player's character. There is no second Player Avatar and no separate `COMPANION` mini-orb.
- **Legacy Migration**: Stored user loadouts or JSON backups containing legacy `"ACCESSORY_1"` map cleanly to `BODY_ACCESSORY`, `"POSE"` maps to `EMOTE_POSE`, and `"COMPANION"` is ignored cleanly by `EquipmentSlot.fromRawOrNull(...)` and `BackupJsonSerializer`.

## 2. System Layers
1. **Domain Layer (`domain/model/` & `domain/logic/`)**:
   - `MascotModels.kt`: Canonical `CharacterIdentity`, 14 `CharacterAnchorId` attachment points, 17 `CharacterLayerId` Z-orders (`0..160`), `RigTransformState`, `SpriteSheetSpec`, `MascotStateSpec`, `EquipConflictResolution`, `CharacterLoadoutSnapshot`, `MascotReactionEvent`, `MascotAssetAuditSummary`.
   - `CharacterRig.kt`: Hierarchical bone-to-anchor solver (`torso_bone`, `neck_bone`, `head_bone`, `left_arm_bone`, `right_arm_bone`, `leaf_sprout_bone`, `root_bone`) calculating rotated, scaled, and breathing/jumping anchor coordinates dynamically from canvas dimensions.
   - `EquipmentCompatibilityService.kt`: Enforces mutual-exclusion rules (`FULL_HELMET` vs `BULKY_MASK`/`VISOR`, `INTEGRATED_CAPE` vs `CAPE`), crown-leaf occlusion (`COVERS_CROWN`/`FULL_HELMET`), dual-hand prop mode (`BOTH_HANDS`), and deterministic Z-order render stack generation (`buildSortedRenderStack`).
   - `CharacterAnimationEngine.kt`: 7-tier priority queue (`RANK_UP > LEVEL_UP > CELEBRATE > REACTION > CUSTOM_POSE > IDLE`), `MascotReactionBus` shared flow, `PooledParticleRingBuffer` (zero-GC pre-allocated particle slots capped at 24/10/0 by `MotionQuality`), and sprite-sheet cell resolver.
2. **Data & Caching Layer (`data/mascot/` & `data/repository/`)**:
   - `CharacterAssetCache.kt`: Memory-bounded `LruCache<String, Bitmap>` (`maxMemory / 16`, 4 MB–16 MB) + `LruCache<String, ImageBitmap>` (64 entries). Checks installed Source Game modules (`filesDir/source_game/<module>/active/...`) before falling back to bundled offline `assets/source_game/...`.
   - `CharacterAssetRepository.kt`: Parses the 5 character manifests (`character_manifest.json`, `anchor_manifest.json`, `animation_manifest.json`, `equipment_manifest.json`, `compatibility_manifest.json`) and computes `MascotAssetAuditSummary`.
   - `EconomyAndCosmeticRepository.kt`: Loads `cosmetic_catalog_1200.json` via streaming `JsonReader`, equips starter coral scarf (`acc_neck_001`) + brown explorer backpack (`acc_back_001`) by default, and provides `equipCosmeticWithResolution`, `saveLoadoutSnapshot`, and `restoreLoadoutSnapshot`.
3. **UI Rendering & Studio (`ui/components/` & `ui/screens/`)**:
   - `VocabloomAnimatedMascot.kt` & `CosmeticLayerDrawers.kt`: Dual-mode fidelity renderer combining packed multi-frame 4x3 sprite sheets (`anim_idle_4x3.png`, `anim_reactions_4x3.png`) for the canonical starter owl with modular `base_clean.png` + rig-anchored PNG/stylized-vector cosmetic layering when customized.
   - `ShopAndMascotScreens.kt`: `InventoryAndMascotScreen` (Mascot Customization Studio with unowned live Try-On preview, Save Look, Restore Previous, Reset, Randomize, Buy from Preview, and all 19 animation poses) and `CosmeticShopScreen` (PNG thumbnails & honest `HD PNG` / `Vector Style` / `UI Theme` badges).
   - Live Learning Screen Buddies: `FlashcardsScreen`, `QuizScreen`, `ReviewScreen`, `PronunciationScreen`, `WelcomeScreen`, `GameMenuScreen`, and `ProfileScreen` share the live customized mascot reacting to verified learning and progression milestones via `MascotReactionBus`.
