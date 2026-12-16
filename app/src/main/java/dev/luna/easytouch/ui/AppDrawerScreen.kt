package dev.luna.easytouch.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.luna.easytouch.R
import dev.luna.easytouch.util.AppEntry
import dev.luna.easytouch.util.AppIconCache
import dev.luna.easytouch.util.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// IME changes the window/container size; screen configuration metrics stay stable
// across keyboard show/hide, avoiding a full-drawer recomposition/flicker.
@Suppress("ConfigurationScreenWidthHeight")
@Composable
fun AppDrawerScreen(
    pickMode: Boolean,
    focusSearch: Boolean = false,
    onClose: () -> Unit,
    onSelect: (AppEntry) -> Unit,
) {
    val context = LocalContext.current
    // Use stable configuration metrics rather than LocalWindowInfo.containerSize:
    // the container size changes while the IME animates, which would recompose the
    // whole drawer (and flip fullHeight/columns) and cause a visible flicker.
    val configuration = LocalConfiguration.current
    val columns = when {
        configuration.screenWidthDp >= 900 -> 8
        configuration.screenWidthDp >= 600 -> 6
        else -> 4
    }
    val fullHeight = configuration.screenHeightDp < configuration.screenWidthDp
    var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var shown by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val drawerTitle = stringResource(if (pickMode) R.string.drawer_title_pick else R.string.drawer_title)
    val scrimAlpha by animateFloatAsState(
        targetValue = if (shown) 0.34f else 0f,
        animationSpec = tween(180),
        label = "drawerScrim",
    )
    // Regular app-drawer opens stay unfocused to avoid IME/window reordering inside
    // the floating overlay. The dedicated Search action opts in to focusing the field.
    LaunchedEffect(Unit) {
        shown = true
        apps = withContext(Dispatchers.IO) {
            runCatching { AppRepository.loadApps(context) }.getOrDefault(emptyList())
        }
    }
    LaunchedEffect(focusSearch, shown) {
        if (focusSearch && shown) {
            withFrameNanos { }
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    BackHandler(onBack = onClose)

    val filtered = remember(apps, query) {
        val source = apps.orEmpty()
        if (query.isBlank()) {
            source
        } else {
            source.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
    ) {
        AnimatedVisibility(
            visible = shown,
            enter = slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = tween(240),
            ) + fadeIn(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 920.dp)
                .fillMaxWidth()
                .fillMaxHeight(if (fullHeight) 1f else 0.9f),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { paneTitle = drawerTitle },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 3.dp,
                shadowElevation = 16.dp,
            ) {
                Box {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    )
                    Column(
                        Modifier
                            .fillMaxSize()
                            .then(if (fullHeight) Modifier.statusBarsPadding() else Modifier)
                            .navigationBarsPadding()
                            .imePadding(),
                    ) {
                        Box(
                            Modifier
                                .padding(top = 10.dp)
                                .align(Alignment.CenterHorizontally)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 8.dp, top = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = drawerTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = if (apps == null) {
                                        stringResource(R.string.drawer_loading)
                                    } else {
                                        pluralStringResource(
                                            R.plurals.drawer_app_count,
                                            filtered.size,
                                            filtered.size,
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = onClose) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.drawer_close),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .focusRequester(searchFocusRequester),
                            placeholder = { Text(stringResource(R.string.drawer_search)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.drawer_clear),
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                        )
                        when {
                            apps == null -> {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(Modifier.size(32.dp))
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = stringResource(R.string.drawer_loading),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            filtered.isEmpty() -> {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = stringResource(R.string.drawer_no_results),
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.drawer_no_results_description),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            else -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(columns),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentPadding = PaddingValues(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = 4.dp,
                                        bottom = 24.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(filtered, key = { it.packageName }) { entry ->
                                        AppGridItem(entry = entry, onClick = { onSelect(entry) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppGridItem(entry: AppEntry, onClick: () -> Unit) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(
        initialValue = AppIconCache.peek(entry.packageName),
        entry.packageName,
    ) {
        if (value == null) value = AppIconCache.load(context, entry.packageName)
    }
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f))
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = icon
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    Icons.Rounded.Apps,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = entry.label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}