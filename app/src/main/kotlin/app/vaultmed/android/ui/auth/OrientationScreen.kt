package app.vaultmed.android.ui.auth

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.vaultmed.android.ui.components.BrandMarkMode
import app.vaultmed.android.ui.components.CarePocketHeartMark
import app.vaultmed.android.ui.components.PerfTier
import app.vaultmed.android.ui.components.VaultIconSize
import app.vaultmed.android.ui.components.VaultIconTile
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.components.rememberPerfTier
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class OrientationSlide(
    val title: String,
    val body: String,
)

private val ORIENTATION_SLIDES = listOf(
    OrientationSlide(
        title = "All your family's health, in one calm pocket",
        body = "Keep lab reports, prescriptions, scans, and bills together — ready offline even at the clinic.",
    ),
    OrientationSlide(
        title = "Snap a report. We'll read the details.",
        body = "Scan any paper report or share straight from WhatsApp. AI pulls dates, doctors, medicines, and labs for you.",
    ),
    OrientationSlide(
        title = "You choose who sees each report",
        body = "Share everyday records with Everyone, keep personal ones in My Circle, or lock sensitive files as Only Me.",
    ),
    OrientationSlide(
        title = "Ready for every doctor visit",
        body = "Show a crisp Doctor Card with medicines & conditions, track lab trends over time, and get pill reminders.",
    ),
)

@Composable
fun OrientationScreen(
    replayMode: Boolean = false,
    onCreateAccount: () -> Unit,
    onSignIn: () -> Unit,
    onSkip: () -> Unit = onSignIn,
) {
    val vm = LocalVaultMedColors.current
    val tier = rememberPerfTier()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { ORIENTATION_SLIDES.size })
    val isLast = pagerState.currentPage == ORIENTATION_SLIDES.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = VaultSpace.Lg, vertical = VaultSpace.Lg),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top minimal brand + Skip/Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            ) {
                CarePocketHeartMark(modifier = Modifier.size(28.dp))
                Text(
                    text = "VaultMed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = if (replayMode) "Close" else "Skip",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(VaultRadius.Control))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = VaultSpace.Md, vertical = VaultSpace.Sm),
            )
        }

        // #19 Carousel Depth Pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            val slide = ORIENTATION_SLIDES[page]
            val pageOffset = (
                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                ).absoluteValue.coerceIn(0f, 1f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = VaultSpace.Md)
                    .graphicsLayer {
                        if (tier == PerfTier.FULL) {
                            val s = lerp(1f, 0.94f, pageOffset)
                            scaleX = s
                            scaleY = s
                            alpha = lerp(1f, 0.72f, pageOffset)
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier.height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (page) {
                        0 -> CarePocketHeartMark(
                            modifier = Modifier.size(88.dp),
                            playEntrance = true,
                        )
                        1 -> CarePocketHeartMark(
                            modifier = Modifier.size(88.dp),
                            mode = BrandMarkMode.PocketTuck,
                            tuckTrigger = if (pagerState.currentPage == 1) 1 else 0,
                        )
                        2 -> Column(verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm)) {
                            PrivacyPreviewRow(Icons.Outlined.Public, "Everyone", "All family accounts")
                            PrivacyPreviewRow(Icons.Outlined.People, "My Circle", "Only people you pick")
                            PrivacyPreviewRow(Icons.Outlined.Lock, "Only Me", "Private to you")
                        }
                        else -> Surface(
                            shape = RoundedCornerShape(VaultRadius.Card),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Card)),
                        ) {
                            Row(
                                modifier = Modifier.padding(VaultSpace.Lg),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                            ) {
                                VaultIconTile(
                                    icon = Icons.Outlined.BarChart,
                                    tint = MaterialTheme.colorScheme.primary,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    size = VaultIconSize.Avatar,
                                    iconSize = VaultIconSize.Nav,
                                )
                                Column {
                                    Text("Doctor Card", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Trends · Medicines · Visits",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(VaultSpace.Xl))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(VaultSpace.Md))
                Text(
                    text = slide.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Bottom morphing dots + CTA
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(ORIENTATION_SLIDES.size) { i ->
                    val active = pagerState.currentPage == i
                    val dotW by animateDpAsState(
                        targetValue = if (active) 28.dp else 8.dp,
                        animationSpec = if (tier == PerfTier.LITE) tween(0) else spring(stiffness = 460f, dampingRatio = 0.84f),
                        label = "dotW",
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(dotW)
                            .clip(CircleShape)
                            .background(if (active) MaterialTheme.colorScheme.primary else vm.borderStrong)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(i) }
                            },
                    )
                }
            }

            if (isLast) {
                Column(verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = if (replayMode) onSkip else onCreateAccount,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Text(if (replayMode) "Done" else "Create Account", fontWeight = FontWeight.SemiBold)
                    }
                    if (!replayMode) {
                        OutlinedButton(
                            onClick = onSignIn,
                            shape = RoundedCornerShape(VaultRadius.Control),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("I already have an account", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                Button(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    shape = RoundedCornerShape(VaultRadius.Control),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Next", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(VaultSpace.Sm))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(VaultIconSize.Row))
                }
            }
        }
    }
}

@Composable
private fun PrivacyPreviewRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    val vm = LocalVaultMedColors.current
    Surface(
        shape = RoundedCornerShape(VaultRadius.Control),
        color = vm.subtle,
        modifier = Modifier
            .fillMaxWidth(0.86f)
            .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Control)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = VaultSpace.Md, vertical = VaultSpace.Sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(VaultIconSize.Row))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
