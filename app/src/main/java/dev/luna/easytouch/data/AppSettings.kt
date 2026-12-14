package dev.luna.easytouch.data

import kotlinx.serialization.Serializable

@Serializable
data class PanelItem(
    val action: String,
    val arg: String? = null,
) {
    val key: String get() = if (arg.isNullOrBlank()) action else "$action:$arg"
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class BubbleSide { LEFT, RIGHT }

data class AppSettings(
    val serviceEnabled: Boolean = false,
    val panelItems: List<PanelItem> = DefaultPanel.items,
    val bubbleSizeDp: Int = 52,
    val bubbleOpacity: Float = 1f,
    val panelOpacity: Float = 1f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val haptics: Boolean = true,
    val smartPlacement: Boolean = true,
    val bubbleSide: BubbleSide = BubbleSide.RIGHT,
    val bubbleY: Float = 0.55f,
    val longPressAction: String = ACTION_SETTINGS,
)

object DefaultPanel {
    val items: List<PanelItem> = listOf(
        PanelItem("home"),
        PanelItem("back"),
        PanelItem("recents"),
        PanelItem("notifications"),
        PanelItem("screenshot"),
        PanelItem("volume"),
        PanelItem("apps"),
        PanelItem("lock"),
        PanelItem("brightness"),
        PanelItem("flashlight"),
        PanelItem("quick_settings"),
        PanelItem("power"),
        PanelItem("wifi"),
        PanelItem("bluetooth"),
        PanelItem("search"),
        PanelItem(ACTION_SETTINGS),
    )
}

const val ACTIONS_PER_PAGE = 8
const val MAX_PANEL_ITEMS = 40
const val ACTION_APP = "app"
const val ACTION_NONE = "none"
const val ACTION_SETTINGS = "settings"