# VOCABLOOM — ARM Mali Validation

## 1. Baseline & Regression Protection

User testing identified ARM Mali devices as smooth and relatively stable on VOCABLOOM. Our optimization strategy preserves Mali visual fidelity while applying the same architectural memory/recomposition fixes cleanly:

- **Flagship/Modern Mali (e.g., Mali-G78, G710, G715, Immortalis)**:
  - With `maxTextureSize >= 4096`, GLES 3.0+, ASTC + ETC2, and `>= 4 GB` RAM (`!isLowRamDevice`), `GpuCapabilityService` selects **`GraphicsProfile.HIGH`**, keeping full bevel gradients, hardware shadows, 512px mascot layers, and 60fps animations.
- **Mid-Range / Low-RAM Mali (e.g., Mali-G52 / T830 on 2–3 GB RAM or `isLowRamDevice = true`)**:
  - Automatically steps down to **`BALANCED`** (`totalRamMb` 2–4 GB or missing ASTC) or **`COMPATIBILITY`** (`isLowRamDevice`, `< 2 GB` RAM, or `maxTextureSize < 2048`), preventing background OOM kills without manual user tweaking.
- **Recomposition & Cache Gains on Mali**:
  - Eliminating 60fps Composable recomposition in `VocabloomAnimatedMascot` and downsampling `CosmeticThumbnailBox` (160px vs 512px) reduces CPU main-thread usage and Skia texture memory footprint on Mali devices too.

## 2. Automated Verification Status

- `GpuCompatibilityAndGraphicsTest` validates Mali flagship -> `HIGH` and Mali low-RAM -> `COMPATIBILITY` profile mapping, texture downsampling, alpha preservation, `onTrimMemory`, and UI rendering across all three profiles.
- **Physical Mali verification**: Relies on user's baseline hardware run + post-optimization on-device verification via Settings Diagnostics JSON (`avgFrameMs`, `p95FrameMs`, `jankyFramesOver32ms`).
