package dev.luna.easytouch.actions

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object FlashlightController {

    private const val TAG = "FlashlightController"

    private val _isOn = MutableStateFlow(false)
    val isOn: StateFlow<Boolean> = _isOn.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var manager: CameraManager? = null
    private var cameraId: String? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == cameraId) _isOn.value = enabled
        }

        override fun onTorchModeUnavailable(id: String) {
            if (id == cameraId) _isOn.value = false
        }
    }

    @Synchronized
    fun startTracking(context: Context) {
        ensureTrackingLocked(context)
    }

    @Synchronized
    fun shutdown() {
        val cameraManager = manager
        if (_isOn.value) {
            val id = cameraId ?: cameraManager?.let(::findFlashCamera)
            if (cameraManager != null && id != null) {
                runCatching { cameraManager.setTorchMode(id, false) }
            }
        }
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
        _isOn.value = false
        manager = null
        cameraId = null
    }

    @Synchronized
    fun toggle(context: Context): Boolean {
        ensureTrackingLocked(context)
        val cameraManager = manager ?: return false
        val id = cameraId ?: findFlashCamera(cameraManager)?.also { cameraId = it } ?: return false
        val target = !_isOn.value
        return try {
            cameraManager.setTorchMode(id, target)
            _isOn.value = target
            true
        } catch (error: Exception) {
            Log.w(TAG, "Unable to toggle torch", error)
            false
        }
    }

    @Synchronized
    fun turnOff(context: Context) {
        if (!_isOn.value) return
        ensureTrackingLocked(context)
        val cameraManager = manager ?: return
        val id = cameraId ?: findFlashCamera(cameraManager) ?: return
        runCatching { cameraManager.setTorchMode(id, false) }
        _isOn.value = false
    }

    private fun ensureTrackingLocked(context: Context) {
        if (manager != null) return
        val app = context.applicationContext
        val cameraManager = app.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        manager = cameraManager
        cameraId = findFlashCamera(cameraManager)
        runCatching { cameraManager.registerTorchCallback(torchCallback, mainHandler) }
            .onFailure { Log.w(TAG, "Unable to register torch callback", it) }
    }

    private fun findFlashCamera(manager: CameraManager): String? = runCatching {
        val candidates = manager.cameraIdList.mapNotNull { id ->
            val characteristics = runCatching { manager.getCameraCharacteristics(id) }.getOrNull()
                ?: return@mapNotNull null
            if (characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) != true) {
                return@mapNotNull null
            }
            id to characteristics
        }
        (candidates.firstOrNull {
            it.second.get(CameraCharacteristics.LENS_FACING) ==
                CameraCharacteristics.LENS_FACING_BACK
        } ?: candidates.firstOrNull())?.first
    }.getOrNull()
}
