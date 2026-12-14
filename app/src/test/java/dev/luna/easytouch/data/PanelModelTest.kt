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
        val first = PanelItem(ACTION_APP, "com.example.one")
        val second = PanelItem(ACTION_APP, "com.example.two")
        assertNotEquals(first.key, second.key)
        assertEquals("home", PanelItem("home").key)
    }

    @Test
    fun maxPanelItemsIsReasonable() {
        assertTrue(MAX_PANEL_ITEMS >= DefaultPanel.items.size)
        assertEquals(5, (MAX_PANEL_ITEMS + ACTIONS_PER_PAGE - 1) / ACTIONS_PER_PAGE)
    }
}
