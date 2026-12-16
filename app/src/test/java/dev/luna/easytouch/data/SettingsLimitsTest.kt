package dev.luna.easytouch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsLimitsTest {

    @Test
    fun clampsRangesToSupportedBounds() {
        assertEquals(40, SettingsLimits.clampBubbleSize(1))
        assertEquals(68, SettingsLimits.clampBubbleSize(999))
        assertEquals(0.4f, SettingsLimits.clampBubbleOpacity(0f), 0.0001f)
        assertEquals(1f, SettingsLimits.clampBubbleOpacity(2f), 0.0001f)
        assertEquals(0.8f, SettingsLimits.clampPanelOpacity(0.1f), 0.0001f)
        assertEquals(1f, SettingsLimits.clampBubbleY(4f), 0.0001f)
    }

    @Test
    fun sanitizePanelItemsDropsBlankAndDuplicatesAndRespectsLimit() {
        val items = buildList {
            add(PanelItem(""))
            add(PanelItem(" "))
            add(PanelItem("home"))
            add(PanelItem("home"))
            add(PanelItem(ActionIds.APP, "pkg"))
            add(PanelItem(ActionIds.APP, "pkg"))
            for (index in 0 until 60) add(PanelItem("app", "pkg$index"))
        }
        val sanitized = SettingsLimits.sanitizePanelItems(items)
        assertEquals(MAX_PANEL_ITEMS, sanitized.size)
        assertEquals(sanitized.size, sanitized.map { it.key }.distinct().size)
        assertFalse(sanitized.any { it.action.isBlank() })
        assertEquals(ActionIds.HOME, sanitized.first().action)
    }

    @Test
    fun sanitizeLongPressActionFallsBackForUnknownValues() {
        assertEquals(ActionIds.SETTINGS, SettingsLimits.sanitizeLongPressAction(null))
        assertEquals(ActionIds.SETTINGS, SettingsLimits.sanitizeLongPressAction("unknown"))
        assertEquals(ActionIds.NONE, SettingsLimits.sanitizeLongPressAction(ActionIds.NONE))
        assertTrue(SettingsLimits.sanitizeLongPressAction(ActionIds.LOCK) in ActionIds.longPressIds)
    }
}
