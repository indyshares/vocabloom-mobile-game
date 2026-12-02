# VOCABLOOM — Asset Pipeline Specification (`ASSET_PIPELINE_SPEC.md`)

**Asset Root:** `app/src/main/assets/source_game/`  
**Launcher Icons:** `app/src/main/res/mipmap-*` & `mipmap-anydpi-v26/`

---

## 1. Source Asset Classification (Strict Provenance Rules)
| Source Image | Role | Usage Policy |
|---|---|---|
| `app_icon_3e5d2b8e.png` | **Canonical Clean Base Chicken** | Derive transparent 512x512 RGBA base sprite (`base_clean.png`), modular limbs (`part_torso_head.png`, `part_left_wing.png`, `part_right_wing.png`, `part_feet.png`, `part_eyes_blink.png`), sprite sheets, AND adaptive launcher icon foreground. |
| `__________________________-6_e371b910.png` | **5 Standalone Items on Clean Bg** | Extract transparent RGBA standalone equipment sprites & previews: Aviator Cap (`cos_headwear_aviator_001`), Red Scarf (`acc_neck_001`), Blue Overalls (`cos_bottom_overalls_001`), Red Sneakers (`cos_footwear_sneakers_001`), Explorer Backpack (`acc_back_001`). |
| `___________________________________-1_af37a496.png` | **7-Category 21-Item Sheet** | Extract standalone items across Headwear, Glasses, Neckwear, Tops, Overalls/Bottoms, Footwear, Backpacks as clean transparent RGBA PNGs. |
| `_________________________-4_714a6fec.png` | **8-Category Sheet + Layer Order** | Extract additional standalone items & enforce exact visual z-order hierarchy (`Background -> Back -> Body Base -> Bottom -> Footwear -> Tops -> Neck -> Head/Eyes -> Face -> Headwear -> FX`). |
| `...-7`, `...-2`, `...-5`, `...-3`, `...-8` | **Composite Reference Illustrations** | Reference only for color, shading, and garment fit. **Never slice clothing/accessories out of composite dressed chicken screenshots.** |

---

## 2. PNG Alpha, Compression & Checksum Requirements
- Every sprite (`base/*.png`, `cosmetics/**/*.png`) must be valid RGBA (`colorType = 6`, 8-bit alpha channel) with clean edges (no white rectangular halo artifacts).
- `isCrunchPngs = false` in `app/build.gradle.kts` preserves alpha edges.
- `character_manifest.json` and `equipment_manifest.json` store accurate `size_bytes`, `sha256`, `width`, `height`, and honest `production_status` (`PRODUCTION_READY` only when a verified RGBA PNG exists on disk; otherwise `GENERATION_PENDING`).
- `CharacterAssetCache` loads bitmaps via `BitmapFactory` at target `dp->px` density dimensions (`inSampleSize`), respects `GraphicsProfile` max texture size caps, and evicts smoothly on `onTrimMemory` / `onLowMemory`.

## 3. Adaptive App Icon Pipeline
- Follow `app-icon-generation` guidelines: generate `ic_launcher_foreground.png` centered cleanly in the `66dp/108dp` safe zone derived from `app_icon_3e5d2b8e.png` with transparent padding, warm `#F5A044` / `#FFF8EF` solid `ic_launcher_background`, and crisp legacy/round `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png` + `ic_launcher_round.png`.
