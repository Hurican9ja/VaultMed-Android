package app.vaultmed.android.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vaultmed.android.ui.theme.LocalVaultMedColors

val VaultEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Unified Material 3 Expressive-inspired motion physics tokens (single source of truth).
 * Spatial tokens carry gentle physical bounce; Effect tokens are critically damped (zero bounce).
 */
object VaultMotionTokens {
    fun <T> spatialFast() = spring<T>(stiffness = 620f, dampingRatio = 0.80f)
    fun <T> spatialDefault() = spring<T>(stiffness = 440f, dampingRatio = 0.82f)
    fun <T> spatialSlow() = spring<T>(stiffness = 280f, dampingRatio = 0.86f)
    fun <T> spatialBouncy() = spring<T>(stiffness = 480f, dampingRatio = 0.62f)
    fun <T> effectsFast() = spring<T>(stiffness = 700f, dampingRatio = 1.0f)
    fun <T> effectsDefault() = spring<T>(stiffness = 420f, dampingRatio = 1.0f)
    const val TAB_SLIDE_MS = 220
    const val SHEET_ENTER_MS = 260
}

/**
 * Unified 4-pulse haptic vocabulary (matching Web/PWA HAPTIC).
 */
object VaultHaptics {
    /** Subtle detent for segmented switches, filter chips, tabs, theme toggle. */
    fun tick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Deliberate start cue for hold-to-delete or pull-to-refresh threshold. */
    fun detent(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    /** Confirmation for save, upload queued, mark taken, biometric unlock. */
    fun success(view: View) {
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(flag)
    }

    /** Warning feedback paired with ErrorShake on invalid OTP/form. */
    fun reject(view: View) {
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(flag)
    }
}

/**
 * GPU-only subtle spring press scale (zero layout pass, reduced-motion safe).
 * Use 0.96f for buttons/pills and 0.985f for cards.
 */
fun Modifier.vaultTactilePress(
    interactionSource: InteractionSource,
    scaleDown: Float = 0.96f,
): Modifier = composed {
    val reduced = prefersReducedMotion(LocalContext.current)
    if (reduced) return@composed this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(stiffness = 520f, dampingRatio = 0.80f),
        label = "tactileScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun SlidingSegmentedPill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    val view = LocalView.current
    val density = LocalDensity.current
    val reduced = prefersReducedMotion(LocalContext.current)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(VaultRadius.Control))
            .background(vm.subtle)
            .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Control))
            .padding(VaultSpace.Xs),
    ) {
        val count = options.size.coerceAtLeast(1)
        val tabWidth: Dp = maxWidth / count
        val tabWidthPx = with(density) { tabWidth.toPx() }
        val targetPx = tabWidthPx * selectedIndex.coerceIn(0, count - 1)
        val indicatorPx by animateFloatAsState(
            targetValue = targetPx,
            animationSpec = if (reduced) tween(0) else spring(stiffness = 520f, dampingRatio = 0.82f),
            label = "pillOffsetPx",
        )

        Box(
            modifier = Modifier
                .graphicsLayer { translationX = indicatorPx }
                .width(tabWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(VaultRadius.Control))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Control)),
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .vaultTactilePress(interaction, scaleDown = 0.96f)
                        .clip(RoundedCornerShape(VaultRadius.Control))
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) {
                            if (idx != selectedIndex) VaultHaptics.tick(view)
                            onSelect(idx)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedStatusDonut(
    normalCount: Int,
    lowCount: Int,
    highCount: Int,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    val reduced = prefersReducedMotion(LocalContext.current)
    val total = (normalCount + lowCount + highCount).coerceAtLeast(1)
    val sweepProgress = remember(normalCount, lowCount, highCount) { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(normalCount, lowCount, highCount, reduced) {
        if (reduced) {
            sweepProgress.snapTo(1f)
        } else {
            sweepProgress.snapTo(0f)
            sweepProgress.animateTo(1f, tween(durationMillis = 520, easing = VaultEaseOut))
        }
    }

    val trackColor = vm.subtle
    val normalColor = vm.normalFg
    val lowColor = vm.watchFg
    val highColor = vm.alertFg

    Box(modifier = modifier.size(124.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(124.dp)) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            if ((normalCount + lowCount + highCount) > 0) {
                var start = -90f
                listOf(normalCount to normalColor, lowCount to lowColor, highCount to highColor).forEach { (count, color) ->
                    if (count > 0) {
                        val fullSweep = (count.toFloat() / total.toFloat()) * 360f
                        val animatedSweep = (fullSweep * sweepProgress.value).coerceAtLeast(1f)
                        drawArc(
                            color = color,
                            startAngle = start,
                            sweepAngle = (animatedSweep - 4f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        start += fullSweep
                    }
                }
            }
        }
    }
}
