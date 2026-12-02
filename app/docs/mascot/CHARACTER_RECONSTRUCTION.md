# VOCABLOOM Mascot Character Reconstruction (`VOCABLOOM_MASCOT_001`)

## Summary
- **Character ID**: `VOCABLOOM_MASCOT_001` (Single canonical mascot & player character; zero companion or secondary avatar).
- **Source Art**: Reconstructed directly from the canonical owl mascot artwork while removing pre-baked wearable items (crown sprout leaf, coral neck scarf, brown explorer backpack) from `base_clean.png` and modular body layers.
- **Standalone Starter Wearables**:
  - `acc_head_leaf` (`HEADWEAR`, `STARTER_FREE`, `PRODUCTION_READY`) -> `cosmetics/accessories/acc_head_leaf.png`
  - `acc_neck_001` (`NECK`, `STARTER_FREE`, `PRODUCTION_READY`) -> `cosmetics/accessories/acc_neck_001.png`
  - `acc_back_001` (`BACK`, `STARTER_FREE`, `PRODUCTION_READY`) -> `cosmetics/accessories/acc_back_001.png`
- **Unified Runtime Rendering**: `isStarterSpriteMode` has been removed completely from `VocabloomAnimatedMascot.kt`; every pose and outfit uses the same modular rig-driven multi-layer renderer.
