# VOCABLOOM — GPU Compatibility Specification

## 1. Supported GPU Families & Honest Verification Status

| GPU Family | Detection Basis | Automated / JVM Verification | Physical Hardware Verification |
|---|---|---|---|
| **Qualcomm Adreno** | `EGL14` probe (`GL_VENDOR` / `GL_RENDERER` matching `Adreno`/`Qualcomm`) + RAM + GLES/ASTC/MaxTexture capabilities | Verified in unit/Robolectric capability & rendering tests | Reported user crash/freeze symptoms diagnosed & root-cause fixed in code; requires on-device Logcat/Perfetto confirmation on target Adreno hardware |
| **ARM Mali** | `EGL14` probe (`Mali`/`ARM`/`Immortalis`) + RAM + GLES/ASTC/MaxTexture capabilities | Verified in unit/Robolectric capability & rendering tests | User-reported smooth/stable baseline; preserved cleanly without regressions |
| **Imagination PowerVR** | `EGL14` probe (`PowerVR`/`Imagination`/`Rogue`/`SGX`) + RAM + MaxTexture capabilities | Capability-rule & shader/texture guardrails unit tested | **`UNVERIFIED`** — no physical PowerVR test device is available in this environment |

## 2. Capability-Driven Profile Selection (`GpuCapabilityService`)

Profile selection is **not** a blanket vendor blacklist. Flagship Adreno (e.g., Adreno 740 with 8 GB RAM, GLES 3.2, ASTC/ETC2, `maxTextureSize >= 4096`) resolves to `GraphicsProfile.HIGH`.

Selection evaluates:
1. `ActivityManager.isLowRamDevice` and `MemoryInfo.lowMemory`
2. System RAM (`totalRamMb` and `availableRamMb`)
3. `GL_MAX_TEXTURE_SIZE`
4. OpenGL ES major version (`< 3.0` triggers `COMPATIBILITY`)
5. Texture compression & float capabilities (`ETC2`, `ASTC`, `texture_float`)
6. Targeted legacy driver heuristics:
   - Legacy Adreno `3xx / 4xx / 50x–512` tile-queue conservatism -> `COMPATIBILITY`
   - Mid-tier Adreno `52x–62x` or low free RAM (`< 450 MB`) -> `BALANCED`
   - PowerVR `SGX / GE8xxx / G6xxx / GM9xxx` -> `COMPATIBILITY` (and newer PowerVR -> `BALANCED` until physically verified)

## 3. Runtime Profile Tiers (`GraphicsRuntimeConfig`)

| Setting | `HIGH` | `BALANCED` | `COMPATIBILITY` |
|---|---|---|---|
| Max Mascot Layer Texture | `512 px` (clamped to `maxTex`) | `384 px` (clamped) | `256 px` (clamped) |
| Max Thumbnail Texture | `160 px` | `128 px` | `96 px` |
| Max Aura Particles | `12` | `8` | `4` |
| Hardware `.shadow()` Pass | Enabled | Disabled (relies on 3D clay lip + border) | Disabled (relies on 3D clay lip + border) |
| Card/Button Bevel Gradient Shader | Enabled | Enabled | Disabled |
| Outer Aura Radial Gradient | Enabled | Enabled | Disabled |
| Texture Cache Heap Budget | `maxHeap / 12` (8–24 MB) | `maxHeap / 16` (6–14 MB) | `maxHeap / 24` (4–8 MB) |
| Animation Phase Step | `60 fps` | `60 fps` | `30 fps` quantized |

Users and QA can manually override (`AUTO`, `HIGH`, `BALANCED`, `COMPATIBILITY`) in **Settings → Appearance → Graphics & GPU Profile**.
