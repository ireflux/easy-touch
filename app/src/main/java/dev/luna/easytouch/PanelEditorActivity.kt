package dev.luna.easytouch

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.luna.easytouch.data.AppSettings
import dev.luna.easytouch.data.SettingsRepository
import dev.luna.easytouch.ui.PanelEditorScreen
import dev.luna.easytouch.ui.theme.EasyTouchTheme
import kotlinx.coroutines.launch

class PanelEditorActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = SettingsRepository.get(this)
        val applicationScope = (application as EasyTouchApp).applicationScope
        setContent {
            val settings by repository.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            EasyTouchTheme(settings) {
                PanelEditorScreen(
                    settings = settings,
                    onBack = { finish() },
                    onUpdateItems = { transform ->
                        applicationScope.launch { repository.updatePanelItems(transform) }
                    },
                )
            }
        }
    }
}