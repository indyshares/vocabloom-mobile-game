package com.example.data.graphics

import android.app.ActivityManager
import android.content.Context
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.Build
import com.example.domain.model.DriverVerificationStatus
import com.example.domain.model.GpuCapabilitiesSnapshot
import com.example.domain.model.GpuVendorFamily
import com.example.domain.model.GraphicsProfile
import com.example.domain.model.GraphicsProfileMode
import com.example.domain.model.GraphicsRuntimeConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Capability-based GPU inspection and profile selection service.
 *
 * Queries real device EGL/GLES capabilities (with clean offscreen pbuffer teardown and safe
 * headless/Robolectric fallback) plus system memory pressure via ActivityManager. Profile tiering
 * is driven by measured hardware capabilities and targeted driver-quirk thresholds rather than
 * hardcoded blanket vendor blacklists.
 */
class GpuCapabilityService(
    private val context: Context,
    private val glProbe: () -> GlProbeResult = { queryGlCapabilitiesSafely() }
) {
    data class GlProbeResult(
        val vendor: String,
        val renderer: String,
        val glVersion: String,
        val glslVersion: String,
        val extensions: String,
        val maxTextureSize: Int,
        val isHeadlessFallback: Boolean
    )

    private val recentIssuesLock = Any()
    private val recentIssues = ArrayDeque<String>(MAX_RECORDED_ISSUES)

    private val _capabilities = MutableStateFlow(probeAndBuildSnapshot())
    val capabilities: StateFlow<GpuCapabilitiesSnapshot> = _capabilities.asStateFlow()

    fun refreshCapabilities(): GpuCapabilitiesSnapshot {
        val snap = probeAndBuildSnapshot()
        _capabilities.value = snap
        return snap
    }

    fun resolveRuntimeConfig(mode: GraphicsProfileMode): GraphicsRuntimeConfig {
        val snap = _capabilities.value
        val activeProfile = mode.toForcedProfileOrNull() ?: snap.recommendedProfile
        return GraphicsRuntimeConfig.forProfile(
            profile = activeProfile,
            maxTextureSize = snap.maxTextureSize
        )
    }

    fun recordIssue(message: String) {
        if (message.isBlank()) return
        synchronized(recentIssuesLock) {
            if (recentIssues.size >= MAX_RECORDED_ISSUES) {
                recentIssues.removeFirst()
            }
            recentIssues.addLast(message.take(240))
        }
    }

    fun getRecentIssues(): List<String> = synchronized(recentIssuesLock) {
        recentIssues.toList()
    }

    private fun probeAndBuildSnapshot(): GpuCapabilitiesSnapshot {
        val memoryInfo = ActivityManager.MemoryInfo()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        var totalRamMb = 0L
        var availableRamMb = 0L
        var memoryClassMb = 128
        var isLowRam = false
        if (am != null) {
            runCatching {
                am.getMemoryInfo(memoryInfo)
                totalRamMb = (memoryInfo.totalMem / (1024L * 1024L)).coerceAtLeast(0L)
                availableRamMb = (memoryInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)
                memoryClassMb = am.memoryClass.coerceAtLeast(64)
                isLowRam = am.isLowRamDevice || memoryInfo.lowMemory
            }
        }

        val gl = runCatching { glProbe() }.getOrElse { err ->
            recordIssue("EGL probe fallback: ${err.javaClass.simpleName}: ${err.message}")
            GlProbeResult(
                vendor = "Unavailable",
                renderer = "Headless/Fallback",
                glVersion = "Unavailable",
                glslVersion = "Unavailable",
                extensions = "",
                maxTextureSize = 2048,
                isHeadlessFallback = true
            )
        }

        val extLower = gl.extensions.lowercase(Locale.US)
        val supportsAstc = "texture_compression_astc" in extLower
        val supportsEtc2 = "etc2" in extLower || parseMajorGlesVersion(gl.glVersion) >= 3
        val supportsFloatTextures = "texture_float" in extLower || "color_buffer_float" in extLower ||
            parseMajorGlesVersion(gl.glVersion) >= 3
        val supportsNpot = "texture_npot" in extLower || parseMajorGlesVersion(gl.glVersion) >= 3
        val family = classifyVendorFamily(gl.vendor, gl.renderer)

        val powerVrStatus = when {
            family == GpuVendorFamily.POWERVR && !gl.isHeadlessFallback -> DriverVerificationStatus.RUNTIME_PROBED
            else -> DriverVerificationStatus.UNVERIFIED
        }

        val baseSnapshot = GpuCapabilitiesSnapshot(
            vendor = gl.vendor,
            renderer = gl.renderer,
            glVersion = gl.glVersion,
            glslVersion = gl.glslVersion,
            driverInfo = "HWUI/Skia Compose Canvas (${gl.glVersion})",
            graphicsApi = if (gl.isHeadlessFallback) "HWUI/Skia (EGL unavailable)" else "HWUI/Skia + ${gl.glVersion}",
            maxTextureSize = gl.maxTextureSize.coerceAtLeast(512),
            supportsAstc = supportsAstc,
            supportsEtc2 = supportsEtc2,
            supportsFloatTextures = supportsFloatTextures,
            supportsNpot = supportsNpot,
            isHardwareAccelerated = !gl.isHeadlessFallback,
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            memoryClassMb = memoryClassMb,
            isLowRamDevice = isLowRam,
            detectedFamily = family,
            powerVrPhysicalStatus = powerVrStatus,
            isHeadlessFallback = gl.isHeadlessFallback
        )

        val (recommended, reasons) = evaluateProfileFromCapabilities(baseSnapshot)
        return baseSnapshot.copy(
            recommendedProfile = recommended,
            selectionReasons = reasons
        )
    }

    companion object {
        private const val MAX_RECORDED_ISSUES = 20

        fun classifyVendorFamily(vendor: String, renderer: String): GpuVendorFamily {
            val combined = "$vendor $renderer".lowercase(Locale.US)
            return when {
                "angle" in combined || "swiftshader" in combined || "goldfish" in combined || "emulat" in combined ->
                    GpuVendorFamily.ANGLE_EMULATOR
                "adreno" in combined || "qualcomm" in combined -> GpuVendorFamily.ADRENO
                "mali" in combined || "arm" in combined || "immortalis" in combined -> GpuVendorFamily.MALI
                "powervr" in combined || "imagination" in combined || "rogue" in combined || "sgx" in combined ->
                    GpuVendorFamily.POWERVR
                else -> GpuVendorFamily.UNKNOWN
            }
        }

        fun parseMajorGlesVersion(glVersion: String): Int {
            val match = Regex("""(\d+)\.(\d+)""").find(glVersion) ?: return 2
            return match.groupValues.getOrNull(1)?.toIntOrNull() ?: 2
        }

        /**
         * Pure capability-driven profile selection (safe to call in unit tests with arbitrary snapshots).
         */
        fun evaluateProfileFromCapabilities(snapshot: GpuCapabilitiesSnapshot): Pair<GraphicsProfile, List<String>> {
            val reasons = mutableListOf<String>()
            val rendererLower = snapshot.renderer.lowercase(Locale.US)
            val glMajor = parseMajorGlesVersion(snapshot.glVersion)

            if (snapshot.isLowRamDevice) {
                reasons += "Device reports low-RAM configuration (ActivityManager.isLowRamDevice)"
            }
            if (snapshot.totalRamMb in 1L..2047L) {
                reasons += "Total system RAM (${snapshot.totalRamMb} MB) < 2048 MB"
            }
            if (snapshot.maxTextureSize < 2048) {
                reasons += "Max texture size (${snapshot.maxTextureSize}px) < 2048px"
            }
            if (!snapshot.isHeadlessFallback && glMajor < 3) {
                reasons += "OpenGL ES major version < 3.0 (${snapshot.glVersion})"
            }
            if (!snapshot.isHeadlessFallback && !snapshot.supportsEtc2) {
                reasons += "ETC2 compressed texture capability absent"
            }

            // Targeted legacy GPU / driver quirk rules (never blanket-blacklisting an entire vendor)
            val isLegacyAdreno = snapshot.detectedFamily == GpuVendorFamily.ADRENO &&
                Regex("""adreno[^\d]*(3\d\d|4\d\d|50[0-9]|51[02])""").containsMatchIn(rendererLower)
            if (isLegacyAdreno) {
                reasons += "Legacy Adreno 3xx/4xx/50x-512 tile-queue conservatism (${snapshot.renderer})"
            }

            val isLegacyPowerVr = snapshot.detectedFamily == GpuVendorFamily.POWERVR &&
                Regex("""(sgx|ge8[0-3]\d\d|g6\d\d\d|gm9\d\d\d)""").containsMatchIn(rendererLower)
            if (isLegacyPowerVr) {
                reasons += "PowerVR SGX/GE8xxx/Rogue conservative render-target rule (${snapshot.renderer})"
            }

            if (reasons.isNotEmpty()) {
                return GraphicsProfile.COMPATIBILITY to reasons
            }

            // Balanced tier criteria (mid-range memory pressure, missing ASTC, or mid-tier Adreno 610-619/Mali-G5x)
            val balancedReasons = mutableListOf<String>()
            if (snapshot.isHeadlessFallback) {
                balancedReasons += "Headless/test graphics probe fallback defaults safely to Balanced"
            }
            if (snapshot.totalRamMb in 2048L..4095L) {
                balancedReasons += "Total system RAM (${snapshot.totalRamMb} MB) in 2–4 GB mid-tier range"
            }
            if (snapshot.availableRamMb in 1L..450L) {
                balancedReasons += "Current available RAM (${snapshot.availableRamMb} MB) under 450 MB headroom"
            }
            if (!snapshot.isHeadlessFallback && !snapshot.supportsAstc) {
                balancedReasons += "ASTC texture compression extension not advertised"
            }
            val isMidTierAdreno = snapshot.detectedFamily == GpuVendorFamily.ADRENO &&
                Regex("""adreno[^\d]*(5[2-4]\d|61[0-9]|62[0-9])""").containsMatchIn(rendererLower)
            if (isMidTierAdreno) {
                balancedReasons += "Mid-tier Adreno (${snapshot.renderer}) avoids multi-pass HWUI shadow overdraw"
            }
            if (snapshot.detectedFamily == GpuVendorFamily.POWERVR) {
                balancedReasons += "PowerVR physical verification pending; avoiding redundant shadow passes"
            }
            if (Build.VERSION.SDK_INT < 29 && snapshot.detectedFamily == GpuVendorFamily.ADRENO) {
                balancedReasons += "Pre-Android 10 Adreno HWUI Skia Ganesh single-shadow optimization"
            }

            if (balancedReasons.isNotEmpty()) {
                return GraphicsProfile.BALANCED to balancedReasons
            }

            return GraphicsProfile.HIGH to listOf(
                "Capable GPU (${snapshot.renderer}), GLES ${glMajor}.x, MaxTexture=${snapshot.maxTextureSize}px, RAM=${snapshot.totalRamMb}MB"
            )
        }

        fun queryGlCapabilitiesSafely(): GlProbeResult {
            var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
            var context: EGLContext = EGL14.EGL_NO_CONTEXT
            var surface: EGLSurface = EGL14.EGL_NO_SURFACE
            return try {
                display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
                if (display == EGL14.EGL_NO_DISPLAY) {
                    return headlessFallback("EGL_NO_DISPLAY")
                }
                val version = IntArray(2)
                if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                    return headlessFallback("eglInitialize failed")
                }

                val attribList = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_NONE
                )
                val configs = arrayOfNulls<EGLConfig>(1)
                val numConfigs = IntArray(1)
                if (!EGL14.eglChooseConfig(display, attribList, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] <= 0) {
                    return headlessFallback("eglChooseConfig failed")
                }
                val config = configs[0] ?: return headlessFallback("EGLConfig null")

                val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
                context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
                if (context == EGL14.EGL_NO_CONTEXT) {
                    return headlessFallback("eglCreateContext failed")
                }

                val pbufferAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
                surface = EGL14.eglCreatePbufferSurface(display, config, pbufferAttribs, 0)
                if (surface == EGL14.EGL_NO_SURFACE) {
                    return headlessFallback("eglCreatePbufferSurface failed")
                }

                if (!EGL14.eglMakeCurrent(display, surface, surface, context)) {
                    return headlessFallback("eglMakeCurrent failed")
                }

                val vendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: "Unknown"
                val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "Unknown"
                val glVersion = GLES20.glGetString(GLES20.GL_VERSION) ?: "OpenGL ES 2.0"
                val glslVersion = GLES20.glGetString(GLES20.GL_SHADING_LANGUAGE_VERSION) ?: "OpenGL ES GLSL"
                val extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS) ?: ""
                val maxTex = IntArray(1)
                GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxTex, 0)
                val maxTextureSize = if (maxTex[0] > 0) maxTex[0] else 2048

                GlProbeResult(
                    vendor = vendor,
                    renderer = renderer,
                    glVersion = glVersion,
                    glslVersion = glslVersion,
                    extensions = extensions,
                    maxTextureSize = maxTextureSize,
                    isHeadlessFallback = false
                )
            } catch (_: Throwable) {
                headlessFallback("EGL exception")
            } finally {
                runCatching {
                    if (display != EGL14.EGL_NO_DISPLAY) {
                        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                        if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                        if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                        EGL14.eglTerminate(display)
                    }
                }
            }
        }

        private fun headlessFallback(reason: String) = GlProbeResult(
            vendor = "Unavailable ($reason)",
            renderer = "Headless/Test",
            glVersion = "Unavailable",
            glslVersion = "Unavailable",
            extensions = "",
            maxTextureSize = 2048,
            isHeadlessFallback = true
        )
    }
}
