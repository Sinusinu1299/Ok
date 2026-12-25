package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AudioPreset
import com.example.model.AudioPresets
import com.example.model.PresetId
import com.example.ui.strings.LocalizedCopy
import com.example.ui.theme.StudioTheme

@Composable
fun PresetStrip(
    activePresetId: PresetId,
    copy: LocalizedCopy,
    onSelectPreset: (AudioPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(AudioPresets.all, key = { it.id.key }) { preset ->
            val selected = preset.id == activePresetId
            val containerColor = if (selected) {
                palette.safeAccentContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val contentColor = if (selected) {
                palette.safeAccent
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            val border = if (selected) {
                BorderStroke(1.2.dp, palette.safeAccent.copy(alpha = 0.7f))
            } else {
                BorderStroke(1.dp, palette.deckStroke)
            }

            Surface(
                onClick = { onSelectPreset(preset) },
                shape = RoundedCornerShape(16.dp),
                color = containerColor,
                border = border,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("preset_chip_${preset.id.key}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = presetIcon(preset.id),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = copy.presetLabel(preset.id),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun presetIcon(id: PresetId): ImageVector = when (id) {
    PresetId.NORMAL -> Icons.Rounded.Tune
    PresetId.MUSIC -> Icons.Rounded.MusicNote
    PresetId.MOVIE -> Icons.Rounded.Movie
    PresetId.VOICE -> Icons.Rounded.RecordVoiceOver
    PresetId.BASS -> Icons.Rounded.GraphicEq
    PresetId.MAX -> Icons.Rounded.Bolt
    PresetId.CUSTOM -> Icons.Rounded.Tune
}
