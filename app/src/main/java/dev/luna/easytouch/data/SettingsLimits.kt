package dev.luna.easytouch.data

object SettingsLimits {
    const val MIN_BUBBLE_SIZE_DP = 40
    const val MAX_BUBBLE_SIZE_DP = 68
    const val DEFAULT_BUBBLE_SIZE_DP = 52

    const val MIN_BUBBLE_OPACITY = 0.4f
    const val MAX_BUBBLE_OPACITY = 1f
    const val DEFAULT_BUBBLE_OPACITY = 1f

    const val MIN_PANEL_OPACITY = 0.8f
    const val MAX_PANEL_OPACITY = 1f
    const val DEFAULT_PANEL_OPACITY = 1f

    const val BUBBLE_SIZE_STEP_DP = 1
    const val BUBBLE_OPACITY_STEP = 0.05f
    const val PANEL_OPACITY_STEP = 0.05f

    const val MIN_BUBBLE_Y = 0f
    const val MAX_BUBBLE_Y = 1f
    const val DEFAULT_BUBBLE_Y = 0.55f

    fun clampBubbleSize(value: Int): Int = value.coerceIn(MIN_BUBBLE_SIZE_DP, MAX_BUBBLE_SIZE_DP)

    fun clampBubbleOpacity(value: Float): Float =
        value.coerceIn(MIN_BUBBLE_OPACITY, MAX_BUBBLE_OPACITY)

    fun clampPanelOpacity(value: Float): Float =
        value.coerceIn(MIN_PANEL_OPACITY, MAX_PANEL_OPACITY)

    fun clampBubbleY(value: Float): Float = value.coerceIn(MIN_BUBBLE_Y, MAX_BUBBLE_Y)

    fun sanitizePanelItems(items: List<PanelItem>): List<PanelItem> = items
        .filter { it.action.isNotBlank() }
        .distinctBy { it.key }
        .take(MAX_PANEL_ITEMS)

    fun sanitizeLongPressAction(action: String?): String = action
        ?.takeIf { it in ActionIds.longPressIds }
        ?: ActionIds.SETTINGS
}
