package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject

enum class GraphicsProfile(val labelEn: String, val labelTh: String) {
    HIGH("High", "สูง"),
    BALANCED("Balanced", "สมดุล"),
    COMPATIBILITY("Compatibility", "เข้ากันได้สูงสุด")
}

enum class GraphicsProfileMode(val labelEn: String, val labelTh: String) {
    AUTO("Auto (Recommended)", "อัตโนมัติ (แนะนำ)"),
    HIGH("High", "สูง"),
    BALANCED("Balanced", "สมดุล"),
    COMPATIBILITY("Compatibility", "เข้ากันได้สูงสุด");

    fun toForcedProfileOrNull(): GraphicsProfile? = when (this) {
        AUTO -> null
        HIGH -> GraphicsProfile.HIGH
        BALANCED -> GraphicsProfile.BALANCED
        COMPATIBILITY -> GraphicsProfile.COMPATIBILITY
    }
}

enum class GpuVendorFamily {
    ADRENO,
    MALI,
    POWERVR,
    ANGLE_EMULATOR,
    UNKNOWN
}

enum class DriverVerificationStatus {
    VERIFIED_ON_DEVICE,
    RUNTIME_PROBED,
    SIMULATED_CAPABILITY,
    UNVERIFIED
}

data class GraphicsRuntimeConfig(
    val activeProfile: GraphicsProfile,
    val maxMascotLayerDimPx: Int,
    val maxThumbnailDimPx: Int,
    val maxParticles: Int,
    val enableHardwareShadows: Boolean,
    val enableHighlightBevelGradient: Boolean,
    val enableOuterAuraGlow: Boolean,
    val maxTextureBudgetBytes: Int,
    val allowRgb565ForOpaque: Boolean,
    val stepAnimationFps: Int
) {
    companion object {
        fun forProfile(
            profile: GraphicsProfile,
            maxTextureSize: Int = 4096,
            deviceMaxHeapBytes: Long = Runtime.getRuntime().maxMemory()
        ): GraphicsRuntimeConfig {
            val safeHeap = deviceMaxHeapBytes.coerceAtLeast(64L * 1024L * 1024L)
            val baseBudget = when (profile) {
                GraphicsProfile.HIGH -> (safeHeap / 12L).coerceIn(8L * 1024L * 1024L, 24L * 1024L * 1024L)
                GraphicsProfile.BALANCED -> (safeHeap / 16L).coerceIn(6L * 1024L * 1024L, 14L * 1024L * 1024L)
                GraphicsProfile.COMPATIBILITY -> (safeHeap / 24L).coerceIn(4L * 1024L * 1024L, 8L * 1024L * 1024L)
            }.toInt()

            val clampedMaxTex = maxTextureSize.coerceAtLeast(512)
            return when (profile) {
                GraphicsProfile.HIGH -> GraphicsRuntimeConfig(
                    activeProfile = profile,
                    maxMascotLayerDimPx = minOf(512, clampedMaxTex),
                    maxThumbnailDimPx = minOf(160, clampedMaxTex),
                    maxParticles = 12,
                    enableHardwareShadows = true,
                    enableHighlightBevelGradient = true,
                    enableOuterAuraGlow = true,
                    maxTextureBudgetBytes = baseBudget,
                    allowRgb565ForOpaque = false,
                    stepAnimationFps = 60
                )
                GraphicsProfile.BALANCED -> GraphicsRuntimeConfig(
                    activeProfile = profile,
                    maxMascotLayerDimPx = minOf(384, clampedMaxTex),
                    maxThumbnailDimPx = minOf(128, clampedMaxTex),
                    maxParticles = 8,
                    enableHardwareShadows = false,
                    enableHighlightBevelGradient = true,
                    enableOuterAuraGlow = true,
                    maxTextureBudgetBytes = baseBudget,
                    allowRgb565ForOpaque = false,
                    stepAnimationFps = 60
                )
                GraphicsProfile.COMPATIBILITY -> GraphicsRuntimeConfig(
                    activeProfile = profile,
                    maxMascotLayerDimPx = minOf(256, clampedMaxTex),
                    maxThumbnailDimPx = minOf(96, clampedMaxTex),
                    maxParticles = 4,
                    enableHardwareShadows = false,
                    enableHighlightBevelGradient = false,
                    enableOuterAuraGlow = false,
                    maxTextureBudgetBytes = baseBudget,
                    allowRgb565ForOpaque = true,
                    stepAnimationFps = 30
                )
            }
        }
    }
}

data class GpuCapabilitiesSnapshot(
    val vendor: String = "Unknown",
    val renderer: String = "Unknown",
    val glVersion: String = "Unknown",
    val glslVersion: String = "Unknown",
    val driverInfo: String = "HWUI/Skia Compose Canvas",
    val graphicsApi: String = "HWUI/Skia",
    val maxTextureSize: Int = 2048,
    val supportsAstc: Boolean = false,
    val supportsEtc2: Boolean = false,
    val supportsFloatTextures: Boolean = false,
    val supportsNpot: Boolean = true,
    val isHardwareAccelerated: Boolean = true,
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val memoryClassMb: Int = 0,
    val isLowRamDevice: Boolean = false,
    val detectedFamily: GpuVendorFamily = GpuVendorFamily.UNKNOWN,
    val recommendedProfile: GraphicsProfile = GraphicsProfile.BALANCED,
    val selectionReasons: List<String> = emptyList(),
    val powerVrPhysicalStatus: DriverVerificationStatus = DriverVerificationStatus.UNVERIFIED,
    val isHeadlessFallback: Boolean = false
)

data class FrameTimingMetrics(
    val totalFrames: Long = 0L,
    val slowFramesOver16ms: Long = 0L,
    val jankyFramesOver32ms: Long = 0L,
    val frozenFramesOver700ms: Long = 0L,
    val avgFrameMs: Double = 0.0,
    val p95FrameMs: Double = 0.0,
    val maxFrameMs: Double = 0.0,
    val estimatedFps: Double = 0.0
)

data class TextureCacheStats(
    val entryCount: Int = 0,
    val pixelMemoryBytes: Int = 0,
    val maxBudgetBytes: Int = 0,
    val hitCount: Int = 0,
    val missCount: Int = 0,
    val evictions: Int = 0,
    val decodeErrors: Int = 0,
    val trimmedCount: Int = 0,
    val reusedBitmapCount: Int = 0
) {
    val hitRatePercent: Int
        get() {
            val total = hitCount + missCount
            return if (total <= 0) 0 else ((hitCount * 100.0) / total).toInt().coerceIn(0, 100)
        }
}

data class ShaderCompatibilityReport(
    val usesSkiaComposeCanvas: Boolean,
    val supportsRuntimeAgsl: Boolean,
    val allowRadialAuraShader: Boolean,
    val allowBevelGradientShader: Boolean,
    val allowHardwareShadowPass: Boolean,
    val recommendedFragmentPrecision: String
)

data class GraphicsDiagnosticsReport(
    val deviceManufacturer: String,
    val deviceModel: String,
    val androidRelease: String,
    val sdkInt: Int,
    val appVersion: String,
    val capabilities: GpuCapabilitiesSnapshot,
    val overrideMode: GraphicsProfileMode,
    val activeProfile: GraphicsProfile,
    val runtimeConfig: GraphicsRuntimeConfig,
    val shaderReport: ShaderCompatibilityReport,
    val frameTiming: FrameTimingMetrics,
    val textureStats: TextureCacheStats,
    val recentGraphicsIssues: List<String>,
    val exportedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun toDiagnosticJson(): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAtEpochMs", exportedAtEpochMs)
        root.put("appVersion", appVersion)

        val deviceObj = JSONObject().apply {
            put("manufacturer", deviceManufacturer)
            put("model", deviceModel)
            put("androidRelease", androidRelease)
            put("sdkInt", sdkInt)
        }
        root.put("device", deviceObj)

        val gpuObj = JSONObject().apply {
            put("vendor", capabilities.vendor)
            put("renderer", capabilities.renderer)
            put("glVersion", capabilities.glVersion)
            put("glslVersion", capabilities.glslVersion)
            put("graphicsApi", capabilities.graphicsApi)
            put("driverInfo", capabilities.driverInfo)
            put("detectedFamily", capabilities.detectedFamily.name)
            put("maxTextureSize", capabilities.maxTextureSize)
            put("supportsAstc", capabilities.supportsAstc)
            put("supportsEtc2", capabilities.supportsEtc2)
            put("supportsFloatTextures", capabilities.supportsFloatTextures)
            put("supportsNpot", capabilities.supportsNpot)
            put("isHardwareAccelerated", capabilities.isHardwareAccelerated)
            put("totalRamMb", capabilities.totalRamMb)
            put("availableRamMb", capabilities.availableRamMb)
            put("memoryClassMb", capabilities.memoryClassMb)
            put("isLowRamDevice", capabilities.isLowRamDevice)
            put("recommendedProfile", capabilities.recommendedProfile.name)
            put("powerVrPhysicalStatus", capabilities.powerVrPhysicalStatus.name)
            put("isHeadlessFallback", capabilities.isHeadlessFallback)
            put("selectionReasons", JSONArray(capabilities.selectionReasons))
        }
        root.put("gpuCapabilities", gpuObj)

        val profileObj = JSONObject().apply {
            put("overrideMode", overrideMode.name)
            put("activeProfile", activeProfile.name)
            put("maxMascotLayerDimPx", runtimeConfig.maxMascotLayerDimPx)
            put("maxThumbnailDimPx", runtimeConfig.maxThumbnailDimPx)
            put("maxParticles", runtimeConfig.maxParticles)
            put("enableHardwareShadows", runtimeConfig.enableHardwareShadows)
            put("enableHighlightBevelGradient", runtimeConfig.enableHighlightBevelGradient)
            put("enableOuterAuraGlow", runtimeConfig.enableOuterAuraGlow)
            put("maxTextureBudgetBytes", runtimeConfig.maxTextureBudgetBytes)
            put("stepAnimationFps", runtimeConfig.stepAnimationFps)
        }
        root.put("runtimeProfile", profileObj)

        val shaderObj = JSONObject().apply {
            put("usesSkiaComposeCanvas", shaderReport.usesSkiaComposeCanvas)
            put("supportsRuntimeAgsl", shaderReport.supportsRuntimeAgsl)
            put("allowRadialAuraShader", shaderReport.allowRadialAuraShader)
            put("allowBevelGradientShader", shaderReport.allowBevelGradientShader)
            put("allowHardwareShadowPass", shaderReport.allowHardwareShadowPass)
            put("recommendedFragmentPrecision", shaderReport.recommendedFragmentPrecision)
        }
        root.put("shaderCompatibility", shaderObj)

        val frameObj = JSONObject().apply {
            put("totalFrames", frameTiming.totalFrames)
            put("slowFramesOver16ms", frameTiming.slowFramesOver16ms)
            put("jankyFramesOver32ms", frameTiming.jankyFramesOver32ms)
            put("frozenFramesOver700ms", frameTiming.frozenFramesOver700ms)
            put("avgFrameMs", frameTiming.avgFrameMs)
            put("p95FrameMs", frameTiming.p95FrameMs)
            put("maxFrameMs", frameTiming.maxFrameMs)
            put("estimatedFps", frameTiming.estimatedFps)
        }
        root.put("frameTiming", frameObj)

        val texObj = JSONObject().apply {
            put("entryCount", textureStats.entryCount)
            put("pixelMemoryBytes", textureStats.pixelMemoryBytes)
            put("maxBudgetBytes", textureStats.maxBudgetBytes)
            put("hitCount", textureStats.hitCount)
            put("missCount", textureStats.missCount)
            put("hitRatePercent", textureStats.hitRatePercent)
            put("evictions", textureStats.evictions)
            put("decodeErrors", textureStats.decodeErrors)
            put("trimmedCount", textureStats.trimmedCount)
            put("reusedBitmapCount", textureStats.reusedBitmapCount)
        }
        root.put("textureCache", texObj)

        root.put("recentGraphicsIssues", JSONArray(recentGraphicsIssues))
        return root.toString(2)
    }

    fun toReadableSummary(isThai: Boolean): String {
        val sb = StringBuilder()
        if (isThai) {
            sb.appendLine("อุปกรณ์: $deviceManufacturer $deviceModel (Android $androidRelease / SDK $sdkInt)")
            sb.appendLine("GPU: ${capabilities.vendor} — ${capabilities.renderer} (${capabilities.detectedFamily.name})")
            sb.appendLine("API: ${capabilities.glVersion} | Max Texture: ${capabilities.maxTextureSize}px")
            sb.appendLine("RAM: ${capabilities.availableRamMb} MB ว่าง / ${capabilities.totalRamMb} MB ทั้งหมด (LowRAM=${capabilities.isLowRamDevice})")
            sb.appendLine("โปรไฟล์กราฟิก: ${activeProfile.labelTh} (ตั้งค่า: ${overrideMode.labelTh}, แนะนำ: ${capabilities.recommendedProfile.labelTh})")
            sb.appendLine("PowerVR Physical Status: ${capabilities.powerVrPhysicalStatus.name}")
            sb.appendLine("เฟรม: ${frameTiming.totalFrames} | เฉลี่ย ${String.format("%.1f", frameTiming.avgFrameMs)}ms | P95 ${String.format("%.1f", frameTiming.p95FrameMs)}ms | Jank>32ms: ${frameTiming.jankyFramesOver32ms}")
            sb.appendLine("แคช Texture: ${textureStats.entryCount} รายการ (${textureStats.pixelMemoryBytes / 1024} / ${textureStats.maxBudgetBytes / 1024} KB, Hit ${textureStats.hitRatePercent}%)")
        } else {
            sb.appendLine("Device: $deviceManufacturer $deviceModel (Android $androidRelease / SDK $sdkInt)")
            sb.appendLine("GPU: ${capabilities.vendor} — ${capabilities.renderer} (${capabilities.detectedFamily.name})")
            sb.appendLine("API: ${capabilities.glVersion} | Max Texture: ${capabilities.maxTextureSize}px")
            sb.appendLine("RAM: ${capabilities.availableRamMb} MB free / ${capabilities.totalRamMb} MB total (LowRAM=${capabilities.isLowRamDevice})")
            sb.appendLine("Graphics Profile: ${activeProfile.labelEn} (Mode: ${overrideMode.labelEn}, Recommended: ${capabilities.recommendedProfile.labelEn})")
            sb.appendLine("PowerVR Physical Status: ${capabilities.powerVrPhysicalStatus.name}")
            sb.appendLine("Frames: ${frameTiming.totalFrames} | Avg ${String.format("%.1f", frameTiming.avgFrameMs)}ms | P95 ${String.format("%.1f", frameTiming.p95FrameMs)}ms | Jank>32ms: ${frameTiming.jankyFramesOver32ms}")
            sb.appendLine("Texture Cache: ${textureStats.entryCount} items (${textureStats.pixelMemoryBytes / 1024} / ${textureStats.maxBudgetBytes / 1024} KB, Hit ${textureStats.hitRatePercent}%)")
        }
        return sb.toString().trim()
    }
}
