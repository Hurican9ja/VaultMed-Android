package app.vaultmed.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.DoctorQuestion
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.LabTrendSeries
import app.vaultmed.android.data.MedicineDto
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.data.docTypeLabel
import app.vaultmed.android.data.formatPrettyDate
import app.vaultmed.android.ui.components.AnimatedTrendChart
import app.vaultmed.android.ui.components.StatusKind
import app.vaultmed.android.ui.components.StatusPill
import app.vaultmed.android.ui.components.VaultCard
import app.vaultmed.android.ui.components.VaultIconSize
import app.vaultmed.android.ui.components.VaultIconTile
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import app.vaultmed.android.ui.theme.categoryColors
import java.util.Calendar

private enum class SummaryTab(val label: String) {
    OVERVIEW("Overview"),
    VISUALS("Visuals"),
    MEDS("Meds"),
    DOCS("Docs"),
}

private enum class TrendRange(val label: String, val monthsBack: Int?) {
    M6("6M", 6),
    Y1("1Y", 12),
    ALL("All", null),
}

/**
 * WhatsApp "Contact Info"-style 4-tab Health Summary & Visuals sheet for any Chat thread.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatSummarySheet(
    title: String,
    member: MemberDto?,
    docs: List<DocumentDto>,
    medicines: List<MedicineDto>,
    labTrends: List<LabTrendSeries>,
    pinnedCount: Int,
    questions: List<DoctorQuestion>,
    onAddQuestion: (String) -> Unit,
    onToggleQuestion: (String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onOpenDoc: (DocumentDto) -> Unit,
    onOpenDoctorCard: (MemberDto) -> Unit,
    onDismiss: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by rememberSaveable { mutableStateOf(SummaryTab.OVERVIEW) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = VaultSpace.Lg, vertical = VaultSpace.Xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Health Summary & Visuals",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            // 4-tab bar with crisp bottom active underline
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = VaultSpace.Md),
            ) {
                SummaryTab.entries.forEach { entry ->
                    val active = entry == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                            .clickable { tab = entry }
                            .padding(top = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(VaultRadius.Pill))
                                .background(if (active) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent),
                        )
                    }
                }
            }
            HorizontalDivider(color = vm.border)

            // Tab Content
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                label = "summaryTab",
                modifier = Modifier.weight(1f),
            ) { activeTab ->
                when (activeTab) {
                    SummaryTab.OVERVIEW -> SummaryOverviewTab(
                        member = member,
                        docs = docs,
                        medicines = medicines,
                        pinnedCount = pinnedCount,
                        questions = questions,
                        onAddQuestion = onAddQuestion,
                        onToggleQuestion = onToggleQuestion,
                        onDeleteQuestion = onDeleteQuestion,
                        onOpenDoctorCard = { m ->
                            onDismiss()
                            onOpenDoctorCard(m)
                        },
                    )
                    SummaryTab.VISUALS -> SummaryVisualsTab(
                        docs = docs,
                        labTrends = labTrends,
                    )
                    SummaryTab.MEDS -> SummaryMedsTab(medicines = medicines)
                    SummaryTab.DOCS -> SummaryDocsTab(
                        docs = docs,
                        onOpenDoc = { d ->
                            onDismiss()
                            onOpenDoc(d)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryOverviewTab(
    member: MemberDto?,
    docs: List<DocumentDto>,
    medicines: List<MedicineDto>,
    pinnedCount: Int,
    questions: List<DoctorQuestion>,
    onAddQuestion: (String) -> Unit,
    onToggleQuestion: (String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onOpenDoctorCard: (MemberDto) -> Unit,
) {
    val vm = LocalVaultMedColors.current
    var newQ by rememberSaveable { mutableStateOf("") }
    val activeMedsCount = remember(medicines) { medicines.count { it.active } }

    val watchHighlights = remember(docs) {
        buildList {
            docs.forEach { d ->
                d.labValues.forEach { l ->
                    val fl = l.flag?.lowercase()
                    if (fl == "high" || fl == "low") {
                        add("${l.test}: ${l.value}${l.unit.orEmpty()} (${fl.uppercase()}) · ${formatPrettyDate(d.effectiveDate)}")
                    }
                }
            }
            val nextFollowUp = docs
                .mapNotNull { d -> d.followUpDate?.takeIf { it.isNotBlank() }?.let { it to d } }
                .minByOrNull { it.first }
            if (nextFollowUp != null) {
                add("Next follow-up: ${formatPrettyDate(nextFollowUp.first)}")
            }
        }.take(4)
    }

    LazyColumn(
        contentPadding = PaddingValues(VaultSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(VaultSpace.Md),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            ) {
                SummaryStatBox(value = docs.size.toString(), label = "Reports", modifier = Modifier.weight(1f))
                SummaryStatBox(value = activeMedsCount.toString(), label = "Active Meds", modifier = Modifier.weight(1f))
                SummaryStatBox(value = pinnedCount.toString(), label = "Pinned", modifier = Modifier.weight(1f))
            }
        }

        // Watch Highlights
        item {
            VaultCard(
                containerColor = if (watchHighlights.isNotEmpty()) vm.watchBg else vm.normalBg,
                borderColor = (if (watchHighlights.isNotEmpty()) vm.watchFg else vm.normalFg).copy(alpha = 0.25f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                ) {
                    Icon(
                        if (watchHighlights.isNotEmpty()) Icons.Outlined.WarningAmber else Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = if (watchHighlights.isNotEmpty()) vm.watchFg else vm.normalFg,
                        modifier = Modifier.size(VaultIconSize.Badge),
                    )
                    Text(
                        text = if (watchHighlights.isNotEmpty()) "Watch Highlights" else "All Clear",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (watchHighlights.isNotEmpty()) vm.watchFg else vm.normalFg,
                    )
                }
                if (watchHighlights.isEmpty()) {
                    Text(
                        text = "No flagged lab values or upcoming follow-ups recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    watchHighlights.forEach { h ->
                        Text(
                            text = "• $h",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Questions for the Doctor checklist (saved locally!)
        item {
            VaultCard {
                Text(
                    text = "Questions for the Doctor",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (questions.isEmpty()) {
                    Text(
                        text = "Jot down questions as you think of them so nothing gets forgotten in the clinic.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    questions.forEach { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VaultRadius.Control))
                                .clickable { onToggleQuestion(q.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                        ) {
                            Icon(
                                imageVector = if (q.done) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (q.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = q.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (q.done) TextDecoration.LineThrough else TextDecoration.None,
                                ),
                                color = if (q.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onDeleteQuestion(q.id) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete question",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                ) {
                    OutlinedTextField(
                        value = newQ,
                        onValueChange = { newQ = it },
                        placeholder = { Text("Add a question…") },
                        singleLine = true,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(VaultRadius.Control),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(VaultRadius.Control))
                            .clickable(enabled = newQ.trim().isNotEmpty()) {
                                onAddQuestion(newQ.trim())
                                newQ = ""
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add question", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }

        if (member != null) {
            item {
                Button(
                    onClick = { onOpenDoctorCard(member) },
                    shape = RoundedCornerShape(VaultRadius.Control),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Outlined.MedicalInformation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(VaultSpace.Sm))
                    Text("Open Doctor Card", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(VaultSpace.Xs))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SummaryStatBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    Surface(
        shape = RoundedCornerShape(VaultRadius.Card),
        color = vm.subtle,
        modifier = modifier.border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Card)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SummaryVisualsTab(
    docs: List<DocumentDto>,
    labTrends: List<LabTrendSeries>,
) {
    val vm = LocalVaultMedColors.current
    var range by rememberSaveable { mutableStateOf(TrendRange.Y1) }
    val primaryTrend = labTrends.firstOrNull { it.points.size >= 2 } ?: labTrends.firstOrNull()

    val categoryCounts = remember(docs) {
        docs.groupingBy { it.docType }.eachCount().entries.sortedByDescending { it.value }
    }
    val maxCatCount = categoryCounts.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1

    val monthFreq = remember(docs) {
        val cal = Calendar.getInstance()
        val keys = (5 downTo 0).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.MONTH, -offset)
            val key = "%04d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
            val short = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")[c.get(Calendar.MONTH)]
            key to short
        }
        val counts = docs.groupingBy { it.effectiveDate.take(7) }.eachCount()
        keys.map { (k, label) -> label to (counts[k] ?: 0) }
    }
    val maxMonth = monthFreq.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    LazyColumn(
        contentPadding = PaddingValues(VaultSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(VaultSpace.Md),
    ) {
        // Primary Lab Trend with 6M / 1Y / All toggle
        if (primaryTrend != null) {
            item {
                val filteredPts = remember(primaryTrend, range) {
                    val months = range.monthsBack ?: return@remember primaryTrend.points
                    val cutoff = Calendar.getInstance().apply { add(Calendar.MONTH, -months) }
                    val cutoffIso = "%04d-%02d-%02d".format(
                        cutoff.get(Calendar.YEAR),
                        cutoff.get(Calendar.MONTH) + 1,
                        cutoff.get(Calendar.DAY_OF_MONTH),
                    )
                    primaryTrend.points.filter { it.date >= cutoffIso }.ifEmpty { primaryTrend.points }
                }
                VaultCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = primaryTrend.testLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${filteredPts.last().rawValue}${primaryTrend.unit?.let { " $it" } ?: ""}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TrendRange.entries.forEach { r ->
                                val active = r == range
                                Surface(
                                    shape = RoundedCornerShape(VaultRadius.Pill),
                                    color = if (active) MaterialTheme.colorScheme.primary else vm.subtle,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(VaultRadius.Pill))
                                        .clickable { range = r },
                                ) {
                                    Text(
                                        text = r.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                    val low = primaryTrend.normalLow ?: (filteredPts.minOf { it.numericValue } * 0.9f)
                    val high = primaryTrend.normalHigh ?: (filteredPts.maxOf { it.numericValue } * 1.1f)
                    AnimatedTrendChart(
                        values = filteredPts.map { it.numericValue },
                        normalLow = low,
                        normalHigh = high,
                        dates = filteredPts.map { it.date },
                        unit = primaryTrend.unit,
                    )
                }
            }
        }

        // Category breakdown bars
        item {
            VaultCard {
                Text("Records Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (categoryCounts.isEmpty()) {
                    Text(
                        "No records to chart yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    categoryCounts.forEach { (type, count) ->
                        val (fg, bg) = categoryColors(type, vm.isDark)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                        ) {
                            Text(
                                text = docTypeLabel(type),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(86.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(VaultRadius.Pill))
                                    .background(bg),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((count.toFloat() / maxCatCount).coerceIn(0.08f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(VaultRadius.Pill))
                                        .background(fg),
                                )
                            }
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(24.dp),
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                }
            }
        }

        // 6-Month Visit Activity Frequency
        item {
            VaultCard {
                Text("Activity (Last 6 Months)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().height(84.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    monthFreq.forEach { (label, count) ->
                        val frac = if (count == 0) 0.08f else (count.toFloat() / maxMonth).coerceIn(0.16f, 1f)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            if (count > 0) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.7f)
                                    .height((50 * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                    .background(
                                        if (count > 0) MaterialTheme.colorScheme.primary else vm.subtle,
                                    ),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryMedsTab(medicines: List<MedicineDto>) {
    val vm = LocalVaultMedColors.current
    val sorted = remember(medicines) { medicines.sortedByDescending { it.active } }
    LazyColumn(
        contentPadding = PaddingValues(VaultSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
    ) {
        if (sorted.isEmpty()) {
            item {
                VaultCard {
                    Text(
                        text = "No medicines logged for this chat yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(sorted, key = { it.id }) { med ->
                VaultCard(contentPadding = VaultSpace.Md) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                    ) {
                        VaultIconTile(
                            icon = Icons.Outlined.Medication,
                            tint = if (med.active) vm.normalFg else MaterialTheme.colorScheme.onSurfaceVariant,
                            containerColor = if (med.active) vm.normalBg else vm.subtle,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = listOfNotNull(med.brandName, med.strength?.takeIf { it.isNotBlank() }).joinToString(" "),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            med.genericSalt?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StatusPill(
                            label = if (med.active) "Active" else "Stopped",
                            kind = if (med.active) StatusKind.NORMAL else StatusKind.WATCH,
                        )
                    }
                    if (med.timing.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            med.timing.forEach { slot ->
                                Surface(
                                    shape = RoundedCornerShape(VaultRadius.Pill),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = slot.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryDocsTab(
    docs: List<DocumentDto>,
    onOpenDoc: (DocumentDto) -> Unit,
) {
    val vm = LocalVaultMedColors.current
    if (docs.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(VaultSpace.Xl), contentAlignment = Alignment.Center) {
            Text(
                text = "No documents in this chat yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(VaultSpace.Lg),
        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
        verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
    ) {
        items(docs, key = { it.id }) { doc ->
            val (fg, bg) = categoryColors(doc.docType, vm.isDark)
            Surface(
                shape = RoundedCornerShape(VaultRadius.Card),
                color = vm.subtle,
                modifier = Modifier
                    .aspectRatio(1f)
                    .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Card))
                    .clip(RoundedCornerShape(VaultRadius.Card))
                    .clickable { onOpenDoc(doc) },
            ) {
                Column(
                    modifier = Modifier.padding(VaultSpace.Sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    VaultIconTile(
                        icon = Icons.Outlined.Description,
                        tint = fg,
                        containerColor = bg,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = doc.displayTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
