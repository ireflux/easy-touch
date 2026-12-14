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

    private fun Preferences.toAppSettings(): AppSettings {
        val decoded = this[PANEL_ITEMS]?.let { raw ->
            runCatching { json.decodeFromString<List<PanelItem>>(raw) }.getOrNull()
        } ?: DefaultPanel.items
        val panel = decoded
            .filter { it.action.isNotBlank() }
            .distinctBy { it.key }
            .take(MAX_PANEL_ITEMS)

        return AppSettings(
            serviceEnabled = this[SERVICE_ENABLED] ?: false,
            panelItems = panel,
            bubbleSizeDp = (this[BUBBLE_SIZE] ?: 52).coerceIn(40, 68),
            bubbleOpacity = (this[BUBBLE_OPACITY] ?: 1f).coerceIn(0.4f, 1f),
            panelOpacity = (this[PANEL_OPACITY] ?: 1f).coerceIn(0.8f, 1f),
            themeMode = ThemeMode.entries.firstOrNull { it.name == this[THEME_MODE] }
                ?: ThemeMode.SYSTEM,
            dynamicColor = this[DYNAMIC_COLOR] ?: true,
            haptics = this[HAPTICS] ?: true,
            smartPlacement = this[SMART_PLACEMENT] ?: true,
            bubbleSide = BubbleSide.entries.firstOrNull { it.name == this[BUBBLE_SIDE] }
                ?: BubbleSide.RIGHT,
            bubbleY = (this[BUBBLE_Y] ?: 0.55f).coerceIn(0f, 1f),
            longPressAction = this[LONG_PRESS] ?: ACTION_SETTINGS,
        )
    }

    suspend fun setServiceEnabled(enabled: Boolean) = appContext.dataStore.edit {
        it[SERVICE_ENABLED] = enabled
    }

    suspend fun setPanelItems(items: List<PanelItem>) = appContext.dataStore.edit {
        it[PANEL_ITEMS] = json.encodeToString(
            items.distinctBy { item -> item.key }.take(MAX_PANEL_ITEMS)
        )
    }

    suspend fun setBubbleSize(sizeDp: Int) = appContext.dataStore.edit {
        it[BUBBLE_SIZE] = sizeDp.coerceIn(40, 68)
    }

    suspend fun setBubbleOpacity(opacity: Float) = appContext.dataStore.edit {
        it[BUBBLE_OPACITY] = opacity.coerceIn(0.4f, 1f)
    }

    suspend fun setPanelOpacity(opacity: Float) = appContext.dataStore.edit {
        it[PANEL_OPACITY] = opacity.coerceIn(0.8f, 1f)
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
        it[LONG_PRESS] = action
    }

    suspend fun setBubblePosition(side: BubbleSide, yFraction: Float) = appContext.dataStore.edit {
        it[BUBBLE_SIDE] = side.name
        it[BUBBLE_Y] = yFraction.coerceIn(0f, 1f)
    }
}