# VOCABLOOM — Graphics Architecture

## 1. Audited Rendering Stack

Direct codebase inspection confirmed:
- **UI & Graphics Framework**: 100% **Jetpack Compose** (`androidx.compose.ui`, `Canvas`, `graphicsLayer`) backed by Android **HWUI / Skia Canvas (`RenderNode` DisplayLists)**.
- **OpenGL ES / Vulkan Usage**: VOCABLOOM does **not** render gameplay or mascot graphics using custom `GLSurfaceView`, `GLTextureView`, raw `GLES20/GLES30` draw loops, or `Vulkan`.
- **EGL14 Probe Role**: `GpuCapabilityService` creates an ephemeral `1x1` offscreen `EGL14` pbuffer context solely during capability probing (with strict `finally` cleanup of surface, context, and display, plus headless fallback) to inspect real hardware `GL_VENDOR`, `GL_RENDERER`, `GL_VERSION`, `GL_SHADING_LANGUAGE_VERSION`, `GL_EXTENSIONS`, and `GL_MAX_TEXTURE_SIZE`.

## 2. Core Components

1. **`domain/model/GraphicsModels.kt`**
   - `GraphicsProfile`, `GraphicsProfileMode`, `GpuVendorFamily`, `DriverVerificationStatus`
   - `GraphicsRuntimeConfig`, `GpuCapabilitiesSnapshot`, `FrameTimingMetrics`, `TextureCacheStats`, `ShaderCompatibilityReport`, `GraphicsDiagnosticsReport`
2. **`data/graphics/GpuCapabilityService.kt`**
   - Queries hardware/memory capabilities and computes recommended profile + human-readable `selectionReasons`.
   - Captures bounded non-PII graphics issues (`MAX_RECORDED_ISSUES = 20`).
3. **`data/graphics/FrameTimingMonitor.kt`**
   - Attaches `Window.OnFrameMetricsAvailableListener` on API 24+ via dedicated `HandlerThread("VocabloomFrameMetrics")` during `MainActivity.onStart()` and detaches on `onStop()` / quits on `onDestroy()`.
   - Tracks rolling 240-frame window (`avgFrameMs`, `p95FrameMs`, `maxFrameMs`, slow `>16.67ms`, janky `>32ms`, frozen `>700ms`, `estimatedFps`).
4. **`data/graphics/GraphicsShaderCompat.kt`**
   - Reports Skia/AGSL/precision capabilities and provides `quantizeAnimationPhase(...)` for 30fps stepped animation pacing in `COMPATIBILITY` mode.
5. **`data/mascot/CharacterAssetCache.kt`**
   - Unified byte-budgeted `LruCache<String, CachedTextureEntry>` storing `Bitmap` + `ImageBitmap` keyed by `normalizedPath@bucketPx`.
   - Responds to `Application.onTrimMemory(level)` and `onLowMemory()`.
6. **Compose Theme & Rendering Integration**
   - `MainActivity` resolves `GraphicsRuntimeConfig` from `settings.graphicsProfileMode` and `GpuCapabilityService`.
   - `EnglishFlashcardTheme` provides `LocalGraphicsRuntimeConfig` (`ClayTheme.graphics`).
   - `VocabloomAnimatedMascot`, `CosmeticLayerDrawers`, `ClayCard`, `ClayButton`, `ClayIconButton`, `ClayActionTile`, `ClaySrsRatingButton`, and `CosmeticThumbnailBox` adapt draw passes and texture resolutions dynamically.
7. **Settings & Diagnostics UI (`ui/screens/GraphicsDiagnosticsSheet.kt`)**
   - Manual `AUTO / HIGH / BALANCED / COMPATIBILITY` switcher and `GraphicsDiagnosticsDialog` with one-tap JSON clipboard copy and SAF file export (zero PII).
