package app.vaultmed.android.ui.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vaultmed.android.ui.components.VaultHaptics
import app.vaultmed.android.ui.components.prefersReducedMotion
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val IntroEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * 3.6-second fresh-install welcome choreography synced to WelcomeJinglePlayer:
 *  - 0.00s: Lagoon halo blooms & tile rises
 *  - 0.58s: Care Pocket drops & settles with soft squash
 *  - 1.38s: Coral Heart awakens with warm lub-dub pulse & outward halo
 *  - 2.24s: VaultMed wordmark & friendly tagline glide into place
 *  - 3.45s: Gently fades into Orientation Screen 1
 *
 * Tap anywhere to skip gracefully. Plays once per fresh install only.
 */
@Composable
fun FreshInstallIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val vm = LocalVaultMedColors.current
    val reduced = remember { prefersReducedMotion(context) }

    var finished by remember { mutableStateOf(false) }

    val tileAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val tileScale = remember { Animatable(if (reduced) 1f else 0.65f) }
    val ring1Progress = remember { Animatable(0f) }
    val pocketAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val pocketOffsetY = remember { Animatable(if (reduced) 0f else -20f) }
    val tileSquash = remember { Animatable(0f) }
    val heartScale = remember { Animatable(if (reduced) 1f else 0.08f) }
    val ring2Progress = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val wordmarkY = remember { Animatable(if (reduced) 0f else 18f) }
    val taglineAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    fun finishEarly() {
        if (finished) return
        finished = true
        WelcomeJinglePlayer.stop()
        onFinished()
    }

    DisposableEffect(Unit) {
        onDispose { WelcomeJinglePlayer.stop() }
    }

    LaunchedEffect(Unit) {
        // Start warm synthesized F-major jingle in parallel with animation beats
        launch { WelcomeJinglePlayer.play(context) }

        if (reduced) {
            delay(1_100L)
            finishEarly()
            return@LaunchedEffect
        }

        // Beat 1 (0.00s): Lagoon horizon ring & rounded tile rise
        launch {
            ring1Progress.animateTo(1f, tween(950, easing = IntroEaseOut))
        }
        launch {
            tileAlpha.animateTo(1f, tween(280, easing = IntroEaseOut))
        }
        launch {
            tileScale.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 280f))
        }

        // Beat 2 (0.58s): Care Pocket lands inside the tile (synced to A4 chime)
        launch {
            delay(540L)
            launch { pocketAlpha.animateTo(1f, tween(180, easing = IntroEaseOut)) }
            launch { pocketOffsetY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 320f)) }
            delay(180L)
            VaultHaptics.tick(view)
            tileSquash.animateTo(1f, tween(90, easing = LinearEasing))
            tileSquash.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 420f))
        }

        // Beat 3 (1.38s): Coral Heart blooms + lub-dub pulse (synced to F5 + Fmaj7 shimmer)
        launch {
            delay(1_340L)
            launch { heartScale.animateTo(1.16f, spring(dampingRatio = 0.52f, stiffness = 360f)) }
            launch { ring2Progress.animateTo(1f, tween(900, easing = IntroEaseOut)) }
            delay(200L)
            VaultHaptics.success(view)
            heartScale.animateTo(0.96f, tween(120, easing = IntroEaseOut))
            delay(60L)
            heartScale.animateTo(1.06f, tween(110, easing = IntroEaseOut))
            heartScale.animateTo(1.0f, tween(200, easing = IntroEaseOut))
        }

        // Beat 4 (2.24s): Wordmark & tagline glide in (synced to resolving cadence)
        launch {
            delay(2_200L)
            launch { wordmarkAlpha.animateTo(1f, tween(340, easing = IntroEaseOut)) }
            launch { wordmarkY.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 300f)) }
            delay(160L)
            taglineAlpha.animateTo(1f, tween(340, easing = IntroEaseOut))
        }

        // Beat 5 (3.25s -> 3.60s): Smooth dissolve into Orientation Screen 1
        delay(3_220L)
        launch { exitAlpha.animateTo(0f, tween(360, easing = IntroEaseOut)) }
        exitScale.animateTo(0.95f, tween(360, easing = IntroEaseOut))
        finishEarly()
    }

    val tileColor = vm.iconLagoon
    val coralColor = vm.coralAccent
    val pocketWhite = Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { finishEarly() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Expanding soft Lagoon & Coral bloom rings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f

                    val r1 = ring1Progress.value
                    if (r1 > 0f && r1 < 1f) {
                        drawCircle(
                            color = tileColor.copy(alpha = (1f - r1) * 0.24f),
                            radius = maxR * (0.48f + r1 * 0.52f),
                            center = center,
                            style = Stroke(width = (3.dp.toPx() * (1f - r1)).coerceAtLeast(0.5f)),
                        )
                    }
                    val r2 = ring2Progress.value
                    if (r2 > 0f && r2 < 1f) {
                        drawCircle(
                            color = coralColor.copy(alpha = (1f - r2) * 0.28f),
                            radius = maxR * (0.42f + r2 * 0.58f),
                            center = center,
                            style = Stroke(width = (3.5.dp.toPx() * (1f - r2)).coerceAtLeast(0.5f)),
                        )
                    }
                }

                // Exact Care Pocket Heart icon geometry (matches BrandMark.kt & adaptive icon 1:1)
                Canvas(
                    modifier = Modifier
                        .size(104.dp)
                        .graphicsLayer {
                            val sx = tileScale.value * (1f + tileSquash.value * 0.07f)
                            val sy = tileScale.value * (1f - tileSquash.value * 0.06f)
                            scaleX = sx
                            scaleY = sy
                            alpha = tileAlpha.value
                        },
                ) {
                    val s = size.minDimension / 32f
                    scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                        // Rounded Lagoon container
                        drawRoundRect(
                            color = tileColor,
                            topLeft = Offset.Zero,
                            size = Size(32f, 32f),
                            cornerRadius = CornerRadius(8.6f, 8.6f),
                        )

                        // White Care Pocket folder
                        if (pocketAlpha.value > 0.01f) {
                            translate(top = pocketOffsetY.value) {
                                val pocket = Path().apply {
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
                                drawPath(pocket, color = pocketWhite.copy(alpha = pocketAlpha.value))
                            }
                        }

                        // Coral Heart mark
                        val hScale = heartScale.value
                        if (hScale > 0.08f) {
                            scale(scaleX = hScale, scaleY = hScale, pivot = Offset(16f, 17.2f)) {
                                val heart = Path().apply {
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
                                drawPath(heart, color = coralColor)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "VaultMed",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 30.sp,
                    letterSpacing = (-0.6).sp,
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    translationY = wordmarkY.value
                },
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Your family's health, always close.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = taglineAlpha.value
                    translationY = wordmarkY.value * 0.6f
                },
            )
        }
    }
}
