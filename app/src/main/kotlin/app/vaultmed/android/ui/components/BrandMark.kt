package app.vaultmed.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Choreographed states for the VaultMed "Lagoon Shield + Coral Cross" brand mark.
 * All animations are pure GPU Canvas transforms and respect system reduced-motion.
 */
enum class BrandMarkMode {
    /** Static crisp mark (optionally plays a subtle 3-beat entrance on mount). */
    Idle,

    /** Calm physiological "lub-dub" double heartbeat with soft Lagoon halo & glass sheen. */
    Heartbeat,

    /** Celebratory shield settle, coral cross pop, ripple ring, and diagonal sheen sweep. */
    PocketTuck,

    /** 3-beat choreographed reveal (tile -> shield -> cross), then calm lub-dub while booting. */
    Boot,
}

private val MarkEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private const val SHIELD_PATH_DATA =
    "M54,25C54,25 40.5,29.8 33.5,31.2C31.4,31.6 30,33.4 30,35.5V51.8C30,65.4 39.2,76.4 52.2,81.4C53.4,81.9 54.6,81.9 55.8,81.4C68.8,76.4 78,65.4 78,51.8V35.5C78,33.4 76.6,31.6 74.5,31.2C67.5,29.8 54,25 54,25Z"

private const val CROSS_PATH_DATA =
    "M50.5,41.5H57.5C58.6,41.5 59.5,42.4 59.5,43.5V48.5H64.5C65.6,48.5 66.5,49.4 66.5,50.5V57.5C66.5,58.6 65.6,59.5 64.5,59.5H59.5V64.5C59.5,65.6 58.6,66.5 57.5,66.5H50.5C49.4,66.5 48.5,65.6 48.5,64.5V59.5H43.5C42.4,59.5 41.5,58.6 41.5,57.5V50.5C41.5,49.4 42.4,48.5 43.5,48.5H48.5V43.5C48.5,42.4 49.4,41.5 50.5,41.5Z"

// Exact optical center of SHIELD_PATH_DATA (x: 30..78 -> 54.0, y: 25..81.9 -> 53.5)
private val ShieldPivot = Offset(54f, 53.5f)
private val CrossPivot = Offset(54f, 54f)
private const val MASTER_SCALE = 1.15f

/**
 * Exact 108x108 geometric VaultMed "Lagoon Shield + Coral Cross" mark (matching `mark.svg` & widgets)
 * with choreographed micro-animations and optional tap-to-pulse feedback.
 */
@Composable
fun CarePocketHeartMark(
    modifier: Modifier = Modifier,
    showContainer: Boolean = true,
    isPulsing: Boolean = false,
    mode: BrandMarkMode = if (isPulsing) BrandMarkMode.Heartbeat else BrandMarkMode.Idle,
    playEntrance: Boolean = false,
    tuckTrigger: Int = 0,
    interactive: Boolean = false,
) {
    val vm = LocalVaultMedColors.current
    val view = LocalView.current
    val reduced = prefersReducedMotion(LocalContext.current)
    val tileColor = vm.iconLagoon
    val shieldColor = Color.White
    val crossColor = Color(0xFFF06B60)

    // Memoize vector geometry so animation frames never re-parse SVG path strings
    val tilePath = remember {
        Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = 108f,
                    bottom = 108f,
                    cornerRadius = CornerRadius(28f, 28f),
                ),
            )
        }
    }
    val shieldPath = remember { PathParser().parsePathString(SHIELD_PATH_DATA).toPath() }
    val crossPath = remember { PathParser().parsePathString(CROSS_PATH_DATA).toPath() }
    val tileBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF1791A4), Color(0xFF0C6170)),
            start = Offset.Zero,
            end = Offset(108f, 108f),
        )
    }

    var localPulseCount by remember { mutableIntStateOf(0) }
    val effectiveTrigger = tuckTrigger + localPulseCount

    val shouldEnter = (playEntrance || mode == BrandMarkMode.Boot) && !reduced

    // Entrance choreography (3 staggered beats: tile -> shield -> cross)
    val tileScale = remember { Animatable(if (shouldEnter) 0.78f else 1f) }
    val tileAlpha = remember { Animatable(if (shouldEnter) 0f else 1f) }
    val shieldOffsetY = remember { Animatable(if (shouldEnter) 10f else 0f) }
    val shieldAlpha = remember { Animatable(if (shouldEnter) 0f else 1f) }
    val crossEnterScale = remember { Animatable(if (shouldEnter) 0.12f else 1f) }
    val sheenProgress = remember { Animatable(-0.5f) }

    LaunchedEffect(shouldEnter) {
        if (!shouldEnter) {
            tileScale.snapTo(1f)
            tileAlpha.snapTo(1f)
            shieldOffsetY.snapTo(0f)
            shieldAlpha.snapTo(1f)
            crossEnterScale.snapTo(1f)
            return@LaunchedEffect
        }
        launch { tileAlpha.animateTo(1f, tween(200, easing = MarkEaseOut)) }
        launch { tileScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 360f)) }
        launch {
            delay(95L)
            launch { shieldAlpha.animateTo(1f, tween(180, easing = MarkEaseOut)) }
            shieldOffsetY.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 320f))
        }
        launch {
            delay(200L)
            crossEnterScale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 340f))
        }
        launch {
            delay(300L)
            sheenProgress.snapTo(-0.4f)
            sheenProgress.animateTo(1.5f, tween(680, easing = MarkEaseOut))
        }
    }

    // Celebratory / tap-to-pulse animation (shield squash -> cross pop -> coral ring -> glass sheen)
    val shieldSquash = remember { Animatable(1f) }
    val crossPop = remember { Animatable(1f) }
    val ringProgress = remember { Animatable(0f) }

    LaunchedEffect(mode, effectiveTrigger, reduced) {
        if (reduced) return@LaunchedEffect
        val shouldPulse = mode == BrandMarkMode.PocketTuck || effectiveTrigger > 0
        if (!shouldPulse) return@LaunchedEffect

        shieldSquash.snapTo(1f)
        crossPop.snapTo(1f)
        ringProgress.snapTo(0f)

        launch {
            shieldSquash.animateTo(0.92f, tween(85, easing = LinearEasing))
            shieldSquash.animateTo(1f, spring(dampingRatio = 0.54f, stiffness = 420f))
        }
        launch {
            crossPop.animateTo(1.24f, tween(120, easing = MarkEaseOut))
            crossPop.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 360f))
        }
        launch {
            ringProgress.animateTo(1f, tween(500, easing = MarkEaseOut))
            ringProgress.snapTo(0f)
        }
        launch {
            sheenProgress.snapTo(-0.4f)
            sheenProgress.animateTo(1.5f, tween(620, easing = MarkEaseOut))
        }
    }

    // Physiological calm lub-dub double heartbeat while syncing / booting
    val runHeartbeat = (mode == BrandMarkMode.Heartbeat || mode == BrandMarkMode.Boot) && !reduced
    val beatScale: Float
    val haloProgress: Float
    val ambientSheen: Float
    if (runHeartbeat) {
        val infinite = rememberInfiniteTransition(label = "lubDub")
        val bs by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 1480
                    1.00f at 0
                    1.15f at 135 using MarkEaseOut   // "lub"
                    1.02f at 265 using LinearEasing
                    1.10f at 385 using MarkEaseOut   // "dub"
                    1.00f at 580 using MarkEaseOut
                    1.00f at 1480
                },
                repeatMode = RepeatMode.Restart,
            ),
            label = "crossBeatScale",
        )
        val hp by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1480, easing = MarkEaseOut),
                repeatMode = RepeatMode.Restart,
            ),
            label = "haloRing",
        )
        val sh by infinite.animateFloat(
            initialValue = -0.4f,
            targetValue = 2.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = MarkEaseOut),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambientSheen",
        )
        beatScale = bs
        haloProgress = hp
        ambientSheen = sh
    } else {
        beatScale = 1f
        haloProgress = 0f
        ambientSheen = -1f
    }

    val finalModifier = if (interactive) {
        modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) {
            VaultHaptics.tick(view)
            localPulseCount++
        }
    } else {
        modifier
    }

    Canvas(modifier = finalModifier) {
        val dim = size.minDimension
        val s = dim / 108f
        val leftPad = (size.width - dim) / 2f
        val topPad = (size.height - dim) / 2f
        val c = Offset(size.width / 2f, size.height / 2f)

        // Expanding Lagoon heartbeat halo behind container
        if (showContainer && haloProgress > 0f) {
            val expand = 1f + haloProgress * 0.40f
            val alpha = (1f - haloProgress) * 0.24f
            scale(scaleX = expand, scaleY = expand, pivot = c) {
                drawRoundRect(
                    color = tileColor.copy(alpha = alpha),
                    topLeft = Offset(leftPad, topPad),
                    size = Size(dim, dim),
                    cornerRadius = CornerRadius(28f * s, 28f * s),
                )
            }
        }

        // Expanding Coral celebratory ring after tap / pocket tuck
        if (showContainer && ringProgress.value > 0f) {
            val rp = ringProgress.value
            val expand = 1f + rp * 0.48f
            val alpha = (1f - rp) * 0.34f
            scale(scaleX = expand, scaleY = expand, pivot = c) {
                drawRoundRect(
                    color = crossColor.copy(alpha = alpha),
                    topLeft = Offset(leftPad, topPad),
                    size = Size(dim, dim),
                    cornerRadius = CornerRadius(28f * s, 28f * s),
                )
            }
        }

        translate(left = leftPad, top = topPad) {
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                scale(
                    scaleX = tileScale.value,
                    scaleY = tileScale.value,
                    pivot = Offset(54f, 54f),
                ) {
                    if (showContainer) {
                        drawPath(path = tilePath, brush = tileBrush, alpha = tileAlpha.value)

                        // Subtle diagonal glass sheen sweep inside rounded squircle
                        val activeSheen = if (sheenProgress.value in -0.35f..1.45f) {
                            sheenProgress.value
                        } else {
                            ambientSheen
                        }
                        if (activeSheen in -0.35f..1.45f) {
                            clipPath(tilePath) {
                                val bandX = activeSheen * 130f - 20f
                                rotate(degrees = 24f, pivot = Offset(54f, 54f)) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.24f),
                                                Color.Transparent,
                                            ),
                                            startX = bandX - 24f,
                                            endX = bandX + 24f,
                                        ),
                                        topLeft = Offset(bandX - 24f, -40f),
                                        size = Size(48f, 188f),
                                    )
                                }
                            }
                        }
                    }

                    // Optically centered Option B Lagoon Shield + Coral Cross (exact 108x108 math)
                    scale(
                        scaleX = MASTER_SCALE,
                        scaleY = MASTER_SCALE,
                        pivot = ShieldPivot,
                    ) {
                        translate(top = shieldOffsetY.value) {
                            scale(
                                scaleX = 1f + (1f - shieldSquash.value) * 0.45f,
                                scaleY = shieldSquash.value,
                                pivot = ShieldPivot,
                            ) {
                                drawPath(
                                    path = shieldPath,
                                    color = (if (showContainer) shieldColor else tileColor)
                                        .copy(alpha = shieldAlpha.value),
                                )
                                val totalCrossScale =
                                    crossEnterScale.value * beatScale * crossPop.value
                                translate(top = -1f) {
                                    scale(
                                        scaleX = totalCrossScale,
                                        scaleY = totalCrossScale,
                                        pivot = CrossPivot,
                                    ) {
                                        drawPath(path = crossPath, color = crossColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
