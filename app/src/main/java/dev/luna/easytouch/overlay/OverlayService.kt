package dev.luna.easytouch.overlay

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.view.ViewCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.luna.easytouch.MainActivity
import dev.luna.easytouch.R
import dev.luna.easytouch.actions.ActionExecutor
import dev.luna.easytouch.actions.ActionType
import dev.luna.easytouch.actions.Actions
import dev.luna.easytouch.actions.FlashlightController
import dev.luna.easytouch.data.ACTION_APP
import dev.luna.easytouch.data.ACTION_NONE
import dev.luna.easytouch.data.AppSettings
import dev.luna.easytouch.data.BubbleSide
import dev.luna.easytouch.data.PanelItem
import dev.luna.easytouch.data.SettingsRepository
import dev.luna.easytouch.ui.AppDrawerScreen
import dev.luna.easytouch.ui.PanelEditorScreen
import dev.luna.easytouch.ui.theme.EasyTouchTheme
import dev.luna.easytouch.ui.theme.ThemeResolver
import dev.luna.easytouch.util.hapticIf
import dev.luna.easytouch.util.openAccessibilitySettings
import dev.luna.easytouch.util.openWriteSettings
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope

private enum class OverlayUiPage { EDITOR, APPS }

class OverlayService : LifecycleService() {

    companion object {
        private const val CHANNEL_ID = "floating_panel"
        private const val NOTIFICATION_ID = 42
        private const val ACTION_STOP = "dev.luna.easytouch.action.STOP"
        private const val ACTION_SHOW_BUBBLE = "dev.luna.easytouch.action.SHOW_BUBBLE"
        private const val ACTION_TOGGLE_BUBBLE = "dev.luna.easytouch.action.TOGGLE_BUBBLE"
        private const val EDGE_MARGIN_DP = 6f

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, OverlayService::class.java),
            )
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, OverlayService::class.java)) }
        }

        fun showBubble(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, OverlayService::class.java).setAction(ACTION_SHOW_BUBBLE)
                )
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repository by lazy { SettingsRepository.get(this) }

    private lateinit var windowManager: WindowManager
    private var geometry: ScreenGeometry = ScreenGeometry(0, 0, 0, 0, 0, 0)
    private var currentSettings = AppSettings()
    private var settingsLoaded = false

    private var bubbleView: BubbleView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private var panelView: ComposeViewHolder? = null
    private var panelOpen = false
    private var overlayUiView: ComposeViewHolder? = null
    private var overlayUiPage: OverlayUiPage? = null
    private var overlayUiOpen = false
    private var bubbleHiddenByUser = false
    private var screenOn = true
    private var receiverRegistered = false

    private data class ComposeViewHolder(
        val view: ComposeView,
        val owner: ComposeWindowOwner,
    )

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn = false
                    closeOverlayUi(immediate = true, restoreBubble = false)
                    updateBubbleWindow()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenOn = true
                    updateBubbleWindow()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        geometry = ScreenGeometry.read(this, windowManager)
        createChannel()
        registerScreenReceiver()

        serviceScope.launch {
            repository.settings.collect { settings ->
                val first = !settingsLoaded
                currentSettings = settings
                settingsLoaded = true
                if (first) {
                    attachBubbleIfNeeded()
                } else {
                    applySettingsToBubble()
                }
            }
        }
        serviceScope.launch {
            OverlayRuntime.activityForeground.collect { foreground ->
                if (foreground) {
                    closeOverlayUi(immediate = true, restoreBubble = false)
                }
                updateBubbleWindow()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        if (!Settings.canDrawOverlays(this)) {
            stopByUser()
            return START_NOT_STICKY
        }

        ensureForeground()
        OverlayRuntime.running.value = true

        when (intent?.action) {
            ACTION_STOP -> {
                stopByUser()
                return START_NOT_STICKY
            }
            ACTION_SHOW_BUBBLE -> setBubbleHidden(false)
            ACTION_TOGGLE_BUBBLE -> setBubbleHidden(!bubbleHiddenByUser)
        }

        if (settingsLoaded) attachBubbleIfNeeded()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        geometry = ScreenGeometry.read(this, windowManager)
        closeOverlayUi(immediate = true, restoreBubble = false)
        closePanel(immediate = true)
        val params = bubbleParams
        if (bubbleView != null && params != null) {
            params.x = initialBubbleX(params.width)
            params.y = initialBubbleY(params.height)
            clampBubble()
            applySettingsToBubble()
        }
    }

    override fun onDestroy() {
        overlayUiView?.let { holder ->
            runCatching { windowManager.removeView(holder.view) }
            holder.owner.destroy()
        }
        overlayUiView = null
        overlayUiPage = null
        overlayUiOpen = false
        panelView?.let { holder ->
            runCatching { windowManager.removeView(holder.view) }
            holder.owner.destroy()
        }
        panelView = null
        panelOpen = false
        bubbleView?.let { view -> runCatching { windowManager.removeView(view) } }
        bubbleView = null
        bubbleParams = null
        FlashlightController.turnOff(this)
        OverlayRuntime.running.value = false
        OverlayRuntime.bubbleHidden.value = false
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            receiverRegistered = false
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureForeground() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun stopByUser() {
        serviceScope.launch {
            repository.setServiceEnabled(false)
            stopSelf()
        }
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): android.app.Notification {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val contentIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            flags,
        )
        val toggleAction = if (bubbleHiddenByUser) ACTION_SHOW_BUBBLE else ACTION_TOGGLE_BUBBLE
        val toggleIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, OverlayService::class.java).setAction(toggleAction),
            flags,
        )
        val stopIntent = PendingIntent.getService(
            this,
            12,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            flags,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                getString(
                    if (bubbleHiddenByUser) R.string.notification_title_hidden
                    else R.string.notification_title_running
                )
            )
            .setContentText(
                getString(
                    if (bubbleHiddenByUser) R.string.notification_text_hidden
                    else R.string.notification_text_running
                )
            )
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                R.drawable.ic_notification,
                getString(
                    if (bubbleHiddenByUser) R.string.notification_action_show
                    else R.string.notification_action_hide
                ),
                toggleIntent,
            )
            .addAction(
                R.drawable.ic_notification,
                getString(R.string.notification_action_stop),
                stopIntent,
            )
            .build()
    }

    @SuppressLint("MissingPermission")
    private fun updateNotification() {
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true
    }

    private fun shouldShowBubble(): Boolean {
        if (!settingsLoaded || bubbleHiddenByUser || !screenOn) return false
        if (overlayUiOpen) return false
        if (OverlayRuntime.activityForeground.value) return false
        if (!Settings.canDrawOverlays(this)) return false
        val keyguard = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguard?.isKeyguardLocked == true) return false
        return true
    }

    private fun updateBubbleWindow() {
        if (shouldShowBubble()) {
            attachBubbleIfNeeded()
        } else {
            if (panelOpen) closePanel(immediate = true)
            detachBubble()
        }
        OverlayRuntime.bubbleHidden.value = bubbleHiddenByUser && OverlayRuntime.running.value
    }

    private fun attachBubbleIfNeeded() {
        if (bubbleView != null) return
        if (!shouldShowBubble()) return
        val view = BubbleView(this)
        view.bubbleDiameter = dp(currentSettings.bubbleSizeDp.toFloat()).toFloat()
        view.hapticsEnabled = currentSettings.haptics
        view.alpha = currentSettings.bubbleOpacity
        view.onTap = { togglePanel() }
        view.onLongPress = { performLongPress() }
        view.onDragStart = {
            closePanel(immediate = true)
            view.hapticIf(currentSettings.haptics)
        }
        view.onDrag = { dx, dy -> moveBubble(dx, dy) }
        view.onDragEnd = { snapBubble() }

        val size = (dp(currentSettings.bubbleSizeDp.toFloat()) * BubbleView.DRAWABLE_SCALE).roundToInt()
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                fitInsetsTypes = 0
            } else {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            windowAnimations = 0
            x = initialBubbleX(size)
            y = initialBubbleY(size)
        }

        try {
            windowManager.addView(view, params)
        } catch (_: Exception) {
            return
        }
        bubbleView = view
        bubbleParams = params
        OverlayRuntime.bubbleHidden.value = false
    }

    private fun detachBubble() {
        val view = bubbleView ?: return
        runCatching { windowManager.removeView(view) }
        bubbleView = null
        bubbleParams = null
    }

    private fun applySettingsToBubble() {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        view.bubbleDiameter = dp(currentSettings.bubbleSizeDp.toFloat()).toFloat()
        view.hapticsEnabled = currentSettings.haptics
        view.alpha = currentSettings.bubbleOpacity
        val size = (dp(currentSettings.bubbleSizeDp.toFloat()) * BubbleView.DRAWABLE_SCALE).roundToInt()
        if (params.width != size || params.height != size) {
            params.width = size
            params.height = size
            params.x = initialBubbleX(size)
            params.y = initialBubbleY(size)
        }
        clampBubble()
    }

    private fun initialBubbleX(size: Int): Int {
        val margin = dp(EDGE_MARGIN_DP)
        return if (currentSettings.bubbleSide == BubbleSide.RIGHT) {
            (geometry.width - geometry.rightInset - size - margin).coerceAtLeast(0)
        } else {
            geometry.leftInset + margin
        }
    }

    private fun initialBubbleY(size: Int): Int {
        val minY = geometry.topInset + dp(EDGE_MARGIN_DP)
        val maxY = (geometry.height - geometry.bottomInset - size - dp(EDGE_MARGIN_DP))
            .coerceAtLeast(minY)
        return (minY + (maxY - minY) * currentSettings.bubbleY).roundToInt()
    }

    private fun bubbleBounds(size: Int): Triple<Int, Int, IntRange> {
        val margin = dp(EDGE_MARGIN_DP)
        val minY = geometry.topInset + margin
        val maxY = (geometry.height - geometry.bottomInset - size - margin).coerceAtLeast(minY)
        return Triple(
            geometry.leftInset + margin,
            (geometry.width - geometry.rightInset - size - margin).coerceAtLeast(geometry.leftInset + margin),
            minY..maxY,
        )
    }

    private fun clampBubble() {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        val (minX, maxX, yRange) = bubbleBounds(params.width)
        params.x = params.x.coerceIn(minX, maxX)
        params.y = params.y.coerceIn(yRange.first, yRange.last)
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun moveBubble(dx: Float, dy: Float) {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        val (minX, maxX, yRange) = bubbleBounds(params.width)
        params.x = (params.x + dx.roundToInt()).coerceIn(minX, maxX)
        params.y = (params.y + dy.roundToInt()).coerceIn(yRange.first, yRange.last)
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun snapBubble() {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        val (minX, maxX, yRange) = bubbleBounds(params.width)
        val center = params.x + params.width / 2f
        val targetX = if (center < geometry.width / 2f) minX else maxX
        val targetY = params.y.coerceIn(yRange.first, yRange.last)
        val startX = params.x
        val animator = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 180
            interpolator = android.view.animation.DecelerateInterpolator()
            addUpdateListener { animation ->
                val fraction = animation.animatedFraction
                params.x = (startX + (targetX - startX) * fraction).roundToInt()
                params.y = targetY
                if (bubbleView === view) {
                    runCatching { windowManager.updateViewLayout(view, params) }
                }
            }
            start()
        }
        if (currentSettings.haptics) view.hapticIf(true)

        val side = if (targetX <= minX) BubbleSide.LEFT else BubbleSide.RIGHT
        val fraction = if (yRange.last > yRange.first) {
            (targetY - yRange.first).toFloat() / (yRange.last - yRange.first)
        } else {
            0f
        }
        serviceScope.launch {
            repository.setBubblePosition(side, fraction)
        }
    }

    private fun togglePanel() {
        if (panelOpen) closePanel() else openPanel()
    }

    private fun openPanel() {
        if (panelOpen) return
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        if (!shouldShowBubble()) return

        val centerX = params.x + params.width / 2f
        val side = if (centerX < geometry.width / 2f) BubbleSide.LEFT else BubbleSide.RIGHT
        val anchor = PanelAnchor(
            bubbleCenterX = centerX,
            bubbleCenterY = params.y + params.height / 2f,
            bubbleLeft = params.x.toFloat(),
            bubbleRight = (params.x + params.width).toFloat(),
            side = side,
        )

        val owner = ComposeWindowOwner(this)
        owner.attach()
        val composeView = owner.createComposeView {
            val settings by repository.settings.collectAsStateWithLifecycle(
                initialValue = currentSettings
            )
            EasyTouchTheme(settings) {
                PanelOverlay(
                    anchor = anchor,
                    geometry = geometry,
                    settings = settings,
                    onClose = { closePanel() },
                    onEdit = { openOverlayUi(OverlayUiPage.EDITOR) },
                    onOpenApps = { openOverlayUi(OverlayUiPage.APPS) },
                    onHide = { setBubbleHidden(true) },
                    onPerform = { item -> performFromPanel(item) },
                    onOpenAccessibility = {
                        openAccessibilitySettings(this)
                        closePanel(immediate = true)
                    },
                    onOpenWriteSettings = {
                        openWriteSettings(this)
                        closePanel(immediate = true)
                    },
                )
            }
        }
        composeView.alpha = 0f

        val panelParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                fitInsetsTypes = 0
            } else {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            windowAnimations = 0
        }

        try {
            windowManager.addView(composeView, panelParams)
        } catch (_: Exception) {
            owner.destroy()
            return
        }
        panelView = ComposeViewHolder(composeView, owner)
        panelOpen = true
        view.active = true
        composeView.animate().alpha(1f).setDuration(140).start()
        owner.resume()
    }

    private fun closePanel(immediate: Boolean = false) {
        if (!panelOpen && panelView == null) return
        panelOpen = false
        bubbleView?.active = false
        val holder = panelView ?: return
        panelView = null
        val remove = Runnable {
            runCatching { windowManager.removeView(holder.view) }
            holder.owner.destroy()
        }
        if (immediate) {
            holder.view.post(remove)
        } else {
            holder.view.animate().alpha(0f).setDuration(110).withEndAction(remove).start()
        }
    }

    private fun openOverlayUi(page: OverlayUiPage) {
        if (overlayUiOpen) {
            if (overlayUiPage == page) return
            closeOverlayUi(immediate = true, restoreBubble = false)
        }
        closePanel(immediate = true)
        overlayUiOpen = true
        overlayUiPage = page
        updateBubbleWindow()

        val owner = ComposeWindowOwner(this)
        owner.attach()
        val composeView = owner.createComposeView {
            val settings by repository.settings.collectAsStateWithLifecycle(
                initialValue = currentSettings
            )
            EasyTouchTheme(settings) {
                when (page) {
                    OverlayUiPage.EDITOR -> PanelEditorScreen(
                        settings = settings,
                        onBack = {
                            closeOverlayUi(restoreBubble = true, reopenPanel = true)
                        },
                        onItemsChange = { items ->
                            serviceScope.launch { repository.setPanelItems(items) }
                        },
                    )

                    OverlayUiPage.APPS -> AppDrawerScreen(
                        pickMode = false,
                        onClose = { closeOverlayUi() },
                        onSelect = { entry ->
                            val result = ActionExecutor.perform(
                                this,
                                PanelItem(ACTION_APP, entry.packageName),
                            )
                            if (result is dev.luna.easytouch.actions.ActionResult.Success) {
                                closeOverlayUi()
                            } else {
                                ActionExecutor.report(this, result)
                            }
                        },
                    )
                }
            }
        }
        composeView.alpha = 0f
        composeView.isFocusable = true
        composeView.isFocusableInTouchMode = true

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                fitInsetsTypes = 0
            } else {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            // Keep the overlay window stable when the IME appears; the drawer uses
            // imePadding() itself. ADJUST_RESIZE made the drawer flash over Home.
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
            windowAnimations = 0
        }

        try {
            windowManager.addView(composeView, params)
        } catch (_: Exception) {
            owner.destroy()
            overlayUiOpen = false
            overlayUiPage = null
            updateBubbleWindow()
            return
        }

        overlayUiView = ComposeViewHolder(composeView, owner)
        composeView.animate().alpha(1f).setDuration(160).start()
        composeView.post {
            composeView.requestFocus()
            val lightBars = !ThemeResolver.isDark(this, currentSettings.themeMode)
            ViewCompat.getWindowInsetsController(composeView)?.apply {
                isAppearanceLightStatusBars = lightBars
                isAppearanceLightNavigationBars = lightBars
            }
        }
        owner.resume()
    }

    private fun closeOverlayUi(
        immediate: Boolean = false,
        restoreBubble: Boolean = true,
        reopenPanel: Boolean = false,
    ) {
        val holder = overlayUiView ?: return
        val page = overlayUiPage
        overlayUiView = null
        overlayUiPage = null
        overlayUiOpen = false
        val view = holder.view
        val remove = Runnable {
            runCatching { windowManager.removeView(view) }
            holder.owner.destroy()
            if (restoreBubble) {
                updateBubbleWindow()
                if (reopenPanel && page == OverlayUiPage.EDITOR) {
                    serviceScope.launch {
                        delay(180)
                        if (!overlayUiOpen && !panelOpen && bubbleView != null) openPanel()
                    }
                }
            }
        }
        if (immediate) {
            view.post(remove)
        } else {
            view.animate().alpha(0f).setDuration(120).withEndAction(remove).start()
        }
    }

    private fun performLongPress() {
        val action = currentSettings.longPressAction
        if (action == ACTION_NONE) return
        closePanel(immediate = true)
        val item = PanelItem(action)
        serviceScope.launch {
            delay(120)
            ActionExecutor.report(this@OverlayService, ActionExecutor.perform(this@OverlayService, item))
        }
    }

    private fun performFromPanel(item: PanelItem) {
        val spec = Actions.find(item.action)
        val launchesActivity = item.action == ACTION_APP || when (spec?.type) {
            ActionType.WIFI, ActionType.BLUETOOTH, ActionType.SETTINGS -> true
            else -> false
        }
        if (launchesActivity) {
            val result = ActionExecutor.perform(this, item)
            ActionExecutor.report(this, result)
            serviceScope.launch {
                delay(120)
                closePanel(immediate = true)
            }
            return
        }

        val isScreenshot = item.action == "screenshot"
        closePanel(immediate = true)
        serviceScope.launch {
            val hideBubbleForCapture = isScreenshot && bubbleView != null
            if (hideBubbleForCapture) detachBubble()
            delay(if (isScreenshot) 260 else 120)
            ActionExecutor.report(this@OverlayService, ActionExecutor.perform(this@OverlayService, item))
            if (hideBubbleForCapture) {
                delay(600)
                updateBubbleWindow()
            }
        }
    }

    private fun setBubbleHidden(hidden: Boolean) {
        if (bubbleHiddenByUser == hidden) return
        bubbleHiddenByUser = hidden
        if (hidden) {
            closeOverlayUi(immediate = true, restoreBubble = false)
            closePanel(immediate = true)
            Toast.makeText(this, R.string.toast_bubble_hidden, Toast.LENGTH_SHORT).show()
        }
        updateBubbleWindow()
        updateNotification()
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).roundToInt()
}