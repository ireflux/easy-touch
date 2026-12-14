package dev.luna.easytouch.actions

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import dev.luna.easytouch.R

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
    val requiresAccessibility: Boolean = false,
)

object Actions {
    val home = ActionSpec("home", R.string.action_home, Icons.Rounded.Home, ActionType.SYSTEM, true)
    val back = ActionSpec("back", R.string.action_back, Icons.AutoMirrored.Rounded.ArrowBack, ActionType.SYSTEM, true)
    val recents = ActionSpec("recents", R.string.action_recents, Icons.Rounded.History, ActionType.SYSTEM, true)
    val notifications = ActionSpec(
        "notifications", R.string.action_notifications, Icons.Rounded.Notifications, ActionType.SYSTEM, true
    )
    val quickSettings = ActionSpec(
        "quick_settings", R.string.action_quick_settings, Icons.Rounded.Settings, ActionType.SYSTEM, true
    )
    val power = ActionSpec(
        "power", R.string.action_power, Icons.Rounded.PowerSettingsNew, ActionType.SYSTEM, true
    )
    val lock = ActionSpec("lock", R.string.action_lock, Icons.Rounded.Lock, ActionType.SYSTEM, true)
    val screenshot = ActionSpec(
        "screenshot", R.string.action_screenshot, Icons.Rounded.Screenshot, ActionType.SYSTEM, true
    )
    val splitScreen = ActionSpec(
        "split_screen", R.string.action_split_screen, Icons.Rounded.Splitscreen, ActionType.SYSTEM, true
    )
    val volume = ActionSpec("volume", R.string.action_volume, Icons.AutoMirrored.Rounded.VolumeUp, ActionType.VOLUME)
    val brightness = ActionSpec(
        "brightness", R.string.action_brightness, Icons.Rounded.Brightness6, ActionType.BRIGHTNESS
    )
    val flashlight = ActionSpec(
        "flashlight", R.string.action_flashlight, Icons.Rounded.FlashlightOn, ActionType.FLASHLIGHT
    )
    val apps = ActionSpec("apps", R.string.action_apps, Icons.Rounded.Apps, ActionType.APPS)
    val search = ActionSpec("search", R.string.action_search, Icons.Rounded.Search, ActionType.SEARCH)
    val wifi = ActionSpec("wifi", R.string.action_wifi, Icons.Rounded.Wifi, ActionType.WIFI)
    val bluetooth = ActionSpec(
        "bluetooth", R.string.action_bluetooth, Icons.Rounded.Bluetooth, ActionType.BLUETOOTH
    )
    val settings = ActionSpec(
        "settings", R.string.action_settings, Icons.Rounded.Settings, ActionType.SETTINGS
    )
    val hide = ActionSpec(
        "hide", R.string.action_hide, Icons.Rounded.VisibilityOff, ActionType.HIDE
    )

    val builtIns: List<ActionSpec> = listOf(
        home, back, recents, notifications, quickSettings, power, lock, screenshot, splitScreen,
        volume, brightness, flashlight, apps, search, wifi, bluetooth, settings, hide,
    )

    private val byId = builtIns.associateBy { it.id }

    fun find(id: String): ActionSpec? = byId[id]
}