package dev.luna.easytouch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dev.luna.easytouch.data.SettingsRepository
import dev.luna.easytouch.overlay.OverlayService
import kotlinx.coroutines.launch

/**
 * Restores the overlay service after a reboot or an app update, but only if the
 * user had left the floating panel enabled.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        val appContext = context.applicationContext
        val applicationScope = (appContext as? EasyTouchApp)?.applicationScope ?: return
        val pendingResult = goAsync()
        applicationScope.launch {
            try {
                if (SettingsRepository.get(appContext).isServiceEnabled()) {
                    OverlayService.start(appContext)
                }
            } catch (error: Exception) {
                Log.w(TAG, "Unable to restore overlay service", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"

        internal val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON",
        )
    }
}
