package dev.luna.easytouch.overlay

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.luna.easytouch.R
import dev.luna.easytouch.actions.ActionType
import dev.luna.easytouch.actions.Actions
import dev.luna.easytouch.actions.FlashlightController
import dev.luna.easytouch.data.ACTION_APP
import dev.luna.easytouch.data.ACTIONS_PER_PAGE
import dev.luna.easytouch.data.AppSettings
import dev.luna.easytouch.data.BubbleSide
import dev.luna.easytouch.data.PanelItem
import dev.luna.easytouch.ui.theme.ThemeResolver
import dev.luna.easytouch.util.AppIconCache
import dev.luna.easytouch.util.AppRepository
import dev.luna.easytouch.util.isAccessibilityEnabled
import dev.luna.easytouch.util.rememberHaptics
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

data class PanelAnchor(
    val bubbleCenterX: Float,
    val bubbleCenterY: Float,
    val bubbleLeft: Float,
    val bubbleRight: Float,
    val side: BubbleSide,
)

private enum class PanelPage { GRID, VOLUME, BRIGHTNESS }

@Composable
fun PanelOverlay(
    anchor: PanelAnchor,
    geometry: ScreenGeometry,
    settings: AppSettings,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onOpenApps: () -> Unit,
    onHide: () -> Unit,
    onPerform: (PanelItem) -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenWriteSettings: () -> Unit,
) {
    val context = LocalContext.current
    val dark = ThemeResolver.isDark(context, settings.themeMode)
    val haptic = rememberHaptics(settings.haptics)
    var page by remember { mutableStateOf(PanelPage.GRID) }
    var flashlightOn by remember { mutableStateOf(FlashlightController.isOn) }
    val accessibilityOn = remember { isAccessibilityEnabled(context) }
    val requiresAccessibility = remember(settings.panelItems) {
        settings.panelItems.any { Actions.find(it.action)?.requiresAccessibility == true }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panelWidth: Dp = when {
            maxWidth >= 1000.dp -> 400.dp
            maxWidth > 600.dp -> 360.dp
            else -> minOf(328.dp, maxWidth * 0.92f)
        }
        val density = LocalDensity.current
        val marginPx = with(density) { 8.dp.toPx() }
        val gapPx = with(density) { 12.dp.toPx() }
        val safeHeightPx = (geometry.height - geometry.topInset - geometry.bottomInset - marginPx * 2f)
            .coerceAtLeast(200f)
        val maxPanelHeight = with(density) { safeHeightPx.toDp() }

        var panelSize by remember { mutableStateOf(IntSize.Zero) }
        var placed by remember { mutableStateOf(false) }
        val offsetX = remember { Animatable(0f) }
        val offsetY = remember { Animatable(0f) }

        val target = remember(panelSize, anchor, geometry, settings.smartPlacement) {
            if (panelSize == IntSize.Zero) {
                IntOffset.Zero
            } else {
                val minX = geometry.leftInset + marginPx
                val maxX = (geometry.width - geometry.rightInset - panelSize.width - marginPx)
                    .coerceAtLeast(minX)
                val minY = geometry.topInset + marginPx
                val maxY = (geometry.height - geometry.bottomInset - panelSize.height - marginPx)
                    .coerceAtLeast(minY)
                val x = when {
                    !settings.smartPlacement ->
                        ((geometry.width - panelSize.width) / 2f).coerceIn(minX, maxX)
                    anchor.side == BubbleSide.RIGHT ->
                        (anchor.bubbleLeft - gapPx - panelSize.width).coerceIn(minX, maxX)
                    else ->
                        (anchor.bubbleRight + gapPx).coerceIn(minX, maxX)
                }
                val y = if (!settings.smartPlacement) {
                    maxY
                } else {
                    (anchor.bubbleCenterY - panelSize.height / 2f)
                        .coerceIn(minY, maxY)
                }
                IntOffset(x.roundToInt(), y.roundToInt())
            }
        }

        LaunchedEffect(target, panelSize) {
            if (panelSize == IntSize.Zero) return@LaunchedEffect
            if (!placed) {
                offsetX.snapTo(target.x.toFloat())
                offsetY.snapTo(target.y.toFloat())
                placed = true
            } else {
                kotlinx.coroutines.coroutineScope {
                    launch {
                        offsetX.animateTo(
                            target.x.toFloat(),
                            spring(dampingRatio = 0.82f, stiffness = 420f),
                        )
                    }
                    launch {
                        offsetY.animateTo(
                            target.y.toFloat(),
                            spring(dampingRatio = 0.82f, stiffness = 420f),
                        )
                    }
                }
            }
        }

        val appear by animateFloatAsState(
            targetValue = if (placed) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
            label = "panelAppear",
        )
        val scrimAlpha by animateFloatAsState(
            targetValue = if (placed) (if (dark) 0.26f else 0.15f) else 0f,
            animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
            label = "scrimAlpha",
        )
        val origin = when {
            !settings.smartPlacement -> TransformOrigin(0.5f, 1f)
            anchor.side == BubbleSide.RIGHT -> TransformOrigin(1f, 0.5f)
            else -> TransformOrigin(0f, 0.5f)
        }

        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose,
                    )
            )

            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            offsetX.value.roundToInt(),
                            offsetY.value.roundToInt(),
                        )
                    }
                    .width(panelWidth)
                    .heightIn(max = maxPanelHeight)
                    .onSizeChanged { panelSize = it }
                    .graphicsLayer {
                        alpha = appear
                        scaleX = 0.94f + 0.06f * appear
                        scaleY = 0.94f + 0.06f * appear
                        transformOrigin = origin
                    },
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
                    .copy(alpha = settings.panelOpacity.coerceIn(0.8f, 1f)),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 3.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                ),
            ) {
                Box {
                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                    )
                    when (page) {
                        PanelPage.GRID -> GridPage(
                            items = settings.panelItems,
                            accessibilityOn = accessibilityOn,
                            requiresAccessibility = requiresAccessibility,
                            flashlightOn = flashlightOn,
                            onClose = onClose,
                            onEdit = onEdit,
                            onOpenAccessibility = onOpenAccessibility,
                            onOpenApps = onOpenApps,
                            onHide = onHide,
                            onPerform = onPerform,
                            onVolume = { page = PanelPage.VOLUME },
                            onBrightness = { page = PanelPage.BRIGHTNESS },
                            onFlashlight = { on ->
                                val ok = FlashlightController.toggle(context)
                                if (ok) {
                                    flashlightOn = on
                                } else {
                                    Toast.makeText(
                                        context,
                                        R.string.error_no_flashlight,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            haptics = settings.haptics,
                        )

                        PanelPage.VOLUME -> VolumePanel(
                            onBack = { page = PanelPage.GRID },
                            onClose = onClose,
                        )

                        PanelPage.BRIGHTNESS -> BrightnessPanel(
                            onBack = { page = PanelPage.GRID },
                            onClose = onClose,
                            onOpenWriteSettings = onOpenWriteSettings,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridPage(
    items: List<PanelItem>,
    accessibilityOn: Boolean,
    requiresAccessibility: Boolean,
    flashlightOn: Boolean,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenApps: () -> Unit,
    onHide: () -> Unit,
    onPerform: (PanelItem) -> Unit,
    onVolume: () -> Unit,
    onBrightness: () -> Unit,
    onFlashlight: (Boolean) -> Unit,
    haptics: Boolean,
) {
    val haptic = rememberHaptics(haptics)
    val pages = remember(items) {
        items.chunked(ACTIONS_PER_PAGE).ifEmpty { listOf(emptyList()) }
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val rows = remember(pages) {
        pages.maxOf { ((it.size + 3) / 4).coerceIn(1, 2) }
    }
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.35f)
    val rowHeight = (88f * fontScale).dp
    val pagerHeight = rowHeight * rows + 2.dp * (rows - 1)

    Column(
        Modifier
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        PanelHeader(
            title = stringResource(R.string.panel_title),
            onClose = onClose,
            trailing = {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.panel_edit),
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        )

        if (requiresAccessibility && !accessibilityOn) {
            Spacer(Modifier.height(6.dp))
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.panel_accessibility_off),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onOpenAccessibility,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text(
                            stringResource(R.string.panel_accessibility_fix),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        if (items.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(124.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.panel_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pagerHeight),
            ) { pageIndex ->
                val pageItems = pages[pageIndex]
                Column(Modifier.fillMaxSize()) {
                    for (rowIndex in 0 until rows) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(rowHeight),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            for (column in 0 until 4) {
                                val item = pageItems.getOrNull(rowIndex * 4 + column)
                                if (item == null) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    val spec = Actions.find(item.action)
                                    PanelActionTile(
                                        item = item,
                                        active = spec?.type == ActionType.FLASHLIGHT && flashlightOn,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        onClick = {
                                            haptic()
                                            when (spec?.type) {
                                                ActionType.VOLUME -> onVolume()
                                                ActionType.BRIGHTNESS -> onBrightness()
                                                ActionType.FLASHLIGHT ->
                                                    onFlashlight(!flashlightOn)
                                                ActionType.APPS -> onOpenApps()
                                                ActionType.SEARCH -> onOpenApps()
                                                ActionType.HIDE -> onHide()
                                                else -> onPerform(item)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        if (rowIndex != rows - 1) Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (pages.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(pages.size) { index ->
                        val selected = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (selected) 18.dp else 6.dp,
                            label = "dotWidth",
                        )
                        Box(
                            Modifier
                                .width(width)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = onEdit,
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.panel_edit),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun PanelActionTile(
    item: PanelItem,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val spec = Actions.find(item.action)
    val fallback = stringResource(R.string.action_app)
    val isApp = spec == null && item.action == ACTION_APP
    val appLabel = remember(item.arg, isApp) {
        if (isApp) item.arg?.let { AppRepository.labelFor(context, it) } else null
    }
    val label = spec?.let { stringResource(it.labelRes) } ?: appLabel ?: fallback
    val appIcon by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        item.arg,
        isApp,
    ) {
        value = if (isApp) item.arg?.let { AppIconCache.load(context, it) } else null
    }
    val container = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val content = if (active) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(container),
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
                    tint = content,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun PanelHeader(
    title: String,
    onClose: () -> Unit,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.panel_back),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (onBack == null) 4.dp else 0.dp),
        )
        trailing?.invoke()
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.panel_close),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}