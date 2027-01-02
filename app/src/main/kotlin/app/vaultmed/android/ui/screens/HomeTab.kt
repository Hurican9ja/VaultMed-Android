package app.vaultmed.android.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vaultmed.android.data.DocFilter
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.FrontendMode
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.data.docTypeLabel
import app.vaultmed.android.data.formatPrettyDate
import app.vaultmed.android.ui.components.AnimatedTrendChart
import app.vaultmed.android.ui.components.DocFilterStrip
import app.vaultmed.android.ui.components.PerfTier
import app.vaultmed.android.ui.components.RollingNumberText
import app.vaultmed.android.ui.components.StaggeredEntry
import app.vaultmed.android.ui.components.DocumentRowCard
import app.vaultmed.android.ui.components.StatusKind
import app.vaultmed.android.ui.components.StatusPill
import app.vaultmed.android.ui.components.VaultCard
import app.vaultmed.android.ui.components.VaultConfirmDialog
import app.vaultmed.android.ui.components.VaultEmptyState
import app.vaultmed.android.ui.components.VaultIconSize
import app.vaultmed.android.ui.components.VaultIconTile
import app.vaultmed.android.ui.components.VaultMotionTokens
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSearchBar
import app.vaultmed.android.ui.components.VaultSectionHeader
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.components.prefersReducedMotion
import app.vaultmed.android.ui.components.rememberPerfTier
import app.vaultmed.android.ui.main.VaultUiState
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import app.vaultmed.android.ui.theme.categoryColors
import kotlinx.coroutines.CancellationException
import java.util.Calendar

private data class BentoCategory(
    val filter: DocFilter,
    val typeKey: String,
    val label: String,
    val icon: ImageVector,
)

private val BENTO_CATEGORIES = listOf(
    BentoCategory(DocFilter.LAB, "lab", "Lab Tests", Icons.Outlined.Biotech),
    BentoCategory(DocFilter.PRESCRIPTION, "prescription", "Prescriptions", Icons.Outlined.Medication),
    BentoCategory(DocFilter.DISCHARGE, "discharge", "Discharge", Icons.Outlined.LocalHospital),
    BentoCategory(DocFilter.SCAN, "scan", "Scans", Icons.Outlined.Visibility),
    BentoCategory(DocFilter.BILL, "bill", "Bills", Icons.AutoMirrored.Outlined.ReceiptLong),
    BentoCategory(DocFilter.OTHER, "other", "Other", Icons.Outlined.Description),
)

private val MONTH_NAMES_FULL = listOf(
    "JANUARY", "FEBRUARY", "MARCH", "APRIL", "MAY", "JUNE",
    "JULY", "AUGUST", "SEPTEMBER", "OCTOBER", "NOVEMBER", "DECEMBER",
)

private val MONTH_NAMES_SHORT = listOf(
    "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
    "JUL", "AUG", "SEP", "OCT", "NOV", "DEC",
)

private fun monthHeaderLabel(isoDate: String): String {
    val parts = isoDate.trim().take(10).split("-")
    if (parts.size < 2) return "UNDATED"
    val m = parts[1].toIntOrNull() ?: return "UNDATED"
    val name = MONTH_NAMES_FULL.getOrNull(m - 1) ?: return "UNDATED"
    return "$name ${parts[0]}"
}

private fun monthDayShort(isoDate: String): Pair<String, String> {
    val parts = isoDate.trim().take(10).split("-")
    val m = parts.getOrNull(1)?.toIntOrNull()?.minus(1)?.let { MONTH_NAMES_SHORT.getOrNull(it) } ?: "DUE"
    val d = parts.getOrNull(2)?.toIntOrNull()?.toString() ?: "—"
    return m to d
}

private fun daysUntilIso(isoDate: String): Int? {
    val parts = isoDate.trim().take(10).split("-")
    if (parts.size < 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull()?.minus(1) ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    val target = Calendar.getInstance().apply {
        set(Calendar.YEAR, y)
        set(Calendar.MONTH, m)
        set(Calendar.DAY_OF_MONTH, d)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return ((target.timeInMillis - today.timeInMillis) / 86_400_000L).toInt()
}

private fun greetingForHour(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTab(
    state: VaultUiState,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (DocFilter) -> Unit,
    onSelectMember: (String?) -> Unit,
    onModeChange: (FrontendMode) -> Unit,
    onChatThreadOpenChanged: (Boolean) -> Unit = {},
    onOpenDoc: (DocumentDto) -> Unit,
    onShareDoc: (DocumentDto) -> Unit = {},
    onTrashDoc: (DocumentDto) -> Unit = {},
    onOpenDoctorCard: (MemberDto) -> Unit,
    onOpenFamilyTab: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenMedicines: () -> Unit,
    onOpenAddSheet: () -> Unit,
    onAskAi: (String) -> Unit,
    onClearAi: () -> Unit,
    onAddToCalendar: (isoDate: String, title: String, clinic: String?) -> Unit,
    onRetryQueue: () -> Unit = {},
    onCancelQueued: (String) -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
) {
    val vm = LocalVaultMedColors.current
    val haptic = LocalHapticFeedback.current
    val homeContext = LocalContext.current
    val reducedHome = remember { prefersReducedMotion(homeContext) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showAllTimeline by rememberSaveable { mutableStateOf(false) }
    var pendingSwipeTrash by rememberSaveable { mutableStateOf<String?>(null) }

    val timelineBackAnim = remember { Animatable(0f) }
    var timelineBackEdge by remember { mutableIntStateOf(0) }
    PredictiveBackHandler(enabled = showAllTimeline) { progress ->
        try {
            progress.collect { event ->
                timelineBackEdge = event.swipeEdge
                timelineBackAnim.snapTo(event.progress)
            }
            timelineBackAnim.snapTo(0f)
            showAllTimeline = false
        } catch (_: CancellationException) {
            timelineBackAnim.animateTo(0f, VaultMotionTokens.spatialFast())
        }
    }

    pendingSwipeTrash?.let { docId ->
        val target = state.snapshot.documents.firstOrNull { it.id == docId }
        if (target != null) {
            VaultConfirmDialog(
                title = "Move to Recently Deleted?",
                message = "You can restore \"${target.displayTitle}\" anytime from Settings → Recently Deleted.",
                confirmLabel = "Move to Trash",
                onConfirm = { onTrashDoc(target) },
                onDismiss = { pendingSwipeTrash = null },
            )
        }
    }
    val familyRowState = rememberLazyListState()
    val familySnapFling = rememberSnapFlingBehavior(lazyListState = familyRowState)
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                onSearchChange(spoken)
            }
        }
    }
    val mode = state.prefs.frontendMode
    if (mode == FrontendMode.CHAT) {
        WhatsAppChatScreen(
            state = state,
            onSwitchToBento = {
                onChatThreadOpenChanged(false)
                onModeChange(FrontendMode.DEFAULT)
            },
            onThreadOpenChanged = onChatThreadOpenChanged,
            onOpenDoc = onOpenDoc,
            onShareDoc = onShareDoc,
            onOpenDoctorCard = onOpenDoctorCard,
            onOpenAddSheet = onOpenAddSheet,
            onOpenMedicines = onOpenMedicines,
            onAskAi = onAskAi,
            onClearAi = onClearAi,
        )
        return
    }
    LaunchedEffect(mode) { onChatThreadOpenChanged(false) }
    val isFiltering = state.searchQuery.isNotBlank() ||
        state.activeFilter != DocFilter.ALL

    val selectedMember = state.selectedMemberId?.let { state.memberMap[it] }
    val scopedDocs = if (state.selectedMemberId == null) {
        state.snapshot.documents
    } else {
        state.snapshot.documents.filter { it.memberId == state.selectedMemberId }
    }
    val scopedDocIds = remember(scopedDocs) { scopedDocs.mapTo(hashSetOf()) { it.id } }
    val scopedMeds = if (state.selectedMemberId == null) {
        state.activeMedicines
    } else {
        state.activeMedicines.filter { it.memberId == state.selectedMemberId }
    }
    val scopedCategoryCounts = remember(scopedDocs) {
        scopedDocs.groupingBy { it.docType }.eachCount()
    }
    val scopedFollowUp = if (state.selectedMemberId == null) {
        state.upcomingFollowUps.firstOrNull()
    } else {
        state.upcomingFollowUps.firstOrNull { it.memberId == state.selectedMemberId }
    }
    val scopedLabTrends = remember(state.labTrends, scopedDocIds, state.selectedMemberId) {
        if (state.selectedMemberId == null) {
            state.labTrends
        } else {
            state.labTrends.mapNotNull { series ->
                val pts = series.points.filter { it.docId in scopedDocIds }
                if (pts.isEmpty()) null else series.copy(points = pts)
            }
        }
    }

    val activeMedsCount = scopedMeds.size
    val totalDocs = scopedDocs.size
    val greetFirst = state.snapshot.userLabel?.takeIf { it.isNotBlank() }?.substringBefore(" ")
    val greeting = if (greetFirst != null) "${greetingForHour()}, $greetFirst" else greetingForHour()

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
            // Variable Gestalt spacing rhythm handled explicitly per module zone below!
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = if (reducedHome || !showAllTimeline) 0f else timelineBackAnim.value
                    if (p > 0f) {
                        val s = 1f - 0.05f * p
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.08f * p
                        val dir = if (timelineBackEdge == 0) 1f else -1f
                        translationX = dir * p * 32.dp.toPx()
                        shape = RoundedCornerShape((p * 20f).dp)
                        clip = true
                    }
                },
        ) {
            if (!state.offlineNotice.isNullOrBlank()) {
                item {
                    VaultCard(
                        containerColor = vm.watchBg,
                        borderColor = vm.watchFg.copy(alpha = 0.25f),
                        contentPadding = VaultSpace.Md,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                        ) {
                            Icon(
                                Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = vm.watchFg,
                                modifier = Modifier.size(VaultIconSize.Row),
                            )
                            Text(state.offlineNotice, style = MaterialTheme.typography.labelLarge, color = vm.watchFg)
                        }
                    }
                }
            }

            val pendingUpdate = state.availableUpdate?.takeIf {
                it.versionCode != state.prefs.dismissedUpdateVersionCode
            }
            if (pendingUpdate != null) {
                item {
                    VaultCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                        ) {
                            VaultIconTile(
                                icon = Icons.Outlined.SystemUpdate,
                                tint = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surface,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update available · v${pendingUpdate.versionName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = pendingUpdate.notes.lineSequence().firstOrNull()?.take(72)
                                        ?: "Tap Update to install the latest version.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        val dl = state.updateDownloadProgress
                        if (dl != null) {
                            LinearProgressIndicator(
                                progress = { dl },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(VaultRadius.Pill)),
                            )
                            Text(
                                text = "Downloading… ${(dl * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = onDismissUpdate,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Later")
                                }
                                Spacer(Modifier.width(VaultSpace.Sm))
                                Button(
                                    onClick = onInstallUpdate,
                                    shape = RoundedCornerShape(VaultRadius.Control),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(if (state.downloadedUpdateFile != null) "Install" else "Update")
                                }
                            }
                        }
                    }
                }
            }

            if (state.queuedUploads.isNotEmpty()) {
                item {
                    VaultCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                            ) {
                                Icon(
                                    Icons.Outlined.CloudUpload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(VaultIconSize.Row),
                                )
                                Text(
                                    text = "${state.queuedUploads.size} upload${if (state.queuedUploads.size == 1) "" else "s"} queued",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            TextButton(
                                onClick = onRetryQueue,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Sync now") }
                        }
                        state.queuedUploads.forEach { q ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${q.memberName} · ${docTypeLabel(q.docType)}", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = q.lastError ?: "${q.files.size} file(s) · ${q.status}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (q.status == "failed") vm.alertFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (q.status == "failed") {
                                    TextButton(
                                        onClick = { onCancelQueued(q.id) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("Remove", color = vm.alertFg)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Clean borderless Greeting Header
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (totalDocs > 0) {
                            "Search reports, open a member, or tap +."
                        } else {
                            "Keep every family report and medicine together."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Search + Filter Toggle + Ask AI
            item {
                Column(verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        VaultSearchBar(
                            query = state.searchQuery,
                            onQueryChange = onSearchChange,
                            onVoiceSearch = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask about a report, test, or medicine")
                                }
                                runCatching { voiceLauncher.launch(intent) }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(VaultRadius.Control),
                            color = if (showFilters || state.activeFilter != DocFilter.ALL) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(VaultRadius.Control))
                                .border(
                                    1.dp,
                                    if (showFilters || state.activeFilter != DocFilter.ALL) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        vm.borderStrong
                                    },
                                    RoundedCornerShape(VaultRadius.Control),
                                )
                                .clickable { showFilters = !showFilters },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.FilterList,
                                    contentDescription = "Filters",
                                    tint = if (showFilters || state.activeFilter != DocFilter.ALL) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(VaultIconSize.Row),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showFilters || state.activeFilter != DocFilter.ALL,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        DocFilterStrip(active = state.activeFilter, onSelect = onFilterChange)
                    }

                    if (state.searchQuery.trim().length >= 3) {
                        Button(
                            onClick = { onAskAi(state.searchQuery) },
                            enabled = !state.aiQuestionBusy,
                            shape = RoundedCornerShape(VaultRadius.Control),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            if (state.aiQuestionBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(VaultIconSize.Badge),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(VaultSpace.Sm))
                                Text("Checking saved reports…")
                            } else {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(VaultIconSize.Row),
                                )
                                Spacer(Modifier.width(VaultSpace.Sm))
                                Text("Ask AI: \"${state.searchQuery.trim().take(24)}\"", maxLines = 1)
                            }
                        }
                    }

                    if (!state.aiQuestionAnswer.isNullOrBlank() || !state.aiQuestionError.isNullOrBlank()) {
                        VaultCard(
                            containerColor = if (state.aiQuestionError != null) vm.alertBg else MaterialTheme.colorScheme.primaryContainer,
                            borderColor = if (state.aiQuestionError != null) vm.alertFg.copy(alpha = 0.3f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (state.aiQuestionError != null) "AI Error" else "Answer from Saved Reports",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (state.aiQuestionError != null) vm.alertFg else MaterialTheme.colorScheme.primary,
                                )
                                TextButton(
                                    onClick = onClearAi,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { Text("Close") }
                            }
                            Text(
                                text = state.aiQuestionAnswer ?: state.aiQuestionError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (state.aiQuestionError != null) vm.alertFg else MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            if (isFiltering) {
                item {
                    val labelParts = listOfNotNull(
                        state.activeFilter.takeIf { it != DocFilter.ALL }?.label,
                        state.selectedMemberId?.let { state.memberMap[it]?.fullName },
                    )
                    VaultSectionHeader(
                        title = if (labelParts.isNotEmpty()) {
                            "${labelParts.joinToString(" · ")} (${state.filteredDocuments.size})"
                        } else {
                            "Results (${state.filteredDocuments.size})"
                        },
                        actionLabel = "Clear",
                        onActionClick = {
                            onSearchChange("")
                            onFilterChange(DocFilter.ALL)
                            onSelectMember(null)
                        },
                    )
                }
                if (state.filteredDocuments.isEmpty()) {
                    item {
                        VaultEmptyState(
                            icon = Icons.Outlined.SearchOff,
                            title = "No matching reports",
                            subtitle = "Try a simpler word or clear active filters.",
                            actionLabel = "Clear filters",
                            onActionClick = {
                                onSearchChange("")
                                onFilterChange(DocFilter.ALL)
                                onSelectMember(null)
                            },
                        )
                    }
                } else {
                    items(state.filteredDocuments, key = { it.id }) { doc ->
                        DocumentRowCard(
                            doc = doc,
                            memberName = state.memberMap[doc.memberId]?.fullName.orEmpty(),
                            onClick = { onOpenDoc(doc) },
                        )
                    }
                }
            } else if (mode == FrontendMode.BINDER) {
                item {
                    VaultSectionHeader(
                        title = "Binders",
                        actionLabel = "Bento Home",
                        onActionClick = { onModeChange(FrontendMode.DEFAULT) },
                    )
                }
                val grouped = state.snapshot.documents.groupBy { it.docType }
                items(grouped.entries.sortedByDescending { it.value.size }.toList(), key = { it.key }) { (type, docs) ->
                    val (fg, bg) = categoryColors(type, vm.isDark)
                    VaultCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                        ) {
                            VaultIconTile(icon = Icons.Outlined.FolderOpen, tint = fg, containerColor = bg)
                            Text(docTypeLabel(type), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("${docs.size} files", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        docs.forEach { doc ->
                            DocumentRowCard(
                                doc = doc,
                                memberName = state.memberMap[doc.memberId]?.fullName.orEmpty(),
                                onClick = { onOpenDoc(doc) },
                            )
                        }
                    }
                }
            } else if (showAllTimeline) {
                item {
                    VaultSectionHeader(
                        title = selectedMember?.let { "${it.fullName.substringBefore(" ")}'s Timeline (${scopedDocs.size})" }
                            ?: "Timeline (${scopedDocs.size})",
                        actionLabel = "← Bento",
                        onActionClick = { showAllTimeline = false },
                    )
                }
                if (scopedDocs.isEmpty()) {
                    item {
                        VaultEmptyState(
                            icon = Icons.Outlined.Description,
                            title = "No reports saved yet",
                            subtitle = if (selectedMember != null) {
                                "No records for ${selectedMember.fullName} yet."
                            } else {
                                "Scan your first report or pick a PDF from your phone."
                            },
                            actionLabel = "Add Report",
                            onActionClick = onOpenAddSheet,
                        )
                    }
                } else {
                    val monthGroups = scopedDocs.groupBy { monthHeaderLabel(it.effectiveDate) }
                    monthGroups.entries.forEach { (label, docs) ->
                        item(key = "hdr_$label") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f), color = vm.border)
                            }
                        }
                        items(docs, key = { it.id }) { doc ->
                            @Suppress("DEPRECATION")
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    when (value) {
                                        SwipeToDismissBoxValue.StartToEnd -> {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onShareDoc(doc)
                                        }
                                        SwipeToDismissBoxValue.EndToStart -> {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            pendingSwipeTrash = doc.id
                                        }
                                        SwipeToDismissBoxValue.Settled -> Unit
                                    }
                                    false
                                },
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                modifier = Modifier.animateItem(),
                                backgroundContent = {
                                    val dir = dismissState.dismissDirection
                                    val bg = when (dir) {
                                        SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer
                                        SwipeToDismissBoxValue.EndToStart -> vm.alertBg
                                        else -> MaterialTheme.colorScheme.background
                                    }
                                    val align = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(VaultRadius.Card))
                                            .background(bg)
                                            .padding(horizontal = VaultSpace.Lg),
                                        contentAlignment = align,
                                    ) {
                                        when (dir) {
                                            SwipeToDismissBoxValue.StartToEnd -> Icon(Icons.Outlined.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                                            SwipeToDismissBoxValue.EndToStart -> Icon(Icons.Outlined.DeleteOutline, contentDescription = "Trash", tint = vm.alertFg)
                                            else -> Unit
                                        }
                                    }
                                },
                                content = {
                                    DocumentRowCard(
                                        doc = doc,
                                        memberName = state.memberMap[doc.memberId]?.fullName.orEmpty(),
                                        onClick = { onOpenDoc(doc) },
                                    )
                                },
                            )
                        }
                    }
                }
            } else {
                // ZONE 1 (Header Context): Member-First strip tight against Search, generous 20dp break before Hero!
                if (state.snapshot.members.isNotEmpty()) {
                    item(contentType = "member_chips") {
                        LazyRow(
                            state = familyRowState,
                            flingBehavior = familySnapFling,
                            horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                        ) {
                            item(key = "member_all") {
                                val selected = state.selectedMemberId == null
                                Surface(
                                    shape = RoundedCornerShape(VaultRadius.Pill),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else vm.border,
                                            shape = RoundedCornerShape(VaultRadius.Pill),
                                        )
                                        .clip(RoundedCornerShape(VaultRadius.Pill))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectMember(null)
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = VaultSpace.Lg),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Group,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "All",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                            items(state.snapshot.members, key = { it.id }) { member ->
                                val selected = state.selectedMemberId == member.id
                                val firstName = member.fullName.trim().substringBefore(" ").ifBlank { member.fullName }
                                Surface(
                                    shape = RoundedCornerShape(VaultRadius.Pill),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else vm.border,
                                            shape = RoundedCornerShape(VaultRadius.Pill),
                                        )
                                        .clip(RoundedCornerShape(VaultRadius.Pill))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectMember(if (selected) null else member.id)
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 6.dp, end = VaultSpace.Md),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.primaryContainer,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = member.initials,
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Text(
                                            text = firstName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. Token-Clean 2-Column Bento KPI Cards (scoped to selected member)
                item(contentType = "kpi_row") {
                    StaggeredEntry(index = 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(VaultRadius.Card))
                                .clickable(onClick = onOpenMedicines)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(vm.normalBg, MaterialTheme.colorScheme.surface),
                                    ),
                                )
                                .border(1.dp, vm.normalFg.copy(alpha = 0.25f), RoundedCornerShape(VaultRadius.Card))
                                .padding(VaultSpace.Lg),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(VaultSpace.Lg)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    VaultIconTile(
                                        icon = Icons.Outlined.Medication,
                                        tint = vm.normalFg,
                                        containerColor = vm.normalFg.copy(alpha = 0.14f),
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = null,
                                        tint = vm.normalFg,
                                        modifier = Modifier.size(VaultIconSize.Badge),
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    RollingNumberText(
                                        value = activeMedsCount,
                                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 38.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text("Active Medicines", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = vm.normalFg)
                                    Text(
                                        text = if (activeMedsCount == 0) "Tap to add" else "Daily routine",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(VaultRadius.Card))
                                .clickable { showAllTimeline = true }
                                .background(
                                    Brush.verticalGradient(
                                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface),
                                    ),
                                )
                                .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Card))
                                .padding(VaultSpace.Lg),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(VaultSpace.Lg)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    VaultIconTile(
                                        icon = Icons.Outlined.CloudDone,
                                        tint = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    )
                                    Text(
                                        text = "Timeline →",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    RollingNumberText(
                                        value = totalDocs,
                                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 38.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text("Health Reports", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = if (state.offlineNotice == null) "Ready offline" else "Offline copy",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                // 2. Upcoming Follow-Up Card (scoped; gentle pulse when ≤ 3 days away)
                if (scopedFollowUp != null && !scopedFollowUp.followUpDate.isNullOrBlank()) {
                    val (mShort, dayNum) = monthDayShort(scopedFollowUp.followUpDate)
                    item {
                        val daysAway = remember(scopedFollowUp.followUpDate) { daysUntilIso(scopedFollowUp.followUpDate) }
                        val isImminent = daysAway != null && daysAway in 0..3
                        val reduced = prefersReducedMotion(LocalContext.current)
                        val perfTier = rememberPerfTier()
                        val pulseScale = if (isImminent && !reduced && perfTier == PerfTier.FULL) {
                            val inf = rememberInfiniteTransition(label = "visitPulse")
                            val s by inf.animateFloat(
                                initialValue = 1f,
                                targetValue = 1.14f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1400, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse,
                                ),
                                label = "visitIconScale",
                            )
                            s
                        } else {
                            1f
                        }
                        VaultCard(
                            containerColor = vm.watchBg,
                            borderColor = vm.watchFg.copy(alpha = if (isImminent) 0.45f else 0.25f),
                            onClick = { onOpenDoc(scopedFollowUp) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(VaultRadius.Control),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .size(VaultIconSize.Avatar)
                                        .border(1.dp, vm.watchFg.copy(alpha = 0.25f), RoundedCornerShape(VaultRadius.Control)),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(mShort, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = vm.watchFg)
                                        Text(dayNum, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(VaultSpace.Xs)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
                                    ) {
                                        Icon(
                                            Icons.Outlined.CalendarMonth,
                                            contentDescription = null,
                                            tint = vm.watchFg,
                                            modifier = Modifier
                                                .size(VaultIconSize.Badge)
                                                .graphicsLayer {
                                                    scaleX = pulseScale
                                                    scaleY = pulseScale
                                                },
                                        )
                                        Text(
                                            text = when {
                                                daysAway == 0 -> "Visit Today"
                                                daysAway == 1 -> "Visit Tomorrow"
                                                daysAway != null && daysAway in 2..3 -> "Visit in ${daysAway}d"
                                                else -> "Upcoming Visit"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = vm.watchFg,
                                        )
                                    }
                                    Text(
                                        text = scopedFollowUp.doctorName?.takeIf { it.isNotBlank() }?.let { "Dr. $it" } ?: scopedFollowUp.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = { onAddToCalendar(scopedFollowUp.followUpDate, scopedFollowUp.displayTitle, scopedFollowUp.clinicName) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Add")
                                }
                            }
                        }
                    }
                }

                // 3. Featured Lab Trend (scoped)
                val topTrend = scopedLabTrends.firstOrNull { it.points.size >= 2 } ?: scopedLabTrends.firstOrNull()
                if (topTrend != null) {
                    item {
                        VaultCard(onClick = onOpenStats) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column {
                                    Text(topTrend.testLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "${topTrend.latest.rawValue}${topTrend.unit?.let { " $it" } ?: ""}",
                                        style = MaterialTheme.typography.headlineMedium,
                                    )
                                }
                                when (topTrend.latest.flag?.lowercase()) {
                                    "high" -> StatusPill("High", StatusKind.ALERT)
                                    "low" -> StatusPill("Low", StatusKind.WATCH)
                                    else -> StatusPill("Tracked", StatusKind.NORMAL)
                                }
                            }
                            val low = topTrend.normalLow ?: (topTrend.points.minOf { it.numericValue } * 0.9f)
                            val high = topTrend.normalHigh ?: (topTrend.points.maxOf { it.numericValue } * 1.1f)
                            AnimatedTrendChart(
                                values = topTrend.points.map { it.numericValue },
                                normalLow = low,
                                normalHigh = high,
                                dates = topTrend.points.map { it.date },
                                unit = topTrend.unit,
                            )
                        }
                    }
                }

                // ZONE 3 (Categories): Generous 20dp macro break above, quiet borderless tonal 3×2 tiles (zero box fatigue!)
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                        modifier = Modifier.padding(top = 18.dp),
                    ) {
                        VaultSectionHeader(title = "Categories")
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BENTO_CATEGORIES.chunked(3).forEach { triple ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    triple.forEach { cat ->
                                        val count = scopedCategoryCounts[cat.typeKey] ?: 0
                                        val (fg, bg) = categoryColors(cat.typeKey, vm.isDark)
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = vm.subtle,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable { onFilterChange(cat.filter) },
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                VaultIconTile(icon = cat.icon, tint = fg, containerColor = bg)
                                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                    Text(
                                                        text = cat.label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    RollingNumberText(
                                                        value = count,
                                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = if (count > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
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

                // ZONE 4 (Quick Actions): Calm, lightweight footer pills with 16dp macro separation
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (selectedMember != null) {
                            VaultCard(
                                modifier = Modifier.weight(1f),
                                contentPadding = VaultSpace.Md,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                onClick = { onOpenDoctorCard(selectedMember) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                                ) {
                                    Icon(
                                        Icons.Outlined.MedicalInformation,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(VaultIconSize.Row),
                                    )
                                    Text(
                                        text = "Doctor Card",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else {
                            VaultCard(
                                modifier = Modifier.weight(1f),
                                contentPadding = VaultSpace.Md,
                                onClick = onOpenFamilyTab,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                                ) {
                                    Icon(
                                        Icons.Outlined.Group,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(VaultIconSize.Row),
                                    )
                                    Text(
                                        text = "Family (${state.snapshot.members.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        VaultCard(
                            modifier = Modifier.weight(1f),
                            contentPadding = VaultSpace.Md,
                            onClick = {
                                if (scopedDocs.isEmpty()) onOpenAddSheet() else showAllTimeline = true
                            },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                            ) {
                                Icon(
                                    if (scopedDocs.isEmpty()) Icons.Outlined.CloudUpload else Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(VaultIconSize.Row),
                                )
                                Text(
                                    text = if (scopedDocs.isEmpty()) "Add Report" else "Timeline ($totalDocs)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(VaultSpace.Sm)) }
        }
    }
}
