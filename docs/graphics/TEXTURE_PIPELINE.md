# VOCABLOOM — Texture Pipeline Specification

## 1. Asset Formats & Verified Dimensions

- **Base Mascot Rig Layers & Cosmetics** (`assets/source_game/character/base/*.png`, `cosmetics/**/*.png`):
  - **RGBA 8-bit PNG (`colorType = 6`)** with full alpha transparency (`ARGB_8888`).
  - Native resolution: `512x512` (base/outfits/accessories) and `384x384` (layered expressions/views); 4x3 animation sprite sheets are `1024x768`.
- **Backgrounds & Static Illustrations** (`res/drawable/`):
  - `img_dressing_room_light.jpg`, `img_dressing_room_dark.jpg`, `img_celebration_trophy.jpg`, `img_empty_collection.jpg`, plus PNG emblems.

## 2. Target-Size Decoding & Unified Caching (`CharacterAssetCache`)

1. **Two-Pass Bounds + Sampled Decode**:
   - Pass 1: `BitmapFactory.Options.inJustDecodeBounds = true` reads raw width/height without allocating pixel memory.
   - Pass 2: `calculateInSampleSize(rawW, rawH, maxDimensionPx)` computes power-of-2 `inSampleSize` so `max(rawW / s, rawH / s) <= target * 1.4f`:
     - `512x512` requested at `160px` (Shop/Wardrobe thumbnails) -> `inSampleSize = 4` -> `128x128` (**64 KB** vs **1,024 KB** — **93.75% memory reduction**).
     - `512x512` requested at `256px` (`COMPATIBILITY` full-body stage) -> `inSampleSize = 2` -> `256x256` (**256 KB** vs **1,024 KB** — **75% memory reduction**).
     - `512x512` requested at `512px` (`HIGH` full-body stage) -> `inSampleSize = 1` -> `512x512` (full fidelity).
2. **Alpha Safety Rule**:
   - All `.png` / `.webp` paths and `image/png` MIME results **always** decode with `Bitmap.Config.ARGB_8888` even when `allowRgb565 = true`, guaranteeing mascot cutouts and accessories never lose alpha transparency.
3. **Unified Byte-Budgeted LRU Cache**:
   - Stores `CachedTextureEntry(bitmap, imageBitmap, byteCount)` in a single `LruCache` keyed by `normalizedKey@bucketPx`, eliminating orphan `ImageBitmap` GPU allocations.
   - Dynamic heap budget set from `GraphicsRuntimeConfig.maxTextureBudgetBytes` (4–24 MB depending on profile and device heap).
4. **OOM Resilience & Telemetry**:
   - Catches `OutOfMemoryError` or decode null -> trims cache to 33%, doubles `inSampleSize`, retries once, and logs failure count to `TextureCacheStats.decodeErrors` and `GpuCapabilityService`.
5. **Lifecycle Eviction (`ComponentCallbacks2`)**:
   - `TRIM_MEMORY_UI_HIDDEN` / `BACKGROUND` -> trims cache to 25% of budget.
   - `TRIM_MEMORY_RUNNING_MODERATE` -> trims to 50%.
   - `TRIM_MEMORY_RUNNING_LOW` / `CRITICAL` / `MODERATE` / `COMPLETE` / `onLowMemory()` -> `evictAll()`.
