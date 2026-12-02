# VOCABLOOM Equipment System & Compatibility Specification

## 1. Equipment Slots (11 Mascot Wearable + 7 UI/Scene Slots)
Defined in `EquipmentSlot` (`EconomyAndCosmeticModels.kt`) and `equipment_manifest.json`:

### Mascot Wearable Slots (`isMascotWearable = true`)
1. `OUTFIT` (`zOrder = 60`, `body_anchor`) — 100 items in catalog
2. `HEADWEAR` (`zOrder = 130`, `head_anchor`)
3. `FACE` (`zOrder = 120`, `face_anchor`)
4. `NECK` (`zOrder = 90`, `neck_anchor`)
5. `BACK` (`zOrder = 30`, `back_anchor`)
6. `HANDHELD` (`zOrder = 140`, `right_hand_anchor` or `body_anchor` if `BOTH_HANDS`)
7. `BODY_ACCESSORY` (`zOrder = 70`, `body_anchor`)
8. `AURA` (`zOrder = 10`, `aura_anchor`)
9. `TRAIL` (`zOrder = 20`, `ground_anchor`)
10. `EMOTE_POSE` (sets active Mascot Studio pose)
11. `EMOTE` (`zOrder = 160`, `emote_anchor`)

*(Plus 7 UI/Scene theme slots: `FLASHCARD_THEME`, `PROFILE_FRAME`, `CORRECT_EFFECT`, `WRONG_EFFECT`, `PROFILE_BACKGROUND`, `LEARNING_SCENE`, `SOUND_PACK` — totaling 1,000 items. Total catalog = 1,200 items, zero `COMPANION` slots.)*

## 2. Deterministic Z-Order Stack (`CharacterLayerId`)
1. `GROUND_SHADOW` (`0`)
2. `AURA_BACK` (`10`)
3. `TRAIL_BACK` (`20`)
4. `BACK_ACCESSORY` (`30`)
5. `BODY_BASE` (`50`) — `base_clean.png` + crown `part_leaf.png` (unless occluded) + expression overlay
6. `OUTFIT_BODY` (`60`)
7. `BODY_ACCESSORY` (`70`)
8. `NECK_ACCESSORY` (`90`)
9. `FACE_ACCESSORY` (`120`)
10. `HEADWEAR` (`130`)
11. `HANDHELD_OBJECT` (`140`)
12. `PARTICLES_AND_EMOTES` (`160`)

## 3. Compatibility & Occlusion Rules (`EquipmentCompatibilityService.kt`)
Defined in `compatibility_manifest.json` and enforced atomically in Room transactions:
- **`FULL_HELMET` vs `BULKY_MASK`/`VISOR`**: Equipping a full helmet automatically unequips conflicting visor/bulky masks (and vice versa), returning a localized message without revoking ownership.
- **`INTEGRATED_CAPE` vs `CAPE`**: Equipping an outfit with an integrated cape automatically unequips a separate back cape (and vice versa).
- **Crown Leaf Occlusion (`shouldHideLeafSprout`)**: Headwear tagged `FULL_HELMET` or `COVERS_CROWN` hides the owl's crown sprout leaf so it does not poke awkwardly through helmets/hoods.
- **Dual-Hand Mode (`isDualHandMode`)**: Handheld props tagged `BOTH_HANDS` center onto `BODY_ANCHOR` instead of `RIGHT_HAND_ANCHOR`.
