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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Choreographed states for the VaultMed "Care Pocket Heart" brand mark.
 * All animations are pure GPU Canvas transforms and respect system reduced-motion.
 */
enum class BrandMarkMode {
    /** Static crisp mark (optionally plays a subtle 3-beat entrance on mount). */
    Idle,

    /** Calm physiological "lub-dub" double heartbeat with soft Lagoon halo while syncing / AI working. */
    Heartbeat,

    /** Celebratory document-slip tucks inside the pocket, micro-squash, and coral heart pop. */
    PocketTuck,

    /** 3-beat choreographed reveal (tile -> pocket -> heart), then calm lub-dub while booting. */
    Boot,
}

private val MarkEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Exact 32x32 geometric VaultMed "Care Pocket Heart" vector mark with choreographed motion.
 * Keeps `isPulsing` for backward compatibility with older call sites.
 */
@Composable
fun CarePocketHeartMark(
    modifier: Modifier = Modifier,
    showContainer: Boolean = true,
    isPulsing: Boolean = false,
    mode: BrandMarkMode = if (isPulsing) BrandMarkMode.Heartbeat else BrandMarkMode.Idle,
    playEntrance: Boolean = false,
    tuckTrigger: Int = 0,
) {
    val vm = LocalVaultMedColors.current
    val reduced = prefersReducedMotion(LocalContext.current)
    val tileColor = vm.iconLagoon
    val pocketColor = Color.White
    val heartColor = vm.coralAccent

    val shouldEnter = (playEntrance || mode == BrandMarkMode.Boot) && !reduced

    // Entrance choreography (3 staggered beats: tile -> pocket -> heart)
    val tileScale = remember { Animatable(if (shouldEnter) 0.76f else 1f) }
    val tileAlpha = remember { Animatable(if (shouldEnter) 0f else 1f) }
    val pocketOffsetY = remember { Animatable(if (shouldEnter) 4.5f else 0f) }
    val pocketAlpha = remember { Animatable(if (shouldEnter) 0f else 1f) }
    val heartEnterScale = remember { Animatable(if (shouldEnter) 0.1f else 1f) }

    LaunchedEffect(shouldEnter) {
        if (!shouldEnter) {
            tileScale.snapTo(1f)
            tileAlpha.snapTo(1f)
            pocketOffsetY.snapTo(0f)
            pocketAlpha.snapTo(1f)
            heartEnterScale.snapTo(1f)
            return@LaunchedEffect
        }
        launch {
            tileAlpha.animateTo(1f, tween(200, easing = MarkEaseOut))
        }
        launch {
            tileScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 360f))
        }
        launch {
            delay(110L)
            launch { pocketAlpha.animateTo(1f, tween(180, easing = MarkEaseOut)) }
            pocketOffsetY.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 320f))
        }
        launch {
            delay(230L)
            heartEnterScale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 340f))
        }
    }

    // Pocket Tuck celebration (slip slides into pocket -> squash -> heart pop + coral ring)
    val slipProgress = remember { Animatable(0f) }
    val pocketSquashY = remember { Animatable(1f) }
    val heartPop = remember { Animatable(1f) }
    val ringProgress = remember { Animatable(0f) }

    LaunchedEffect(mode, tuckTrigger, reduced) {
        if (reduced) return@LaunchedEffect
        val shouldTuck = mode == BrandMarkMode.PocketTuck || tuckTrigger > 0
        if (!shouldTuck) return@LaunchedEffect

        slipProgress.snapTo(0f)
        pocketSquashY.snapTo(1f)
        heartPop.snapTo(1f)
        ringProgress.snapTo(0f)

        // Beat 1: Document slip drops gently into the folder pocket
        slipProgress.animateTo(1f, tween(340, easing = MarkEaseOut))
        // Beat 2: Pocket absorbs with subtle squash while heart pops & ring expands
        launch {
            pocketSquashY.animateTo(0.92f, tween(90, easing = LinearEasing))
            pocketSquashY.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 420f))
        }
        launch {
            heartPop.animateTo(1.26f, tween(120, easing = MarkEaseOut))
            heartPop.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 360f))
        }
        launch {
            ringProgress.animateTo(1f, tween(480, easing = MarkEaseOut))
            ringProgress.snapTo(0f)
        }
        slipProgress.snapTo(0f)
    }

    // Physiological calm lub-dub double heartbeat while syncing / booting
    val runHeartbeat = (mode == BrandMarkMode.Heartbeat || mode == BrandMarkMode.Boot) && !reduced
    val beatScale: Float
    val haloProgress: Float
    if (runHeartbeat) {
        val infinite = rememberInfiniteTransition(label = "lubDub")
        val bs by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 1280
                    1.00f at 0
                    1.16f at 130 using MarkEaseOut   // "lub"
                    1.02f at 250 using LinearEasing
                    1.11f at 360 using MarkEaseOut   // "dub"
                    1.00f at 540 using MarkEaseOut
                    1.00f at 1280
                },
                repeatMode = RepeatMode.Restart,
            ),
            label = "heartBeatScale",
        )
        val hp by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1280, easing = MarkEaseOut),
                repeatMode = RepeatMode.Restart,
            ),
            label = "haloRing",
        )
        beatScale = bs
        haloProgress = hp
    } else {
        beatScale = 1f
        haloProgress = 0f
    }

    Canvas(modifier = modifier) {
        val sx = size.width / 32f
        val sy = size.height / 32f

        val tilePath = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = 0f,
                    top = 0f,
                    right = 32f,
                    bottom = 32f,
                    cornerRadius = CornerRadius(8.3f, 8.3f),
                ),
            )
        }

        val folderPath = Path().apply {
            moveTo(8.5f, 8.5f)
            cubicTo(7.12f, 8.5f, 6f, 9.62f, 6f, 11f)
            lineTo(6f, 21.5f)
            cubicTo(6f, 23.16f, 7.34f, 24.5f, 9f, 24.5f)
            lineTo(23f, 24.5f)
            cubicTo(24.66f, 24.5f, 26f, 23.16f, 26f, 21.5f)
            lineTo(26f, 13.5f)
            cubicTo(26f, 11.84f, 24.66f, 10.5f, 23f, 10.5f)
            lineTo(15.5f, 10.5f)
            cubicTo(14.88f, 10.5f, 14.31f, 10.2f, 13.96f, 9.7f)
            lineTo(13.54f, 9.1f)
            cubicTo(13.19f, 8.72f, 12.69f, 8.5f, 12.16f, 8.5f)
            close()
        }

        val heartPath = Path().apply {
            moveTo(16f, 21.7f)
            cubicTo(15.72f, 21.7f, 15.46f, 21.59f, 15.27f, 21.4f)
            cubicTo(12.75f, 19f, 11.1f, 17.3f, 11.1f, 15.35f)
            cubicTo(11.1f, 13.86f, 12.24f, 12.7f, 13.68f, 12.7f)
            cubicTo(14.58f, 12.7f, 15.42f, 13.14f, 16f, 13.86f)
            cubicTo(16.58f, 13.14f, 17.42f, 12.7f, 18.32f, 12.7f)
            cubicTo(19.76f, 12.7f, 20.9f, 13.86f, 20.9f, 15.35f)
            cubicTo(20.9f, 17.3f, 19.25f, 19f, 16.73f, 21.4f)
            cubicTo(16.54f, 21.59f, 16.28f, 21.7f, 16f, 21.7f)
            close()
        }

        // Expanding Lagoon heartbeat halo behind container
        if (showContainer && haloProgress > 0f) {
            val expand = 1f + haloProgress * 0.42f
            val alpha = (1f - haloProgress) * 0.24f
            scale(scaleX = expand, scaleY = expand, pivot = center) {
                drawRoundRect(
                    color = tileColor.copy(alpha = alpha),
                    cornerRadius = CornerRadius(8.3f * sx, 8.3f * sy),
                )
            }
        }

        // Expanding Coral celebratory ring after pocket tuck
        if (showContainer && ringProgress.value > 0f) {
            val rp = ringProgress.value
            val expand = 1f + rp * 0.5f
            val alpha = (1f - rp) * 0.32f
            scale(scaleX = expand, scaleY = expand, pivot = center) {
                drawRoundRect(
                    color = heartColor.copy(alpha = alpha),
                    cornerRadius = CornerRadius(8.3f * sx, 8.3f * sy),
                )
            }
        }

        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            scale(scaleX = tileScale.value, scaleY = tileScale.value, pivot = Offset(16f, 16f)) {
                if (showContainer) {
                    drawPath(path = tilePath, color = tileColor.copy(alpha = tileAlpha.value))
                }

                // Clip slip cleanly inside the rounded tile so it tucks gracefully behind the pocket
                val sp = slipProgress.value
                val drawPocketContent = {
                    if (sp > 0f && sp < 1f) {
                        val slipY = -7f + sp * 18f
                        val slipAlpha = (1f - (sp * 0.65f)).coerceIn(0f, 1f)
                        drawRoundRect(
                            color = Color.White.copy(alpha = slipAlpha * 0.9f),
                            topLeft = Offset(10.5f, slipY),
                            size = Size(11f, 9f),
                            cornerRadius = CornerRadius(2f, 2f),
                        )
                    }

                    translate(top = pocketOffsetY.value) {
                        scale(scaleX = 1f, scaleY = pocketSquashY.value, pivot = Offset(16f, 24.5f)) {
                            drawPath(
                                path = folderPath,
                                color = (if (showContainer) pocketColor else tileColor).copy(alpha = pocketAlpha.value),
                            )
                            val totalHeartScale = heartEnterScale.value * beatScale * heartPop.value
                            scale(
                                scaleX = totalHeartScale,
                                scaleY = totalHeartScale,
                                pivot = Offset(16f, 17.2f),
                            ) {
                                drawPath(path = heartPath, color = heartColor)
                            }
                        }
                    }
                }

                if (showContainer && sp > 0f) {
                    clipPath(tilePath) { drawPocketContent() }
                } else {
                    drawPocketContent()
                }
            }
        }
    }
}
