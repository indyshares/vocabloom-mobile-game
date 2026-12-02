# VOCABLOOM — Adreno Crash, Freeze & Lag Investigation

## 1. Investigation Scope & Environment Note

- **User-reported symptoms**: Freezing, lag, and crashes on Qualcomm Adreno devices; smooth/stable behavior on ARM Mali.
- **Execution environment constraint**: No physical Adreno device or `adb logcat` session is attached in this cloud build container. Accordingly, this investigation reports **verified code-level root causes** discovered in the audited codebase, alongside exact **on-device Logcat/Perfetto capture steps** required to confirm hardware driver signatures on physical Adreno units.

## 2. Verified Root Causes Found in Code Audit

### Root Cause 1 — 60 FPS Full Composable Recomposition in `VocabloomAnimatedMascot.kt`
- **Before**: `val phase by infinite.animateFloat(...)` read animated float state directly inside Composable scope (`val effectivePhase = if (reduceMotion) 0.15f else phase`).
- **Impact on Adreno**: Every vsync (~60 Hz) forced full Composable recomposition of `VocabloomAnimatedMascot` across Home, Quiz, Flashcards, Review, Shop, and Dressing Room—allocating a new `HashMap<EquipmentSlot, ImageBitmap?>()` every frame, re-running `rememberMascotAssetImage` lookups, and invalidating HWUI `RenderNode`s + circular `.shadow(7.dp)` geometry + `Brush.radialGradient` every frame. On Adreno tile-based deferred renderers (TBDR) with stricter ringbuffer/descriptor limits (`kgsl-3d0`), continuous DisplayList rebuilds + concave shadow mesh uploads saturate frame queues, causing frame drops, UI freezes, and OOM/watchdog crashes.
- **Fix Implemented**:
  - Kept `phaseState: State<Float>` without `by` delegation; read `phaseState.value` strictly inside `Canvas { ... }` (Draw phase) and `scaleState.value` strictly inside `Modifier.graphicsLayer { ... }`.
  - Moved `equippedBitmaps` `HashMap` allocation into `remember(renderStack)` and quantized phase updates on `COMPATIBILITY` (`30 fps`).

### Root Cause 2 — Unbounded Texture Resolution & Unsynced Dual Cache in `CharacterAssetCache.kt`
- **Before**: Every `512x512` PNG decoded at full `1 MB` ARGB_8888 size (no `inSampleSize`), even for `54.dp` shop/wardrobe thumbnails (`CosmeticThumbnailBox` scrolling through 1,201 catalog items) and `42.dp` quiz badges. Moreover, `imageBitmapCache = LruCache<String, ImageBitmap>(64)` was count-bounded independently of `bitmapCache`, keeping ~64 MB of native/Skia textures pinned even after `bitmapCache` evicted them.
- **Impact on Adreno**: Rapid scrolling in Shop/Dressing Room uploaded dozens of 1 MB uncompressed RGBA textures into Skia's GPU resource cache, triggering native OOM / driver allocation failures.
- **Fix Implemented**:
  - Single unified byte-budgeted `LruCache<String, CachedTextureEntry>` keyed by `path@bucketPx`.
  - `inJustDecodeBounds` + power-of-2 `calculateInSampleSize` decoding (`96–160px` for thumbnails/badges, `256–512px` for full-body stage), plus OOM catch & half-res retry.

### Root Cause 3 — Missing Lifecycle Memory Trim Hooks
- **Before**: Neither `EnglishFlashcardApplication` nor `MainActivity` implemented `onTrimMemory(level)` or `onLowMemory()`.
- **Fix Implemented**: Added `onTrimMemory(level)` and `onLowMemory()` in `EnglishFlashcardApplication` forwarding to `AppContainer` → `CharacterAssetCache.onTrimMemory(level)` (`UI_HIDDEN` trims to 25%; `RUNNING_LOW` / `MODERATE` / `COMPLETE` evicts all).

### Root Cause 4 — Stacked HWUI `.shadow()` + `drawWithContent` Gradient Overdraw in `ClaySurfaces.kt` & `ClayButtons.kt`
- **Before**: Every scrolled `ClayCard`, `ClayButton`, `ClayIconButton`, `ClayActionTile`, and `ClaySrsRatingButton` combined `.graphicsLayer`, `.shadow(...)`, `.clip(shape)`, nested `Surface(border)`, and `.drawWithContent { drawRoundRect(Brush.verticalGradient(...)) }`.
- **Fix Implemented**: `LocalGraphicsRuntimeConfig` (`ClayTheme.graphics`) disables outer hardware `.shadow()` on `BALANCED`/`COMPATIBILITY` (keeping crisp 3D clay `lipColor` + `BorderStroke`) and disables per-card bevel gradient shader draws on `COMPATIBILITY`.

## 3. On-Device Adreno Verification Commands (For QA / Physical Device)

When running on physical Adreno hardware via USB debugging:
```bash
adb logcat -c
adb logcat -v threadtime | grep -iE "Adreno|kgsl|OpenGLRenderer|Skia|HWUI|OutOfMemory|ANR"
adb shell dumpsys gfxinfo com.aistudio.englishflashcard.kxmpzq framestats
```
Also open **Settings → Appearance → GPU & Frame Diagnostics → Export JSON** to capture live `Window.OnFrameMetricsAvailableListener` jank counts and `TextureCacheStats`.
