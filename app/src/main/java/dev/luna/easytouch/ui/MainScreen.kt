package dev.luna.easytouch.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.luna.easytouch.BuildConfig
import dev.luna.easytouch.R
import dev.luna.easytouch.actions.Actions
import dev.luna.easytouch.data.ActionIds
import dev.luna.easytouch.data.AppSettings
import dev.luna.easytouch.data.PanelItem
import dev.luna.easytouch.data.SettingsLimits
import dev.luna.easytouch.data.ThemeMode
import dev.luna.easytouch.ui.theme.EasyTouchTheme
import dev.luna.easytouch.util.AppIconCache
import dev.luna.easytouch.util.PermissionSnapshot
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    settings: AppSettings,
    permissions: PermissionSnapshot,
    serviceRunning: Boolean,
    bubbleHidden: Boolean,
    activityForeground: Boolean,
    onToggleService: (Boolean) -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onEditPanel: () -> Unit,
    onShowBubble: () -> Unit,
    onBubbleSize: (Int) -> Unit,
    onBubbleOpacity: (Float) -> Unit,
    onPanelOpacity: (Float) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onSmartPlacement: (Boolean) -> Unit,
    onLongPressAction: (String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = if (wide) {
                Modifier
            } else {
                Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
            },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (wide) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        TopAppBar(
                            title = { Text(stringResource(R.string.app_name)) },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .widthIn(max = 760.dp),
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                        )
                    }
                } else {
                    LargeTopAppBar(
                        title = { Text(stringResource(R.string.app_name)) },
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                    )
                }
            },
        ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            item {
                StatusCard(
                    permissions = permissions,
                    serviceRunning = serviceRunning,
                    bubbleHidden = bubbleHidden,
                    activityForeground = activityForeground,
                    onToggleService = onToggleService,
                    onRequestOverlay = onRequestOverlay,
                    onShowBubble = onShowBubble,
                )
            }
            if (!permissions.overlay || !permissions.accessibility || !permissions.notifications) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.permissions_title),
                        subtitle = stringResource(R.string.permissions_subtitle),
                    )
                }
                item {
                    PermissionCard(
                        permissions = permissions,
                        onRequestOverlay = onRequestOverlay,
                        onRequestNotifications = onRequestNotifications,
                        onOpenAccessibility = onOpenAccessibility,
                    )
                }
            }
            item { SectionHeader(title = stringResource(R.string.panel_section)) }
            item {
                PanelCard(
                    items = settings.panelItems,
                    onEditPanel = onEditPanel,
                )
            }
            item { SectionHeader(title = stringResource(R.string.appearance_section)) }
            item {
                AppearanceCard(
                    settings = settings,
                    onBubbleSize = onBubbleSize,
                    onBubbleOpacity = onBubbleOpacity,
                    onPanelOpacity = onPanelOpacity,
                    onThemeChange = onThemeChange,
                    onDynamicColor = onDynamicColor,
                )
            }
            item { SectionHeader(title = stringResource(R.string.behavior_section)) }
            item {
                BehaviorCard(
                    settings = settings,
                    onHaptics = onHaptics,
                    onSmartPlacement = onSmartPlacement,
                    onLongPressAction = onLongPressAction,
                )
            }
            item { SectionHeader(title = stringResource(R.string.about_section)) }
            item { AboutCard() }
            }
        }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column(
        Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusCard(
    permissions: PermissionSnapshot,
    serviceRunning: Boolean,
    bubbleHidden: Boolean,
    activityForeground: Boolean,
    onToggleService: (Boolean) -> Unit,
    onRequestOverlay: () -> Unit,
    onShowBubble: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BubbleMark(active = serviceRunning, size = 64.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (serviceRunning) R.string.status_running else R.string.status_stopped
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (serviceRunning) R.string.status_subtitle_running
                            else R.string.status_subtitle_stopped
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    )
                }
                Spacer(Modifier.width(8.dp))
                val switchLabel = stringResource(
                    if (serviceRunning) R.string.status_running else R.string.status_stopped
                )
                Switch(
                    checked = serviceRunning,
                    onCheckedChange = onToggleService,
                    modifier = Modifier.semantics { contentDescription = switchLabel },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        uncheckedTrackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
                        uncheckedBorderColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.4f),
                    ),
                )
            }

            if (serviceRunning && bubbleHidden) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.status_hidden),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onShowBubble,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    ) {
                        Text(stringResource(R.string.status_show_bubble))
                    }
                }
            } else if (serviceRunning && activityForeground) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.status_app_foreground),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.64f),
                )
            }

            if (!permissions.overlay) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.permission_overlay_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onRequestOverlay,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    ) {
                        Text(stringResource(R.string.permission_allow))
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    permissions: PermissionSnapshot,
    onRequestOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenAccessibility: () -> Unit,
) {
    Card(shape = MaterialTheme.shapes.large) {
        Column {
            PermissionRow(
                icon = Icons.Rounded.Layers,
                title = stringResource(R.string.permission_overlay_title),
                description = stringResource(R.string.permission_overlay_description),
                granted = permissions.overlay,
                required = true,
                actionLabel = stringResource(R.string.permission_allow),
                onAction = onRequestOverlay,
            )
            HorizontalDivider(
                Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            PermissionRow(
                icon = Icons.Rounded.Accessibility,
                title = stringResource(R.string.permission_accessibility_title),
                description = stringResource(R.string.permission_accessibility_description),
                granted = permissions.accessibility,
                required = true,
                actionLabel = stringResource(R.string.permission_open_settings),
                onAction = onOpenAccessibility,
            )
            HorizontalDivider(
                Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            PermissionRow(
                icon = Icons.Rounded.Notifications,
                title = stringResource(R.string.permission_notifications_title),
                description = stringResource(R.string.permission_notifications_description),
                granted = permissions.notifications,
                required = false,
                actionLabel = stringResource(R.string.permission_allow),
                onAction = onRequestNotifications,
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    required: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (granted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.width(88.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (!granted) {
                    Text(
                        text = stringResource(
                            if (required) R.string.permission_required
                            else R.string.permission_optional
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                if (granted) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.permission_granted),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    TextButton(
                        onClick = onAction,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelCard(
    items: List<PanelItem>,
    onEditPanel: () -> Unit,
) {
    Card(shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = pluralStringResource(R.plurals.panel_action_count, items.size, items.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            if (items.isEmpty()) {
                Text(
                    text = stringResource(R.string.panel_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                PanelPreview(items.take(8))
            }
            Spacer(Modifier.height(14.dp))
            FilledTonalButton(
                onClick = onEditPanel,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.panel_edit))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.panel_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PanelPreview(items: List<PanelItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(4).forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { item ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        PanelPreviewIcon(item)
                    }
                }
                repeat(4 - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PanelPreviewIcon(item: PanelItem) {
    val context = LocalContext.current
    val spec = Actions.find(item.action)
    val isApp = spec == null && item.action == ActionIds.APP
    val appIcon by produceState<ImageBitmap?>(initialValue = null, item.arg, isApp) {
        value = if (isApp) item.arg?.let { AppIconCache.load(context, it) } else null
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = appIcon
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(7.dp)),
            )
        } else {
            Icon(
                imageVector = spec?.icon ?: Icons.Rounded.Apps,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceCard(
    settings: AppSettings,
    onBubbleSize: (Int) -> Unit,
    onBubbleOpacity: (Float) -> Unit,
    onPanelOpacity: (Float) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
) {
    val dynamicSupported = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    val themes = listOf(
        ThemeMode.SYSTEM to R.string.theme_system,
        ThemeMode.LIGHT to R.string.theme_light,
        ThemeMode.DARK to R.string.theme_dark,
    )

    Card(shape = MaterialTheme.shapes.large) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SliderRow(
                label = stringResource(R.string.bubble_size),
                value = settings.bubbleSizeDp.toFloat(),
                valueRange = SettingsLimits.MIN_BUBBLE_SIZE_DP.toFloat()..SettingsLimits.MAX_BUBBLE_SIZE_DP.toFloat(),
                steps = (SettingsLimits.MAX_BUBBLE_SIZE_DP - SettingsLimits.MIN_BUBBLE_SIZE_DP) / SettingsLimits.BUBBLE_SIZE_STEP_DP - 1,
                valueFormatRes = R.string.bubble_size_value,
                onValueChangeFinished = { onBubbleSize(it.roundToInt()) },
            )
            SliderRow(
                label = stringResource(R.string.bubble_opacity),
                value = settings.bubbleOpacity,
                valueRange = SettingsLimits.MIN_BUBBLE_OPACITY..SettingsLimits.MAX_BUBBLE_OPACITY,
                steps = ((SettingsLimits.MAX_BUBBLE_OPACITY - SettingsLimits.MIN_BUBBLE_OPACITY) / SettingsLimits.BUBBLE_OPACITY_STEP).roundToInt() - 1,
                valueFormatRes = R.string.percent_value,
                onValueChangeFinished = onBubbleOpacity,
                scale = 100f,
            )
            SliderRow(
                label = stringResource(R.string.panel_opacity),
                value = settings.panelOpacity,
                valueRange = SettingsLimits.MIN_PANEL_OPACITY..SettingsLimits.MAX_PANEL_OPACITY,
                steps = ((SettingsLimits.MAX_PANEL_OPACITY - SettingsLimits.MIN_PANEL_OPACITY) / SettingsLimits.PANEL_OPACITY_STEP).roundToInt() - 1,
                valueFormatRes = R.string.percent_value,
                onValueChangeFinished = onPanelOpacity,
                scale = 100f,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.theme_title),
                style = MaterialTheme.typography.titleSmall,
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                themes.forEachIndexed { index, (mode, labelRes) ->
                    SegmentedButton(
                        selected = settings.themeMode == mode,
                        onClick = { onThemeChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, themes.size),
                        label = {
                            Text(
                                text = stringResource(labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            SwitchSetting(
                title = stringResource(R.string.dynamic_color),
                description = stringResource(
                    if (dynamicSupported) R.string.dynamic_color_description
                    else R.string.dynamic_color_unavailable
                ),
                checked = settings.dynamicColor,
                enabled = dynamicSupported,
                onCheckedChange = onDynamicColor,
            )
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    @StringRes valueFormatRes: Int,
    onValueChangeFinished: (Float) -> Unit,
    scale: Float = 1f,
) {
    var local by remember(value) { mutableFloatStateOf(value) }
    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(valueFormatRes, (local * scale).roundToInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = local,
            onValueChange = { local = it },
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = { onValueChangeFinished(local) },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label },
        )
    }
}

@Composable
private fun SwitchSetting(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = title },
        )
    }
}

@Composable
private fun BehaviorCard(
    settings: AppSettings,
    onHaptics: (Boolean) -> Unit,
    onSmartPlacement: (Boolean) -> Unit,
    onLongPressAction: (String) -> Unit,
) {
    var showLongPressDialog by rememberSaveable { mutableStateOf(false) }
    val longPressLabel = when (settings.longPressAction) {
        ActionIds.NONE -> stringResource(R.string.long_press_none)
        else -> Actions.find(settings.longPressAction)?.let { stringResource(it.labelRes) }
            ?: settings.longPressAction
    }

    Card(shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SwitchSetting(
                title = stringResource(R.string.smart_placement),
                description = stringResource(R.string.smart_placement_description),
                checked = settings.smartPlacement,
                onCheckedChange = onSmartPlacement,
            )
            SwitchSetting(
                title = stringResource(R.string.haptics),
                description = stringResource(R.string.haptics_description),
                checked = settings.haptics,
                onCheckedChange = onHaptics,
            )
            HorizontalDivider(
                Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { showLongPressDialog = true }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.long_press),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.long_press_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = longPressLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showLongPressDialog) {
        LongPressDialog(
            selected = settings.longPressAction,
            onDismiss = { showLongPressDialog = false },
            onSelect = {
                onLongPressAction(it)
                showLongPressDialog = false
            },
        )
    }
}

@Composable
private fun LongPressDialog(
    selected: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val options = remember { ActionIds.longPressIds }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.long_press)) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                options.forEach { id ->
                    val label = if (id == ActionIds.NONE) {
                        stringResource(R.string.long_press_none)
                    } else {
                        Actions.find(id)?.let { stringResource(it.labelRes) } ?: id
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(id) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected == id,
                            onClick = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun AboutCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.app_icon_original),
                contentDescription = null,
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun BubbleMark(
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    Image(
        painter = painterResource(R.drawable.bubble_mark),
        contentDescription = null,
        alpha = if (active) 1f else 0.55f,
        modifier = modifier.size(size),
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun MainScreenPreview() {
    EasyTouchTheme(AppSettings()) {
        MainScreen(
            settings = AppSettings(),
            permissions = PermissionSnapshot(overlay = true, accessibility = true, notifications = true),
            serviceRunning = true,
            bubbleHidden = false,
            activityForeground = true,
            onToggleService = { _ -> },
            onRequestOverlay = {},
            onRequestNotifications = {},
            onOpenAccessibility = {},
            onEditPanel = {},
            onShowBubble = {},
            onBubbleSize = { _ -> },
            onBubbleOpacity = { _ -> },
            onPanelOpacity = { _ -> },
            onThemeChange = { _ -> },
            onDynamicColor = { _ -> },
            onHaptics = { _ -> },
            onSmartPlacement = { _ -> },
            onLongPressAction = { _ -> },
        )
    }
}