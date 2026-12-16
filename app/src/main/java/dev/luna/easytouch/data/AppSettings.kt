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
    val bubbleHidden: Boolean = false,
    val bubbleSizeDp: Int = SettingsLimits.DEFAULT_BUBBLE_SIZE_DP,
    val bubbleOpacity: Float = 1f,
    val panelOpacity: Float = 1f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val haptics: Boolean = true,
    val smartPlacement: Boolean = true,
    val bubbleSide: BubbleSide = BubbleSide.RIGHT,
    val bubbleY: Float = 0.55f,
    val longPressAction: String = ActionIds.SETTINGS,
)

object DefaultPanel {
    val items: List<PanelItem> = listOf(
        PanelItem(ActionIds.HOME),
        PanelItem(ActionIds.BACK),
        PanelItem(ActionIds.RECENTS),
        PanelItem(ActionIds.NOTIFICATIONS),
        PanelItem(ActionIds.SCREENSHOT),
        PanelItem(ActionIds.VOLUME),
        PanelItem(ActionIds.APPS),
        PanelItem(ActionIds.LOCK),
        PanelItem(ActionIds.BRIGHTNESS),
        PanelItem(ActionIds.FLASHLIGHT),
        PanelItem(ActionIds.QUICK_SETTINGS),
        PanelItem(ActionIds.POWER),
        PanelItem(ActionIds.WIFI),
        PanelItem(ActionIds.BLUETOOTH),
        PanelItem(ActionIds.SEARCH),
        PanelItem(ActionIds.SETTINGS),
    )
}

const val ACTIONS_PER_PAGE = 8
const val MAX_PANEL_ITEMS = 40
