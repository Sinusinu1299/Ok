package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioTheme
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val START_ANGLE_DEG = 135f
private const val SWEEP_ANGLE_DEG = 270f

@Composable
fun BoostDial(
    boostEnabled: Boolean,
    effectiveBoostPercent: Int,
    maxAllowedBoostPercent: Int,
    safetyCapTotalPercent: Int,
    gainDb: Float,
    liveAmplitude: Float,
    zoneLabel: String,
    extraBoostLabel: String,
    onBoostChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val haptic = LocalHapticFeedback.current
    val totalPercent = 100 + effectiveBoostPercent

    val targetFraction = (effectiveBoostPercent / 100f).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dialFraction"
    )
    val animatedPulse by animateFloatAsState(
        targetValue = if (boostEnabled) liveAmplitude.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dialPulse"
    )

    val activeColor = when {
        !boostEnabled || effectiveBoostPercent == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        totalPercent >= 170 -> palette.peakAccent
        totalPercent > 140 -> palette.cautionAccent
        else -> palette.safeAccent
    }
    val activeContainer = when {
        !boostEnabled || effectiveBoostPercent == 0 -> MaterialTheme.colorScheme.surfaceVariant
        totalPercent >= 170 -> palette.peakContainer
        totalPercent > 140 -> palette.cautionContainer
        else -> palette.safeAccentContainer
    }

    val currentMaxAllowed by rememberUpdatedState(maxAllowedBoostPercent)
    val currentOnBoostChange by rememberUpdatedState(onBoostChange)
    var lastHapticBucket by remember { mutableIntStateOf(effectiveBoostPercent / 5) }

    fun handleTouch(pos: Offset, size: Size) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val dx = pos.x - cx
        val dy = pos.y - cy
        var deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
        if (deg < 0f) deg += 360f

        val relative = when {
            deg >= START_ANGLE_DEG -> deg - START_ANGLE_DEG
            deg <= 45f -> (360f - START_ANGLE_DEG) + deg
            // Dead zone at the bottom: snap cleanly to min (left) or max (right)
            deg < 90f -> SWEEP_ANGLE_DEG
            else -> 0f
        }
        val fraction = (relative / SWEEP_ANGLE_DEG).coerceIn(0f, 1f)
        val rawPercent = (fraction * 100f).roundToInt()
        val clamped = rawPercent.coerceIn(0, currentMaxAllowed)

        val bucket = clamped / 5
        if (bucket != lastHapticBucket) {
            lastHapticBucket = bucket
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        currentOnBoostChange(clamped)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .widthIn(max = 310.dp)
            .aspectRatio(1f)
            .testTag("boost_rotary_dial")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    handleTouch(offset, Size(size.width.toFloat(), size.height.toFloat()))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    handleTouch(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                }
            }
    ) {
        val inactiveTickColor = palette.dialTrackInactive
        val centerCore = palette.dialCenterCore
        val deckStroke = palette.deckStroke
        val safeColor = palette.safeAccent
        val cautionColor = palette.cautionAccent
        val peakColor = palette.peakAccent
        val capFraction = ((safetyCapTotalPercent - 100) / 100f).coerceIn(0.2f, 1f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerTickRadius = minDim * 0.46f
            val innerTickRadius = minDim * 0.405f
            val arcRadius = minDim * 0.355f
            val knobRadius = minDim * 0.285f

            // Subtle reactive radial halo behind knob
            val glowRadius = minDim * (0.37f + animatedPulse * 0.08f)
            val glowAlpha = if (boostEnabled && effectiveBoostPercent > 0) 0.16f + animatedPulse * 0.20f else 0.04f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeColor.copy(alpha = glowAlpha), Color.Transparent),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )

            // 36 segmented LED radial ticks
            val tickCount = 36
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount.toFloat()
                val angleDeg = START_ANGLE_DEG + frac * SWEEP_ANGLE_DEG
                val rad = angleDeg * (PI / 180.0)
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                val isMajor = i % 6 == 0
                val rIn = if (isMajor) innerTickRadius - 4.dp.toPx() else innerTickRadius
                val rOut = if (isMajor) outerTickRadius + 2.dp.toPx() else outerTickRadius

                val p1 = Offset(center.x + cosA * rIn, center.y + sinA * rIn)
                val p2 = Offset(center.x + cosA * rOut, center.y + sinA * rOut)

                val lit = boostEnabled && frac <= animatedFraction + 0.004f && effectiveBoostPercent > 0
                val withinCap = frac <= capFraction + 0.004f
                val tickColor = when {
                    lit && frac >= 0.70f -> peakColor
                    lit && frac > 0.40f -> cautionColor
                    lit -> safeColor
                    !withinCap -> inactiveTickColor.copy(alpha = 0.28f)
                    else -> inactiveTickColor
                }

                drawLine(
                    color = tickColor,
                    start = p1,
                    end = p2,
                    strokeWidth = if (isMajor) 3.2.dp.toPx() else 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inner groove track
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            drawArc(
                color = inactiveTickColor,
                startAngle = START_ANGLE_DEG,
                sweepAngle = SWEEP_ANGLE_DEG,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
            )

            // Active sweep arc
            if (animatedFraction > 0.005f) {
                val activeSweep = SWEEP_ANGLE_DEG * animatedFraction
                drawArc(
                    color = activeColor,
                    startAngle = START_ANGLE_DEG,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Safety cap marker notch on groove track
            val capRad = (START_ANGLE_DEG + capFraction * SWEEP_ANGLE_DEG) * (PI / 180.0)
            val capCenter = Offset(
                center.x + cos(capRad).toFloat() * arcRadius,
                center.y + sin(capRad).toFloat() * arcRadius
            )
            if (capFraction < 0.99f) {
                drawCircle(
                    color = cautionColor.copy(alpha = 0.85f),
                    radius = 3.dp.toPx(),
                    center = capCenter
                )
            }

            // Center hardware dial plate
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        centerCore.copy(alpha = 1f),
                        centerCore.copy(alpha = 0.92f)
                    ),
                    start = Offset(center.x - knobRadius, center.y - knobRadius),
                    end = Offset(center.x + knobRadius, center.y + knobRadius)
                ),
                radius = knobRadius,
                center = center
            )
            drawCircle(
                color = if (boostEnabled && effectiveBoostPercent > 0) activeColor.copy(alpha = 0.35f) else deckStroke,
                radius = knobRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Active thumb indicator dot on arc
            val thumbAngleRad = (START_ANGLE_DEG + animatedFraction * SWEEP_ANGLE_DEG) * (PI / 180.0)
            val thumbOffset = Offset(
                center.x + cos(thumbAngleRad).toFloat() * arcRadius,
                center.y + sin(thumbAngleRad).toFloat() * arcRadius
            )
            drawCircle(
                color = if (boostEnabled && effectiveBoostPercent > 0) activeColor else deckStroke,
                radius = 10.dp.toPx(),
                center = thumbOffset
            )
            drawCircle(
                color = centerCore,
                radius = 4.2.dp.toPx(),
                center = thumbOffset
            )
        }

        // Center telemetry readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = "+$effectiveBoostPercent% $extraBoostLabel",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$totalPercent%",
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 48.sp,
                lineHeight = 50.sp,
                letterSpacing = (-1.5).sp,
                color = if (boostEnabled && effectiveBoostPercent > 0) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.testTag("boost_percent_readout")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = activeContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "+%.1f dB", gainDb),
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = activeColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = zoneLabel,
                style = MaterialTheme.typography.labelSmall,
                color = activeColor.copy(alpha = 0.9f),
                maxLines = 1
            )
        }
    }
}
