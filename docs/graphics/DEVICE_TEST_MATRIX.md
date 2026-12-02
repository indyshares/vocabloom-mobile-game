# VOCABLOOM — Device Test Matrix

## 1. Execution Matrix (Honest Observed vs Unverified Status)

| Tier / GPU Family | Representative Hardware | Expected `AUTO` Profile | Automated Simulation Status | Physical Hardware Verification Status |
|---|---|---|---|---|
| **Adreno Flagship** | Snapdragon 8 Gen 2/3 (`Adreno 740/750`), >= 8 GB RAM, ASTC | `HIGH` | Verified via `GpuCompatibilityAndGraphicsTest` | Pending physical device re-test after fix |
| **Adreno Mid-Tier** | Snapdragon 680 / 695 (`Adreno 610/619`), 3–4 GB RAM | `BALANCED` | Verified via `GpuCompatibilityAndGraphicsTest` | Reported prior crash/freeze -> root causes fixed; physical confirmation pending |
| **Adreno Legacy / Low-RAM** | Snapdragon 430–625 (`Adreno 505/405/308`), <= 2 GB RAM | `COMPATIBILITY` | Verified via `GpuCompatibilityAndGraphicsTest` | Pending physical device test |
| **Mali Flagship** | Dimensity / Exynos (`Mali-G710/G78`), >= 6 GB RAM, ASTC | `HIGH` | Verified via `GpuCompatibilityAndGraphicsTest` | User baseline smooth/stable; post-fix re-test recommended |
| **Mali Low-RAM** | Entry Helio (`Mali-G52/T830`), `isLowRamDevice = true` | `COMPATIBILITY` | Verified via `GpuCompatibilityAndGraphicsTest` | Pending physical device test |
| **PowerVR Entry / Rogue** | MediaTek Helio G35/P22 (`PowerVR GE8320/GE8322`) | `COMPATIBILITY` | Capability rule & `UNVERIFIED` status unit tested | **`UNVERIFIED`** (no physical PowerVR device available) |
| **PowerVR Modern** | PowerVR B-Series (`BXM-8-256`), >= 4 GB RAM, ASTC | `BALANCED` | Capability rule tested | **`UNVERIFIED`** (no physical PowerVR device available) |
| **Robolectric / Headless JVM** | SDK 36 Robolectric Shadow Environment | `BALANCED` (headless fallback) | Executed in `gradle :app:testDebugUnitTest` | N/A (JVM test host) |

## 2. Diagnostic Fields Collected Per Device Run

- `gpuCapabilities`: `vendor`, `renderer`, `glVersion`, `maxTextureSize`, `supportsAstc`, `supportsEtc2`, `supportsFloatTextures`, `totalRamMb`, `availableRamMb`, `isLowRamDevice`, `detectedFamily`, `recommendedProfile`, `powerVrPhysicalStatus`
- `frameTiming`: `totalFrames`, `slowFramesOver16ms`, `jankyFramesOver32ms`, `frozenFramesOver700ms`, `avgFrameMs`, `p95FrameMs`, `estimatedFps`
- `textureCache`: `entryCount`, `pixelMemoryBytes`, `maxBudgetBytes`, `hitRatePercent`, `evictions`, `decodeErrors`, `trimmedCount`
