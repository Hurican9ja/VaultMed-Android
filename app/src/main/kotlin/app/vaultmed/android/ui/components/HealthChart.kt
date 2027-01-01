package app.vaultmed.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.formatPrettyDate
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Interactive scrubbable trend chart:
 * Drag or tap anywhere along the graph to inspect readings with magnetic haptic snap!
 */
@Composable
fun AnimatedTrendChart(
    values: List<Float>,
    normalLow: Float,
    normalHigh: Float,
    modifier: Modifier = Modifier,
    dates: List<String> = emptyList(),
    unit: String? = null,
) {
    val vm = LocalVaultMedColors.current
    val haptic = LocalHapticFeedback.current
    val reduced = prefersReducedMotion(LocalContext.current)
    val perfTier = rememberPerfTier()
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val progress = remember(values) { Animatable(if (reduced) 1f else 0f) }
    var activeIdx by remember(values) { mutableIntStateOf(values.lastIndex.coerceAtLeast(0)) }

    // Subtle breathing halo on the selected/latest endpoint dot (FULL tier + motion allowed only)
    val haloPulse: Float = if (!reduced && perfTier == PerfTier.FULL) {
        val inf = rememberInfiniteTransition(label = "sparkHalo")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sparkHaloProgress",
        )
        p
    } else {
        0f
    }

    LaunchedEffect(values, reduced) {
        activeIdx = values.lastIndex.coerceAtLeast(0)
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = VaultEaseOut),
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VaultSpace.Xs)) {
        if (values.isNotEmpty() && dates.size == values.size) {
            val idx = activeIdx.coerceIn(0, values.lastIndex)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${values[idx]}${unit?.let { " $it" } ?: ""}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = primary,
                )
                Text(
                    text = dates[idx].takeIf { it.isNotBlank() }?.let(::formatPrettyDate).orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .pointerInput(values) {
                    if (values.size <= 1) return@pointerInput
                    fun indexForX(x: Float): Int {
                        val padH = 14.dp.toPx()
                        val innerW = (size.width - padH * 2f).coerceAtLeast(1f)
                        val ratio = ((x - padH) / innerW).coerceIn(0f, 1f)
                        return (ratio * values.lastIndex).roundToInt()
                    }
                    detectTapGestures { offset ->
                        val next = indexForX(offset.x)
                        if (next != activeIdx) {
                            activeIdx = next
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
                .pointerInput(values) {
                    if (values.size <= 1) return@pointerInput
                    detectHorizontalDragGestures { change, _ ->
                        val padH = 14.dp.toPx()
                        val innerW = (size.width - padH * 2f).coerceAtLeast(1f)
                        val ratio = ((change.position.x - padH) / innerW).coerceIn(0f, 1f)
                        val next = (ratio * values.lastIndex).roundToInt()
                        if (next != activeIdx) {
                            activeIdx = next
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                },
        ) {
            if (values.isEmpty()) return@Canvas
            val padH = 14.dp.toPx()
            val padV = 14.dp.toPx()
            val innerW = size.width - padH * 2f
            val innerH = size.height - padV * 2f

            val rawMin = minOf(values.minOrNull() ?: 0f, normalLow)
            val rawMax = maxOf(values.maxOrNull() ?: 10f, normalHigh)
            val rawSpan = (rawMax - rawMin).coerceAtLeast(1f)
            val minV = rawMin - rawSpan * 0.16f
            val maxV = rawMax + rawSpan * 0.16f
            val span = (maxV - minV).coerceAtLeast(1f)

            fun toX(idx: Int): Float =
                if (values.size == 1) size.width / 2f else padH + (idx.toFloat() / values.lastIndex) * innerW

            fun toY(v: Float): Float = padV + (1f - (v - minV) / span) * innerH

            // Soft Green Normal Range Band
            val bandTop = toY(normalHigh).coerceIn(padV, size.height - padV)
            val bandBottom = toY(normalLow).coerceIn(padV, size.height - padV)
            drawRoundRect(
                color = vm.normalBg.copy(alpha = if (vm.isDark) 0.55f else 0.9f),
                topLeft = Offset(padH - 8.dp.toPx(), minOf(bandTop, bandBottom)),
                size = Size(innerW + 16.dp.toPx(), abs(bandBottom - bandTop).coerceAtLeast(12f)),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            )

            // Vertical scrub hairline cursor
            val clampedActive = activeIdx.coerceIn(0, values.lastIndex)
            if (values.size > 1 && progress.value > 0.95f) {
                val ax = toX(clampedActive)
                drawLine(
                    color = primary.copy(alpha = 0.35f),
                    start = Offset(ax, padV),
                    end = Offset(ax, size.height - padV),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                )
            }

            val fullPath = Path().apply {
                values.forEachIndexed { i, v ->
                    if (i == 0) moveTo(toX(i), toY(v)) else lineTo(toX(i), toY(v))
                }
            }

            if (values.size > 1) {
                val areaPath = Path().apply {
                    addPath(fullPath)
                    lineTo(toX(values.lastIndex), size.height - padV)
                    lineTo(toX(0), size.height - padV)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.24f * progress.value),
                            primary.copy(alpha = 0.0f),
                        ),
                        startY = padV,
                        endY = size.height - padV,
                    ),
                )
            }

            val partialPath = Path()
            val measure = PathMeasure()
            measure.setPath(fullPath, false)
            measure.getSegment(0f, measure.length * progress.value, partialPath, true)

            drawPath(
                path = partialPath,
                color = primary,
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            values.forEachIndexed { i, v ->
                val threshold = if (values.size == 1) 0f else i.toFloat() / values.lastIndex
                if (progress.value >= threshold * 0.9f) {
                    val center = Offset(toX(i), toY(v))
                    val isSelected = i == clampedActive
                    if (isSelected) {
                        if (haloPulse > 0f) {
                            val ringR = (9f + haloPulse * 11f).dp.toPx()
                            val ringAlpha = (1f - haloPulse) * 0.30f
                            drawCircle(color = vm.coralAccent.copy(alpha = ringAlpha), radius = ringR, center = center)
                        }
                        drawCircle(color = vm.coralAccent.copy(alpha = 0.22f), radius = 12.dp.toPx(), center = center)
                        drawCircle(color = vm.coralAccent, radius = 6.dp.toPx(), center = center)
                        drawCircle(color = surface, radius = 2.4.dp.toPx(), center = center)
                    } else {
                        drawCircle(color = primary, radius = 4.5.dp.toPx(), center = center)
                        drawCircle(color = surface, radius = 2.dp.toPx(), center = center)
                    }
                }
            }
        }
    }
}

/** Ultra-light inline sparkline (48x18dp) for lab delta comparison rows. */
@Composable
fun MiniSparkline(
    values: List<Float>,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val accent = LocalVaultMedColors.current.coralAccent
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minV = values.minOrNull() ?: 0f
        val maxV = values.maxOrNull() ?: 1f
        val span = (maxV - minV).coerceAtLeast(0.01f)
        val pad = 2.dp.toPx()
        val innerW = size.width - pad * 2f
        val innerH = size.height - pad * 2f

        val path = Path().apply {
            values.forEachIndexed { idx, v ->
                val x = pad + (idx.toFloat() / values.lastIndex) * innerW
                val y = pad + (1f - (v - minV) / span) * innerH
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = path,
            color = primary,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val lastX = pad + innerW
        val lastY = pad + (1f - (values.last() - minV) / span) * innerH
        drawCircle(color = accent, radius = 2.6.dp.toPx(), center = Offset(lastX, lastY))
    }
}
