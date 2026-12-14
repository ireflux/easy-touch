package dev.luna.easytouch.actions

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Log

object FlashlightController {

    private const val TAG = "FlashlightController"

    @Volatile
    var isOn: Boolean = false
        private set

    fun toggle(context: Context): Boolean {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        val cameraId = findFlashCamera(manager) ?: return false
        return try {
            val target = !isOn
            manager.setTorchMode(cameraId, target)
            isOn = target
            true
        } catch (error: Exception) {
            Log.w(TAG, "Unable to toggle torch", error)
            false
        }
    }

    fun turnOff(context: Context) {
        if (!isOn) return
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val cameraId = findFlashCamera(manager) ?: return
        runCatching { manager.setTorchMode(cameraId, false) }
        isOn = false
    }

    private fun findFlashCamera(manager: CameraManager): String? =
        runCatching {
            manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
}
