package com.example.data.graphics

import android.os.Build
import com.example.domain.model.GpuCapabilitiesSnapshot
import com.example.domain.model.GraphicsProfile
import com.example.domain.model.GraphicsRuntimeConfig
import com.example.domain.model.ShaderCompatibilityReport
import kotlin.math.floor

/**
 * Validates Compose/HWUI shader and animation-pacing feature compatibility against detected
 * GPU capabilities and the active GraphicsRuntimeConfig.
 */
object GraphicsShaderCompat {

    fun buildReport(
        capabilities: GpuCapabilitiesSnapshot,
        config: GraphicsRuntimeConfig
    ): ShaderCompatibilityReport {
        val supportsRuntimeAgsl = Build.VERSION.SDK_INT >= 33 &&
            config.activeProfile == GraphicsProfile.HIGH &&
            !capabilities.isHeadlessFallback

        val precision = if (capabilities.supportsFloatTextures) "highp" else "mediump"
        return ShaderCompatibilityReport(
            usesSkiaComposeCanvas = true,
            supportsRuntimeAgsl = supportsRuntimeAgsl,
            allowRadialAuraShader = config.enableOuterAuraGlow,
            allowBevelGradientShader = config.enableHighlightBevelGradient,
            allowHardwareShadowPass = config.enableHardwareShadows,
            recommendedFragmentPrecision = precision
        )
    }

    /**
     * Quantizes animation phase to target step FPS (e.g., 30fps on COMPATIBILITY) to lower
     * redundant GPU DrawNode invalidations on slower mobile GPUs while keeping motion smooth.
     */
    fun quantizeAnimationPhase(
        rawPhase: Float,
        stepFps: Int,
        cycleDurationMs: Int
    ): Float {
        val clamped = rawPhase.coerceIn(0f, 1f)
        if (stepFps >= 60 || cycleDurationMs <= 0) return clamped
        val totalSteps = ((cycleDurationMs / 1000f) * stepFps).coerceAtLeast(6f)
        return (floor(clamped * totalSteps) / totalSteps).coerceIn(0f, 1f)
    }
}
