package com.example.data.graphics

import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window
import com.example.domain.model.FrameTimingMetrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.ceil

/**
 * Lightweight frame timing telemetry collector backed by Window.OnFrameMetricsAvailableListener
 * (API 24+) with direct duration recording support for unit/stress tests.
 */
class FrameTimingMonitor {
    private val lock = Any()
    private val recentFrameMs = DoubleArray(WINDOW_CAPACITY)
    private var ringCursor = 0
    private var ringCount = 0

    private var totalFrames = 0L
    private var slowFramesOver16ms = 0L
    private var jankyFramesOver32ms = 0L
    private var frozenFramesOver700ms = 0L
    private var maxFrameMs = 0.0

    private val _metrics = MutableStateFlow(FrameTimingMetrics())
    val metrics: StateFlow<FrameTimingMetrics> = _metrics.asStateFlow()

    private var handlerThread: HandlerThread? = null
    private var metricsHandler: Handler? = null
    private var attachedWindow: Window? = null
    private var frameListener: Window.OnFrameMetricsAvailableListener? = null

    fun attachToWindow(window: Window) {
        if (attachedWindow === window) return
        detachFromWindow(attachedWindow)

        runCatching {
            val thread = handlerThread ?: HandlerThread("VocabloomFrameMetrics").also {
                it.start()
                handlerThread = it
                metricsHandler = Handler(it.looper)
            }
            val handler = metricsHandler ?: Handler(thread.looper).also { metricsHandler = it }
            val listener = Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
                val totalNs = frameMetrics.getMetric(FrameMetrics.TOTAL_DURATION)
                if (totalNs > 0L) {
                    recordFrameDurationNs(totalNs)
                }
            }
            window.addOnFrameMetricsAvailableListener(listener, handler)
            attachedWindow = window
            frameListener = listener
        }
    }

    fun detachFromWindow(window: Window? = attachedWindow) {
        val target = window ?: return
        val listener = frameListener
        if (listener != null) {
            runCatching { target.removeOnFrameMetricsAvailableListener(listener) }
        }
        if (attachedWindow === target) {
            attachedWindow = null
            frameListener = null
        }
    }

    fun release() {
        detachFromWindow(attachedWindow)
        runCatching { handlerThread?.quitSafely() }
        handlerThread = null
        metricsHandler = null
    }

    fun recordFrameDurationNs(durationNs: Long) {
        if (durationNs <= 0L) return
        val ms = durationNs / 1_000_000.0
        val snapshot: FrameTimingMetrics
        synchronized(lock) {
            totalFrames++
            if (ms > 16.67) slowFramesOver16ms++
            if (ms > 32.0) jankyFramesOver32ms++
            if (ms > 700.0) frozenFramesOver700ms++
            if (ms > maxFrameMs) maxFrameMs = ms

            recentFrameMs[ringCursor] = ms
            ringCursor = (ringCursor + 1) % WINDOW_CAPACITY
            if (ringCount < WINDOW_CAPACITY) ringCount++

            snapshot = computeSnapshotLocked()
        }
        _metrics.value = snapshot
    }

    fun reset() {
        synchronized(lock) {
            ringCursor = 0
            ringCount = 0
            totalFrames = 0L
            slowFramesOver16ms = 0L
            jankyFramesOver32ms = 0L
            frozenFramesOver700ms = 0L
            maxFrameMs = 0.0
        }
        _metrics.value = FrameTimingMetrics()
    }

    fun snapshot(): FrameTimingMetrics = synchronized(lock) { computeSnapshotLocked() }

    private fun computeSnapshotLocked(): FrameTimingMetrics {
        if (ringCount == 0) return FrameTimingMetrics()
        val sample = DoubleArray(ringCount)
        var sum = 0.0
        for (i in 0 until ringCount) {
            val v = recentFrameMs[i]
            sample[i] = v
            sum += v
        }
        sample.sort()
        val avg = sum / ringCount
        val p95Index = (ceil(ringCount * 0.95).toInt() - 1).coerceIn(0, ringCount - 1)
        val p95 = sample[p95Index]
        val estFps = if (avg > 0.0) (1000.0 / avg).coerceAtMost(120.0) else 0.0

        return FrameTimingMetrics(
            totalFrames = totalFrames,
            slowFramesOver16ms = slowFramesOver16ms,
            jankyFramesOver32ms = jankyFramesOver32ms,
            frozenFramesOver700ms = frozenFramesOver700ms,
            avgFrameMs = avg,
            p95FrameMs = p95,
            maxFrameMs = maxFrameMs,
            estimatedFps = estFps
        )
    }

    companion object {
        private const val WINDOW_CAPACITY = 240
    }
}
