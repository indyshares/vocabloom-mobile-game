# Equipment Compatibility & Conflict Rules

Managed by `EquipmentCompatibilityService`:
1. **Sleeved vs Sleeveless Wing Z-Ordering**:
   - `isSleevedOutfit(outfit)` returns `true` for sleeved outfits (`cos_outfit_013`, `cos_outfit_023`, `cos_outfit_031`, `cos_outfit_041`, `cos_outfit_062`), inserting `WINGS_BASE (40)` behind `OUTFIT_BODY (60)` so wings peek cleanly behind sleeves.
   - Bare-chested, `cos_outfit_001` (poncho), and `INTEGRATED_CAPE` outfits place wings in `ARMS_BASE (80)` in front of `OUTFIT_BODY`.
2. **Crown Leaf Replacement & Occlusion**:
   - `acc_head_leaf` lives in `HEADWEAR`, so equipping any crown/hat naturally swaps it out and unequips back to a bare crown if desired.
   - `shouldHideLeafSprout` also suppresses `acc_head_leaf` if `FULL_HELMET` or `COVERS_CROWN` tags are active.
3. **Full Helmet vs Bulky Visor/Mask**: Equipping one automatically unequips the conflicting item without revoking ownership.
4. **Integrated Cape Outfit vs Back Cape**: Equipping one automatically unequips the conflicting back cape or mantle.
5. **Dual-Hand Props**: `BOTH_HANDS` items shift to `BODY_ANCHOR`.
