package dev.luna.easytouch.actions

import android.accessibilityservice.AccessibilityService
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import dev.luna.easytouch.R
import dev.luna.easytouch.data.ActionIds

enum class ActionType {
    SYSTEM,
    VOLUME,
    BRIGHTNESS,
    FLASHLIGHT,
    APPS,
    SEARCH,
    WIFI,
    BLUETOOTH,
    SETTINGS,
    HIDE,
}

data class ActionSpec(
    val id: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val type: ActionType,
    val globalAction: Int? = null,
    val keepPanelOpen: Boolean = false,
) {
    val requiresAccessibility: Boolean get() = globalAction != null
}

object Actions {
    val home = ActionSpec(
        ActionIds.HOME,
        R.string.action_home,
        Icons.Rounded.Home,
        ActionType.SYSTEM,
        AccessibilityService.GLOBAL_ACTION_HOME,
    )
    val back = ActionSpec(
        ActionIds.BACK,
        R.string.action_back,
        Icons.AutoMirrored.Rounded.ArrowBack,
        ActionType.SYSTEM,
        AccessibilityService.GLOBAL_ACTION_BACK,
        keepPanelOpen = true,
    )
    val recents = ActionSpec(
        ActionIds.RECENTS,
        R.string.action_recents,
        Icons.Rounded.History,
        ActionType.SYSTEM,
        AccessibilityService.GLOBAL_ACTION_RECENTS,
    )
    val notifications = ActionSpec(
        ActionIds.NOTIFICATIONS,
        R.string.action_notifications,
        Icons.Rounded.Notifications,
        ActionType.SYSTEM,
        AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS,
    )
    val quickSettings = ActionSpec(
        ActionIds.QUICK_SETTINGS,
        R.string.action_quick_settings,
        Icons.Rounded.Settings,
        ActionType.SYSTEM,
        AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS,
    )
    val power = ActionSpec(
        ActionIds.POWER,
        R.string.action_power,
        Icons.Rounded.PowerSettingsNew,
        ActionType.SYSTEM,
        AccessibilityService.GLOBAL_ACTION_POWER_DIALOG,
    )
    val lock = ActionSpec(
        ActionIds.LOCK,
        R.string.action_lock,
        Icons.Rounded.Lock,
        ActionType.SYSTEM,
        AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN,
    )
    val screenshot = ActionSpec(
        ActionIds.SCREENSHOT,
        R.string.action_screenshot,
        Icons.Rounded.Screenshot,
        ActionType.SYSTEM,
        AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT,
    )
    val splitScreen = ActionSpec(
        ActionIds.SPLIT_SCREEN,
        R.string.action_split_screen,
        Icons.Rounded.Splitscreen,
        ActionType.SYSTEM,
        AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN,
    )
    val volume = ActionSpec(
        ActionIds.VOLUME,
        R.string.action_volume,
        Icons.AutoMirrored.Rounded.VolumeUp,
        ActionType.VOLUME,
    )
    val brightness = ActionSpec(
        ActionIds.BRIGHTNESS,
        R.string.action_brightness,
        Icons.Rounded.Brightness6,
        ActionType.BRIGHTNESS,
    )
    val flashlight = ActionSpec(
        ActionIds.FLASHLIGHT,
        R.string.action_flashlight,
        Icons.Rounded.FlashlightOn,
        ActionType.FLASHLIGHT,
    )
    val apps = ActionSpec(
        ActionIds.APPS,
        R.string.action_apps,
        Icons.Rounded.Apps,
        ActionType.APPS,
    )
    val search = ActionSpec(
        ActionIds.SEARCH,
        R.string.action_search,
        Icons.Rounded.Search,
        ActionType.SEARCH,
    )
    val wifi = ActionSpec(
        ActionIds.WIFI,
        R.string.action_wifi,
        Icons.Rounded.Wifi,
        ActionType.WIFI,
    )
    val bluetooth = ActionSpec(
        ActionIds.BLUETOOTH,
        R.string.action_bluetooth,
        Icons.Rounded.Bluetooth,
        ActionType.BLUETOOTH,
    )
    val settings = ActionSpec(
        ActionIds.SETTINGS,
        R.string.action_settings,
        Icons.Rounded.Settings,
        ActionType.SETTINGS,
    )
    val hide = ActionSpec(
        ActionIds.HIDE,
        R.string.action_hide,
        Icons.Rounded.VisibilityOff,
        ActionType.HIDE,
    )

    val builtIns: List<ActionSpec> = listOf(
        home, back, recents, notifications, quickSettings, power, lock, screenshot, splitScreen,
        volume, brightness, flashlight, apps, search, wifi, bluetooth, settings, hide,
    )

    private val byId = builtIns.associateBy { it.id }

    val longPressActions: List<ActionSpec> =
        ActionIds.longPressIds.mapNotNull { find(it) }

    fun find(id: String): ActionSpec? = byId[id]
}
