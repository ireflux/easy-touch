package dev.luna.easytouch.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository private constructor(private val appContext: Context) {

    companion object {
        @Volatile
        private var instance: SettingsRepository? = null

        fun get(context: Context): SettingsRepository =
            instance ?: synchronized(this) {
                instance ?: SettingsRepository(context.applicationContext).also { instance = it }
            }

        private val SERVICE_ENABLED = booleanPreferencesKey("service_enabled")
        private val PANEL_ITEMS = stringPreferencesKey("panel_items")
        private val BUBBLE_HIDDEN = booleanPreferencesKey("bubble_hidden")
        private val BUBBLE_SIZE = intPreferencesKey("bubble_size")
        private val BUBBLE_OPACITY = floatPreferencesKey("bubble_opacity")
        private val PANEL_OPACITY = floatPreferencesKey("panel_opacity")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        private val HAPTICS = booleanPreferencesKey("haptics")
        private val SMART_PLACEMENT = booleanPreferencesKey("smart_placement")
        private val BUBBLE_SIDE = stringPreferencesKey("bubble_side")
        private val BUBBLE_Y = floatPreferencesKey("bubble_y")
        private val LONG_PRESS = stringPreferencesKey("long_press_action")
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val settings: Flow<AppSettings> = appContext.dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it.toAppSettings() }

    private fun Preferences.toPanelItems(): List<PanelItem> {
        val decoded = this[PANEL_ITEMS]?.let { raw ->
            runCatching { json.decodeFromString<List<PanelItem>>(raw) }.getOrNull()
        } ?: DefaultPanel.items
        return SettingsLimits.sanitizePanelItems(decoded)
    }

    private fun Preferences.toAppSettings(): AppSettings = AppSettings(
        serviceEnabled = this[SERVICE_ENABLED] ?: false,
        panelItems = toPanelItems(),
        bubbleHidden = this[BUBBLE_HIDDEN] ?: false,
        bubbleSizeDp = SettingsLimits.clampBubbleSize(
            this[BUBBLE_SIZE] ?: SettingsLimits.DEFAULT_BUBBLE_SIZE_DP
        ),
        bubbleOpacity = SettingsLimits.clampBubbleOpacity(
            this[BUBBLE_OPACITY] ?: SettingsLimits.DEFAULT_BUBBLE_OPACITY
        ),
        panelOpacity = SettingsLimits.clampPanelOpacity(
            this[PANEL_OPACITY] ?: SettingsLimits.DEFAULT_PANEL_OPACITY
        ),
        themeMode = ThemeMode.entries.firstOrNull { it.name == this[THEME_MODE] }
            ?: ThemeMode.SYSTEM,
        dynamicColor = this[DYNAMIC_COLOR] ?: true,
        haptics = this[HAPTICS] ?: true,
        smartPlacement = this[SMART_PLACEMENT] ?: true,
        bubbleSide = BubbleSide.entries.firstOrNull { it.name == this[BUBBLE_SIDE] }
            ?: BubbleSide.RIGHT,
        bubbleY = SettingsLimits.clampBubbleY(
            this[BUBBLE_Y] ?: SettingsLimits.DEFAULT_BUBBLE_Y
        ),
        longPressAction = SettingsLimits.sanitizeLongPressAction(this[LONG_PRESS]),
    )

    suspend fun setServiceEnabled(enabled: Boolean) = appContext.dataStore.edit {
        it[SERVICE_ENABLED] = enabled
    }

    suspend fun isServiceEnabled(): Boolean = appContext.dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it[SERVICE_ENABLED] ?: false }
        .first()

    suspend fun setBubbleHidden(hidden: Boolean) = appContext.dataStore.edit {
        it[BUBBLE_HIDDEN] = hidden
    }

    /**
     * Atomically transforms the current panel list. Use this for edits from the UI
     * so rapid actions always build on the latest persisted state.
     */
    suspend fun updatePanelItems(transform: (List<PanelItem>) -> List<PanelItem>) =
        appContext.dataStore.edit { preferences ->
            val current = preferences.toPanelItems()
            val updated = SettingsLimits.sanitizePanelItems(transform(current))
            preferences[PANEL_ITEMS] = json.encodeToString(updated)
        }

    suspend fun setPanelItems(items: List<PanelItem>) = updatePanelItems { items }

    suspend fun setBubbleSize(sizeDp: Int) = appContext.dataStore.edit {
        it[BUBBLE_SIZE] = SettingsLimits.clampBubbleSize(sizeDp)
    }

    suspend fun setBubbleOpacity(opacity: Float) = appContext.dataStore.edit {
        it[BUBBLE_OPACITY] = SettingsLimits.clampBubbleOpacity(opacity)
    }

    suspend fun setPanelOpacity(opacity: Float) = appContext.dataStore.edit {
        it[PANEL_OPACITY] = SettingsLimits.clampPanelOpacity(opacity)
    }

    suspend fun setThemeMode(mode: ThemeMode) = appContext.dataStore.edit {
        it[THEME_MODE] = mode.name
    }

    suspend fun setDynamicColor(enabled: Boolean) = appContext.dataStore.edit {
        it[DYNAMIC_COLOR] = enabled
    }

    suspend fun setHaptics(enabled: Boolean) = appContext.dataStore.edit {
        it[HAPTICS] = enabled
    }

    suspend fun setSmartPlacement(enabled: Boolean) = appContext.dataStore.edit {
        it[SMART_PLACEMENT] = enabled
    }

    suspend fun setLongPressAction(action: String) = appContext.dataStore.edit {
        it[LONG_PRESS] = SettingsLimits.sanitizeLongPressAction(action)
    }

    suspend fun setBubblePosition(side: BubbleSide, yFraction: Float) = appContext.dataStore.edit {
        it[BUBBLE_SIDE] = side.name
        it[BUBBLE_Y] = SettingsLimits.clampBubbleY(yFraction)
    }
}
