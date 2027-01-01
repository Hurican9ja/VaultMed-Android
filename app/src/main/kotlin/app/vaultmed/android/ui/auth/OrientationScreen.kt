package app.vaultmed.android.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.vaultmed.android.ui.components.CarePocketHeartMark
import app.vaultmed.android.ui.components.PerfTier
import app.vaultmed.android.ui.components.VaultHaptics
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.components.prefersReducedMotion
import app.vaultmed.android.ui.components.rememberPerfTier
import app.vaultmed.android.ui.components.vaultTactilePress
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private val CinemaEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private data class OnboardingStorySlide(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
)

private val STORY_SLIDES = listOf(
    OnboardingStorySlide(
        eyebrow = "FAMILY VAULT",
        title = "Every record.\nAlways close.",
        subtitle = "Lab tests, prescriptions, scans, and bills — neatly kept for every family member, even offline.",
    ),
    OnboardingStorySlide(
        eyebrow = "INSTANT CAPTURE",
        title = "Snap a page.\nWatch it organize.",
        subtitle = "Point your camera or share from WhatsApp. AI reads dates, doctors, medicines, and lab values.",
    ),
    OnboardingStorySlide(
        eyebrow = "TRY IT BELOW",
        title = "Private by default.\nShared your way.",
        subtitle = "Tap a mode above to see who can view a report — change it anytime in one tap.",
    ),
    OnboardingStorySlide(
        eyebrow = "CLINIC READY",
        title = "Walk into every\nvisit prepared.",
        subtitle = "Open a crisp Doctor Card, track lab trends over time, and stay on top of daily medicines.",
    ),
)

/**
 * Unified Apple-inspired onboarding & optional fresh-install intro cinema.
 *
 * When [playFreshIntro] is true, the intro animation + studio F-Major jingle play on the
 * EXACT same ambient atmospheric surface and seamlessly morph straight into Slide 1
 * — ZERO fade-to-black cuts, ZERO blank voids, ZERO duplicated app icons.
 */
@Composable
fun OrientationScreen(
    replayMode: Boolean = false,
    playFreshIntro: Boolean = false,
    onFreshIntroDone: () -> Unit = {},
    onCreateAccount: () -> Unit,
    onSignIn: () -> Unit,
    onSkip: () -> Unit = onSignIn,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val vm = LocalVaultMedColors.current
    val tier = rememberPerfTier()
    val reduced = remember { prefersReducedMotion(context) }
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { STORY_SLIDES.size })
    val isLast = pagerState.currentPage == STORY_SLIDES.lastIndex

    val shouldPlayIntro = remember { playFreshIntro }
    // Unified intro -> onboarding morph state (0 = intro playing, 1 = seamlessly morphed into Slide 1)
    var introDone by remember { mutableStateOf(!shouldPlayIntro) }
    val morphToOnboarding = remember { Animatable(if (shouldPlayIntro) 0f else 1f) }
    val introTileAlpha = remember { Animatable(if (shouldPlayIntro && !reduced) 0f else 1f) }
    val introTileScale = remember { Animatable(if (shouldPlayIntro && !reduced) 0.62f else 1f) }
    val introPocketY = remember { Animatable(if (shouldPlayIntro && !reduced) -22f else 0f) }
    val introPocketAlpha = remember { Animatable(if (shouldPlayIntro && !reduced) 0f else 1f) }
    val introHeartScale = remember { Animatable(if (shouldPlayIntro && !reduced) 0.08f else 1f) }
    val introSquash = remember { Animatable(0f) }
    val introRing1 = remember { Animatable(0f) }
    val introRing2 = remember { Animatable(0f) }
    val introWordAlpha = remember { Animatable(0f) }
    val introWordY = remember { Animatable(18f) }

    fun finishIntroSeamless() {
        if (introDone) return
        introDone = true
        WelcomeJinglePlayer.stop()
        onFreshIntroDone()
        scope.launch {
            morphToOnboarding.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 240f))
        }
    }

    DisposableEffect(Unit) {
        onDispose { WelcomeJinglePlayer.stop() }
    }

    LaunchedEffect(Unit) {
        if (!shouldPlayIntro) return@LaunchedEffect
        launch { WelcomeJinglePlayer.play(context) }
        if (reduced) {
            delay(900L)
            finishIntroSeamless()
            return@LaunchedEffect
        }
        // Beat 1 (0.00s): Lagoon horizon ring blooms & rounded tile rises
        launch { introRing1.animateTo(1f, tween(980, easing = CinemaEase)) }
        launch { introTileAlpha.animateTo(1f, tween(280, easing = CinemaEase)) }
        launch { introTileScale.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 280f)) }

        // Beat 2 (0.55s): White Care Pocket lands with gentle squash (synced to A4 -> C5 tines)
        launch {
            delay(500L)
            launch { introPocketAlpha.animateTo(1f, tween(180, easing = CinemaEase)) }
            launch { introPocketY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 320f)) }
            delay(200L)
            VaultHaptics.tick(view)
            introSquash.animateTo(1f, tween(85, easing = LinearEasing))
            introSquash.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 420f))
        }

        // Beat 3 (1.28s): Coral Heart awakens with warm lub-dub pulse (synced to Fmaj9 bloom)
        launch {
            delay(1_240L)
            launch { introHeartScale.animateTo(1.16f, spring(dampingRatio = 0.52f, stiffness = 340f)) }
            launch { introRing2.animateTo(1f, tween(980, easing = CinemaEase)) }
            delay(220L)
            VaultHaptics.success(view)
            introHeartScale.animateTo(0.95f, tween(120, easing = CinemaEase))
            delay(60L)
            introHeartScale.animateTo(1.07f, tween(110, easing = CinemaEase))
            introHeartScale.animateTo(1.0f, tween(220, easing = CinemaEase))
        }

        // Beat 4 (2.20s): Wordmark rises gracefully
        launch {
            delay(2_160L)
            launch { introWordAlpha.animateTo(1f, tween(340, easing = CinemaEase)) }
            introWordY.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 300f))
        }

        // Beat 5 (2.95s -> 3.65s): Continuous morph straight into Slide 1 (NO fade to black!)
        delay(2_980L)
        launch { introWordAlpha.animateTo(0f, tween(280, easing = CinemaEase)) }
        introDone = true
        onFreshIntroDone()
        morphToOnboarding.animateTo(1f, tween(620, easing = CinemaEase))
    }

    // Smooth atmospheric accent tint shifts across the 4 story slides
    val slideAccent by animateColorAsState(
        targetValue = when (pagerState.currentPage) {
            0 -> MaterialTheme.colorScheme.primary
            1 -> if (vm.isDark) Color(0xFF38BDF8) else Color(0xFF0E7490)
            2 -> vm.normalFg
            else -> if (vm.isDark) Color(0xFFFF8A7A) else vm.coralAccent
        },
        animationSpec = tween(420, easing = CinemaEase),
        label = "ambientAccent",
    )
    val coralColor = vm.coralAccent
    val lagoonColor = vm.iconLagoon

    // Subtle slow ambient breathing glow (disabled on LITE tier)
    val infiniteTransition = rememberInfiniteTransition(label = "ambientBreath")
    val breath by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(4200, easing = CinemaEase), RepeatMode.Reverse),
        label = "breathScale",
    )
    val activeBreath = if (tier == PerfTier.FULL && !reduced) breath else 1f

    val m = morphToOnboarding.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // 1. CONTINUOUS ATMOSPHERIC MESH GLOW (eliminates flat black dead void!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Primary upper ambient dome centered behind the hero stage
            val primaryCenter = Offset(
                x = w * (0.5f + (pagerState.currentPage - 1.5f) * 0.06f),
                y = lerp(h * 0.45f, h * 0.28f, m),
            )
            val primaryRadius = w * (0.98f * activeBreath)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        slideAccent.copy(alpha = if (vm.isDark) 0.28f else 0.16f),
                        slideAccent.copy(alpha = if (vm.isDark) 0.09f else 0.05f),
                        Color.Transparent,
                    ),
                    center = primaryCenter,
                    radius = primaryRadius,
                ),
                radius = primaryRadius,
                center = primaryCenter,
            )

            // Secondary warm Care Pocket Coral counter-glow for emotional human warmth
            val coralCenter = Offset(x = w * 0.82f, y = lerp(h * 0.52f, h * 0.40f, m))
            val coralRadius = w * 0.62f * activeBreath
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coralColor.copy(alpha = if (vm.isDark) 0.14f else 0.09f),
                        Color.Transparent,
                    ),
                    center = coralCenter,
                    radius = coralRadius,
                ),
                radius = coralRadius,
                center = coralCenter,
            )

            // Subtle concentric hairline arcs for Apple Health spatial depth
            val arcAlpha = if (vm.isDark) 0.07f else 0.09f
            drawCircle(
                color = slideAccent.copy(alpha = arcAlpha),
                radius = w * 0.42f * activeBreath,
                center = primaryCenter,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = slideAccent.copy(alpha = arcAlpha * 0.6f),
                radius = w * 0.64f * activeBreath,
                center = primaryCenter,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // 2. FRESH-INSTALL INTRO OVERLAY (seamlessly lifts & dissolves into Slide 1!)
        if (m < 0.999f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = (1f - m * 1.15f).coerceIn(0f, 1f) }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { finishIntroSeamless() },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val maxR = size.minDimension / 2f
                            val r1 = introRing1.value
                            if (r1 in 0.01f..0.99f) {
                                drawCircle(
                                    color = lagoonColor.copy(alpha = (1f - r1) * 0.34f),
                                    radius = maxR * (0.44f + r1 * 0.56f),
                                    center = c,
                                    style = Stroke(width = (3.dp.toPx() * (1f - r1)).coerceAtLeast(0.5f)),
                                )
                            }
                            val r2 = introRing2.value
                            if (r2 in 0.01f..0.99f) {
                                drawCircle(
                                    color = coralColor.copy(alpha = (1f - r2) * 0.36f),
                                    radius = maxR * (0.42f + r2 * 0.58f),
                                    center = c,
                                    style = Stroke(width = (3.5.dp.toPx() * (1f - r2)).coerceAtLeast(0.5f)),
                                )
                            }
                        }

                        // Option B Lagoon Shield + Coral Cross lifting seamlessly upward into Slide 1
                        Canvas(
                            modifier = Modifier
                                .size(108.dp)
                                .graphicsLayer {
                                    val sx = introTileScale.value * (1f + introSquash.value * 0.08f) * lerp(1f, 0.78f, m)
                                    val sy = introTileScale.value * (1f - introSquash.value * 0.07f) * lerp(1f, 0.78f, m)
                                    scaleX = sx
                                    scaleY = sy
                                    translationY = lerp(0f, -150f, m)
                                    alpha = introTileAlpha.value
                                },
                        ) {
                            val s = size.minDimension / 108f
                            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                                drawRoundRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color(0xFF1791A4), Color(0xFF0C6170)),
                                        start = Offset.Zero,
                                        end = Offset(108f, 108f),
                                    ),
                                    topLeft = Offset.Zero,
                                    size = Size(108f, 108f),
                                    cornerRadius = CornerRadius(29f, 29f),
                                )
                                scale(scaleX = 1.15f, scaleY = 1.15f, pivot = Offset(54f, 53.5f)) {
                                    if (introPocketAlpha.value > 0.01f) {
                                        translate(top = introPocketY.value * 2.2f) {
                                            drawPath(
                                                path = carePocketPath(),
                                                color = Color.White.copy(alpha = introPocketAlpha.value),
                                            )
                                        }
                                    }
                                    val hs = introHeartScale.value
                                    if (hs > 0.08f) {
                                        translate(top = -1f) {
                                            scale(scaleX = hs, scaleY = hs, pivot = Offset(54f, 54f)) {
                                                drawPath(path = careHeartPath(), color = Color(0xFFF06B60))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "VaultMed",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 32.sp,
                            letterSpacing = (-0.8).sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.graphicsLayer {
                            alpha = introWordAlpha.value * (1f - m * 1.4f).coerceIn(0f, 1f)
                            translationY = introWordY.value - m * 24f
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Family health, thoughtfully kept.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer {
                            alpha = introWordAlpha.value * (1f - m * 1.4f).coerceIn(0f, 1f)
                            translationY = introWordY.value * 0.6f - m * 18f
                        },
                    )
                }
            }
        }

        // 3. MAIN INTERACTIVE ONBOARDING STAGE (springs in smoothly as intro morphs!)
        if (m > 0.01f) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .graphicsLayer {
                        alpha = m.coerceIn(0f, 1f)
                        translationY = (1f - m) * 52f
                    },
            ) {
                // Top Story Progress Bars + Minimal Chrome
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VaultSpace.Lg)
                        .padding(top = VaultSpace.Md),
                    verticalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        repeat(STORY_SLIDES.size) { idx ->
                            val fill by animateFloatAsState(
                                targetValue = when {
                                    idx < pagerState.currentPage -> 1f
                                    idx == pagerState.currentPage -> 1f
                                    else -> 0f
                                },
                                animationSpec = tween(if (reduced) 0 else 280, easing = CinemaEase),
                                label = "storySeg_$idx",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(VaultRadius.Pill))
                                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fill)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(VaultRadius.Pill))
                                        .background(if (idx <= pagerState.currentPage) slideAccent else Color.Transparent),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CarePocketHeartMark(
                                modifier = Modifier.size(26.dp),
                                interactive = true,
                            )
                            Text(
                                text = "VaultMed",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(VaultRadius.Pill),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (vm.isDark) 0.72f else 0.85f),
                            modifier = Modifier
                                .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Pill))
                                .clip(RoundedCornerShape(VaultRadius.Pill))
                                .clickable(onClick = onSkip),
                        ) {
                            Text(
                                text = if (replayMode) "Close" else "Skip",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Rich Interactive Visual Stage Pager (top 60% full of depth & craft!)
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { page ->
                    val slide = STORY_SLIDES[page]
                    val pageOffset = (
                        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = VaultSpace.Lg)
                            .graphicsLayer {
                                if (tier == PerfTier.FULL && !reduced) {
                                    val s = lerp(1f, 0.93f, pageOffset)
                                    scaleX = s
                                    scaleY = s
                                    alpha = lerp(1f, 0.45f, pageOffset)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Tall, rich product stage (NO empty top black void!)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (page) {
                                0 -> FamilyPocketStage(active = pagerState.currentPage == 0, reduced = reduced)
                                1 -> AiScanStage(active = pagerState.currentPage == 1, reduced = reduced)
                                2 -> InteractivePrivacyStage(reduced = reduced)
                                else -> DoctorVisitStage(active = pagerState.currentPage == 3, reduced = reduced)
                            }
                        }

                        // Sharp Apple-style editorial copy
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = VaultSpace.Xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(VaultRadius.Pill),
                                color = slideAccent.copy(alpha = if (vm.isDark) 0.16f else 0.12f),
                            ) {
                                Text(
                                    text = slide.eyebrow,
                                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = slideAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 30.sp,
                                    lineHeight = 35.sp,
                                    letterSpacing = (-0.7).sp,
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = VaultSpace.Sm),
                            )
                        }
                    }
                }

                // Bottom Tactile Action Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VaultSpace.Lg)
                        .padding(bottom = VaultSpace.Lg),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val primaryInteraction = remember { MutableInteractionSource() }
                    if (isLast) {
                        Button(
                            onClick = {
                                VaultHaptics.success(view)
                                if (replayMode) onSkip() else onCreateAccount()
                            },
                            interactionSource = primaryInteraction,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .vaultTactilePress(primaryInteraction, 0.97f),
                        ) {
                            Text(
                                if (replayMode) "Done" else "Get Started",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (!replayMode) {
                            val secInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = {
                                    VaultHaptics.tick(view)
                                    onSignIn()
                                },
                                interactionSource = secInteraction,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .vaultTactilePress(secInteraction, 0.97f),
                            ) {
                                Text("I already have an account", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                VaultHaptics.tick(view)
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            },
                            interactionSource = primaryInteraction,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .vaultTactilePress(primaryInteraction, 0.97f),
                        ) {
                            Text(
                                "Continue",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(VaultSpace.Sm))
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// STAGE 1: Layered Fan of Real Family Health Records + Breathing Avatars
// ═════════════════════════════════════════════════════════════════════════════
@Composable
private fun FamilyPocketStage(active: Boolean, reduced: Boolean) {
    val vm = LocalVaultMedColors.current
    val enter = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(active) {
        if (active && !reduced) {
            enter.snapTo(0f)
            enter.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 240f))
        } else if (reduced) {
            enter.snapTo(1f)
        }
    }
    val p = enter.value

    Box(modifier = Modifier.fillMaxWidth().height(290.dp), contentAlignment = Alignment.Center) {
        // Back left angled card — Lab Panel
        StageRecordCard(
            icon = Icons.Outlined.Biotech,
            iconBg = MaterialTheme.colorScheme.primaryContainer,
            iconFg = MaterialTheme.colorScheme.primary,
            tag = "Lab Test",
            title = "HbA1c · 5.6%",
            meta = "In Range · 12 Jan",
            accent = vm.normalFg,
            modifier = Modifier
                .width(235.dp)
                .graphicsLayer {
                    rotationZ = lerp(-2f, -9f, p)
                    translationX = lerp(0f, -86f, p)
                    translationY = lerp(40f, -38f, p)
                    alpha = lerp(0f, 0.88f, p)
                },
        )
        // Back right angled card — Prescription
        StageRecordCard(
            icon = Icons.Outlined.Medication,
            iconBg = vm.normalBg,
            iconFg = vm.normalFg,
            tag = "Prescription",
            title = "Morning Rx",
            meta = "2 medicines · Active",
            accent = vm.normalFg,
            modifier = Modifier
                .width(235.dp)
                .graphicsLayer {
                    rotationZ = lerp(2f, 8.5f, p)
                    translationX = lerp(0f, 86f, p)
                    translationY = lerp(40f, 44f, p)
                    alpha = lerp(0f, 0.90f, p)
                },
        )
        // Front hero card — Family Pocket Snapshot
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (vm.isDark) 18.dp else 14.dp,
            modifier = Modifier
                .width(268.dp)
                .border(1.dp, if (vm.isDark) vm.borderStrong else vm.border, RoundedCornerShape(24.dp))
                .graphicsLayer {
                    val s = lerp(0.88f, 1f, p)
                    scaleX = s
                    scaleY = s
                    translationY = lerp(30f, -4f, p)
                },
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CarePocketHeartMark(
                        modifier = Modifier.size(34.dp),
                        playEntrance = true,
                        interactive = true,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Family Vault", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Synced & ready offline", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("DS" to MaterialTheme.colorScheme.primaryContainer, "KS" to vm.normalBg, "BS" to vm.watchBg).forEach { (init, bg) ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(init, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = vm.subtle) {
                        Text(
                            "24 records",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// STAGE 2: Live Camera Scan Beam Sweeping Across Paper Report -> Popping Chips
// ═════════════════════════════════════════════════════════════════════════════
@Composable
private fun AiScanStage(active: Boolean, reduced: Boolean) {
    val vm = LocalVaultMedColors.current
    var scanRun by remember { mutableIntStateOf(0) }
    val scanY = remember { Animatable(0f) }

    LaunchedEffect(active, scanRun) {
        if (!active) return@LaunchedEffect
        if (reduced) {
            scanY.snapTo(1f)
            return@LaunchedEffect
        }
        while (active) {
            scanY.snapTo(0f)
            scanY.animateTo(1f, tween(1800, easing = CinemaEase))
            delay(1500L)
        }
    }

    val progress = scanY.value
    val accent = if (vm.isDark) Color(0xFF38BDF8) else Color(0xFF0E7490)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { scanRun++ },
    ) {
        Box(
            modifier = Modifier
                .width(268.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, vm.borderStrong, RoundedCornerShape(24.dp)),
        ) {
            // Mock clean paper medical report lines
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.DocumentScanner, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text("PATHOLOGY REPORT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                    }
                    Text("12 Jan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                ScanFieldRow("Doctor", "Dr. A. Mehta", revealed = progress > 0.22f, accent = accent)
                ScanFieldRow("Vitamin D", "38 ng/mL · Normal", revealed = progress > 0.48f, accent = vm.normalFg)
                ScanFieldRow("HbA1c", "5.6% · Optimal", revealed = progress > 0.72f, accent = MaterialTheme.colorScheme.primary)
            }

            // Sweeping glowing scan line
            if (!reduced && progress in 0.01f..0.99f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val y = size.height * progress
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, accent.copy(alpha = 0.22f), accent.copy(alpha = 0.78f)),
                            startY = (y - 36.dp.toPx()).coerceAtLeast(0f),
                            endY = y,
                        ),
                        topLeft = Offset(0f, (y - 36.dp.toPx()).coerceAtLeast(0f)),
                        size = Size(size.width, 36.dp.toPx()),
                    )
                    drawLine(
                        color = accent,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }
        }

        // Extracted pill chips popping below
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExtractedChip("Auto-filed", progress > 0.45f, accent)
            ExtractedChip("Dates read", progress > 0.65f, vm.normalFg)
            ExtractedChip("Labs parsed", progress > 0.85f, MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ScanFieldRow(label: String, value: String, revealed: Boolean, accent: Color) {
    val vm = LocalVaultMedColors.current
    val alpha by animateFloatAsState(if (revealed) 1f else 0.25f, tween(220), label = "scanRow")
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (revealed) accent.copy(alpha = if (vm.isDark) 0.14f else 0.09f) else vm.subtle,
        modifier = Modifier.fillMaxWidth().graphicsLayer { this.alpha = alpha },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ExtractedChip(label: String, shown: Boolean, color: Color) {
    val vm = LocalVaultMedColors.current
    val s by animateFloatAsState(if (shown) 1f else 0.86f, spring(dampingRatio = 0.68f, stiffness = 400f), label = "chipS")
    val a by animateFloatAsState(if (shown) 1f else 0.25f, tween(200), label = "chipA")
    Surface(
        shape = RoundedCornerShape(VaultRadius.Pill),
        color = if (shown) color.copy(alpha = if (vm.isDark) 0.18f else 0.12f) else vm.subtle,
        modifier = Modifier.graphicsLayer { scaleX = s; scaleY = s; alpha = a },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (shown) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = if (shown) color else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// STAGE 3: Interactive "Try Before You Sign" 3-Mode Privacy Control
// ═════════════════════════════════════════════════════════════════════════════
private data class PrivacyModeDemo(
    val label: String,
    val icon: ImageVector,
    val audience: String,
    val badge: String,
)

@Composable
private fun InteractivePrivacyStage(reduced: Boolean) {
    val vm = LocalVaultMedColors.current
    val view = LocalView.current
    var selected by remember { mutableIntStateOf(0) }

    val modes = listOf(
        PrivacyModeDemo("Everyone", Icons.Outlined.Public, "Visible to all 4 family accounts", "Shared with family"),
        PrivacyModeDemo("My Circle", Icons.Outlined.People, "Only Mom & Dad can open this", "2 people chosen"),
        PrivacyModeDemo("Only Me", Icons.Outlined.Lock, "Locked strictly to your account", "Private vault"),
    )
    val activeMode = modes[selected]
    val modeColor by animateColorAsState(
        targetValue = when (selected) {
            0 -> MaterialTheme.colorScheme.primary
            1 -> vm.watchFg
            else -> vm.normalFg
        },
        animationSpec = tween(220),
        label = "privacyTint",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Live reacting sample medical record card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (vm.isDark) 16.dp else 10.dp,
            modifier = Modifier
                .width(276.dp)
                .border(1.dp, modeColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(modeColor.copy(alpha = if (vm.isDark) 0.18f else 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedContent(
                                targetState = activeMode.icon,
                                transitionSpec = {
                                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f)) togetherWith fadeOut(tween(100))
                                },
                                label = "privIcon",
                            ) { ic ->
                                Icon(ic, contentDescription = null, tint = modeColor, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column {
                            Text("Blood Panel · 2027", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Sample report", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                AnimatedContent(
                    targetState = activeMode,
                    transitionSpec = { fadeIn(tween(if (reduced) 0 else 160)) togetherWith fadeOut(tween(100)) },
                    label = "privCaption",
                ) { demo ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = modeColor.copy(alpha = if (vm.isDark) 0.16f else 0.10f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(demo.audience, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = modeColor)
                        }
                    }
                }
            }
        }

        // Tactile interactive selector pills (real tap-to-try!)
        Row(
            modifier = Modifier
                .width(288.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(vm.subtle)
                .border(1.dp, vm.border, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            modes.forEachIndexed { idx, mode ->
                val isSel = selected == idx
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .vaultTactilePress(interaction, 0.94f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) {
                            if (!isSel) VaultHaptics.tick(view)
                            selected = idx
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) modeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// STAGE 4: Doctor Card + Animated Lab Trend Sparkline + Reminder Pill
// ═════════════════════════════════════════════════════════════════════════════
@Composable
private fun DoctorVisitStage(active: Boolean, reduced: Boolean) {
    val vm = LocalVaultMedColors.current
    val draw = remember { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(active) {
        if (active && !reduced) {
            draw.snapTo(0f)
            draw.animateTo(1f, tween(900, easing = CinemaEase))
        } else if (reduced) {
            draw.snapTo(1f)
        }
    }

    val lineColor = vm.normalFg
    val coralColor = vm.coralAccent

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (vm.isDark) 18.dp else 12.dp,
            modifier = Modifier
                .width(276.dp)
                .border(1.dp, if (vm.isDark) vm.borderStrong else vm.border, RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Doctor Card", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("HbA1c Trend · 6 months", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = vm.normalBg) {
                        Text(
                            "5.6%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = vm.normalFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                // Live animated smooth trend sparkline
                Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                    val pts = listOf(0.82f, 0.70f, 0.56f, 0.42f, 0.30f, 0.22f)
                    val stepX = size.width / (pts.size - 1)
                    val full = Path().apply {
                        pts.forEachIndexed { idx, ny ->
                            val x = idx * stepX
                            val y = size.height * ny
                            if (idx == 0) moveTo(x, y) else {
                                val prevX = (idx - 1) * stepX
                                val prevY = size.height * pts[idx - 1]
                                cubicTo(prevX + stepX * 0.5f, prevY, x - stepX * 0.5f, y, x, y)
                            }
                        }
                    }
                    val partial = Path()
                    val pm = PathMeasure()
                    pm.setPath(full, false)
                    pm.getSegment(0f, pm.length * draw.value, partial, true)
                    drawPath(
                        path = partial,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    if (draw.value > 0.92f) {
                        val end = Offset(size.width, size.height * pts.last())
                        drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 9.dp.toPx(), center = end)
                        drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = end)
                    }
                }
            }
        }

        // Two compact bottom context chips (Reminders + Next Visit)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(VaultRadius.Pill),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Pill)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = coralColor, modifier = Modifier.size(15.dp))
                    Text("8:00 AM Meds", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            Surface(
                shape = RoundedCornerShape(VaultRadius.Pill),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Pill)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Text("Visit in 4d", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun StageRecordCard(
    icon: ImageVector,
    iconBg: Color,
    iconFg: Color,
    tag: String,
    title: String,
    meta: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (vm.isDark) 0.92f else 0.98f),
        shadowElevation = if (vm.isDark) 10.dp else 8.dp,
        modifier = modifier.border(1.dp, vm.border, RoundedCornerShape(20.dp)),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(tag, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.SemiBold)
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun carePocketPath(): Path =
    androidx.compose.ui.graphics.vector.PathParser()
        .parsePathString(
            "M54,25C54,25 40.5,29.8 33.5,31.2C31.4,31.6 30,33.4 30,35.5V51.8C30,65.4 39.2,76.4 52.2,81.4C53.4,81.9 54.6,81.9 55.8,81.4C68.8,76.4 78,65.4 78,51.8V35.5C78,33.4 76.6,31.6 74.5,31.2C67.5,29.8 54,25 54,25Z",
        )
        .toPath()

private fun careHeartPath(): Path =
    androidx.compose.ui.graphics.vector.PathParser()
        .parsePathString(
            "M50.5,41.5H57.5C58.6,41.5 59.5,42.4 59.5,43.5V48.5H64.5C65.6,48.5 66.5,49.4 66.5,50.5V57.5C66.5,58.6 65.6,59.5 64.5,59.5H59.5V64.5C59.5,65.6 58.6,66.5 57.5,66.5H50.5C49.4,66.5 48.5,65.6 48.5,64.5V59.5H43.5C42.4,59.5 41.5,58.6 41.5,57.5V50.5C41.5,49.4 42.4,48.5 43.5,48.5H48.5V43.5C48.5,42.4 49.4,41.5 50.5,41.5Z",
        )
        .toPath()
