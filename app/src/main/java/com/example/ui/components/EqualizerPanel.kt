package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EqBandState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioTheme
import java.util.Locale

@Composable
fun EqualizerPanel(
    bands: List<EqBandState>,
    eqNormalized: List<Float>,
    onBandChange: (Int, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val accent = palette.safeAccent
    val trackColor = palette.dialTrackInactive
    val strokeColor = palette.deckStroke

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, strokeColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                // Background grid + smooth Bezier frequency response curve
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 14.dp)
                ) {
                    val midY = size.height / 2f
                    // Horizontal dB reference lines (+15, 0, -15)
                    listOf(0f, midY, size.height).forEachIndexed { idx, y ->
                        drawLine(
                            color = if (idx == 1) strokeColor else strokeColor.copy(alpha = 0.45f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = if (idx == 1) 1.5.dp.toPx() else 1.dp.toPx()
                        )
                    }

                    val count = bands.size.coerceAtLeast(1)
                    val stepX = size.width / count
                    val points = List(count) { idx ->
                        val norm = eqNormalized.getOrElse(idx) { 0f }.coerceIn(-1f, 1f)
                        val x = stepX * idx + stepX / 2f
                        val y = midY - (norm * (size.height / 2f))
                        Offset(x, y)
                    }

                    if (points.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.lastIndex) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val ctrlX = (p0.x + p1.x) / 2f
                                cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(points.last().x, midY)
                            lineTo(points.first().x, midY)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = accent.copy(alpha = 0.72f),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Vertical faders aligned directly over the curve nodes
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxSize()
                ) {
                    bands.forEachIndexed { idx, band ->
                        val norm = eqNormalized.getOrElse(idx) { 0f }.coerceIn(-1f, 1f)
                        VerticalEqFader(
                            normalized = norm,
                            accent = accent,
                            trackColor = trackColor,
                            thumbCore = palette.dialCenterCore,
                            testTag = "eq_band_$idx",
                            onValueChange = { onBandChange(idx, it) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Frequency & dB labels row
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                bands.forEachIndexed { idx, band ->
                    val norm = eqNormalized.getOrElse(idx) { 0f }.coerceIn(-1f, 1f)
                    val dbValue = norm * (band.maxMb / 100f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%+.0f dB", dbValue),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (kotlin.math.abs(norm) > 0.04f) {
                                accent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = band.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalEqFader(
    normalized: Float,
    accent: Color,
    trackColor: Color,
    thumbCore: Color,
    testTag: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onValueChange)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .widthIn(min = 48.dp)
            .testTag(testTag)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val padPx = 14.dp.toPx()
                    val usable = (size.height - padPx * 2f).coerceAtLeast(1f)
                    val yClamped = (offset.y - padPx).coerceIn(0f, usable)
                    val frac = 1f - (yClamped / usable)
                    val norm = (frac * 2f - 1f).coerceIn(-1f, 1f)
                    currentOnChange(if (kotlin.math.abs(norm) < 0.05f) 0f else norm)
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val padPx = 14.dp.toPx()
                    val usable = (size.height - padPx * 2f).coerceAtLeast(1f)
                    val yClamped = (change.position.y - padPx).coerceIn(0f, usable)
                    val frac = 1f - (yClamped / usable)
                    val norm = (frac * 2f - 1f).coerceIn(-1f, 1f)
                    currentOnChange(if (kotlin.math.abs(norm) < 0.05f) 0f else norm)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 14.dp.toPx()
            val cx = size.width / 2f
            val topY = pad
            val bottomY = size.height - pad
            val midY = (topY + bottomY) / 2f
            val usableH = (bottomY - topY).coerceAtLeast(1f)
            val thumbY = midY - (normalized * (usableH / 2f))

            val trackW = 6.dp.toPx()
            // Inactive rail
            drawRoundRect(
                color = trackColor.copy(alpha = 0.85f),
                topLeft = Offset(cx - trackW / 2f, topY),
                size = Size(trackW, usableH),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
            )

            // Active fill from center 0 dB line to thumb
            val fillTop = minOf(midY, thumbY)
            val fillHeight = kotlin.math.abs(thumbY - midY).coerceAtLeast(0f)
            if (fillHeight > 1f) {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(cx - trackW / 2f, fillTop),
                    size = Size(trackW, fillHeight),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )
            }

            // Thumb cap
            drawCircle(
                color = accent,
                radius = 11.dp.toPx(),
                center = Offset(cx, thumbY)
            )
            drawCircle(
                color = thumbCore,
                radius = 4.5.dp.toPx(),
                center = Offset(cx, thumbY)
            )
        }
    }
}
