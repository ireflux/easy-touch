package dev.luna.easytouch.overlay

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow

object OverlayRuntime {
    val running = MutableStateFlow(false)
    val bubbleHidden = MutableStateFlow(false)
    val accessibilityConnected = MutableStateFlow(false)
    val activityForeground = MutableStateFlow(false)

    private val activityCount = AtomicInteger(0)

    fun activityStarted() {
        activityCount.incrementAndGet()
        activityForeground.value = true
    }

    fun activityStopped() {
        val remaining = activityCount.updateAndGet { count -> (count - 1).coerceAtLeast(0) }
        activityForeground.value = remaining > 0
    }
}
