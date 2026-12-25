package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.model.TuningDirection
import com.example.ui.theme.LuthierTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Simplified, serene pastel analog arc meter.
 * Features a clean ±50¢ soft track, delicate mint tolerance band,
 * slender rounded needle, and gentle tint when locked in tune.
 */
@Composable
fun AnalogTuningArc(
    cents: Float?,
    direction: TuningDirection?,
    toleranceCents: Float,
    isHeld: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LuthierTheme.palette
    val primary = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val trackColor = palette.meterTrack

    val targetAngle = ((cents ?: 0f).coerceIn(-50f, 50f) / 50f) * 56f
    val animatedAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "needle_angle",
    )

    val activeColorTarget = when (direction) {
        TuningDirection.IN_TUNE -> palette.inTune
        TuningDirection.FLAT_MINOR, TuningDirection.SHARP_MINOR -> palette.slightDrift
        TuningDirection.FLAT_MAJOR, TuningDirection.SHARP_MAJOR -> palette.outOfTune
        null -> palette.mutedText
    }
    val activeColor by animateColorAsState(
        targetValue = if (isHeld) activeColorTarget.copy(alpha = 0.55f) else activeColorTarget,
        animationSpec = tween(durationMillis = 180),
        label = "meter_accent",
    )

    val hasSignalAlpha by animateFloatAsState(
        targetValue = when {
            cents == null -> 0.28f
            isHeld -> 0.55f
            else -> 1.0f
        },
        animationSpec = tween(220),
        label = "signal_alpha",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val radius = minOf(w * 0.44f, h * 0.88f)
        val cy = h * 0.94f

        // Soft watercolor-like halo behind zero mark when in tune
        if (cents != null && direction == TuningDirection.IN_TUNE) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.inTune.copy(alpha = 0.16f * hasSignalAlpha), Color.Transparent),
                    center = Offset(cx, cy - radius * 0.88f),
                    radius = radius * 0.72f,
                ),
                radius = radius * 0.72f,
                center = Offset(cx, cy - radius * 0.88f),
            )
        }

        val arcTopLeft = Offset(cx - radius, cy - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        // Airy base track
        drawArc(
            color = trackColor,
            startAngle = -146f,
            sweepAngle = 112f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
        )

        // Pastel mint center tolerance zone
        val tolHalfSweep = (toleranceCents.coerceIn(1f, 8f) / 50f) * 56f
        drawArc(
            color = palette.inTune.copy(alpha = 0.42f),
            startAngle = -90f - tolHalfSweep,
            sweepAngle = tolHalfSweep * 2f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
        )

        // Delicate deviation arc from 0¢ to needle
        if (cents != null && abs(animatedAngle) > 0.6f) {
            drawArc(
                color = activeColor.copy(alpha = 0.80f * hasSignalAlpha),
                startAngle = if (animatedAngle >= 0f) -90f else -90f + animatedAngle,
                sweepAngle = abs(animatedAngle),
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Minimal graduated ticks (every 10¢, subtle at 0¢)
        for (tickCent in -50..50 step 10) {
            val deg = -90.0 + (tickCent / 50.0) * 56.0
            val rad = deg * PI / 180.0
            val isZero = tickCent == 0
            val outerR = radius - 14.dp.toPx()
            val innerR = if (isZero) outerR - 14.dp.toPx() else outerR - 8.dp.toPx()
            val tickColor = when {
                isZero -> if (direction == TuningDirection.IN_TUNE && cents != null) palette.inTune else primary
                else -> palette.meterMinorTick
            }
            drawLine(
                color = tickColor,
                start = Offset(cx + (cos(rad) * innerR).toFloat(), cy + (sin(rad) * innerR).toFloat()),
                end = Offset(cx + (cos(rad) * outerR).toFloat(), cy + (sin(rad) * outerR).toFloat()),
                strokeWidth = if (isZero) 2.5.dp.toPx() else 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Slender rounded needle
        rotate(degrees = animatedAngle, pivot = Offset(cx, cy)) {
            val needleColor = if (cents == null) {
                palette.mutedText.copy(alpha = 0.30f)
            } else {
                activeColor.copy(alpha = hasSignalAlpha)
            }
            val tipY = cy - radius + 12.dp.toPx()
            drawLine(
                color = needleColor,
                start = Offset(cx, cy),
                end = Offset(cx, tipY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = needleColor,
                radius = 4.dp.toPx(),
                center = Offset(cx, tipY),
            )
        }

        // Soft minimalist pivot dot
        drawCircle(
            color = surfaceColor,
            radius = 9.dp.toPx(),
            center = Offset(cx, cy),
        )
        drawCircle(
            color = if (cents != null) activeColor.copy(alpha = hasSignalAlpha) else primary.copy(alpha = 0.45f),
            radius = 5.dp.toPx(),
            center = Offset(cx, cy),
        )
    }
}

/**
 * Slim, unobtrusive pastel micro-strobe strip for fine-tuner adjustments.
 */
@Composable
fun MicroStrobeStrip(
    cents: Float?,
    direction: TuningDirection?,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LuthierTheme.palette
    val trackColor = palette.meterTrack
    var phase by remember { mutableFloatStateOf(0f) }

    val speedCents = if (isActive && cents != null) {
        if (direction == TuningDirection.IN_TUNE) cents * 0.12f else cents
    } else {
        0f
    }

    LaunchedEffect(isActive, speedCents == 0f) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceAtMost(0.05f)
                    phase = (phase + speedCents * dt * 0.085f) % 1f
                    if (phase < 0f) phase += 1f
                }
                lastNanos = nanos
            }
        }
    }

    val barColor by animateColorAsState(
        targetValue = when (direction) {
            TuningDirection.IN_TUNE -> palette.inTune
            TuningDirection.FLAT_MINOR, TuningDirection.SHARP_MINOR -> palette.slightDrift
            TuningDirection.FLAT_MAJOR, TuningDirection.SHARP_MAJOR -> palette.outOfTune
            null -> palette.mutedText.copy(alpha = 0.22f)
        },
        animationSpec = tween(180, easing = LinearEasing),
        label = "strobe_color",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
    ) {
        val h = size.height
        val w = size.width
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(h / 2f, h / 2f),
        )

        val patternCount = 14
        val cellWidth = w / patternCount
        val barWidth = cellWidth * 0.40f
        val offsetPx = phase * cellWidth

        var x = offsetPx - cellWidth
        while (x < w + cellWidth) {
            val drawX = x.coerceAtLeast(2.dp.toPx())
            val drawEnd = (x + barWidth).coerceAtMost(w - 2.dp.toPx())
            if (drawEnd > drawX) {
                val centerDist = abs((drawX + drawEnd) * 0.5f - w * 0.5f) / (w * 0.5f)
                val edgeFade = (1f - centerDist * 0.78f).coerceIn(0.18f, 1f)
                val alpha = if (cents == null) 0.14f else 0.78f * edgeFade
                drawRoundRect(
                    color = barColor.copy(alpha = alpha),
                    topLeft = Offset(drawX, 1.dp.toPx()),
                    size = Size(drawEnd - drawX, h - 2.dp.toPx()),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                )
            }
            x += cellWidth
        }

        // Delicate center dot indicator
        drawCircle(
            color = palette.meterMajorTick.copy(alpha = 0.5f),
            radius = 2.dp.toPx(),
            center = Offset(w / 2f, h / 2f),
        )
    }
}
