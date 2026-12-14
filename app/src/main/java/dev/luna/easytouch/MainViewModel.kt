package dev.luna.easytouch

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.luna.easytouch.data.AppSettings
import dev.luna.easytouch.data.SettingsRepository
import dev.luna.easytouch.data.ThemeMode
import dev.luna.easytouch.overlay.OverlayRuntime
import dev.luna.easytouch.overlay.OverlayService
import dev.luna.easytouch.util.PermissionSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository.get(application)

    val settings = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings(),
    )

    val permissions = MutableStateFlow(PermissionSnapshot.read(application))
    val running = OverlayRuntime.running
    val bubbleHidden = OverlayRuntime.bubbleHidden

    fun refreshPermissions() {
        permissions.value = PermissionSnapshot.read(getApplication())
        if (!permissions.value.overlay && running.value) {
            OverlayService.stop(getApplication())
            viewModelScope.launch { repository.setServiceEnabled(false) }
        }
    }

    fun setServiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setServiceEnabled(enabled)
            if (enabled) {
                OverlayService.start(getApplication())
            } else {
                OverlayService.stop(getApplication())
            }
        }
    }

    fun ensureService() {
        if (permissions.value.overlay && settings.value.serviceEnabled && !running.value) {
            OverlayService.start(getApplication())
        }
    }

    fun showBubble() {
        OverlayService.showBubble(getApplication())
    }

    fun setBubbleSize(sizeDp: Int) {
        viewModelScope.launch { repository.setBubbleSize(sizeDp) }
    }

    fun setBubbleOpacity(opacity: Float) {
        viewModelScope.launch { repository.setBubbleOpacity(opacity) }
    }

    fun setPanelOpacity(opacity: Float) {
        viewModelScope.launch { repository.setPanelOpacity(opacity) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.setHaptics(enabled) }
    }

    fun setSmartPlacement(enabled: Boolean) {
        viewModelScope.launch { repository.setSmartPlacement(enabled) }
    }

    fun setLongPressAction(action: String) {
        viewModelScope.launch { repository.setLongPressAction(action) }
    }
}
