# Base Character Specification (`VOCABLOOM_MASCOT_001`)

## Modular Base Assets (`app/src/main/assets/source_game/character/base/`)
All base PNGs are `512x512` PNG32 RGBA (`colorType=6`) with verified transparency:
- `base_clean.png` — Equipment-free front/three-quarter canonical clean reference & fallback.
- `part_torso_head.png` — Warm orange/amber body, scalloped cream belly, cream heart-shaped facial disc, dark brown eyes, golden-orange beak, rosy cheeks.
- `part_left_wing.png` — Articulated left wing layer rotating around `(0.340, 0.620)`.
- `part_right_wing.png` — Articulated right wing layer rotating around `(0.675, 0.600)`.
- `part_feet.png` — Independent left/right feet layer responding to walking/jumping/dance offsets.
- `part_eyes_blink.png` — Clean blink crescent overlay aligned with `#FCF0E3` cream face fill and `#4A2312` stroke.
- `view_three_quarter.png`, `view_side.png`, `view_back.png` — Equipment-free turnaround reference views.

## Canonical Color Palette
- **Primary Plumage**: `#FF9E3D` / `#FFA74A`
- **Facial Disc Cream**: `#FCF0E3`
- **Dark Brown Linework & Eyes**: `#4A2312`
- **Beak & Feet Accent**: `#FF8A2B`
- **Sprout Leaf Green**: `#6A8E34`
