# VOCABLOOM — Character Customization Specification (`CHARACTER_CUSTOMIZATION_SPEC.md`)

**Canonical Character ID:** `VOCABLOOM_MASCOT_001`  
**Canonical Species:** **VOCABLOOM Chibi Chicken** (`น้องไก่ VOCABLOOM` / `Vocabloom Chicken`) — strictly a chicken, never an owl.  
**Reference Base Asset:** `/public/assets/aistudio/app_icon_3e5d2b8e.png`

---

## 1. Layered Rig & Z-Order Stack
`CharacterLayerId` enforces deterministic front/back rendering across 19 ordered layers (`0..180`):
1. `0` — `GROUND_SHADOW`
2. `10` — `AURA_BACK`
3. `20` — `TRAIL_BACK`
4. `30` — `BACK_ACCESSORY` (`back_anchor` — backpacks, wing packs, baskets)
5. `40` — `WINGS_BASE` (`left_wing_anchor`, `right_wing_anchor` behind torso/arms)
6. `50` — `BODY_BASE` (`part_torso_head` + `part_feet`)
7. `60` — `BOTTOM_GARMENT` (`bottom_anchor` — shorts, trousers, overalls lower half)
8. `70` — `FOOTWEAR` (`footwear_anchor` — sneakers, boots, slippers)
9. `80` — `OUTFIT_BODY` (`body_anchor` — tops, hoodies, cloaks, overalls bib/straps)
10. `90` — `BODY_ACCESSORY` (`body_anchor` — sashes, aprons)
11. `100` — `ARMS_BASE` (foreground wing pose articulation)
12. `110` — `NECK_ACCESSORY` (`neck_anchor` — scarves, bowties, bells, necklaces, medals)
13. `120` — `HEAD_BASE` (`head` contour & blush)
14. `130` — `EYES_EYEBROWS_MOUTH` (blinking/happy/focused expression overlays)
15. `140` — `FACE_ACCESSORY` (`face_anchor` — round glasses, pixel shades, monocle)
16. `150` — `HEADWEAR` (`head_anchor` / `leaf_anchor` — crown leaf, hats, helmets)
17. `160` — `HANDHELD_OBJECT` (`left_hand_anchor`, `right_hand_anchor`)
18. `170` — `AURA_FRONT` (`aura_anchor`)
19. `180` — `PARTICLES_AND_EMOTES` (`emote_anchor`)

---

## 2. Equipment Slots & Compatibility Rules
- **Wearable Slots:** `OUTFIT`, `BOTTOM`, `FOOTWEAR`, `HEADWEAR`, `FACE`, `NECK`, `BACK`, `HANDHELD_LEFT`, `HANDHELD_RIGHT`, `AURA_TRAIL`, `COMPANION`, plus non-stage UI customization slots (`PROFILE_FRAME`, `PROFILE_BACKGROUND`, `FLASHCARD_THEME`, `LEARNING_SCENE`, `CORRECT_EFFECT`, `EMOTE_POSE`, `TITLE`, `SOUND_PACK`, `UI_THEME`).
- **Conflict Resolution (`EquipmentCompatibilityService`):**
  - Equipping a `FULL_BODY_SUIT` or `OVERALLS_FULL` (`cos_bottom_overalls_001` when worn as full overalls, or full hooded wizard robe) can optionally hide/unequip conflicting `OUTFIT`/`BOTTOM` items cleanly via compatibility tags.
  - Wearing `HEAVY_HELMET` hides fragile crown accessories (`leaf_anchor` sprout) to avoid clipping; lighter caps preserve compatible placement.
  - Every wearable slot supports independent **Equip**, **Unequip** (`Clear`), **Preview without Buying**, **Revert**, **Reset**, and **Randomize**.

## 3. Dressing Room UX (`MascotDressingRoomScreen`)
- Full-body chicken mascot standing centered in a themed **Dressing Room Backdrop** (`room_day.jpg` in Light, `room_night.jpg` in Dark) — **never** inside a cropped circular avatar frame.
- Interactive controls: Mirror Zoom (`1.0x` / `1.28x`), Tap-to-Animate (`19` poses), Filter by Ownership (`Owned` / `Try All`), Filter by Category (`All`, `Tops`, `Bottoms`, `Footwear`, `Headwear`, `Face`, `Neck`, `Back`, `Handheld`, `Effects`), Rarity filter, and explicit item state tags (`Locked`, `Available`, `Owned`, `Equipped`).
