# VOCABLOOM — Shader & Render-Pass Compatibility

## 1. Shader Architecture Overview

VOCABLOOM does **not** compile raw GLSL vertex/fragment programs or Vulkan SPIR-V pipelines for UI rendering; all custom effects execute inside Jetpack Compose `Canvas` / `drawWithContent` backed by **HWUI / Skia**.

The active Compose shaders and render passes are:
1. **Top Highlight Bevel Shader** (`Brush.verticalGradient` in `ClayCard` & `ClayButton`)
2. **Mascot Aura Radial Gradient Shader** (`Brush.radialGradient` in `VocabloomAnimatedMascot` & `CosmeticLayerDrawers`)
3. **Linear / Radial Gradients in Badges & Pending Cosmetics** (`AchievementEmblem`, `drawStylizedPendingEquipment`)
4. **HWUI Elevation Shadow Mesh Pass** (`.shadow(...)` on `ClayCard`, `ClayButton`, `ClayIconButton`, `ClayActionTile`, `ClaySrsRatingButton`, and badge circles)
5. **AGSL `RuntimeShader` (API 33+)**: Not currently required; guarded in `GraphicsShaderCompat` (`supportsRuntimeAgsl` requires `SDK_INT >= 33 && activeProfile == HIGH && !isHeadlessFallback`).

## 2. Profile-Based Shader & Precision Safeguards (`GraphicsShaderCompat`)

| Feature / Pass | `HIGH` | `BALANCED` | `COMPATIBILITY` |
|---|---|---|---|
| `allowHardwareShadowPass` | `true` | `false` (eliminates concave shadow tessellation) | `false` |
| `allowBevelGradientShader` | `true` | `true` | `false` (flat clay surface + lip + border) |
| `allowRadialAuraShader` | `true` | `true` | `false` (reduces fragment fill-rate pressure) |
| `recommendedFragmentPrecision` | `highp` if `supportsFloatTextures` else `mediump` | `highp` / `mediump` per GL probe | `mediump` |
| `stepAnimationFps` | `60 fps` | `60 fps` | `30 fps` quantized via `quantizeAnimationPhase` |

## 3. Why This Matters for Adreno & PowerVR

- **Adreno**: Removing concave `.shadow()` passes and 60fps DrawNode invalidations prevents Skia/HWUI from issuing per-frame tessellated shadow FBOs and radial gradient shader state changes.
- **PowerVR (TBDR)**: PowerVR drivers are particularly sensitive to multi-pass offscreen render targets (`saveLayer` / shadow FBOs) and unnecessary fragment overdraw; `COMPATIBILITY` cleanly eliminates outer shadow and radial aura overdraw while keeping all gameplay & dressing room visuals crisp and readable.
- **Bitmap Validity Guard**: `CosmeticLayerDrawers` verifies `width > 0 && height > 0` before every `drawImage` to prevent Skia invalid-texture errors after cache trims.
