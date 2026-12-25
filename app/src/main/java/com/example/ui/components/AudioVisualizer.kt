package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StudioTheme

@Composable
fun AudioVisualizer(
    spectrum: List<Float>,
    isPlaying: Boolean,
    boostFraction: Float,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val inactiveColor = palette.dialTrackInactive
    val primaryColor = palette.safeAccent
    val cautionColor = palette.cautionAccent
    val peakColor = palette.peakAccent
    val mutedBar = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
    ) {
        val bars = spectrum.size.coerceAtLeast(12)
        val gap = 5.dp.toPx()
        val barWidth = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(3.dp.toPx())
        val maxHeight = size.height

        for (i in 0 until bars) {
            val raw = spectrum.getOrElse(i) { 0f }.coerceIn(0f, 1f)
            val norm = if (isPlaying) {
                raw.coerceAtLeast(0.10f)
            } else {
                // Static gentle VU baseline reflecting boost readiness
                val centerWeight = 1f - kotlin.math.abs((i - (bars - 1) / 2f) / ((bars - 1) / 2f))
                0.08f + centerWeight * (0.08f + boostFraction * 0.22f)
            }
            val barHeight = maxHeight * norm
            val x = i * (barWidth + gap)
            val y = (maxHeight - barHeight) / 2f

            val color = when {
                !isPlaying -> if (boostFraction > 0.02f) mutedBar else inactiveColor
                norm > 0.78f -> peakColor
                norm > 0.54f -> cautionColor
                else -> primaryColor
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
