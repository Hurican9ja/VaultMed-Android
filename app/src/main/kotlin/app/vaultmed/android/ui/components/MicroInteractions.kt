package app.vaultmed.android.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** #12 Rolling numeric counter (tabular-nums, instant on LITE tier). */
@Composable
fun RollingNumberText(
    value: Int,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    val tier = rememberPerfTier()
    val animated by animateIntAsState(
        targetValue = value,
        animationSpec = if (tier == PerfTier.LITE) tween(0) else tween(380, easing = VaultEaseOut),
        label = "rollingNum",
    )
    Text(
        text = if (tier == PerfTier.LITE) value.toString() else animated.toString(),
        style = style,
        color = color,
        modifier = modifier,
    )
}

/** #18 Animated stroke checkmark draw. */
@Composable
fun CheckmarkDraw(
    color: Color,
    modifier: Modifier = Modifier.size(20.dp),
    strokeWidth: Dp = 2.5.dp,
) {
    val tier = rememberPerfTier()
    val progress = remember { Animatable(if (tier == PerfTier.LITE) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (tier == PerfTier.LITE) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, tween(280, easing = VaultEaseOut))
        }
    }

    Canvas(modifier = modifier) {
        val full = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.54f)
            lineTo(size.width * 0.42f, size.height * 0.74f)
            lineTo(size.width * 0.82f, size.height * 0.3f)
        }
        val partial = Path()
        val pm = PathMeasure()
        pm.setPath(full, false)
        pm.getSegment(0f, pm.length * progress.value, partial, true)
        drawPath(
            path = partial,
            color = color,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** #2 Hold-to-delete button with linear progress fill (prevents accidental permanent deletes). */
@Composable
fun HoldToDeleteButton(
    label: String,
    holdingLabel: String = "Keep holding…",
    holdMillis: Int = 1000,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(VaultRadius.Control))
            .background(vm.alertBg)
            .border(1.dp, vm.alertFg.copy(alpha = 0.32f), RoundedCornerShape(VaultRadius.Control))
            .pointerInput(onConfirmed) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        VaultHaptics.detent(view)
                        val job = scope.launch {
                            progress.snapTo(0f)
                            progress.animateTo(1f, tween(holdMillis, easing = LinearEasing))
                            if (holding) {
                                VaultHaptics.success(view)
                                holding = false
                                progress.snapTo(0f)
                                onConfirmed()
                            }
                        }
                        tryAwaitRelease()
                        job.cancel()
                        holding = false
                        scope.launch { progress.animateTo(0f, tween(120)) }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    scaleX = progress.value
                }
                .background(vm.alertFg.copy(alpha = 0.22f)),
        )
        Text(
            text = if (holding) holdingLabel else label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = vm.alertFg,
        )
    }
}

/** #24 Horizontal error shake container for invalid OTP / email / required fields. */
@Composable
fun ErrorShakeBox(
    errorTrigger: Any?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tier = rememberPerfTier()
    val view = LocalView.current
    val offsetX = remember { Animatable(0f) }

    LaunchedEffect(errorTrigger) {
        if (errorTrigger == null) return@LaunchedEffect
        VaultHaptics.reject(view)
        if (tier == PerfTier.LITE) return@LaunchedEffect
        for (target in listOf(-12f, 12f, -8f, 8f, -4f, 4f, 0f)) {
            offsetX.animateTo(target, tween(42, easing = LinearEasing))
        }
    }

    Box(modifier = modifier.graphicsLayer { translationX = offsetX.value }) {
        content()
    }
}

/** #8 Blurred/scaled icon swap (fast opacity swap on LITE tier). */
@Composable
fun <T> SmoothIconSwap(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val tier = rememberPerfTier()
    AnimatedContent(
        targetState = targetState,
        transitionSpec = {
            if (tier == PerfTier.LITE) {
                fadeIn(tween(80)) togetherWith fadeOut(tween(80))
            } else {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.82f, animationSpec = tween(150, easing = VaultEaseOut))) togetherWith
                    (fadeOut(tween(110)) + scaleOut(targetScale = 0.82f, animationSpec = tween(110)))
            }
        },
        label = "iconSwap",
        modifier = modifier,
    ) { state ->
        content(state)
    }
}

/** #22 Staggered card entrance (capped to first 6 items; instant on LITE tier). */
@Composable
fun StaggeredEntry(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tier = rememberPerfTier()
    if (tier == PerfTier.LITE || index >= 6) {
        Box(modifier = modifier) { content() }
        return
    }
    var visible by remember { mutableStateOf(false) }
    val alpha = remember { Animatable(0f) }
    val ty = remember { Animatable(14f) }

    LaunchedEffect(Unit) {
        delay(index * 32L)
        visible = true
        launch { alpha.animateTo(1f, tween(200, easing = VaultEaseOut)) }
        ty.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 460f))
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = if (visible) alpha.value else 0f
            translationY = ty.value
        },
    ) {
        content()
    }
}

/** #15 Avatar fan-out stack (tap to fan open smoothly with spring physics). */
@Composable
fun AvatarFanStack(
    initialsList: List<String>,
    modifier: Modifier = Modifier,
) {
    val reduced = prefersReducedMotion(androidx.compose.ui.platform.LocalContext.current)
    val view = LocalView.current
    var expanded by remember { mutableStateOf(false) }
    val spacingDp by animateDpAsState(
        targetValue = if (expanded) 6.dp else (-10).dp,
        animationSpec = if (reduced) tween(0) else VaultMotionTokens.spatialBouncy(),
        label = "avatarFanGap",
    )
    val shown = initialsList.take(4)
    val overflow = (initialsList.size - 4).coerceAtLeast(0)

    Row(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures {
                    VaultHaptics.tick(view)
                    expanded = !expanded
                }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacingDp),
    ) {
        shown.forEach { init ->
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = init,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (overflow > 0) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(LocalVaultMedColors.current.subtle)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$overflow",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
