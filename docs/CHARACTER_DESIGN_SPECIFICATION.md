# VOCABLOOM Character Design Specification (`VOCABLOOM_MASCOT_001`)

## 1. Canonical Reference
- **Source Reference**: `design/reference/mascot/original_mascot.png` (and `app/src/main/assets/source_game/character/base/original_mascot_rgba.png`).
- **Character Identity**: Round dimensional owl scholar/explorer with soft 3D-shaded 2D illustration rendering, clean warm brown outlines (`#3E2414`), friendly winking left eye + large expressive dark-brown right eye, cream heart-shaped facial mask, small golden-orange beak, compact wings, orange webbed feet, and signature green sprout leaf on the crown.

## 2. Palette & Proportions
- **Primary Body Plumage**: `#F58E3D` -> `#E67322` warm gradient
- **Cream Face Mask**: `#FFF4E6` with soft peach cheek blush `#F7C6B6`
- **Outline & Eyes**: `#422618`
- **Crown Sprout Leaf**: `#5D8E3E` / `#85B454`
- **Starter Scarf (`acc_neck_001`)**: `#D94F28` coral-terracotta
- **Starter Explorer Backpack (`acc_back_001`)**: `#7B4629` leather pack with `#C8662E` top bedroll
- **Logical Canvas**: `512 x 512` (`CharacterIdentity.LOGICAL_CANVAS_SIZE`)
  - Crown leaf zone: `y = 0.06..0.18`
  - Head & facial mask: `y = 0.17..0.55`
  - Torso & wings: `y = 0.50..0.86`
  - Feet & ground contact: `y = 0.85..0.96`

## 3. Turnaround & Modular Base Assets
All turnaround views and base parts are present in `app/src/main/assets/source_game/character/base/`:
- `original_mascot_rgba.png` (`512x512` sRGBA) — canonical mascot reference
- `base_clean.png` (`512x512` sRGBA) — clean owl without scarf/backpack for layered dressing
- `view_three_quarter.png` (`512x512` sRGBA) — three-quarter turnaround view
- `view_side.png` (`512x512` sRGBA) — side profile turnaround view
- `view_back.png` (`512x512` sRGBA) — rear view showing backpack placement
- `part_left_wing.png`, `part_right_wing.png`, `part_feet.png`, `part_leaf.png`, `part_eyes_blink.png` (`256x256` sRGBA)

## 4. Attachment Anchors (Normalized `0.0..1.0` Space)
Defined in `app/src/main/assets/source_game/character/anchor_manifest.json`:
1. `ground_anchor` `(0.50, 0.89)` — `root_bone`
2. `aura_anchor` `(0.50, 0.54)` — `root_bone`
3. `back_anchor` `(0.30, 0.57)` — `torso_bone`
4. `body_anchor` `(0.50, 0.67)` — `torso_bone`
5. `neck_anchor` `(0.51, 0.56)` — `neck_bone`
6. `left_wing_anchor` `(0.25, 0.65)` — `left_arm_bone`
7. `right_wing_anchor` `(0.76, 0.63)` — `right_arm_bone`
8. `left_hand_anchor` `(0.21, 0.68)` — `left_arm_bone`
9. `right_hand_anchor` `(0.78, 0.64)` — `right_arm_bone`
10. `face_anchor` `(0.52, 0.40)` — `head_bone`
11. `forehead_anchor` `(0.51, 0.27)` — `head_bone`
12. `head_anchor` `(0.50, 0.17)` — `head_bone`
13. `leaf_anchor` `(0.45, 0.13)` — `leaf_sprout_bone`
14. `emote_anchor` `(0.79, 0.18)` — `head_bone`
