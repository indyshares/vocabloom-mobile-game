# Mascot Reconstruction & Dressing Room Implementation Plan

1. Reconstruct clean equipment-free modular character layers (`part_torso_head`, `part_left_wing`, `part_right_wing`, `part_feet`, `part_eyes_blink`) + turnarounds and promote `acc_head_leaf` to standalone wearable headwear (`1201` catalog, `30` `PRODUCTION_READY`).
2. Calibrate `CharacterRig` 14-anchor kinematics, wing/foot animation outputs, and `EquipmentCompatibilityService` sleeved/sleeveless wing Z-order.
3. Unify `VocabloomAnimatedMascot` & `CosmeticLayerDrawers` onto modular rig rendering (removing `isStarterSpriteMode`) and add `MascotStageMode.FULL_BODY_STAGE`.
4. Build `MascotDressingRoomScreen` with light/dark illustrated Dressing Room backdrops, interactive furniture hotspots, mirror zoom, search/rarity/slot filters, and wire from `InventoryAndMascotScreen`.
5. Update `app/docs/mascot/` specs and `MascotCharacterSystemTest.kt`, then verify compilation and full Robolectric unit test suite.
