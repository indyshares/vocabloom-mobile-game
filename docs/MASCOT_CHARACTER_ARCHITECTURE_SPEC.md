# VOCABLOOM — 2D Mascot Character System & Customization Architecture Specification

**Character ID:** `VOCABLOOM_MASCOT_001`  
**Target Version:** `2.3.0` (Architecture & Migration Plan over `2.2.0`)  
**Status:** Audit & Pre-Implementation Design Specification (Awaiting Implementation Approval)

---

## 0. Audit of Existing Mascot Artwork & Android Rendering Architecture

### 0.1 Existing Artwork Audit (`app/src/main/res/` & `app/src/main/assets/`)

| Asset Path | Format & Size | Visual Description | Production Status | Gaps / Limitations |
| :--- | :--- | :--- | :--- | :--- |
| `app/src/main/res/drawable/img_game_mascot.png` | 512×512 RGBA PNG | Warm amber-orange owl traveler with leaf sprout on crown, cream heart-shaped facial disc, winking right eye / open left eye, coral neck scarf, brown bedroll backpack, waving left wing, and orange feet in 3/4 view. | **Existing Approved Base Illustration (Single Baked Raster)** | Single flat raster image; scarf, backpack, eyes, and waving pose are baked into pixels. Cannot independently blink, swap outfits cleanly, animate wings/arms, or rotate to front/side/back views. |
| `app/src/main/res/drawable/ic_app_foreground.png` | 512×512 RGBA PNG | Adaptive launcher foreground matching `img_game_mascot.png`. | **Existing Production Launcher Icon** | Launcher icon only; not usable as a modular character rig. |
| `app/src/main/assets/source_game/cosmetics/asset_manifest.json` | JSON (1,200 entries) | Declares `external_image_path` (`source_game_cosmetics/images/...`) and `external_animation_path` (`.../animations/...`). | **Catalog Metadata Only (0 Binary Art Files Bundled)** | All 1,200 PNG/JSON sprite paths are missing from bundled assets; relies on `bundled_vector_fallback: true`. |
| `app/src/main/assets/source_game/cosmetics/cosmetic_catalog_1200.json` | JSON (1,200 items) | 12 categories × 100 items (generated via `scripts/generate_vocabloom_assets.py` using 10 themes × 10 concepts). | **Existing Procedural Placeholder Catalog** | Contains `COMPANION` (100 items) which conflicts with the "single mascot, no companion orb" rule; items lack `z_order`, `attachment_anchors`, `animation_compatibility`, and `license_metadata`. |

### 0.2 Existing Android Rendering & Code Architecture Audit

1. **`app/src/main/java/com/example/ui/components/VocabloomAnimatedMascot.kt` (405 lines)**
   - Renders `R.drawable.img_game_mascot` inside a `CircleShape` `Surface` with `ContentScale.Crop`.
   - Animation is limited to whole-surface transforms (`translationY` sine bob, `rotationZ` tilt, `scaleX/Y` spring bounce) plus a single translucent blink arc (`Offset(w * 0.50f, h * 0.34f)`).
   - **Hardcoded Fixed Screen Coordinates:** All cosmetics are drawn as generic Canvas primitives at fixed percentages (`w * 0.20f, h * 0.62f` collar arc for *every* outfit; `w * 0.33f, h * 0.16f` 5-point crown for *every* headwear; `w * 0.23f, h * 0.55f` single circle for *every* accessory).
   - **Missing Rig & Particle Pooling:** No bone/rig hierarchy, no calculated anchor coordinates, no Z-order occlusion solver, and per-frame allocations without pooled particle state.
2. **`app/src/main/java/com/example/ui/components/AchievementEmblem.kt`**
   - Defines `VocabloomMascotAvatar(...)` as a thin wrapper delegating to `VocabloomAnimatedMascot`. Used in `GameMenuScreen.kt` (line 168), `ProfileScreen.kt` (line 110), and `GameMenuComponents.kt` (line 420).
   - `WelcomeScreen.kt` (lines 93–110) still renders raw `R.drawable.img_game_mascot` directly instead of the unified `VocabloomMascot` renderer.
3. **`app/src/main/java/com/example/domain/model/EconomyAndCosmeticModels.kt`**
   - `EquipmentSlot` currently has 14 slots including `COMPANION`, `FLASHCARD_THEME`, `PROFILE_FRAME`, `CORRECT_EFFECT`, `WRONG_EFFECT`, `PROFILE_BACKGROUND`, `LEARNING_SCENE`, `SOUND_PACK`, `ACCESSORY_1`, `HEADWEAR`, `OUTFIT`, `EMOTE_POSE`, `AURA`, `TRAIL`.
   - Missing dedicated Mascot wearable slots: `face`, `neck`, `back`, `handheld`, `body_accessory`, `emote` (separate from `pose`), and still retains `COMPANION` which renders an unwanted mini-orb in `VocabloomAnimatedMascot.kt` (lines 344–367).
   - `MascotAnimationState` has 13 states; missing `LOOK_AROUND`, `WAVE`, `DANCE`, `RANK_UP`, `SURPRISED`, and lacks an explicit 7-tier priority/interruption queue (`RANK_UP > LEVEL_UP > ACHIEVEMENT > MISSION_COMPLETE > CORRECT/WRONG > CUSTOM_POSE > IDLE`).
4. **Learning Screens Integration Gap**
   - `FlashcardsScreen.kt`, `QuizScreen.kt`, `ReviewScreen.kt`, and `PronunciationScreen.kt` do not host `VocabloomAnimatedMascot` for live reactions (`CORRECT`, `WRONG`, `THINKING`, `READING`, `CELEBRATE`).
5. **Customization Screen Gap (`ShopAndMascotScreens.kt`)**
   - `CosmeticShopScreen` supports click-to-preview via `previewEquippedMap` (86.dp preview), while `InventoryAndMascotScreen` mutates DB equipped rows immediately on tap without staged **Preview -> Save Configuration / Restore Previous Configuration** controls, slot compatibility validation, or unified outfit + accessory previewing.

---

## 1. Character Design Specification (`VOCABLOOM_MASCOT_001`)

### 1.1 Identity & Personality
- **Character ID:** `VOCABLOOM_MASCOT_001`
- **Species / Archetype:** Plump Chibi Owl Scholar-Explorer (the single player character of VOCABLOOM — never duplicated as a separate avatar or companion).
- **Silhouette Signature:** Rounded pear-chibi torso (`width:height ≈ 1 : 1.08`), large rounded ear tufts, signature green sprout leaf (`#5F8D37`) centered slightly left on the crown, soft scalloped chest plumage, short expressive flipper-wings, and rounded two-toed feet.

### 1.2 Master Color Palette (Immutable Core Identity)
| Role | Hex | Usage |
| :--- | :--- | :--- |
| Primary Feather Hood / Wings | `#F59E3D` (highlight `#FFC56E`, shadow `#D67624`) | Crown, ear tufts, wing outer surface |
| Facial Disc & Belly Cream | `#FFF3E2` (belly shading `#F7DEC4`) | Heart-shaped face mask & chest tuft |
| Warm Lineart Outline | `#4A2312` | Consistent 2.5dp–3dp rounded outer contour |
| Sprout Leaf Crown | `#5F8D37` (highlight `#89BA52`) | Iconic VOCABLOOM bloom leaf |
| Beak Gold | `#FFB81C` (inner mouth `#EA5C2B`) | Small rounded triangular beak |
| Cheek Blush | `#FAD0C4` | Soft elliptical cheek accents |
| Default Starter Scarf | `#EE5A28` (shadow `#C73E14`) | Default `neck` equipment when uncustomized / starter |

### 1.3 Proportions & Multi-View Turnaround Specification
Reference design canvas: **`512 × 512` logical rig space** (origin `(0, 0)` top-left, `(0.5, 0.5)` normalized center, `(0.5, 0.88)` `ground_anchor`).

| Metric | Ratio to Character Height (`H = 1.0`) | Notes |
| :--- | :--- | :--- |
| Total Height (feet bottom to ear tuft tip, excl. leaf) | `1.00 H` (`400` logical units inside 512px safe box) | Leaves top `12%` & sides `15%` margin for tall hats, wings, handhelds, and aura. |
| Head Height / Torso Height | `0.54 H` / `0.36 H` / `0.10 H` (feet) | Chibi 1.5-head ratio for maximum readability at `56dp–180dp`. |
| Head Width / Torso Width | `0.58 H` / `0.54 H` | Rounded teardrop silhouette; outfits conform to torso curve without inflating past `0.64 H`. |

**Required Turnaround & Sheet Views (Design Blueprint):**
1. **Front View (`0°`):** Symmetrical heart-shaped facial disc, both eyes open (`0.38` / `0.62` X), centered beak (`0.50` X), wings relaxed at sides (`0.22` & `0.78` X), feet shoulder-width (`0.41` & `0.59` X). Primary view for `IDLE`, `BLINK`, `DANCE`, `LEVEL_UP`, `RANK_UP`, `SURPRISED`, `CUSTOM_POSE`.
2. **Three-Quarter View (`+25°` right-facing, matching `img_game_mascot.png`):** Matches the existing approved artwork orientation; ideal for `WAVE`, `READING`, `HAPPY`, `WALKING`, and Home/Profile hero presentation.
3. **Side View (`+90°` profile):** Shows ear tuft depth, beak projection, back-pack/cape attachment clearance (`back_anchor`), and wing arc for `WALKING` cycles.
4. **Back View (`180°`):** Smooth hooded plumage seam, tail feathers base, and unobstructed `back_anchor` / `body_anchor` alignment for wings, capes, quivers, and backpacks.
5. **Neutral Pose (`NEUTRAL_T_IDLE`):** Arms resting slightly outward at `18°` from torso, neutral smiling eyes, no active prop, used as the **canonical bind pose** for all anchor calibration and equipment authoring.

### 1.4 Expression Sheet (Modular Face Sub-Layers)
Rendered cleanly via swapped/animated `eyes`, `eyebrows`, `mouth`, and `cheek` sub-layers over the clean base facial disc:
- `EXPR_NEUTRAL`: Open glossy oval eyes with top-left catchlight (`#FFFFFF`), relaxed tiny curved smile/closed beak.
- `EXPR_BLINK`: Smooth downward crescent lids (`stroke 3.5u`, `#4A2312`) over `160ms` blink window.
- `EXPR_HAPPY` / `EXPR_CELEBRATE`: Upward joyful arcs (`^ ^`) or wink-smile (`> •`), open happy beak, heightened blush opacity.
- `EXPR_THINKING`: Pupils shifted upper-right (`+0.025 X, -0.02 Y`), left brow raised, right brow lowered, beak tilted.
- `EXPR_READING`: Pupils shifted down-center toward `left_hand_anchor` / `right_hand_anchor`, calm soft smile.
- `EXPR_SAD` / `EXPR_WRONG`: Slightly drooped outer brows (`±14°`), gentle worried frown, zero harsh/punishing distortions.
- `EXPR_SURPRISED`: Widened circular eye sclera + pinpoint pupils (`1.22x` eye scale), open `"o"` beak, raised leaf sprout.
- `EXPR_SLEEP`: Closed curved lids (`U U`), slow chest breathing, floating `"Z"` pooled particles.

---

## 2. 2D Character Art Architecture, Rig & Anchors

### 2.1 Modular Rig Hierarchy (Single Source of Truth for Anchor Calculation)
Instead of hardcoding screen coordinates inside Composable draw calls, a `CharacterRigSolver` computes a `RigTransformState` per frame from `(animationState, phase, progress, frameSize)` using a hierarchical bone tree:

```text
root_bone (origin: ground_anchor = (0.50w, 0.88h))
├── ground_shadow_node (scales inversely with jump_y)
├── aura_back_node (aura_anchor)
├── torso_bone (pivot: (0.50w, 0.68h); receives squash/stretch, breath, walk bob, tilt)
│   ├── back_bone (back_anchor: torso + (-0.06, -0.04) rotated by torso.rot)
│   ├── wings_left_bone & wings_right_bone (shoulder pivots)
│   ├── left_arm_bone -> left_hand_anchor (tip of left flipper-wing)
│   ├── right_arm_bone -> right_hand_anchor (tip of right flipper-wing)
│   ├── neck_bone -> neck_anchor (collar curve at torso/head junction)
│   ├── body_bone -> body_anchor (chest emblem / sash center)
│   ├── left_foot_bone & right_foot_bone (walk step cycle)
│   └── head_bone (pivot: neck_anchor + (0, -0.18h); independent head nod/tilt)
│       ├── head_anchor (crown base)
│       ├── forehead_anchor (brow / headband line)
│       ├── face_anchor (eye bridge / glasses / mask center)
│       └── leaf_sprout_bone (secondary spring lag from head_bone)
└── particles_vfx_node (foreground trail & burst pool)
```

Every `EquipmentAnchorId` resolves dynamically to `(worldOffset: Offset, rotationDeg: Float, scale: Float)` in `RigTransformState`. **During jumps, tilts, walks, and dances, all equipped cosmetics inherit their parent bone matrix and never detach.**

### 2.2 Logical Layering & Z-Order Stack (Back to Front)

| Z-Index | Logical Layer | Linked Slot / Source | Occlusion Rule |
| :---: | :--- | :--- | :--- |
| `0` | `GROUND_SHADOW` | Rig `ground_anchor` | Always beneath character |
| `10` | `AURA_BACK` | `aura` | Soft radial glow & behind-body rings |
| `20` | `TRAIL_BACK` | `trail` | Pooled movement-linked particles behind torso |
| `30` | `BACK_ACCESSORY` | `back` (capes, backpacks, quivers, tails) | Rendered behind torso & wings; hidden/clipped if `occludes_back` outfit sets cloak mode |
| `40` | `WINGS_BASE` | Character rig wings | Behind outfit sleeves unless outfit exposes wings |
| `50` | `BODY_BASE` | Clean unclad owl body base | Base silhouette |
| `60` | `OUTFIT_BODY` | `outfit` | Follows `body_anchor` & torso deform; clips cleanly to silhouette |
| `70` | `BODY_ACCESSORY` | `body_accessory` (belts, sashes, badges, shoulder pads) | Layered over `outfit` torso |
| `80` | `ARMS_BASE` | Rigged flipper-wings (with outfit sleeve cuffs) | Layered over torso sides |
| `90` | `NECK_ACCESSORY` | `neck` (scarves, collars, bowties, amulets) | Sits at `neck_anchor` over outfit collar |
| `100` | `HEAD_BASE` | Clean owl head & ear tufts | Attached to `head_bone` |
| `110` | `EYES_EYEBROWS_MOUTH` | Expression controller sub-layers | Driven by active `MascotAnimationState` |
| `120` | `FACE_ACCESSORY` | `face` (glasses, monocles, masks, cheek stickers) | Attached to `face_anchor`; optional eye-tint transparency |
| `130` | `HEADWEAR` | `headwear` (hats, crowns, helmets, headbands) | Attached to `head_anchor` / `forehead_anchor`; sets `occludes_leaf_sprout` or `compresses_ear_tufts` flag |
| `140` | `HANDHELD_OBJECT` | `handheld` | Attached to `right_hand_anchor` or `left_hand_anchor` (or dual-hand pose override) |
| `150` | `AURA_FRONT` | `aura` foreground glints | Lightweight additive sparkles |
| `160` | `PARTICLES_AND_EMOTES` | `emote` & pooled VFX bursts | Emote bubble / celebration confetti / level-up rays |

---

## 3. Equipment Slots & Compatibility Rules

### 3.1 Canonical 11 Slots (Single-Mascot Model)
1. `outfit` (1 active; starter default available; unequipping returns to neutral base plumage)
2. `headwear` (1 active; attached to `head_anchor` or `forehead_anchor`)
3. `face` (1 active; attached to `face_anchor`)
4. `neck` (1 active; attached to `neck_anchor`)
5. `back` (1 active; attached to `back_anchor`)
6. `handheld` (1 active; attached to `right_hand_anchor` or `left_hand_anchor`, checked for hand compatibility)
7. `body_accessory` (up to 1–2 non-conflicting sub-zones: `waist`/`chest_badge`/`shoulder`, enforced via `compatibility_tags`)
8. `aura` (1 active; attached to `aura_anchor`)
9. `trail` (1 active; attached to `ground_anchor` / `aura_anchor`)
10. `pose` (1 active persistent profile/idle pose from `pose_catalog`)
11. `emote` (1 active triggered reaction emote at a time; auto-expires cleanly)

> **Migration Rule for Existing `COMPANION` & UI Slots:**
> - **Eliminate `EquipmentSlot.COMPANION` and `CosmeticCategory.COMPANION` from character rendering.** The Mascot is the sole character; no second mini-pet orb is rendered.
> - Existing non-wearable UI customization themes (`FLASHCARD_THEME`, `PROFILE_FRAME`, `PROFILE_BACKGROUND`, `LEARNING_SCENE`, `CORRECT_EFFECT`, `WRONG_EFFECT`, `SOUND_PACK`) remain cleanly separated in a **UI & Scene Themes** domain (`UiThemeSlot`) rather than being conflated with Mascot Character equipment slots.

### 3.2 Compatibility, Conflict & Occlusion Rules (`cosmetic_compatibility.json`)
- **Mutual Exclusion Flags:**
  - Full-head helmets (`headwear_tag: FULL_HELMET`) automatically hide/conflict with `face` accessories marked `BULKY_MASK`, and set `hide_leaf_sprout = true`.
  - Winged/bulky capes (`outfit_tag: INTEGRATED_CAPE`) automatically prompt or auto-unequip conflicting `back` items tagged `CAPE` while still allowing small `BACKPACK` or `HALO_WING` if `compatible_with` permits.
  - Two-handed props (`hand_mode: BOTH_HANDS`, e.g., open heavy grimoire or telescope) lock single-hand secondary overrides and switch the arm rig to `DUAL_HOLD`.
- **Auto-Resolution Policy:** When equipping an item that conflicts with another occupied slot, the system validates via `EquipmentCompatibilityResolver`, cleanly unequips the conflicting item (never deletes ownership), and informs the user via subtle inline toast/feedback.

---

## 4. Mascot-Specific Cosmetic Catalog Schema (100 Outfits + 100 Accessories)

### 4.1 Outfits — Exactly 100 Entries (10 Categories × 10 Distinct Concepts)
| # | Category ID | Thai / English Label | Items | Example Distinct Concepts (No Theme-Swap Clones) |
| :---: | :--- | :--- | :---: | :--- |
| 1 | `ADVENTURE_EXPLORER` | ผจญภัยและนักสำรวจ / Adventure & Explorer | 10 | Trailblazer Poncho, Safari Khaki Vest, Mountaineer Parka, Pirate Captain Coat, Desert Nomad Tunic, Jungle Scout Uniform, Polar Fur Anorak, Deep-Sea Diver Suit, Canyon Ranger Jacket, Sky-Ship Aviator Suit |
| 2 | `FANTASY_MAGIC` | แฟนตาซีและเวทมนตร์ / Fantasy & Magic | 10 | Apprentice Starry Robe, Forest Druid Cloak, Arcane Enchanter Vestments, Potion Alchemist Apron, Moonlight Witch Cape, Runic Battlemage Coat, Fairy Blossom Tunic, Crystal Seer Mantle, Chrono-Mage Garb, Celestial Oracle Robe |
| 3 | `ROYAL_NOBLE` | ราชวงศ์และขุนนาง / Royal & Noble | 10 | Velvet Squire Tunic, Courtyard Herald Tabard, Royal Scholar Coat, Noble Waltz Tailcoat, Velvet Duchess Gown, Golden Paladin Surcoat, Imperial Admiral Coat, Crown Regent Mantle, Sovereign Velvet Cape, Diamond Monarch Regalia |
| 4 | `NATURE_ELEMENTAL` | ธรรมชาติและธาตุ / Nature & Elemental | 10 | Sprout Gardener Overalls, Moss Woodland Tunic, Raindrop Leaf Cape, Sunpetal Blossom Dress, Tidal Wave Kimono, Zephyr Cloud Robe, Amber Autumn Sweater, Frost Crystal Coat, Ember Flame Haori, Aurora Spirit Garment |
| 5 | `SPACE_GALAXY` | อวกาศและกาแล็กซี / Space & Galaxy | 10 | Cadet Flight Suit, Orbital EVA Spacesuit, Starlight Pilot Jacket, Nebula Explorer Suit, Lunar Rover Jumpsuit, Comet Racer Armor, Saturn Ring Mantle, Pulsar Tech-Robe, Black-Hole Void Cloak, Cosmic Guardian Exo-Suit |
| 6 | `SCIENCE_TECH` | วิทยาศาสตร์และเทคโนโลยี / Science & Technology | 10 | Junior Lab Coat, Steampunk Brass Vest, Robotics Tinkerer Apron, Cyber Neon Hoodie, Holo-Coder Jacket, Quantum Physicist Coat, Bio-Botanist Suit, Mecha Wing Frame, Nanotech Circuit Suit, Hologram Architect Vestments |
| 7 | `ACADEMIC_SCHOLAR` | วิชาการและบัณฑิต / Academic & Scholar | 10 | Prep Academy Blazer, Library Cardigan, Oxford Tweed Suit, Grammar Prefect Uniform, Debate Club Tailcoat, Classics Professor Robe, Calligraphy Kimono, Honor Roll Sweater-Vest, Valedictorian Gown, Dean's Ceremonial Robe |
| 8 | `SEASONAL_FESTIVAL` | เทศกาลและฤดูกาล / Seasonal & Festival | 10 | Songkran Floral Shirt, Loy Krathong Thai Silk, Cozy Winter Knit, Cherry Blossom Yukata, Lantern Festival Tangzhuang, Autumn Harvest Flannel, Pumpkin Trickster Cape, Snowman Pom-Pom Coat, New Year Sparkle Tux, Summer Beach Aloha |
| 9 | `MYTHICAL_LEGENDARY` | ตำนานและเทพนิยาย / Mythical & Legendary | 10 | Griffin Rider Armor, Phoenix Feather Mantle, Kitsune Shrine Robe, Valkyrie Winged Mail, Dragonscale Tunic, Pegasus Cloud Armor, Thunderbird Cloak, Unicorn Starlight Robe, Leviathan Tide Scale, Eternal Sun-Bird Regalia |
| 10 | `CREATIVE_SPECIAL` | สร้างสรรค์และพิเศษ / Creative & Special | 10 | Pastel Painter Smock, Lo-Fi Musician Hoodie, Pastry Chef Apron, Origami Paper Tunic, Clay Sculptor Overalls, Cozy Pajama Onesie, Retro Pixel Bomber, Tea-Ceremony Robe, Stained-Glass Cloak, Golden Director Suit |

### 4.2 Accessories — Exactly 100 Entries (7 Sub-Categories)
| # | Accessory Sub-Category | Slot | Count | Distinct Design Examples |
| :---: | :--- | :--- | :---: | :--- |
| 1 | Hats & Headwear | `headwear` | **20** | Explorer Pith Helmet, Pointed Wizard Hat, Royal Laurel Crown, Astro Dome Helmet, Mortarboard Cap, Sprout Flower Pin, Beret, Viking Horned Cap, Cat-Ear Headphones, Halo Ring, etc. |
| 2 | Face Accessories | `face` | **15** | Round Scholar Glasses, Brass Monocle, Cyber Visor, Star Cheek Stickers, Masquerade Half-Mask, Aviator Goggles, Reading Half-Frames, Leaf Bandage, Sun Shades, Monogram Wink Patch, etc. |
| 3 | Neck Accessories | `neck` | **15** | Starter Coral Scarf, Red Bowtie, Compass Pendant, Gold Medallion, Cozy Plaid Muffler, Silk Cravat, Flower Lei, Bell Collar, Emerald Brooch, Starlight Choker, etc. |
| 4 | Back Accessories | `back` | **15** | Adventurer Bedroll Pack, Fairy Gossamer Wings, Crimson Hero Cape, Rocket Jetpack, Book Satchel, Angel Feather Wings, Butterfly Wings, Scroll Quiver, Clockwork Key, Dragon Wings, etc. |
| 5 | Handheld Items | `handheld` | **15** | Open Dictionary Tome, Magic Wand, Brass Magnifying Glass, Feather Quill, Glowing Lantern, Trophy Cup, Telescope, Paint Palette, Wooden Staff, Paper Airplane, etc. |
| 6 | Body Accessories | `body_accessory` | **10** | Explorer Utility Belt, Honor Sash, Star Lapel Pin, Potion Bandolier, Shoulder Owl-Crest Pauldron, Ribbon Waistband, Pocket Watch Chain, Ribbon Bow, etc. |
| 7 | Special Accessories (Aura / Trail / Emote) | `aura` / `trail` / `emote` | **10** | 4 Auras (Golden Sparkles, Cherry Petals, Arcane Runes, Galaxy Orbit), 3 Trails (Rainbow Dust, Leaf Flutter, Pixel Stars), 3 Signature Emotes (Heart Bloom, Eurekha Bulb, Rainbow Fanfare) |

### 4.3 Canonical Equipment Item JSON Schema
```json
{
  "item_id": "outfit_adv_001",
  "name_th": "เสื้อคลุมนักสำรวจทางไกล",
  "name_en": "Trailblazer Explorer Poncho",
  "category": "ADVENTURE_EXPLORER",
  "slot": "outfit",
  "rarity": "COMMON",
  "price_coins": 0,
  "unlock_level": 1,
  "asset_references": {
    "layer_assets": [
      { "layer": "OUTFIT_BODY", "asset_id": "spr_outfit_adv_001_body", "path": "cosmetics/outfits/outfit_adv_001_body.png", "fallback_vector_id": "vec_outfit_adv_001" }
    ],
    "animation_asset_id": "anim_outfit_adv_001",
    "audio_asset_id": "ui_equip"
  },
  "preview_reference": {
    "icon_asset_id": "prev_outfit_adv_001",
    "path": "cosmetics/previews/outfit_adv_001.png",
    "accent_hex": "#EE5A28",
    "secondary_hex": "#FFE2D4"
  },
  "animation_compatibility": {
    "supported_states": ["IDLE", "BLINK", "LOOK_AROUND", "HAPPY", "SAD", "THINKING", "READING", "WALKING", "WAVE", "DANCE", "CELEBRATE", "LEVEL_UP", "RANK_UP", "SLEEP", "SURPRISED", "CUSTOM_POSE"],
    "uses_base_rig_fallback": true,
    "unique_frame_states": []
  },
  "z_order": 60,
  "attachment_anchors": ["body_anchor"],
  "compatibility": {
    "tags": ["LIGHT_PONCHO"],
    "incompatible_slots": [],
    "occludes_layers": []
  },
  "license_metadata": {
    "license_id": "VOCABLOOM-NC-1.0",
    "creator": "VOCABLOOM Art Pipeline",
    "verification_status": "VECTOR_FALLBACK_ACTIVE"
  }
}
```

---

## 5. Animation Architecture & Priority State Machine

### 5.1 Complete Animation State Set (16 Core + Reaction Triggers)
`IDLE`, `BLINK`, `LOOK_AROUND`, `HAPPY`, `SAD`, `THINKING`, `READING`, `WALKING`, `WAVE`, `DANCE`, `CELEBRATE`, `LEVEL_UP`, `RANK_UP`, `SLEEP`, `SURPRISED`, `CUSTOM_POSE` (plus domain aliases `CORRECT -> HAPPY+SPARK` and `WRONG -> SAD/ENCOURAGE` mapped cleanly in the controller).

### 5.2 7-Tier Priority Queue & Interruption Rules
1. `RANK_UP` (Priority 7 — non-interruptible for `2200ms`, clears lower queue)
2. `LEVEL_UP` (Priority 6 — non-interruptible for `1800ms`, interrupted only by `RANK_UP`)
3. `ACHIEVEMENT` (Priority 5 — `1600ms`, queued behind `RANK_UP`/`LEVEL_UP`)
4. `MISSION_COMPLETE` (Priority 4 — `1400ms`, queued behind 5–7)
5. `CORRECT` / `WRONG` (Priority 3 — `950ms`, interrupts `IDLE`/`CUSTOM_POSE`; queued if 4–7 active)
6. `CUSTOM_POSE` (Priority 2 — user-selected persistent pose on Profile/Wardrobe when idle)
7. `IDLE` (Priority 1 — baseline breathing loop + automatic `BLINK` every `3.2–4.8s` + occasional `LOOK_AROUND`)

**Smooth Recovery:** When a higher-priority finite animation completes, `MascotAnimationController` pops the next queued reaction (if within `2500ms` freshness window) or cross-blends (`220ms` spring lerp on bone transforms) back to `CUSTOM_POSE` or `IDLE`.

### 5.3 Outfit Compatibility & Fallback Honesty Rule
- Every outfit declares `supported_states` and `uses_base_rig_fallback`.
- Until bespoke sprite-sheet frames exist for a specific outfit/state, `OutfitRenderer` attaches the outfit's layered garment vectors/textures to `torso_bone`, `left_arm_bone`, and `right_arm_bone` so it bends, breathes, and tilts with the base rig—and `animation_manifest.json` explicitly flags `"uses_base_rig_fallback": true` without claiming bespoke frame-by-frame artwork exists.

### 5.4 Synchronized Accessory Animation & Particle Object Pool
- **Synchronized Motion:** Every accessory evaluates its local secondary oscillation (`hat_bob`, `cape_sway`, `wing_flap`, `glasses_glint`, `book_page_turn`) *in the local coordinate space of its parent anchor* (`head_anchor`, `back_anchor`, `face_anchor`, `right_hand_anchor`) so it moves seamlessly with the body during every animation.
- **Particle Object Pool:** Fixed-capacity ring buffer (`MAX_PARTICLES = 24` in `NORMAL`, `10` in `LOW`, `0` in `REDUCE_MOTION`) pre-allocated once per `MascotStage` instance to eliminate GC churn on low-end devices.

---

## 6. Asset Pipeline & Production Report Specification

### 6.1 Five Required Manifests (to be stored in `app/src/main/assets/source_game/character/`)
1. `character_manifest.json` — defines `VOCABLOOM_MASCOT_001`, dimensions, palette, base layers, view list, and production status per view.
2. `anchor_manifest.json` — defines the 10 rig anchors (`head_anchor`, `forehead_anchor`, `face_anchor`, `neck_anchor`, `body_anchor`, `back_anchor`, `left_hand_anchor`, `right_hand_anchor`, `aura_anchor`, `ground_anchor`), parent bones, normalized bind-pose coordinates, and safe-zone bounds.
3. `equipment_manifest.json` — indexes the 100 Outfits + 100 Accessories with asset paths, fallback vector/shader IDs, Z-order, and missing-asset detection status.
4. `animation_manifest.json` — defines the 16 states, durations, looping flags, bone keyframe tracks, priority tier, and `uses_base_rig_fallback` metadata.
5. `cosmetic_compatibility.json` — defines slot rules, mutually exclusive tags, occlusion flags (`hide_leaf_sprout`, `occludes_back`, `dual_hand_lock`), and fallback auto-unequip rules.

### 6.2 Missing-Asset Detection & Asset Production Report
`MascotAssetRegistry` scans bundled assets + installed `source_game` directories at startup/diagnostics refresh and classifies every declared asset into 4 strict buckets (exposed in `AssetManagerScreen` and exported as a report):
1. **Existing Production Assets:** `img_game_mascot.png` (512×512 baked 3/4 mascot), `ic_app_foreground.png` (512×512 launcher icon), 29 CC0 SFX/ambient WAVs, 4 CC BY 4.0 OGG BGM tracks.
2. **Newly Created Production Assets:** Procedural vector/rigged base parts & verified UI assets created during implementation (explicitly tagged as procedural vector if not studio hand-drawn PNGs).
3. **Development Placeholders:** Procedural layered Vector/Canvas garments & accessories used while studio sprite sheets are pending.
4. **Missing Assets:** Studio multi-view PNG sheets (`front`, `side`, `back`, `neutral`), studio expression sprite sheets, and external high-res PNG/JSON cosmetic sprite packs not yet published to `source_game_cosmetics`.

---

## 7. Customization Screen, Progression Integration, Performance & Testing Plan

### 7.1 Dedicated Mascot Customization Experience
- Large central interactive `VocabloomAnimatedMascot` stage (`180dp–220dp`) with live pose switcher, tap-to-react, **Preview Mode** (try unowned items without granting ownership), **Draft Loadout Buffer** (`Save Configuration`, `Restore Previous`, `Reset Appearance`), **Transaction-Safe Purchase Dialog**, and slot/category tabs covering the 100 Outfits + 100 Accessories.

### 7.2 Real Progression & Context Reactions
- Connects `GamificationRepository`, `EconomyAndCosmeticRepository`, and learning ViewModels (`StudyViewModel`, `QuizViewModel`) to `MascotReactionBus` so **only verified app events** trigger reactions:
  - Flashcard learned -> `HAPPY` + spark; Quiz/Pronunciation correct -> `CORRECT`; wrong -> `WRONG` (gentle); SRS session complete -> `CELEBRATE`; Daily first login -> `WAVE`; Mission complete -> `MISSION_COMPLETE`; Achievement -> `ACHIEVEMENT`; Level up -> `LEVEL_UP`; Rank up -> `RANK_UP`.

### 7.3 Low-End Performance Guardrails
- On-demand bitmap/vector decoding with `LruCache`, zero simultaneous preload of all 200 cosmetic sprites, lifecycle-aware ticker pause (`onStop` / offscreen), `MotionQuality.LOW` (reduced particles & simplified interpolation), `MotionQuality.REDUCE_MOTION` (static pose snap, zero particles/bobbing), zero real-time 3D or expensive `RenderEffect` blur.

### 7.4 Automated Verification Coverage
Unit + Robolectric + Compose UI tests covering all 16 items in Section 13: character loading, slot compatibility, rig-calculated anchor positioning across animation phases (asserting zero equipment detachment), Z-order & occlusion sorting, state transition & 7-tier priority interruption, outfit fallback metadata, accessory sync, preview-without-ownership, transaction-safe purchase, save & restore loadout, offline persistence, `REDUCE_MOTION` & `LOW` effects, pooled particle memory bounds, and compact `320dp`/`360dp` small-screen layout verification.
