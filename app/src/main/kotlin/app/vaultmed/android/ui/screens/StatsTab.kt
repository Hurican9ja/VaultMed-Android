package app.vaultmed.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.formatPrettyDate
import app.vaultmed.android.ui.components.AnimatedStatusDonut
import app.vaultmed.android.ui.components.AnimatedTrendChart
import app.vaultmed.android.ui.components.MiniSparkline
import app.vaultmed.android.ui.components.MonthlyUploadsBarChart
import app.vaultmed.android.ui.components.RollingNumberText
import app.vaultmed.android.ui.components.StaggeredEntry
import app.vaultmed.android.ui.components.StatusKind
import app.vaultmed.android.ui.components.StatusPill
import app.vaultmed.android.ui.components.VaultCard
import app.vaultmed.android.ui.components.VaultEmptyState
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSectionHeader
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.main.VaultUiState
import app.vaultmed.android.ui.theme.LocalVaultMedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsTab(
    state: VaultUiState,
    onRefresh: () -> Unit,
    onSelectMember: (String?) -> Unit,
    onOpenDoc: (DocumentDto) -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val filteredDocs = state.snapshot.documents.filter {
        state.selectedMemberId == null || it.memberId == state.selectedMemberId
    }
    val allLabs = filteredDocs.flatMap { it.labValues }
    val normalCount = allLabs.count { it.flag.equals("normal", true) }
    val lowCount = allLabs.count { it.flag.equals("low", true) }
    val highCount = allLabs.count { it.flag.equals("high", true) }
    val flagCount = lowCount + highCount
    val trends = state.labTrends

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val ptrState = rememberPullToRefreshState()
    var refreshingHere by remember { mutableStateOf(false) }
    LaunchedEffect(state.isManualRefreshing) {
        if (!state.isManualRefreshing) refreshingHere = false
    }
    val showSpinner = state.isManualRefreshing && refreshingHere

    PullToRefreshBox(
        isRefreshing = showSpinner,
        onRefresh = {
            refreshingHere = true
            onRefresh()
        },
        state = ptrState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = ptrState,
                isRefreshing = showSpinner,
                containerColor = MaterialTheme.colorScheme.surface,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = (topInset - 12.dp).coerceAtLeast(0.dp)),
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = VaultSpace.Lg,
                end = VaultSpace.Lg,
                top = topInset + VaultSpace.Lg,
                bottom = bottomInset + 108.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Lg),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(VaultSpace.Xs)) {
                    Text("Health Stats", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Trends pulled from your uploaded lab reports.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (state.snapshot.members.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm)) {
                        item {
                            FilterMemberPill("All Family", state.selectedMemberId == null) { onSelectMember(null) }
                        }
                        items(state.snapshot.members, key = { it.id }) { m ->
                            FilterMemberPill(m.fullName, state.selectedMemberId == m.id) { onSelectMember(m.id) }
                        }
                    }
                }
            }

            item {
                StaggeredEntry(index = 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("In Range", normalCount, vm.normalBg, vm.normalFg, Modifier.weight(1f))
                    KpiCard("To Check", flagCount, vm.alertBg, vm.alertFg, Modifier.weight(1f))
                    KpiCard(
                        "Reports",
                        filteredDocs.size,
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.primary,
                        Modifier.weight(1f),
                    )
                }
                }
            }

            item {
                StaggeredEntry(index = 1) {
                VaultCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Lg),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedStatusDonut(
                                normalCount = normalCount,
                                lowCount = lowCount,
                                highCount = highCount,
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = allLabs.size.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "labs",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm), modifier = Modifier.weight(1f)) {
                            Text("Lab Breakdown", style = MaterialTheme.typography.titleMedium)
                            LegendRow("In range", normalCount, vm.normalFg)
                            LegendRow("Low / Watch", lowCount, vm.watchFg)
                            LegendRow("High / Alert", highCount, vm.alertFg)
                        }
                    }
                }
                }
            }

            item {
                VaultCard {
                    Text("Reports by Month", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(VaultSpace.Xs))
                    MonthlyUploadsBarChart(items = state.monthlyUploads)
                }
            }

            // Dual-Report Lab Comparison Diff Card (for multi-point trends!)
            val diffSeries = trends.filter { it.points.size >= 2 }.take(4)
            if (diffSeries.isNotEmpty()) {
                item {
                    VaultCard {
                        Text("Recent Lab Changes", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Comparing the last two readings for each test.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        diffSeries.forEach { series ->
                            val prev = series.points[series.points.lastIndex - 1]
                            val curr = series.points.last()
                            val delta = curr.numericValue - prev.numericValue
                            val deltaText = String.format(java.util.Locale.US, "%+.1f", delta)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(series.testLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${prev.rawValue} → ${curr.rawValue}${series.unit?.let { " $it" } ?: ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                MiniSparkline(
                                    values = series.points.map { it.numericValue },
                                    modifier = Modifier.padding(horizontal = VaultSpace.Sm).size(width = 48.dp, height = 20.dp),
                                )
                                StatusPill(
                                    label = deltaText,
                                    kind = when {
                                        delta == 0f -> StatusKind.NORMAL
                                        curr.flag.equals("high", true) && delta > 0f -> StatusKind.ALERT
                                        else -> StatusKind.WATCH
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (trends.isEmpty()) {
                item {
                    VaultEmptyState(
                        icon = Icons.Outlined.BarChart,
                        title = "No lab trends yet",
                        subtitle = "Scan lab reports with AI Auto-Fill to unlock trend charts with normal range bands.",
                    )
                }
            } else {
                item {
                    VaultSectionHeader(title = "Lab Trends (${trends.size})")
                }
                items(trends, key = { it.testKey }) { series ->
                    val low = series.normalLow ?: (series.points.minOf { it.numericValue } * 0.9f)
                    val high = series.normalHigh ?: (series.points.maxOf { it.numericValue } * 1.1f)
                    val latestDoc = state.snapshot.documents.firstOrNull { it.id == series.latest.docId }

                    VaultCard(onClick = { latestDoc?.let(onOpenDoc) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(series.testLabel, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${series.latest.rawValue}${series.unit?.let { " $it" } ?: ""}",
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                            }
                            when (series.latest.flag?.lowercase()) {
                                "high" -> StatusPill("High", StatusKind.ALERT)
                                "low" -> StatusPill("Low", StatusKind.WATCH)
                                "normal" -> StatusPill("Normal", StatusKind.NORMAL)
                            }
                        }

                        AnimatedTrendChart(
                            values = series.points.map { it.numericValue },
                            normalLow = low,
                            normalHigh = high,
                            dates = series.points.map { it.date },
                            unit = series.unit,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = series.refRangeText?.let { "Normal $it" } ?: "${series.points.size} readings",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatPrettyDate(series.latest.date),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(VaultSpace.Sm)) }
        }
    }
}

@Composable
private fun LegendRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm)) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(count.toString(), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun FilterMemberPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val vm = LocalVaultMedColors.current
    Surface(
        shape = RoundedCornerShape(VaultRadius.Pill),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(VaultRadius.Pill))
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else vm.border, RoundedCornerShape(VaultRadius.Pill))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.padding(horizontal = VaultSpace.Lg), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun KpiCard(label: String, count: Int, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    VaultCard(
        modifier = modifier,
        containerColor = bg,
        borderColor = fg.copy(alpha = 0.2f),
        contentPadding = VaultSpace.Md,
    ) {
        RollingNumberText(value = count, style = MaterialTheme.typography.headlineMedium, color = fg)
        Text(label, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
    }
}
