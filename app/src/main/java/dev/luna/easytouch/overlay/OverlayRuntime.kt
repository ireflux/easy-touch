package dev.luna.easytouch.overlay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object OverlayRuntime {
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _bubbleHidden = MutableStateFlow(false)
    val bubbleHidden: StateFlow<Boolean> = _bubbleHidden.asStateFlow()

    private val _activityForeground = MutableStateFlow(false)
    val activityForeground: StateFlow<Boolean> = _activityForeground.asStateFlow()

    internal fun setRunning(value: Boolean) {
        _running.value = value
    }

    internal fun setBubbleHidden(value: Boolean) {
        _bubbleHidden.value = value
    }

    internal fun setActivityForeground(value: Boolean) {
        _activityForeground.value = value
    }
}
