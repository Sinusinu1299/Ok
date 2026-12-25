package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioStreamType
import com.example.model.AudioUiState
import com.example.model.RingerState
import com.example.model.StreamVolumeState
import com.example.ui.strings.LocalizedCopy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioTheme
import kotlin.math.roundToInt

@Composable
fun MixerScreen(
    state: AudioUiState,
    copy: LocalizedCopy,
    canRestore: Boolean,
    onSetStreamVolume: (AudioStreamType, Int) -> Unit,
    onToggleMute: (AudioStreamType) -> Unit,
    onSetRingerMode: (RingerState) -> Unit,
    onMaxAll: () -> Unit,
    onRestore: () -> Unit,
    onOpenDndSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = copy.mixerTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Max All / Restore action row
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onMaxAll,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.safeAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mixer_max_all_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = copy.maxAllBtn,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onRestore,
                    enabled = canRestore,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.deckStroke),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mixer_restore_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = copy.restoreBtn,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }

            if (!state.diagnostics.dndAccessGranted) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cautionContainer,
                    border = BorderStroke(1.dp, palette.cautionAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoNotDisturbOn,
                            contentDescription = null,
                            tint = palette.cautionAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.dndCardTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = copy.dndCardDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onOpenDndSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.cautionAccent,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dnd_permission_btn")
                        ) {
                            Text(
                                text = copy.dndCardBtn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Ringer Mode segmented selector
            Text(
                text = copy.ringerModeTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RingerState.entries.forEach { mode ->
                    val selected = mode == state.ringerState
                    val icon = when (mode) {
                        RingerState.NORMAL -> Icons.Rounded.NotificationsActive
                        RingerState.VIBRATE -> Icons.Rounded.Vibration
                        RingerState.SILENT -> Icons.Rounded.NotificationsOff
                    }
                    Surface(
                        onClick = { onSetRingerMode(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.spatialAccentContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            if (selected) 1.4.dp else 1.dp,
                            if (selected) palette.spatialAccent else palette.deckStroke
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ringer_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) palette.spatialAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = copy.ringerLabel(mode),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) palette.spatialAccent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Stream volume cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.streams.forEach { stream ->
                    StreamVolumeCard(
                        stream = stream,
                        label = copy.streamLabel(stream.type),
                        muteCd = copy.muteCd,
                        accentColor = streamAccentColor(stream.type),
                        icon = streamIcon(stream.type),
                        onVolumeChange = { onSetStreamVolume(stream.type, it) },
                        onToggleMute = { onToggleMute(stream.type) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamVolumeCard(
    stream: StreamVolumeState,
    label: String,
    muteCd: String,
    accentColor: Color,
    icon: ImageVector,
    onVolumeChange: (Int) -> Unit,
    onToggleMute: () -> Unit
) {
    val palette = StudioTheme.palette
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, palette.deckStroke),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("stream_mute_${stream.type.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = if (stream.muted) Icons.AutoMirrored.Rounded.VolumeOff else icon,
                        contentDescription = muteCd,
                        tint = if (stream.muted) palette.peakAccent else accentColor
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${stream.current}/${stream.max}  •  ${stream.percent}%",
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (stream.muted) palette.peakAccent else accentColor
                )
            }
            Slider(
                value = stream.current.toFloat(),
                onValueChange = { onVolumeChange(it.roundToInt()) },
                valueRange = 0f..stream.max.toFloat().coerceAtLeast(1f),
                colors = SliderDefaults.colors(
                    thumbColor = if (stream.muted) palette.peakAccent else accentColor,
                    activeTrackColor = if (stream.muted) palette.peakAccent else accentColor,
                    inactiveTrackColor = palette.dialTrackInactive
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .testTag("stream_slider_${stream.type.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun streamAccentColor(type: AudioStreamType): Color {
    val palette = StudioTheme.palette
    return when (type) {
        AudioStreamType.MEDIA -> palette.safeAccent
        AudioStreamType.RING -> palette.spatialAccent
        AudioStreamType.ALARM -> palette.cautionAccent
        AudioStreamType.NOTIFICATION -> palette.spatialAccent
        AudioStreamType.CALL -> palette.safeAccent
    }
}

private fun streamIcon(type: AudioStreamType): ImageVector = when (type) {
    AudioStreamType.MEDIA -> Icons.Rounded.MusicNote
    AudioStreamType.RING -> Icons.Rounded.RingVolume
    AudioStreamType.ALARM -> Icons.Rounded.Alarm
    AudioStreamType.NOTIFICATION -> Icons.Rounded.Notifications
    AudioStreamType.CALL -> Icons.Rounded.Call
}
