# VOCABLOOM — Imagination PowerVR Validation

## 1. Honest Verification Status

> **Physical Hardware Status: `UNVERIFIED`**
>
> No physical device equipped with an Imagination PowerVR GPU (e.g., PowerVR GE8320, GE8322, GM9446, or B-Series) is available in this build/test environment. Claims of physical PowerVR runtime stability or FPS are intentionally omitted until verified on actual hardware.

## 2. Implemented PowerVR Capability Rules & Defensive Guardrails

Even without physical PowerVR hardware in this container, the following capability-driven guardrails are implemented and verified in automated tests:

1. **Detection & Status Marking (`GpuCapabilityService`)**:
   - Detects `GpuVendorFamily.POWERVR` when `GL_VENDOR` or `GL_RENDERER` advertises `PowerVR`, `Imagination`, `Rogue`, or `SGX`.
   - Sets `powerVrPhysicalStatus = DriverVerificationStatus.UNVERIFIED` whenever no live PowerVR driver is probed on-device (and `RUNTIME_PROBED` — never `VERIFIED_ON_DEVICE` — when probed at runtime without an external certification flag).
   - Displays an explicit warning banner in **Settings → GPU & Frame Diagnostics** when PowerVR physical verification is `UNVERIFIED`.
2. **Conservative Profile Mapping**:
   - Legacy / entry PowerVR (`SGX`, `GE8xxx`, `G6xxx`, `GM9xxx`) -> **`GraphicsProfile.COMPATIBILITY`**:
     - Caps mascot layer textures to `256px` and shop thumbnails to `96px`
     - Disables `.shadow()` passes and per-card bevel gradient shaders to avoid multi-pass offscreen FBO/render-target pressure on TBDR tiles
     - Disables outer radial aura gradient shader (`enableOuterAuraGlow = false`) and limits particles (`<= 4`)
     - Quantizes mascot animation phase to `30 fps`
   - Newer PowerVR GPUs -> **`GraphicsProfile.BALANCED`** (with manual override available in Settings).
3. **Diagnostic Transparency**:
   - Exported diagnostics JSON includes `powerVrPhysicalStatus`, `maxTextureSize`, `supportsAstc`, `supportsEtc2`, and `frameTiming` metrics so physical test runs can immediately validate PowerVR behavior.

## 3. Required Physical Device Sign-Off Criteria

Before marking PowerVR `VERIFIED_ON_DEVICE`:
- Cold boot, Home, 1,201-item Shop scroll, Mascot Dressing Room equip/preview across all slots, Quiz, Flashcards, and Sound Academy tested for >= 15 minutes on at least one PowerVR GE8320/GE8322 device (e.g. MediaTek Helio P22/G35/G37) with `frozenFramesOver700ms == 0`, zero PNG alpha corruption, and clean `onTrimMemory` resume.
