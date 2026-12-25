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
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioOutputType
import com.example.model.AudioPreset
import com.example.model.AudioStreamType
import com.example.model.AudioUiState
import com.example.ui.components.AudioVisualizer
import com.example.ui.components.BoostDial
import com.example.ui.components.PresetStrip
import com.example.ui.strings.LocalizedCopy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioTheme
import kotlin.math.roundToInt

@Composable
fun BoostScreen(
    state: AudioUiState,
    copy: LocalizedCopy,
    onBoostChange: (Int) -> Unit,
    onResetBoost: () -> Unit,
    onMediaVolumeChange: (Int) -> Unit,
    onToggleMediaMute: () -> Unit,
    onToggleTestTone: () -> Unit,
    onSelectPreset: (AudioPreset) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val settings = state.settings
    val totalPercent = settings.totalVolumePercent
    val media = state.mediaStream
    val scrollState = rememberScrollState()

    val zoneLabel = when {
        !settings.boostEnabled || settings.effectiveBoostPercent == 0 -> copy.statusBoostOff
        totalPercent >= 170 -> copy.statusPeakZone
        totalPercent > 140 -> copy.statusCautionZone
        else -> copy.statusSafeZone
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Top status telemetry chips: Output Route + Engine Status + Safety Cap
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutputChip(
                    outputType = state.outputType,
                    deviceName = state.outputDeviceName,
                    copy = copy,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (state.diagnostics.loudnessGlobalSupported) {
                        palette.safeAccentContainer
                    } else {
                        palette.spatialAccentContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (state.diagnostics.loudnessGlobalSupported) {
                            palette.safeAccent.copy(alpha = 0.45f)
                        } else {
                            palette.spatialAccent.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (state.diagnostics.loudnessGlobalSupported) {
                                palette.safeAccent
                            } else {
                                palette.spatialAccent
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (state.diagnostics.loudnessGlobalSupported) {
                                copy.statusEngineGlobal
                            } else {
                                copy.statusEngineSystem
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.diagnostics.loudnessGlobalSupported) {
                                palette.safeAccent
                            } else {
                                palette.spatialAccent
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero interactive rotary volume boost dial
            BoostDial(
                boostEnabled = settings.boostEnabled,
                effectiveBoostPercent = settings.effectiveBoostPercent,
                maxAllowedBoostPercent = settings.maxAllowedBoostPercent,
                safetyCapTotalPercent = settings.safetyCapTotalPercent,
                gainDb = settings.gainDb,
                liveAmplitude = state.testToneAmplitude,
                zoneLabel = zoneLabel,
                extraBoostLabel = copy.extraBoostLabel,
                onBoostChange = onBoostChange
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = copy.dialHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, palette.deckStroke),
                    modifier = Modifier.testTag("boost_safety_cap_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = palette.cautionAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = copy.safetyCapBadge(settings.safetyCapTotalPercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick Boost step buttons
            QuickBoostStepsRow(
                currentTotalPercent = totalPercent,
                boostEnabled = settings.boostEnabled,
                safetyCapTotalPercent = settings.safetyCapTotalPercent,
                copy = copy,
                onSelectStep = { targetTotal ->
                    if (targetTotal <= 100) {
                        onResetBoost()
                    } else {
                        onBoostChange((targetTotal - 100).coerceAtLeast(0))
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Live Audio Test & Spectrum Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (state.isTestTonePlaying) palette.safeAccent.copy(alpha = 0.55f) else palette.deckStroke
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    AudioVisualizer(
                        spectrum = state.testToneSpectrum,
                        isPlaying = state.isTestTonePlaying,
                        boostFraction = (settings.effectiveBoostPercent / 100f).coerceIn(0f, 1f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.testTonePlay,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = copy.testToneSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onToggleTestTone,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isTestTonePlaying) {
                                    palette.peakAccent
                                } else {
                                    palette.safeAccent
                                },
                                contentColor = if (state.isTestTonePlaying) {
                                    MaterialTheme.colorScheme.onError
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("test_tone_button")
                        ) {
                            Icon(
                                imageVector = if (state.isTestTonePlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isTestTonePlaying) copy.testToneStop else copy.testTonePlay,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Media Volume Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, palette.deckStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = onToggleMediaMute,
                            modifier = Modifier.testTag("boost_media_mute_btn")
                        ) {
                            Icon(
                                imageVector = when {
                                    media.muted -> Icons.AutoMirrored.Rounded.VolumeOff
                                    media.percent < 40 -> Icons.AutoMirrored.Rounded.VolumeMute
                                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = copy.muteCd,
                                tint = if (media.muted) palette.peakAccent else palette.spatialAccent
                            )
                        }
                        Text(
                            text = copy.mediaVolumeLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${media.current}/${media.max}  •  ${media.percent}%",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = palette.spatialAccent
                        )
                    }
                    Slider(
                        value = media.current.toFloat(),
                        onValueChange = { onMediaVolumeChange(it.roundToInt()) },
                        valueRange = 0f..media.max.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.spatialAccent,
                            activeTrackColor = palette.spatialAccent,
                            inactiveTrackColor = palette.dialTrackInactive
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .testTag("boost_media_slider")
                    )
                    if (media.percent < 35) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cautionContainer,
                            border = BorderStroke(1.dp, palette.cautionAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = copy.mediaLowHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                androidx.compose.material3.TextButton(
                                    onClick = { onMediaVolumeChange(media.max) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("boost_media_max_btn")
                                ) {
                                    Text(
                                        text = copy.mediaMaxBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.cautionAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = copy.presetsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Full-bleed horizontal preset strip
        PresetStrip(
            activePresetId = settings.activePresetId,
            copy = copy,
            onSelectPreset = onSelectPreset,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
        )
    }
}

@Composable
private fun OutputChip(
    outputType: AudioOutputType,
    deviceName: String,
    copy: LocalizedCopy,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val icon = when (outputType) {
        AudioOutputType.BLUETOOTH -> Icons.Rounded.BluetoothAudio
        AudioOutputType.WIRED_HEADPHONES -> Icons.Rounded.Headphones
        AudioOutputType.USB -> Icons.Rounded.Usb
        AudioOutputType.SPEAKER, AudioOutputType.EARPIECE -> Icons.Rounded.Speaker
    }
    val label = if (deviceName.isNotBlank()) deviceName else copy.outputLabel(outputType)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, palette.deckStroke),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickBoostStepsRow(
    currentTotalPercent: Int,
    boostEnabled: Boolean,
    safetyCapTotalPercent: Int,
    copy: LocalizedCopy,
    onSelectStep: (Int) -> Unit
) {
    val palette = StudioTheme.palette
    val steps = listOf(100, 120, 140, 160, 200)

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        steps.forEach { targetTotal ->
            val targetEffective = if (targetTotal == 200) safetyCapTotalPercent else targetTotal
            val isLocked = targetTotal != 200 && targetTotal > safetyCapTotalPercent
            val selected = when {
                targetTotal == 100 -> !boostEnabled || currentTotalPercent == 100
                targetTotal == 200 -> boostEnabled && currentTotalPercent == safetyCapTotalPercent && safetyCapTotalPercent >= 160
                else -> boostEnabled && currentTotalPercent == targetTotal
            }
            val accent = when {
                targetTotal >= 170 || (targetTotal == 200 && safetyCapTotalPercent >= 170) -> palette.peakAccent
                targetTotal >= 150 || (targetTotal == 200 && safetyCapTotalPercent > 140) -> palette.cautionAccent
                else -> palette.safeAccent
            }
            val label = when (targetTotal) {
                100 -> copy.stepOff
                200 -> copy.stepMax
                else -> "$targetTotal%"
            }

            Surface(
                onClick = { onSelectStep(if (isLocked) safetyCapTotalPercent else targetEffective) },
                enabled = !isLocked,
                shape = RoundedCornerShape(14.dp),
                color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = if (selected) 1.4.dp else 1.dp,
                    color = if (selected) accent else palette.deckStroke
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("boost_step_$targetTotal")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                ) {
                    if (isLocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isLocked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            selected -> accent
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}
