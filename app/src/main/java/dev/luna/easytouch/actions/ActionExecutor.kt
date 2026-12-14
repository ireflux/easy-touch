package dev.luna.easytouch.actions

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.StringRes
import dev.luna.easytouch.MainActivity
import dev.luna.easytouch.R
import dev.luna.easytouch.accessibility.TouchAccessibilityService
import dev.luna.easytouch.data.ACTION_APP
import dev.luna.easytouch.data.PanelItem

sealed interface ActionResult {
    data object Success : ActionResult
    data class Failure(@param:StringRes val messageRes: Int) : ActionResult
}

object ActionExecutor {

    fun perform(context: Context, item: PanelItem): ActionResult {
        if (item.action == ACTION_APP) return launchApp(context, item.arg)
        val spec = Actions.find(item.action) ?: return ActionResult.Failure(R.string.error_action_failed)
        return when (spec.type) {
            ActionType.SYSTEM -> performGlobal(spec.id)
            ActionType.WIFI -> openIntent(context, Intent(Settings.ACTION_WIFI_SETTINGS))
            ActionType.BLUETOOTH -> openIntent(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            ActionType.SETTINGS -> openIntent(
                context,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
            else -> ActionResult.Failure(R.string.error_action_failed)
        }
    }

    fun report(context: Context, result: ActionResult) {
        if (result is ActionResult.Failure) {
            Toast.makeText(context, result.messageRes, Toast.LENGTH_SHORT).show()
        }
    }

    private fun performGlobal(id: String): ActionResult {
        val service = TouchAccessibilityService.instance
            ?: return ActionResult.Failure(R.string.error_accessibility_off)
        val action = when (id) {
            "home" -> AccessibilityService.GLOBAL_ACTION_HOME
            "back" -> AccessibilityService.GLOBAL_ACTION_BACK
            "recents" -> AccessibilityService.GLOBAL_ACTION_RECENTS
            "notifications" -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
            "quick_settings" -> AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
            "power" -> AccessibilityService.GLOBAL_ACTION_POWER_DIALOG
            "lock" -> AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
            "screenshot" -> AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
            "split_screen" -> AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN
            else -> return ActionResult.Failure(R.string.error_action_failed)
        }
        return if (service.performGlobalAction(action)) {
            ActionResult.Success
        } else {
            ActionResult.Failure(R.string.error_action_failed)
        }
    }

    private fun launchApp(context: Context, packageName: String?): ActionResult {
        if (packageName.isNullOrBlank()) return ActionResult.Failure(R.string.error_app_not_installed)
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return ActionResult.Failure(R.string.error_app_not_installed)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return openIntent(context, intent)
    }

    private fun openIntent(context: Context, intent: Intent): ActionResult {
        // A connected accessibility service is bound by the system, which lets it
        // start activities from the background on devices that restrict background
        // activity launches (MIUI/HyperOS, Android 14+).
        val starter = TouchAccessibilityService.instance ?: context
        return try {
            starter.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            ActionResult.Success
        } catch (_: Exception) {
            ActionResult.Failure(R.string.error_settings_unavailable)
        }
    }
}