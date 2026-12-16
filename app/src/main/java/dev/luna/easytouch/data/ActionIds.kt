package dev.luna.easytouch.data

object ActionIds {
    const val HOME = "home"
    const val BACK = "back"
    const val RECENTS = "recents"
    const val NOTIFICATIONS = "notifications"
    const val QUICK_SETTINGS = "quick_settings"
    const val POWER = "power"
    const val LOCK = "lock"
    const val SCREENSHOT = "screenshot"
    const val SPLIT_SCREEN = "split_screen"
    const val VOLUME = "volume"
    const val BRIGHTNESS = "brightness"
    const val FLASHLIGHT = "flashlight"
    const val APPS = "apps"
    const val SEARCH = "search"
    const val WIFI = "wifi"
    const val BLUETOOTH = "bluetooth"
    const val SETTINGS = "settings"
    const val HIDE = "hide"
    const val APP = "app"
    const val NONE = "none"

    val longPressIds: List<String> = listOf(
        NONE,
        SETTINGS,
        HOME,
        BACK,
        RECENTS,
        NOTIFICATIONS,
        LOCK,
    )
}
