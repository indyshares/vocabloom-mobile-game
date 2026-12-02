# VOCABLOOM — GPU Compatibility & Graphics Optimization Implementation Report

## 1. Executive Summary

Completed full codebase graphics audit, root-cause fixes for Adreno freezes/lag/OOM pressure, capability-driven GPU profile detection (`HIGH`, `BALANCED`, `COMPATIBILITY`), unified downsampled texture caching with `ComponentCallbacks2` lifecycle cleanup, live `OnFrameMetricsAvailableListener` timing telemetry, Settings manual override & JSON diagnostics export, automated test suite, and technical documentation.

## 2. Summary of Codebase Changes

- **Domain Models (`domain/model/GraphicsModels.kt`, `DatasetModels.kt`)**:
  - Added `GraphicsProfile`, `GraphicsProfileMode` (`AUTO`, `HIGH`, `BALANCED`, `COMPATIBILITY`), `GpuVendorFamily`, `DriverVerificationStatus`, `GraphicsRuntimeConfig`, `GpuCapabilitiesSnapshot`, `FrameTimingMetrics`, `TextureCacheStats`, `ShaderCompatibilityReport`, and zero-PII `GraphicsDiagnosticsReport`.
  - Added `graphicsProfileMode` to `AppSettings` and persisted it across `SettingsDataStore`, `SettingsRepository`, `RepositoryImpls`, and `BackupJsonSerializer`.
- **Capability Detection, Frame Timing & Shader Guardrails (`data/graphics/`)**:
  - `GpuCapabilityService.kt`: Performs clean offscreen `EGL14` pbuffer capability probing (with headless fallback) + `ActivityManager` memory inspection, evaluating capabilities without blanket vendor blacklisting.
  - `FrameTimingMonitor.kt`: Collects live `Window.OnFrameMetricsAvailableListener` durations (`MainActivity` `onStart`/`onStop`/`onDestroy`) and computes rolling `avgFrameMs`, `p95FrameMs`, slow/janky/frozen counts, and estimated FPS.
  - `GraphicsShaderCompat.kt`: Evaluates Compose/HWUI shader compatibility and provides `quantizeAnimationPhase(...)` for 30fps stepping in `COMPATIBILITY`.
- **Unified Texture Pipeline & Lifecycle (`data/mascot/CharacterAssetCache.kt`, `EnglishFlashcardApplication.kt`, `AppContainer.kt`)**:
  - Replaced dual unsynced caches with a single byte-budgeted `LruCache` keyed by `path@bucketPx`.
  - Added `inJustDecodeBounds` + power-of-2 `inSampleSize` downsampling (`96–160px` thumbnails vs `256–512px` stage), strict `ARGB_8888` PNG alpha preservation, OOM half-resolution retry, and `onTrimMemory`/`onLowMemory` eviction hooks.
- **Compose Rendering & UI (`VocabloomAnimatedMascot.kt`, `CosmeticLayerDrawers.kt`, `ClaySurfaces.kt`, `ClayButtons.kt`, `ShopAndMascotScreens.kt`, `GraphicsDiagnosticsSheet.kt`, `SettingsScreen.kt`)**:
  - Eliminated 60fps Composable recomposition in `VocabloomAnimatedMascot` by reading `phaseState.value` and `scaleState.value` strictly in Draw/`graphicsLayer` phases.
  - Adapted `.shadow()`, bevel gradient shader draws, aura glow, particle counts, and texture dimensions to `ClayTheme.graphics` (`LocalGraphicsRuntimeConfig`).
  - Added Settings profile selector chips (`AUTO`, `HIGH`, `BALANCED`, `COMPATIBILITY`) and `GraphicsDiagnosticsDialog` with Copy JSON / Export JSON actions (localized in `strings_en.json` and `strings_th.json`).

## 3. Automated Test Verification Results

Executed command: `gradle :app:testDebugUnitTest` (Robolectric SDK 36 + JVM unit tests):
- **Total Suites**: 12 (`BUILD SUCCESSFUL`)
- **Total Tests Executed**: **53** (`53 passed`, `0 failed`, `0 skipped`, `0 errors`)
- **New Graphics Suite (`GpuCompatibilityAndGraphicsTest`)**: **7/7 passed** (`1.683s`):
  1. Capability-driven GPU tiering across flagship Adreno (`HIGH`), mid-tier Adreno (`BALANCED`), legacy Adreno (`COMPATIBILITY`), flagship Mali (`HIGH`), and low-RAM Mali (`COMPATIBILITY`)
  2. PowerVR detection (`COMPATIBILITY` rule + `UNVERIFIED` physical status in test host)
  3. `CharacterAssetCache` thumbnail downsampling, PNG `ARGB_8888` / RGBA header integrity, cache hits, `onTrimMemory(TRIM_MEMORY_UI_HIDDEN)` & `onLowMemory()` eviction
  4. `FrameTimingMonitor` (`avgFrameMs`, `p95FrameMs`, slow/jank/frozen counts) + zero-PII diagnostic JSON export
  5. 1,200-frame animation stress test across all 19 `MascotAnimationState`s, asset swaps, and periodic `onTrimMemory` pulses (`0` decode errors, budget respected)
  6. `SettingsDataStore` & `BackupJsonSerializer` `graphicsProfileMode` roundtrip
  7. Compose UI rendering across `HIGH`, `BALANCED`, `COMPATIBILITY` + diagnostics dialog interaction

## 4. Honest Hardware Coverage & Remaining Physical Verification

- **Qualcomm Adreno**: Code-level crash/freeze/lag root causes (60fps recomposition, unsampled textures, dual-cache leak, missing `onTrimMemory`, HWUI shadow/gradient overdraw) are fixed and unit-verified; **physical Adreno device confirmation** via `adb logcat` and Diagnostics JSON is required on target user hardware.
- **ARM Mali**: Baseline reported smooth; flagship & low-RAM capability paths unit-verified; physical regression check recommended.
- **Imagination PowerVR**: **`UNVERIFIED` on physical hardware** (no physical PowerVR device available in this environment). Conservative capability rules and UI warning notices remain active until physically verified.
