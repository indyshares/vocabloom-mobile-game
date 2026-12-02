# VOCABLOOM — Graphics Performance Test Plan

## 1. Automated Unit, Stress & Compose UI Verification (JVM / Robolectric)

Run locally in CI or container via:
```bash
gradle :app:testDebugUnitTest
```

Covered automated scenarios in `GpuCompatibilityAndGraphicsTest`:
1. **Capability-Based Profile Selection**: Flagship Adreno (`Adreno 740` -> `HIGH`), mid-tier Adreno (`Adreno 610` -> `BALANCED`), legacy Adreno (`Adreno 505` -> `COMPATIBILITY`), Mali flagship (`Mali-G710` -> `HIGH`), Mali low-RAM (`Mali-G52` -> `COMPATIBILITY`), PowerVR (`GE8320` -> `COMPATIBILITY` + `UNVERIFIED` status).
2. **Texture Downsampling, Alpha Safety & Trim Lifecycle**:
   - Verify `160px` thumbnail decode is strictly smaller than `512px` decode (`byteCount` and `width`).
   - Verify PNG `Bitmap.Config.ARGB_8888` & `hasAlpha() == true` even when `allowRgb565 = true`.
   - Verify `onTrimMemory(TRIM_MEMORY_UI_HIDDEN)` and `TRIM_MEMORY_RUNNING_LOW` evict/shrink cache cleanly.
3. **Frame Timing & Zero-PII Diagnostics**:
   - Feed mixed durations (`8–12ms`, `24ms`, `45ms`, `750ms`) into `FrameTimingMonitor` and assert exact `slowFramesOver16ms`, `jankyFramesOver32ms`, `frozenFramesOver700ms`, `p95FrameMs`, and `avgFrameMs`.
   - Validate JSON schema and assert zero PII keys (`email`, `phone`, `userid`, `accountname`).
4. **1,200-Frame Rig + Outfit Swap + Trim Stress Loop**:
   - Run 1,200 quantized animation frames cycling all 19 `MascotAnimationState`s, swapping PNG assets every 25 frames, and triggering `onTrimMemory` pulses every 300 frames under `COMPATIBILITY` budget (`decodeErrors == 0`, `pixelMemoryBytes <= maxBudgetBytes`).
5. **Compose Rendering Across All 3 Profiles**:
   - Render `VocabloomAnimatedMascot`, `ClayCard`, `ClayButton`, and `GraphicsPerformanceControls` while switching `AUTO -> COMPATIBILITY -> BALANCED -> HIGH` and opening the Diagnostics Dialog.

## 2. Physical Device Benchmark Protocol (For Adreno / Mali / PowerVR Devices)

For each physical test unit:
1. Install debug/release APK; cold launch Home screen and record initial `GraphicsDiagnosticsReport` JSON.
2. Scroll through all 1,201 items in **Cosmetic Shop** for 60 seconds; capture `dumpsys gfxinfo ... framestats` and Settings Diagnostics JSON (`avgFrameMs`, `p95FrameMs`, `jankyFramesOver32ms`, `textureCache.pixelMemoryBytes`).
3. Open **Mascot Dressing Room**, equip/unequip 10+ layered items, switch poses (`IDLE`, `WAVE`, `CELEBRATE`, `DANCE`, `RANK_UP`), toggle Mirror Zoom, and observe 120 seconds continuous animation.
4. Background app (`Home` button) for 30s (`TRIM_MEMORY_UI_HIDDEN`) and resume; verify clean re-render with zero black textures or crash.
5. Repeat with manual override switched to `COMPATIBILITY` and `BALANCED` to compare frame pacing and memory usage.
