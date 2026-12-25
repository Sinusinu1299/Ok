package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AudioPreset
import com.example.model.AudioUiState
import com.example.ui.components.EqualizerPanel
import com.example.ui.components.MiniArcGaugeCard
import com.example.ui.components.PresetStrip
import com.example.ui.strings.LocalizedCopy
import com.example.ui.theme.StudioTheme

@Composable
fun EqualizerScreen(
    state: AudioUiState,
    copy: LocalizedCopy,
    onBassChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onResetFlat: () -> Unit,
    onSelectPreset: (AudioPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val settings = state.settings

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = copy.eqTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onResetFlat,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("eq_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = copy.eqReset,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Dual Bass Boost & 3D Surround mini-gauge cards
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MiniArcGaugeCard(
                    title = copy.bassBoostTitle,
                    subtitle = copy.bassBoostSub,
                    percent = settings.bassPercent,
                    accentColor = palette.safeAccent,
                    tagPrefix = "bass_boost",
                    onPercentChange = onBassChange,
                    modifier = Modifier.weight(1f)
                )
                MiniArcGaugeCard(
                    title = copy.virtualizerTitle,
                    subtitle = copy.virtualizerSub,
                    percent = settings.virtualizerPercent,
                    accentColor = palette.spatialAccent,
                    tagPrefix = "virtualizer",
                    onPercentChange = onVirtualizerChange,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = copy.eqBandsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            EqualizerPanel(
                bands = state.eqBands,
                eqNormalized = settings.eqNormalized,
                onBandChange = onBandChange
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = copy.presetsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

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
