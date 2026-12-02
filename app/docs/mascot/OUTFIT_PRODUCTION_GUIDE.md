# Outfit & Cosmetic Production Guide

## Catalog Breakdown (`1201` Total Items)
- **Mascot Outfits**: `100` (`7` `PRODUCTION_READY` raster PNG32 + `93` `GENERATION_PENDING` vector fallbacks).
- **Mascot Accessories & Effects**: `101` (`23` `PRODUCTION_READY` raster PNG32 including `acc_head_leaf` + `78` `GENERATION_PENDING`).
- **UI Themes**: `1000` (`THEME://` procedural styling presets).
- **Total Production-Ready Wearables**: `30` (`asset_manifest.json`, `equipment_manifest.json`, `cosmetic_catalog_1200.json`).

## Production Checklist for New Wearables
1. Export transparent PNG32 RGBA (`colorType=6`) aligned to the target `CharacterAnchorId` pivot.
2. Add crisp preview PNG (`cosmetics/previews/<id>.png`).
3. Calibrate scale/offset in `CosmeticLayerDrawers.drawRigAnchoredCosmeticLayer()` and tag sleeved vs sleeveless behavior in `EquipmentCompatibilityService`.
4. Register SHA-256 & byte length in `asset_manifest.json` and `equipment_manifest.json`.
