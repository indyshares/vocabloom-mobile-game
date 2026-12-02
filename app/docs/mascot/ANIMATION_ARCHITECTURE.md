# Animation Architecture (`19` States + Priority Queue)

## 1. Multi-Layer Rig Kinematics (`CharacterRig` & `CosmeticLayerDrawers`)
- **Torso & Head**: Squash-and-stretch scaling, sinusoidal bobbing, and expressive head tilts (`LOOK_AROUND`, `THINKING`, `READING`).
- **Articulated Wings**: Independent left (`leftWingRotDeg`) and right (`rightWingRotDeg`) shoulder-pivot wing flapping for `WAVE`, `CELEBRATE`, `DANCE`, `WALKING`, `JUMP`, `SLEEP`, and `IDLE`.
- **Articulated Feet**: Alternating step cycles (`WALKING`, `DANCE`) and airborne hops (`JUMP`, `CELEBRATE`, `LEVEL_UP`, `RANK_UP`).
- **Facial Expressions**: Dynamic blink (`BLINK` & `IDLE` blink window), sleepy closed eyes (`SLEEP`), surprise pupil (`SURPRISE`), and gentle sad teardrop (`SAD`).
- **Accessibility**: `MotionQuality.REDUCE_MOTION` freezes bobbing, tilting, wing flapping, foot hopping, and decorative ring particles while preserving clarity.

## 2. 7-Tier Priority State Machine (`CharacterAnimationEngine`)
Higher-tier reactions (`RANK_UP`, `LEVEL_UP`, `CELEBRATE`) interrupt lower states cleanly and return to the player's selected base pose once completed.
