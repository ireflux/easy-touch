package dev.luna.easytouch.overlay

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.luna.easytouch.R
import kotlin.math.roundToInt

@Composable
fun BrightnessPanel(
    onBack: () -> Unit,
    onClose: () -> Unit,
    onOpenWriteSettings: () -> Unit,
) {
    val context = LocalContext.current
    val brightnessLabel = stringResource(R.string.brightness_title)
    val canWrite = remember { Settings.System.canWrite(context) }
    var brightness by remember { mutableIntStateOf(readBrightness(context)) }
    var automatic by remember { mutableStateOf(readAutomatic(context)) }

    fun refreshFromSystem() {
        brightness = readBrightness(context)
        automatic = readAutomatic(context)
    }

    fun writeBrightness(value: Int) {
        val clamped = value.coerceIn(10, 255)
        val modeOk = runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
        }.getOrDefault(false)
        val valueOk = runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                clamped,
            )
        }.getOrDefault(false)
        if (modeOk && valueOk) {
            brightness = clamped
            automatic = false
        } else {
            refreshFromSystem()
            Toast.makeText(context, R.string.error_brightness_failed, Toast.LENGTH_SHORT).show()
        }
    }

    fun writeAutomatic(enabled: Boolean) {
        val success = runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                if (enabled) {
                    Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                } else {
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                },
            )
        }.getOrDefault(false)
        if (success) {
            automatic = enabled
        } else {
            refreshFromSystem()
            Toast.makeText(context, R.string.error_brightness_failed, Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshFromSystem()
            }
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
            false,
            observer,
        )
        resolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE),
            false,
            observer,
        )
        onDispose { resolver.unregisterContentObserver(observer) }
    }

    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 10.dp)) {
        PanelHeader(
            title = stringResource(R.string.brightness_title),
            onClose = onClose,
            onBack = onBack,
        )
        if (!canWrite) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.brightness_permission),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = onOpenWriteSettings) {
                    Text(stringResource(R.string.brightness_grant))
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Brightness6,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.brightness_value,
                            (brightness * 100f / 255f).roundToInt(),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Slider(
                    value = brightness.toFloat(),
                    onValueChange = { brightness = it.roundToInt() },
                    valueRange = 10f..255f,
                    onValueChangeFinished = { writeBrightness(brightness) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = brightnessLabel },
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.brightness_auto),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = automatic,
                        onCheckedChange = { writeAutomatic(it) },
                    )
                }
            }
        }
    }
}

private fun readBrightness(context: Context): Int =
    Settings.System.getInt(
        context.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS,
        128,
    ).coerceIn(10, 255)

private fun readAutomatic(context: Context): Boolean =
    Settings.System.getInt(
        context.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS_MODE,
        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
    ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC