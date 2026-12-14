package dev.luna.easytouch

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.luna.easytouch.overlay.OverlayRuntime
import dev.luna.easytouch.ui.MainScreen
import dev.luna.easytouch.ui.theme.EasyTouchTheme
import dev.luna.easytouch.util.hasNotificationPermission
import dev.luna.easytouch.util.openAccessibilitySettings
import dev.luna.easytouch.util.openOverlaySettings

class MainActivity : BaseActivity() {

    private lateinit var viewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        setContent {
            MainContent(viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) viewModel.refreshPermissions()
    }

    @Composable
    private fun MainContent(model: MainViewModel) {
        val settings by model.settings.collectAsStateWithLifecycle()
        val permissions by model.permissions.collectAsStateWithLifecycle()
        val running by model.running.collectAsStateWithLifecycle()
        val bubbleHidden by model.bubbleHidden.collectAsStateWithLifecycle()
        val activityForeground by OverlayRuntime.activityForeground.collectAsStateWithLifecycle()
        var startAfterOverlay by rememberSaveable { mutableStateOf(false) }

        val notificationLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) { model.refreshPermissions() }

        LaunchedEffect(permissions.overlay, startAfterOverlay) {
            if (startAfterOverlay && permissions.overlay) {
                startAfterOverlay = false
                model.setServiceEnabled(true)
            }
        }
        LaunchedEffect(settings.serviceEnabled, permissions.overlay) {
            if (settings.serviceEnabled && permissions.overlay) model.ensureService()
        }

        EasyTouchTheme(settings) {
            MainScreen(
                settings = settings,
                permissions = permissions,
                serviceRunning = running,
                bubbleHidden = bubbleHidden,
                activityForeground = activityForeground,
                onToggleService = { enabled ->
                    if (enabled) {
                        if (!permissions.overlay) {
                            startAfterOverlay = true
                            openOverlaySettings(this@MainActivity)
                        } else {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !hasNotificationPermission(this@MainActivity)
                            ) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            model.setServiceEnabled(true)
                        }
                    } else {
                        model.setServiceEnabled(false)
                    }
                },
                onRequestOverlay = { openOverlaySettings(this@MainActivity) },
                onRequestNotifications = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onOpenAccessibility = { openAccessibilitySettings(this@MainActivity) },
                onEditPanel = {
                    startActivity(Intent(this@MainActivity, PanelEditorActivity::class.java))
                },
                onShowBubble = model::showBubble,
                onBubbleSize = model::setBubbleSize,
                onBubbleOpacity = model::setBubbleOpacity,
                onPanelOpacity = model::setPanelOpacity,
                onThemeChange = model::setThemeMode,
                onDynamicColor = model::setDynamicColor,
                onHaptics = model::setHaptics,
                onSmartPlacement = model::setSmartPlacement,
                onLongPressAction = model::setLongPressAction,
            )
        }
    }
}