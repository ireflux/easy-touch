package dev.luna.easytouch.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.luna.easytouch.R
import dev.luna.easytouch.actions.ActionSpec
import dev.luna.easytouch.actions.Actions
import dev.luna.easytouch.data.ActionIds
import dev.luna.easytouch.data.ACTIONS_PER_PAGE
import dev.luna.easytouch.data.AppSettings
import dev.luna.easytouch.data.DefaultPanel
import dev.luna.easytouch.data.MAX_PANEL_ITEMS
import dev.luna.easytouch.data.PanelItem
import dev.luna.easytouch.util.AppIconCache
import dev.luna.easytouch.util.AppMetadata
import dev.luna.easytouch.util.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelEditorScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateItems: (transform: (List<PanelItem>) -> List<PanelItem>) -> Unit,
) {
    val items = settings.panelItems
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var showAppPicker by rememberSaveable { mutableStateOf(false) }
    val canAdd = items.size < MAX_PANEL_ITEMS

    BackHandler {
        when {
            showAppPicker -> showAppPicker = false
            showAddSheet -> showAddSheet = false
            showResetDialog -> showResetDialog = false
            else -> onBack()
        }
    }

    fun addApp(packageName: String) {
        onUpdateItems { current ->
            if (current.size >= MAX_PANEL_ITEMS) return@onUpdateItems current
            if (current.any { it.action == ActionIds.APP && it.arg == packageName }) {
                return@onUpdateItems current
            }
            current + PanelItem(ActionIds.APP, packageName)
        }
    }

    fun move(from: Int, to: Int) {
        onUpdateItems { current ->
            if (to !in current.indices || from !in current.indices) return@onUpdateItems current
            val mutable = current.toMutableList()
            val value = mutable.removeAt(from)
            mutable.add(to, value)
            mutable
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val modalOpen = showAddSheet || showAppPicker || showResetDialog
        Scaffold(
            modifier = if (modalOpen) Modifier.clearAndSetSemantics { } else Modifier,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (wide) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        TopAppBar(
                            title = { Text(stringResource(R.string.editor_title)) },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .widthIn(max = 720.dp),
                            navigationIcon = {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.editor_close),
                                    )
                                }
                            },
                            actions = {
                                TextButton(onClick = { showResetDialog = true }) {
                                    Text(stringResource(R.string.editor_reset))
                                }
                                TextButton(onClick = onBack) {
                                    Text(stringResource(R.string.editor_done))
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                        )
                    }
                } else {
                    TopAppBar(
                        title = { Text(stringResource(R.string.editor_title)) },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.editor_close),
                                )
                            }
                        },
                        actions = {
                            TextButton(onClick = { showResetDialog = true }) {
                                Text(stringResource(R.string.editor_reset))
                            }
                            TextButton(onClick = onBack) {
                                Text(stringResource(R.string.editor_done))
                            }
                        },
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
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 36.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.editor_subtitle,
                                    MAX_PANEL_ITEMS,
                                    MAX_PANEL_ITEMS,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.editor_saved),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    if (items.isEmpty()) {
                        item {
                            Card(shape = MaterialTheme.shapes.large) {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        Icons.Rounded.Apps,
                                        contentDescription = null,
                                        modifier = Modifier.size(32.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = stringResource(R.string.editor_empty),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.editor_empty_description),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(items, key = { _, item -> item.key }) { index, item ->
                        Column {
                            if (index % ACTIONS_PER_PAGE == 0) {
                                Text(
                                    text = stringResource(
                                        R.string.editor_page,
                                        index / ACTIONS_PER_PAGE + 1,
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp),
                                )
                            }
                            EditorRow(
                                item = item,
                                index = index,
                                lastIndex = items.lastIndex,
                                onMoveUp = { move(index, index - 1) },
                                onMoveDown = { move(index, index + 1) },
                                onRemove = {
                                    onUpdateItems { current ->
                                        if (index !in current.indices) {
                                            current
                                        } else {
                                            current.filterIndexed { itemIndex, _ -> itemIndex != index }
                                        }
                                    }
                                },
                            )
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        FilledTonalButton(
                            onClick = { showAddSheet = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = canAdd,
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.editor_add_action))
                        }
                        if (!canAdd) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = pluralStringResource(
                                    R.plurals.editor_limit_reached,
                                    MAX_PANEL_ITEMS,
                                    MAX_PANEL_ITEMS,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showAddSheet,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(120)),
        ) {
            AddActionSheetOverlay(
                items = items,
                canAdd = canAdd,
                onDismiss = { showAddSheet = false },
                onAddBuiltIn = { spec ->
                    onUpdateItems { current ->
                        if (current.size >= MAX_PANEL_ITEMS || current.any { it.action == spec.id }) {
                            current
                        } else {
                            current + PanelItem(spec.id)
                        }
                    }
                    showAddSheet = false
                },
                onAddApp = {
                    showAddSheet = false
                    if (canAdd) showAppPicker = true
                },
            )
        }

        AnimatedVisibility(
            visible = showAppPicker,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(140)),
        ) {
            AppDrawerScreen(
                pickMode = true,
                onClose = { showAppPicker = false },
                onSelect = { entry ->
                    addApp(entry.packageName)
                    showAppPicker = false
                },
            )
        }

        AnimatedVisibility(
            visible = showResetDialog,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)),
        ) {
            ResetDialogOverlay(
                onDismiss = { showResetDialog = false },
                onConfirm = {
                    onUpdateItems { DefaultPanel.items }
                    showResetDialog = false
                },
            )
        }
    }
}

@Composable
private fun AddActionSheetOverlay(
    items: List<PanelItem>,
    canAdd: Boolean,
    onDismiss: () -> Unit,
    onAddBuiltIn: (ActionSpec) -> Unit,
    onAddApp: () -> Unit,
) {
    var sheetVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { sheetVisible = true }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sheetMaxHeight = (maxHeight * 0.82f - 96.dp).coerceAtLeast(180.dp)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        val sheetTitle = stringResource(R.string.editor_action_sheet_title)
        AnimatedVisibility(
            visible = sheetVisible,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(220),
            ) + fadeIn(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .semantics { paneTitle = sheetTitle }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 3.dp,
                shadowElevation = 16.dp,
            ) {
                AddActionSheet(
                    items = items,
                    canAdd = canAdd,
                    maxHeight = sheetMaxHeight,
                    onAddBuiltIn = onAddBuiltIn,
                    onAddApp = onAddApp,
                )
            }
        }
    }
}

@Composable
private fun ResetDialogOverlay(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val resetTitle = stringResource(R.string.editor_reset_title)
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .semantics { paneTitle = resetTitle }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            shadowElevation = 12.dp,
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.editor_reset_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.editor_reset_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onConfirm) {
                        Text(stringResource(R.string.editor_reset_confirm))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorRow(
    item: PanelItem,
    index: Int,
    lastIndex: Int,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val spec = Actions.find(item.action)
    val isApp = spec == null && item.action == ActionIds.APP
    val appInfo by produceState<AppMetadata?>(
        initialValue = if (isApp) item.arg?.let { AppRepository.peekMetadata(it) } else null,
        item.arg,
        isApp,
    ) {
        if (value == null && isApp) {
            value = item.arg?.let { packageName ->
                withContext(Dispatchers.IO) { AppRepository.metadata(context, packageName) }
            }
        }
    }
    val appLabel = appInfo?.label
    val installed = if (isApp) appInfo?.installed ?: true else true
    val label = spec?.let { stringResource(it.labelRes) } ?: appLabel
        ?: stringResource(R.string.action_app)
    val supporting = when {
        !installed -> stringResource(R.string.editor_app_missing)
        spec?.requiresAccessibility == true -> stringResource(R.string.editor_requires_accessibility)
        else -> null
    }
    val appIcon by produceState<ImageBitmap?>(
        initialValue = if (isApp) item.arg?.let { AppIconCache.peek(it) } else null,
        item.arg,
        isApp,
    ) {
        if (value == null && isApp) {
            value = item.arg?.let { AppIconCache.load(context, it) }
        }
    }

    Card(shape = MaterialTheme.shapes.medium) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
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
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp)),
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
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!installed) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onMoveUp,
                enabled = index > 0,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    Icons.Rounded.ArrowUpward,
                    contentDescription = stringResource(R.string.editor_move_up),
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = index < lastIndex,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    Icons.Rounded.ArrowDownward,
                    contentDescription = stringResource(R.string.editor_move_down),
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.editor_remove),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun AddActionSheet(
    items: List<PanelItem>,
    canAdd: Boolean,
    maxHeight: Dp,
    onAddBuiltIn: (ActionSpec) -> Unit,
    onAddApp: () -> Unit,
) {
    val available = remember(items) {
        Actions.builtIns.filter { spec -> items.none { it.action == spec.id } }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 20.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.editor_action_sheet_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                AddChoiceRow(
                    icon = Icons.Rounded.Apps,
                    title = stringResource(R.string.editor_add_app),
                    supporting = stringResource(R.string.editor_choose_app),
                    enabled = canAdd,
                    onClick = onAddApp,
                )
            }
            items(count = available.size, key = { available[it].id }) { index ->
                val spec = available[index]
                AddChoiceRow(
                    icon = spec.icon,
                    title = stringResource(spec.labelRes),
                    supporting = if (spec.requiresAccessibility) {
                        stringResource(R.string.editor_requires_accessibility)
                    } else {
                        null
                    },
                    enabled = canAdd,
                    onClick = { onAddBuiltIn(spec) },
                )
            }
            if (available.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.editor_all_actions_added),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddChoiceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    supporting: String?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
