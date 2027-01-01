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

        val shieldPath = androidx.compose.ui.graphics.vector.PathParser()
            .parsePathString(
                "M54,25C54,25 40.5,29.8 33.5,31.2C31.4,31.6 30,33.4 30,35.5V51.8C30,65.4 39.2,76.4 52.2,81.4C53.4,81.9 54.6,81.9 55.8,81.4C68.8,76.4 78,65.4 78,51.8V35.5C78,33.4 76.6,31.6 74.5,31.2C67.5,29.8 54,25 54,25Z",
            )
            .toPath()

        val crossPath = androidx.compose.ui.graphics.vector.PathParser()
            .parsePathString(
                "M50.5,41.5H57.5C58.6,41.5 59.5,42.4 59.5,43.5V48.5H64.5C65.6,48.5 66.5,49.4 66.5,50.5V57.5C66.5,58.6 65.6,59.5 64.5,59.5H59.5V64.5C59.5,65.6 58.6,66.5 57.5,66.5H50.5C49.4,66.5 48.5,65.6 48.5,64.5V59.5H43.5C42.4,59.5 41.5,58.6 41.5,57.5V50.5C41.5,49.4 42.4,48.5 43.5,48.5H48.5V43.5C48.5,42.4 49.4,41.5 50.5,41.5Z",
            )
            .toPath()

        val folderPath = shieldPath
        val heartPath = crossPath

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
                    drawPath(
                        path = tilePath,
                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(Color(0xFF1791A4), Color(0xFF0C6170)),
                            start = Offset.Zero,
                            end = Offset(32f, 32f),
                        ),
                        alpha = tileAlpha.value,
                    )
                }

                // Scale 108x108 master Option B shield+cross neatly into 32x32 tile
                val markScale = (32f / 108f) * 1.18f
                val drawShieldContent = {
                    translate(top = pocketOffsetY.value) {
                        scale(scaleX = 1f, scaleY = pocketSquashY.value, pivot = Offset(16f, 24.5f)) {
                            scale(scaleX = markScale, scaleY = markScale, pivot = Offset.Zero) {
                                translate(left = -4f, top = -4f) {
                                    drawPath(
                                        path = folderPath,
                                        color = (if (showContainer) pocketColor else tileColor).copy(alpha = pocketAlpha.value),
                                    )
                                    val totalCrossScale = heartEnterScale.value * beatScale * heartPop.value
                                    translate(top = -1f) {
                                        scale(
                                            scaleX = totalCrossScale,
                                            scaleY = totalCrossScale,
                                            pivot = Offset(54f, 54f),
                                        ) {
                                            drawPath(path = heartPath, color = Color(0xFFF06B60))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showContainer && slipProgress.value > 0f) {
                    clipPath(tilePath) { drawShieldContent() }
                } else {
                    drawShieldContent()
                }
            }
        }
    }
}
