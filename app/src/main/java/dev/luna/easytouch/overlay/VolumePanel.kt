package dev.luna.easytouch.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.luna.easytouch.R
import kotlin.math.roundToInt

private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"

private data class StreamSpec(
    val stream: Int,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
)

@Composable
fun VolumePanel(
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val audioManager = remember {
        context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
    }
    val streams = remember {
        listOf(
            StreamSpec(AudioManager.STREAM_MUSIC, R.string.volume_media, Icons.Rounded.MusicNote),
            StreamSpec(AudioManager.STREAM_RING, R.string.volume_ring, Icons.Rounded.NotificationsActive),
            StreamSpec(AudioManager.STREAM_ALARM, R.string.volume_alarm, Icons.Rounded.Alarm),
            StreamSpec(AudioManager.STREAM_VOICE_CALL, R.string.volume_call, Icons.Rounded.Phone),
        )
    }
    val initial = remember {
        streams.associate { it.stream to audioManager.getStreamVolume(it.stream) }
    }
    var volumes by remember { mutableStateOf(initial) }
    var lastNonZero by remember {
        mutableStateOf(
            streams.associate { it.stream to (initial[it.stream]?.takeIf { value -> value > 0 } ?: 1) }
        )
    }

    fun applyVolume(stream: Int, value: Int) {
        val success = runCatching { audioManager.setStreamVolume(stream, value, 0) }.isSuccess
        val actual = runCatching { audioManager.getStreamVolume(stream) }.getOrDefault(value)
        volumes = volumes + (stream to actual)
        if (!success) {
            Toast.makeText(context, R.string.error_volume_failed, Toast.LENGTH_SHORT).show()
        } else if (actual > 0) {
            lastNonZero = lastNonZero + (stream to actual)
        }
    }

    DisposableEffect(context, audioManager, streams) {
        fun refresh() {
            volumes = streams.associate { it.stream to audioManager.getStreamVolume(it.stream) }
        }
        refresh()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == VOLUME_CHANGED_ACTION) refresh()
            }
        }
        val registered = runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(VOLUME_CHANGED_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.isSuccess
        onDispose {
            if (registered) runCatching { context.unregisterReceiver(receiver) }
        }
    }

    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 10.dp)) {
        PanelHeader(
            title = stringResource(R.string.volume_title),
            onClose = onClose,
            onBack = onBack,
        )
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            streams.forEach { spec ->
                val volume = volumes[spec.stream] ?: 0
                val maxVolume = remember(spec.stream) {
                    audioManager.getStreamMaxVolume(spec.stream).coerceAtLeast(1)
                }
                val label = stringResource(spec.labelRes)
                val muted = volume == 0
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            val target = if (muted) {
                                lastNonZero[spec.stream] ?: 1
                            } else {
                                0
                            }
                            volumes = volumes + (spec.stream to target)
                            applyVolume(spec.stream, target)
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(
                                if (muted) R.string.volume_unmute else R.string.volume_mute,
                                label,
                            ),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(
                                text = stringResource(
                                    R.string.percent_value,
                                    (volume * 100f / maxVolume).roundToInt(),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Slider(
                            value = volume.toFloat(),
                            onValueChange = { value ->
                                volumes = volumes + (spec.stream to value.roundToInt())
                            },
                            valueRange = 0f..maxVolume.toFloat(),
                            steps = (maxVolume - 1).coerceAtLeast(0),
                            onValueChangeFinished = {
                                applyVolume(spec.stream, volumes[spec.stream] ?: 0)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = label },
                        )
                    }
                }
            }
        }
    }
}