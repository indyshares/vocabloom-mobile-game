# VOCABLOOM Asset Production Guide

## 1. Folder & Naming Conventions
All runtime mascot assets live under `app/src/main/assets/source_game/` (and downloadable updates install to `filesDir/source_game/<module>/active/`):
- `character/base/`: Base owl body, turnarounds (`512x512` sRGBA PNG) and anatomical parts (`256x256` sRGBA PNG).
- `character/animations/`: Packed `4x3` sprite sheets (`1024x768` sRGBA PNG, `256x256` per cell, zero embedded text labels).
- `cosmetics/outfits/`: Wearable coats/robes/armor (`512x512` sRGBA PNG).
- `cosmetics/accessories/`: Headwear, glasses, scarves, backpacks, wings, handhelds, body belts (`384x384` sRGBA PNG).
- `cosmetics/effects/`: Aura rings, ground trails, floating emotes (`384x384` sRGBA PNG).
- `cosmetics/previews/`: Shop & Wardrobe thumbnails (`128x128` sRGBA PNG) matching each verified wearable ID.

## 2. Production Quality Requirements
- **True Alpha Transparency**: Every PNG must be decoded with an RGBA alpha channel (`hasAlpha == true`), clean edge feathering, and zero unremoved background matte or enclosed white holes.
- **No Label Text Inside Sprite Cells**: Animation sprite sheets (`anim_idle_4x3.png`, `anim_reactions_4x3.png`) must contain strictly clean character artwork inside each `256x256` grid cell.
- **Honest Asset Status**:
  - Only verified on-disk RGBA PNG assets are marked `PRODUCTION_READY`.
  - Unproduced wearable items MUST be marked `GENERATION_PENDING` in both `equipment_manifest.json` and `cosmetic_catalog_1200.json`. `CosmeticLayerDrawers.kt` renders rig-anchored stylized vector clothing/accessories for `GENERATION_PENDING` items until raster PNGs are produced.

## 3. Adding New Cosmetic PNGs
1. Export transparent RGBA PNG (`512x512` for `OUTFIT`, `384x384` for `ACCESSORY`/`EFFECT`) and matching `128x128` preview PNG.
2. Place files in `cosmetics/{outfits|accessories|effects}/` and `cosmetics/previews/`.
3. Update the item's `asset_reference`, `preview_asset`, and set `production_status` to `"PRODUCTION_READY"` in `cosmetic_catalog_1200.json` and `character/equipment_manifest.json`.
4. Run `./build_app.sh verify` to execute the automated PNG decode, alpha channel, and manifest parity QA tests.
