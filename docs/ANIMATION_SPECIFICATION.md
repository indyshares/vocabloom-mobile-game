# VOCABLOOM Mascot Animation Specification

## 1. Sprite Sheets
Defined in `app/src/main/assets/source_game/character/animation_manifest.json`:
- **`anim_idle_4x3.png`** (`1024x768`, `4x3` grid, `256x256` per cell):
  - Frames `0..5`: Gentle idle breathing cycle
  - Frames `6..8`: Eye blink cycle
  - Frames `9..11`: Curious look-around / custom pose micro-shift
- **`anim_reactions_4x3.png`** (`1024x768`, `4x3` grid, `256x256` per cell):
  - `0`: `HAPPY`, `1`: `THINKING`, `2`: `READING`, `3`: `WALKING`, `4`: `JUMP`, `5`: `WAVE`,
  - `6`: `DANCE`, `7`: `CELEBRATE`, `8`: `CORRECT`, `9`: `WRONG`/`SAD`, `10`: `SLEEP`, `11`: `SURPRISE`

## 2. 19 Animation States & 7-Tier Priority Queue (`CharacterAnimationEngine.kt`)
| Priority | States | Interruption Behavior |
|---|---|---|
| Tier 7 (Highest) | `RANK_UP` | Clears queue; plays immediately (`2200ms`) |
| Tier 6 | `LEVEL_UP` | Interrupts lower tiers (`1800ms`) |
| Tier 5 | `CELEBRATE` | Interrupts study reactions & poses (`1500ms`) |
| Tier 4 | Mission Milestone | Queues/plays above regular card ratings |
| Tier 3 | `CORRECT`, `WRONG`, `HAPPY`, `SAD`, `JUMP`, `WAVE`, `SURPRISE` | Replaces same-tier study reactions immediately (`950–1100ms`); queues behind Tier 5+ |
| Tier 2 | `CUSTOM_POSE`, `READING`, `THINKING`, `WALKING`, `DANCE`, `SLEEP` | Active base/studio pose (`1200ms`) |
| Tier 1 (Lowest) | `IDLE`, `BLINK`, `LOOK_AROUND` | Default ambient loop |

Pending events stay valid in a bounded FIFO queue (capacity `4`, freshness window `2500ms`).

## 3. Hierarchical Rig & `MotionQuality` Modes
- `CharacterRig.solve(...)` transforms `torso_bone`, `head_bone`, and `leaf_sprout_bone` into pixel coordinates for all 14 anchors so headwear, glasses, scarves, backpacks, and props move naturally without detaching.
- **`MotionQuality.NORMAL`**: Full bob, rotation, squash-and-stretch, up to `24` pooled particles.
- **`MotionQuality.LOW`**: `0.50x` motion gain, capped at `<= 10` pooled particles.
- **`MotionQuality.REDUCE_MOTION`**: Static accessibility-safe pose (`0f` bob/tilt, `0` particles).
