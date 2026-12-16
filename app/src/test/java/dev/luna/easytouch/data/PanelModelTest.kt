package dev.luna.easytouch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelModelTest {

    @Test
    fun defaultPanelFitsTwoPages() {
        assertEquals(16, DefaultPanel.items.size)
        assertEquals(2, (DefaultPanel.items.size + ACTIONS_PER_PAGE - 1) / ACTIONS_PER_PAGE)
    }

    @Test
    fun defaultPanelHasUniqueActions() {
        assertEquals(DefaultPanel.items.size, DefaultPanel.items.map { it.key }.distinct().size)
    }

    @Test
    fun appShortcutKeysIncludePackage() {
        val first = PanelItem(ActionIds.APP, "com.example.one")
        val second = PanelItem(ActionIds.APP, "com.example.two")
        assertNotEquals(first.key, second.key)
        assertEquals(ActionIds.HOME, PanelItem(ActionIds.HOME).key)
    }

    @Test
    fun maxPanelItemsIsReasonable() {
        assertTrue(MAX_PANEL_ITEMS >= DefaultPanel.items.size)
        assertEquals(5, (MAX_PANEL_ITEMS + ACTIONS_PER_PAGE - 1) / ACTIONS_PER_PAGE)
    }

    @Test
    fun longPressActionsIncludeNoneAndSettings() {
        assertTrue(ActionIds.NONE in ActionIds.longPressIds)
        assertTrue(ActionIds.SETTINGS in ActionIds.longPressIds)
        assertEquals(ActionIds.longPressIds.size, ActionIds.longPressIds.distinct().size)
    }
}
