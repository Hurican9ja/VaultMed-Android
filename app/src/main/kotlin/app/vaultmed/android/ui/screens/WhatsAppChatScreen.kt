package app.vaultmed.android.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vaultmed.android.data.CaregiverNote
import app.vaultmed.android.data.ChatLocalStore
import app.vaultmed.android.data.DoctorQuestion
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.data.docTypeLabel
import app.vaultmed.android.data.formatPrettyDate
import app.vaultmed.android.ui.components.VaultConfirmDialog
import app.vaultmed.android.ui.components.VaultEmptyState
import app.vaultmed.android.ui.components.VaultIconTile
import app.vaultmed.android.ui.components.VaultMotionTokens
import app.vaultmed.android.ui.components.prefersReducedMotion
import kotlinx.coroutines.CancellationException
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.main.VaultUiState
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import app.vaultmed.android.ui.theme.categoryColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

private const val THREAD_CLINIC = "__clinic__"
private const val THREAD_ALL = "__all__"

private enum class ChatFacet(val label: String) {
    ALL("All"),
    LABS("Labs"),
    RX("Rx"),
    FLAGGED("Flagged"),
    NOTES("Notes"),
}

private data class ChatThreadMeta(
    val id: String,
    val title: String,
    val subtitle: String,
    val initials: String,
    val isPinned: Boolean,
    val isClinic: Boolean = false,
    val isAll: Boolean = false,
    val member: MemberDto? = null,
    val latestDate: String,
    val preview: String,
    val count: Int,
    val attentionColor: Color? = null,
)

private data class LocalAiMessage(
    val id: String,
    val threadId: String,
    val question: String,
    val answer: String,
    val dateIso: String,
    val citeDocId: String? = null,
    val citeLabel: String? = null,
)

private sealed class TimelineEntry(val key: String, val sortDate: String) {
    data class DateDivider(val label: String, val dateKey: String) : TimelineEntry("div_$dateKey", dateKey)
    data class DocBubble(val doc: DocumentDto, val isFlagged: Boolean) : TimelineEntry("doc_${doc.id}", doc.effectiveDate)
    data class BundleBubble(val id: String, val title: String, val meta: String, val docs: List<DocumentDto>, val date: String) :
        TimelineEntry("bun_$id", date)
    data class SystemEvent(val id: String, val text: String, val date: String, val isMed: Boolean) :
        TimelineEntry("sys_$id", date)
    data class NoteBubble(val note: CaregiverNote) : TimelineEntry("note_${note.id}", note.isoDate)
    data class AiBubble(val msg: LocalAiMessage) : TimelineEntry("ai_${msg.id}", msg.dateIso)
}

private fun todayIso(): String {
    val c = Calendar.getInstance()
    return "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
}

private fun shortDateLabel(iso: String): String {
    val clean = iso.trim().take(10)
    if (clean.length < 10) return ""
    val parts = clean.split("-")
    val m = parts.getOrNull(1)?.toIntOrNull()?.minus(1) ?: return clean
    val d = parts.getOrNull(2)?.toIntOrNull() ?: return clean
    val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    return "$d ${names.getOrElse(m) { "" }}"
}

private fun chatIconForType(docType: String): ImageVector = when (docType.lowercase()) {
    "lab" -> Icons.Outlined.Biotech
    "prescription" -> Icons.Outlined.Medication
    "discharge" -> Icons.Outlined.LocalHospital
    "scan" -> Icons.Outlined.Visibility
    "bill" -> Icons.AutoMirrored.Outlined.ReceiptLong
    else -> Icons.Outlined.Description
}

private fun docHasFlag(doc: DocumentDto): Boolean =
    doc.labValues.any { it.flag.equals("high", true) || it.flag.equals("low", true) }

private fun formatDoctorDisplay(raw: String?): String? {
    val cleaned = raw?.trim().orEmpty()
        .replace(Regex("^(Dr\\.?\\s+)+", RegexOption.IGNORE_CASE), "")
        .trim()
    return cleaned.takeIf { it.isNotBlank() }?.let { "Dr. $it" }
}

private fun cleanChatSummary(raw: String?): String? =
    raw?.replace(Regex("\\s*No medical advice\\.?\\s*", RegexOption.IGNORE_CASE), " ")
        ?.trim()
        ?.takeIf { it.isNotBlank() }

private fun bundleRowTitle(doc: DocumentDto): String {
    val base = doc.aiSummary?.let(::cleanChatSummary)?.take(46)
    val note = doc.note?.trim()?.takeIf { it.isNotBlank() }?.take(42)
    val firstFile = doc.files.firstOrNull()?.originalName?.substringBeforeLast('.')?.replace('_', ' ')?.take(34)
    return when {
        doc.testTags.isNotEmpty() -> doc.testTags.take(2).joinToString(" · ")
        !note.isNullOrBlank() -> note
        !base.isNullOrBlank() -> base
        !firstFile.isNullOrBlank() -> firstFile
        else -> docTypeLabel(doc.docType)
    }
}

private fun Modifier.vaultChatWallpaper(isDark: Boolean): Modifier = this.drawBehind {
    val tint = if (isDark) Color(0xFF9AC0C8).copy(alpha = 0.045f) else Color(0xFF0F7687).copy(alpha = 0.045f)
    val stroke = Stroke(width = 1.4.dp.toPx())
    val tile = 92.dp.toPx()
    val cols = (size.width / tile).toInt() + 1
    val rows = (size.height / tile).toInt() + 1
    for (r in 0..rows) {
        val ox = if (r % 2 == 0) 0f else tile * 0.5f
        for (c in -1..cols) {
            val x = c * tile + ox
            val y = r * tile
            // Soft medical plus
            drawLine(tint, Offset(x + 22f, y + 14f), Offset(x + 22f, y + 34f), strokeWidth = 1.4.dp.toPx())
            drawLine(tint, Offset(x + 12f, y + 24f), Offset(x + 32f, y + 24f), strokeWidth = 1.4.dp.toPx())
            // Minimal rounded doc outline
            drawRoundRect(
                color = tint,
                topLeft = Offset(x + tile * 0.58f, y + tile * 0.45f),
                size = Size(20.dp.toPx(), 24.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = stroke,
            )
            // Subtle dot
            drawCircle(tint, radius = 2.dp.toPx(), center = Offset(x + tile * 0.25f, y + tile * 0.72f))
        }
    }
}

private fun isClinicEssential(doc: DocumentDto, pinnedAll: Set<String>): Boolean =
    doc.id in pinnedAll || doc.docType == "discharge" || docHasFlag(doc)

/**
 * Flagship adaptive WhatsApp-style Health Chat experience:
 * - Wide screens (>= 600dp): Split-pane Inbox on left + Thread on right.
 * - Phones (< 600dp): Smooth animated slide between Inbox and Thread with PredictiveBackHandler.
 */
@Composable
fun WhatsAppChatScreen(
    state: VaultUiState,
    onThreadOpenChanged: (Boolean) -> Unit = {},
    onOpenDoc: (DocumentDto) -> Unit,
    onShareDoc: (DocumentDto) -> Unit,
    onTrashDoc: (DocumentDto) -> Unit = {},
    onOpenDoctorCard: (MemberDto) -> Unit,
    onOpenAddSheet: () -> Unit,
    onOpenMedicines: () -> Unit,
    onAskAi: (String) -> Unit,
    onClearAi: () -> Unit,
) {
    val context = LocalContext.current
    val vm = LocalVaultMedColors.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = remember { prefersReducedMotion(context) }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var activeThreadId by rememberSaveable { mutableStateOf<String?>(null) }
    var inboxQuery by rememberSaveable { mutableStateOf("") }
    var notes by remember { mutableStateOf(ChatLocalStore.notes(context)) }
    var questions by remember { mutableStateOf(ChatLocalStore.questions(context)) }
    var pinnedMap by remember { mutableStateOf(ChatLocalStore.pinnedMap(context)) }
    var aiMessages by remember { mutableStateOf<List<LocalAiMessage>>(emptyList()) }
    var pendingAiMeta by remember { mutableStateOf<Triple<String, String, DocumentDto?>?>(null) }
    var summaryOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(activeThreadId) {
        onThreadOpenChanged(activeThreadId != null)
    }

    val allPinnedIds = remember(pinnedMap) { pinnedMap.values.flatten().toSet() }

    // Capture incoming AI answers from VaultViewModel into the active chat thread!
    LaunchedEffect(state.aiQuestionAnswer, state.aiQuestionError) {
        val meta = pendingAiMeta ?: return@LaunchedEffect
        val answer = state.aiQuestionAnswer ?: state.aiQuestionError ?: return@LaunchedEffect
        val (threadId, q, citeDoc) = meta
        aiMessages = aiMessages + LocalAiMessage(
            id = UUID.randomUUID().toString(),
            threadId = threadId,
            question = q,
            answer = answer,
            dateIso = todayIso(),
            citeDocId = citeDoc?.id,
            citeLabel = citeDoc?.let { "${it.displayTitle} · ${shortDateLabel(it.effectiveDate)}" },
        )
        pendingAiMeta = null
        onClearAi()
    }

    val threads = remember(state.snapshot.members, state.snapshot.documents, state.activeMedicines, notes, allPinnedIds, vm.isDark) {
        val clinicDocs = state.snapshot.documents.filter { isClinicEssential(it, allPinnedIds) }
        val pinnedThreads = listOf(
            ChatThreadMeta(
                id = THREAD_CLINIC,
                title = "Clinic Essentials",
                subtitle = "Critical · Discharge · Flagged labs",
                initials = "CE",
                isPinned = true,
                isClinic = true,
                latestDate = clinicDocs.firstOrNull()?.effectiveDate.orEmpty(),
                preview = clinicDocs.firstOrNull()?.displayTitle ?: "Pinned & discharge records",
                count = clinicDocs.size,
                attentionColor = if (clinicDocs.any(::docHasFlag)) vm.alertFg else null,
            ),
            ChatThreadMeta(
                id = THREAD_ALL,
                title = "Family Vault",
                subtitle = "${state.snapshot.members.size} members · ${state.snapshot.documents.size} records",
                initials = "FV",
                isPinned = true,
                isAll = true,
                latestDate = state.snapshot.documents.firstOrNull()?.effectiveDate.orEmpty(),
                preview = state.snapshot.documents.firstOrNull()?.let { d ->
                    val who = state.memberMap[d.memberId]?.fullName?.substringBefore(" ") ?: "Family"
                    "$who: ${d.displayTitle}"
                } ?: "No reports uploaded yet",
                count = state.snapshot.documents.size,
                attentionColor = if (state.upcomingFollowUps.isNotEmpty()) vm.watchFg else null,
            ),
        )

        val memberThreads = state.snapshot.members.map { m ->
            val docs = state.snapshot.documents.filter { it.memberId == m.id }
            val meds = state.activeMedicines.count { it.memberId == m.id }
            val latestDoc = docs.maxByOrNull { it.effectiveDate }
            val latestNote = notes.filter { it.threadId == m.id }.maxByOrNull { it.createdAtMs }
            val hasFlag = docs.any(::docHasFlag)
            val hasVisit = state.upcomingFollowUps.any { it.memberId == m.id }
            val preview = when {
                latestNote != null && (latestDoc == null || latestNote.isoDate >= latestDoc.effectiveDate) ->
                    "Note: ${latestNote.text}"
                latestDoc != null -> "${docTypeLabel(latestDoc.docType)}: ${latestDoc.displayTitle}"
                else -> "Tap to add first report"
            }
            ChatThreadMeta(
                id = m.id,
                title = m.fullName,
                subtitle = "${docs.size} reports · $meds active meds",
                initials = m.initials,
                isPinned = false,
                member = m,
                latestDate = listOfNotNull(latestDoc?.effectiveDate, latestNote?.isoDate).maxOrNull().orEmpty(),
                preview = preview,
                count = docs.size,
                attentionColor = when {
                    hasFlag -> vm.alertFg
                    hasVisit -> vm.watchFg
                    else -> null
                },
            )
        }.sortedByDescending { it.latestDate }

        pinnedThreads + memberThreads
    }

    val activeThread = threads.firstOrNull { it.id == activeThreadId }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWide = maxWidth >= 600.dp
        val resolvedThread = activeThread ?: if (isWide) threads.firstOrNull() else null

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                ChatInboxPane(
                    threads = threads,
                    activeId = resolvedThread?.id,
                    memberCount = state.snapshot.members.size,
                    docCount = state.snapshot.documents.size,
                    query = inboxQuery,
                    onQueryChange = { inboxQuery = it },
                    onSelectThread = { id ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeThreadId = id
                    },
                    topInset = topInset,
                    bottomInset = bottomInset + 88.dp,
                    modifier = Modifier.width(308.dp).fillMaxHeight(),
                )
                VerticalDivider(color = vm.border)
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (resolvedThread != null) {
                        ChatThreadPane(
                            thread = resolvedThread,
                            state = state,
                            notes = notes.filter { resolvedThread.isAll || it.threadId == resolvedThread.id },
                            aiMessages = aiMessages.filter { it.threadId == resolvedThread.id },
                            pinnedDocIds = pinnedMap[resolvedThread.id].orEmpty(),
                            allPinnedIds = allPinnedIds,
                            showBack = false,
                            onBack = {},
                            onOpenSummary = { summaryOpen = true },
                            onOpenDoc = onOpenDoc,
                            onShareDoc = onShareDoc,
                            onTogglePin = { docId ->
                                pinnedMap = ChatLocalStore.togglePin(context, resolvedThread.id, docId)
                            },
                            onAddNote = { text ->
                                val note = CaregiverNote(
                                    id = UUID.randomUUID().toString(),
                                    threadId = resolvedThread.id,
                                    text = text,
                                    isoDate = todayIso(),
                                    createdAtMs = System.currentTimeMillis(),
                                )
                                notes = ChatLocalStore.addNote(context, note)
                            },
                            onDeleteNote = { id -> notes = ChatLocalStore.deleteNote(context, id) },
                            onDeleteAiMessage = { id -> aiMessages = aiMessages.filterNot { it.id == id } },
                            onTrashDoc = onTrashDoc,
                            onAskAiInThread = { q, citeDoc ->
                                val scopedQ = if (resolvedThread.member != null) {
                                    "For ${resolvedThread.member.fullName}: $q"
                                } else {
                                    q
                                }
                                val finalQ = if (citeDoc != null) {
                                    "$scopedQ (focus on report \"${citeDoc.displayTitle}\" from ${citeDoc.effectiveDate})"
                                } else {
                                    scopedQ
                                }
                                pendingAiMeta = Triple(resolvedThread.id, q, citeDoc)
                                onAskAi(finalQ)
                            },
                            onOpenAddSheet = onOpenAddSheet,
                            onOpenMedicines = onOpenMedicines,
                            topInset = topInset,
                            bottomInset = bottomInset + 92.dp,
                        )
                    }
                }
            }
        } else {
            val threadBackAnim = remember { Animatable(0f) }
            var threadBackEdge by remember { mutableIntStateOf(0) }
            PredictiveBackHandler(enabled = activeThreadId != null) { progress ->
                try {
                    progress.collect { event ->
                        threadBackEdge = event.swipeEdge
                        threadBackAnim.snapTo(event.progress)
                    }
                    threadBackAnim.snapTo(0f)
                    activeThreadId = null
                } catch (_: CancellationException) {
                    threadBackAnim.animateTo(0f, VaultMotionTokens.spatialFast())
                }
            }
            AnimatedContent(
                targetState = activeThread,
                transitionSpec = {
                    if (targetState != null && initialState == null) {
                        (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(180)) { -it / 6 } + fadeOut(tween(120)))
                    } else {
                        (slideInHorizontally(tween(220)) { -it / 6 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(180)) { it / 3 } + fadeOut(tween(120)))
                    }
                },
                label = "chatNav",
                modifier = Modifier.fillMaxSize(),
            ) { current ->
                if (current == null) {
                    ChatInboxPane(
                        threads = threads,
                        activeId = null,
                        memberCount = state.snapshot.members.size,
                        docCount = state.snapshot.documents.size,
                        query = inboxQuery,
                        onQueryChange = { inboxQuery = it },
                        onSelectThread = { id ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeThreadId = id
                        },
                        topInset = topInset,
                        bottomInset = bottomInset + 96.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    ChatThreadPane(
                        thread = current,
                        state = state,
                        notes = notes.filter { current.isAll || it.threadId == current.id },
                        aiMessages = aiMessages.filter { it.threadId == current.id },
                        pinnedDocIds = pinnedMap[current.id].orEmpty(),
                        allPinnedIds = allPinnedIds,
                        showBack = true,
                        onBack = { activeThreadId = null },
                        onOpenSummary = { summaryOpen = true },
                        onOpenDoc = onOpenDoc,
                        onShareDoc = onShareDoc,
                        onTogglePin = { docId ->
                            pinnedMap = ChatLocalStore.togglePin(context, current.id, docId)
                        },
                        onAddNote = { text ->
                            val note = CaregiverNote(
                                id = UUID.randomUUID().toString(),
                                threadId = current.id,
                                text = text,
                                isoDate = todayIso(),
                                createdAtMs = System.currentTimeMillis(),
                            )
                            notes = ChatLocalStore.addNote(context, note)
                        },
                        onDeleteNote = { id -> notes = ChatLocalStore.deleteNote(context, id) },
                        onDeleteAiMessage = { id -> aiMessages = aiMessages.filterNot { it.id == id } },
                        onTrashDoc = onTrashDoc,
                        onAskAiInThread = { q, citeDoc ->
                            val scopedQ = if (current.member != null) {
                                "For ${current.member.fullName}: $q"
                            } else {
                                q
                            }
                            val finalQ = if (citeDoc != null) {
                                "$scopedQ (focus on report \"${citeDoc.displayTitle}\" from ${citeDoc.effectiveDate})"
                            } else {
                                scopedQ
                            }
                            pendingAiMeta = Triple(current.id, q, citeDoc)
                            onAskAi(finalQ)
                        },
                        onOpenAddSheet = onOpenAddSheet,
                        onOpenMedicines = onOpenMedicines,
                        topInset = topInset,
                        // Main floating nav bar hides inside an open thread on phones — zero double bottom bar!
                        // ChatThreadPane computes live navBar / IME insets cleanly.
                        bottomInset = 0.dp,
                        modifier = Modifier.graphicsLayer {
                            val p = if (reducedMotion) 0f else threadBackAnim.value
                            if (p > 0f) {
                                val s = 1f - 0.07f * p
                                scaleX = s
                                scaleY = s
                                alpha = 1f - 0.12f * p
                                val dir = if (threadBackEdge == 0) 1f else -1f
                                translationX = dir * p * 56.dp.toPx()
                                shape = RoundedCornerShape((p * 24f).dp)
                                clip = true
                            }
                        },
                    )
                }
            }
        }

        // 4-Tab Summary & Visuals Bottom Sheet
        if (summaryOpen && resolvedThread != null) {
            val threadDocs = when {
                resolvedThread.isClinic -> state.snapshot.documents.filter { isClinicEssential(it, allPinnedIds) }
                resolvedThread.isAll -> state.snapshot.documents
                else -> state.snapshot.documents.filter { it.memberId == resolvedThread.id }
            }
            val threadDocIds = remember(threadDocs) { threadDocs.mapTo(hashSetOf()) { it.id } }
            val threadMeds = if (resolvedThread.member != null) {
                state.snapshot.medicines.filter { it.memberId == resolvedThread.id }
            } else {
                state.snapshot.medicines
            }
            val threadTrends = remember(state.labTrends, threadDocIds) {
                state.labTrends.mapNotNull { series ->
                    val pts = series.points.filter { it.docId in threadDocIds }
                    if (pts.isEmpty()) null else series.copy(points = pts)
                }
            }
            ChatSummarySheet(
                title = resolvedThread.title,
                member = resolvedThread.member,
                docs = threadDocs,
                medicines = threadMeds,
                labTrends = threadTrends,
                pinnedCount = pinnedMap[resolvedThread.id].orEmpty().size,
                questions = questions.filter { it.threadId == resolvedThread.id },
                onAddQuestion = { text ->
                    questions = ChatLocalStore.addQuestion(
                        context,
                        DoctorQuestion(UUID.randomUUID().toString(), resolvedThread.id, text),
                    )
                },
                onToggleQuestion = { id -> questions = ChatLocalStore.toggleQuestion(context, id) },
                onDeleteQuestion = { id -> questions = ChatLocalStore.deleteQuestion(context, id) },
                onOpenDoc = onOpenDoc,
                onOpenDoctorCard = onOpenDoctorCard,
                onDismiss = { summaryOpen = false },
            )
        }
    }
}

@Composable
private fun ChatInboxPane(
    threads: List<ChatThreadMeta>,
    activeId: String?,
    memberCount: Int,
    docCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    onSelectThread: (String) -> Unit,
    topInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    val q = query.trim().lowercase()
    val filtered = remember(threads, q) {
        if (q.isEmpty()) threads else threads.filter {
            it.title.lowercase().contains(q) || it.preview.lowercase().contains(q)
        }
    }
    val pinned = filtered.filter { it.isPinned }
    val family = filtered.filterNot { it.isPinned }
    val summaryText = "$memberCount ${if (memberCount == 1) "member" else "members"} · $docCount ${if (docCount == 1) "report" else "reports"}"

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(top = topInset),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VaultSpace.Lg)
                .padding(top = VaultSpace.Lg, bottom = VaultSpace.Md),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
        ) {
            Text(
                text = "Family Chats",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Clean search bar aligned flush to the 16dp screen rail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VaultSpace.Lg)
                .padding(bottom = VaultSpace.Md),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(VaultRadius.Pill))
                    .background(vm.subtle)
                    .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Pill))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            ) {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search people or reports…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Clear",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp).clickable { onQueryChange("") },
                    )
                }
            }
        }

        HorizontalDivider(color = vm.border.copy(alpha = 0.7f))

        LazyColumn(
            contentPadding = PaddingValues(bottom = bottomInset),
            modifier = Modifier.weight(1f),
        ) {
            if (pinned.isNotEmpty()) {
                item(key = "sec_pinned") {
                    Text(
                        text = "PINNED",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(start = VaultSpace.Lg, end = VaultSpace.Lg, top = 14.dp, bottom = 4.dp),
                    )
                }
                itemsIndexed(pinned, key = { _, t -> t.id }) { idx, t ->
                    ChatInboxRow(
                        meta = t,
                        selected = t.id == activeId,
                        showDivider = idx < pinned.lastIndex,
                        onClick = { onSelectThread(t.id) },
                    )
                }
            }
            if (family.isNotEmpty()) {
                item(key = "sec_family") {
                    Text(
                        text = "FAMILY",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(
                                start = VaultSpace.Lg,
                                end = VaultSpace.Lg,
                                top = if (pinned.isNotEmpty()) 18.dp else 14.dp,
                                bottom = 4.dp,
                            ),
                    )
                }
                itemsIndexed(family, key = { _, t -> t.id }) { idx, t ->
                    ChatInboxRow(
                        meta = t,
                        selected = t.id == activeId,
                        showDivider = idx < family.lastIndex,
                        onClick = { onSelectThread(t.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatInboxRow(
    meta: ChatThreadMeta,
    selected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val (avBg, avFg) = when {
        meta.isClinic -> vm.alertBg to vm.alertFg
        meta.isAll -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        else -> {
            val palette = listOf(
                MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary,
                vm.normalBg to vm.normalFg,
                vm.watchBg to vm.watchFg,
            )
            palette[kotlin.math.abs(meta.id.hashCode()) % palette.size]
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = VaultSpace.Lg, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
    ) {
        Box(modifier = Modifier.size(48.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(avBg),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    meta.isClinic -> Icon(Icons.Outlined.LocalHospital, contentDescription = null, tint = avFg, modifier = Modifier.size(22.dp))
                    meta.isAll -> Icon(Icons.Outlined.Group, contentDescription = null, tint = avFg, modifier = Modifier.size(22.dp))
                    else -> Text(meta.initials, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = avFg)
                }
            }
            meta.attentionColor?.let { dot ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(dot),
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = meta.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (meta.isPinned) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                if (meta.latestDate.isNotBlank()) {
                    Text(
                        text = shortDateLabel(meta.latestDate),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DoneAll,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = meta.preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (meta.count > 0) {
                    Surface(
                        shape = RoundedCornerShape(VaultRadius.Pill),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        ) {
                            Text(
                                text = meta.count.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
    if (showDivider) {
        HorizontalDivider(
            modifier = Modifier.padding(start = 76.dp, end = VaultSpace.Lg),
            color = vm.border.copy(alpha = 0.65f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatThreadPane(
    thread: ChatThreadMeta,
    state: VaultUiState,
    notes: List<CaregiverNote>,
    aiMessages: List<LocalAiMessage>,
    pinnedDocIds: List<String>,
    allPinnedIds: Set<String>,
    showBack: Boolean,
    onBack: () -> Unit,
    onOpenSummary: () -> Unit,
    onOpenDoc: (DocumentDto) -> Unit,
    onShareDoc: (DocumentDto) -> Unit,
    onTogglePin: (String) -> Unit,
    onAddNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onDeleteAiMessage: (String) -> Unit = {},
    onTrashDoc: (DocumentDto) -> Unit = {},
    onAskAiInThread: (String, DocumentDto?) -> Unit,
    onOpenAddSheet: () -> Unit,
    onOpenMedicines: () -> Unit,
    topInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var searchOpen by rememberSaveable(thread.id) { mutableStateOf(false) }
    var searchText by rememberSaveable(thread.id) { mutableStateOf("") }
    var facet by rememberSaveable(thread.id) { mutableStateOf(ChatFacet.ALL) }
    var matchIdx by rememberSaveable(thread.id) { mutableIntStateOf(0) }
    var pinIdx by rememberSaveable(thread.id) { mutableIntStateOf(0) }
    var highlightKey by remember { mutableStateOf<String?>(null) }
    val expandedBundles = remember { mutableStateMapOf<String, Boolean>() }
    var selectedKeys by remember(thread.id) { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteConfirm by remember(thread.id) { mutableStateOf(false) }
    val inSelectMode = selectedKeys.isNotEmpty()
    val threadHaptic = LocalHapticFeedback.current
    var attachOpen by remember { mutableStateOf(false) }
    var noteMode by rememberSaveable(thread.id) { mutableStateOf(false) }
    var draft by rememberSaveable(thread.id) { mutableStateOf("") }
    var replyDoc by remember(thread.id) { mutableStateOf<DocumentDto?>(null) }

    val baseDocs = remember(state.snapshot.documents, thread.id, allPinnedIds) {
        when {
            thread.isClinic -> state.snapshot.documents.filter { isClinicEssential(it, allPinnedIds) }
            thread.isAll -> state.snapshot.documents
            else -> state.snapshot.documents.filter { it.memberId == thread.id }
        }
    }

    // Build lab deltas (previous value of same test for the same member)
    val labDeltas = remember(baseDocs) {
        val sortedAsc = baseDocs.sortedBy { it.effectiveDate }
        val lastByMemberTest = mutableMapOf<String, String>()
        val result = mutableMapOf<String, Map<String, String>>()
        sortedAsc.forEach { d ->
            val mapForDoc = mutableMapOf<String, String>()
            d.labValues.forEach { lab ->
                val k = "${d.memberId}|${lab.test.trim().lowercase()}"
                val prev = lastByMemberTest[k]
                if (prev != null && prev != lab.value) {
                    mapForDoc[lab.test] = "$prev → ${lab.value}"
                }
                lastByMemberTest[k] = lab.value
            }
            if (mapForDoc.isNotEmpty()) result[d.id] = mapForDoc
        }
        result
    }

    val threadMeds = remember(state.activeMedicines, thread.id) {
        if (thread.member != null) state.activeMedicines.filter { it.memberId == thread.id }
        else emptyList()
    }

    val entries = remember(baseDocs, notes, aiMessages, threadMeds, facet) {
        val raw = mutableListOf<TimelineEntry>()

        // Group same-day + same-clinic + same-member docs (>=2) into collapsible Visit Bundles
        if (facet == ChatFacet.ALL) {
            val grouped = baseDocs.groupBy { "${it.memberId}|${it.effectiveDate}|${it.clinicName.orEmpty().lowercase()}" }
            grouped.forEach { (gKey, docs) ->
                if (docs.size >= 2) {
                    val first = docs.first()
                    val title = first.clinicName?.takeIf { it.isNotBlank() } ?: "Clinic Visit"
                    val meta = listOfNotNull(
                        formatDoctorDisplay(first.doctorName),
                        "${docs.size} files",
                    ).joinToString(" · ")
                    raw.add(TimelineEntry.BundleBubble(gKey, title, meta, docs, first.effectiveDate))
                } else {
                    val d = docs.first()
                    raw.add(TimelineEntry.DocBubble(d, docHasFlag(d)))
                }
            }
            // System pills for upcoming follow-ups & active meds
            baseDocs.forEach { d ->
                val fu = d.followUpDate?.takeIf { it.isNotBlank() } ?: return@forEach
                val dr = formatDoctorDisplay(d.doctorName)?.let { " · $it" }.orEmpty()
                raw.add(TimelineEntry.SystemEvent("fu_${d.id}", "Follow-up scheduled$dr · ${shortDateLabel(fu)}", fu, isMed = false))
            }
            threadMeds.take(4).forEach { m ->
                raw.add(TimelineEntry.SystemEvent("med_${m.id}", "Active medicine: ${m.brandName} ${m.strength.orEmpty()}".trim(), m.createdAt.take(10).ifBlank { todayIso() }, isMed = true))
            }
            notes.forEach { raw.add(TimelineEntry.NoteBubble(it)) }
            aiMessages.forEach { raw.add(TimelineEntry.AiBubble(it)) }
        } else {
            when (facet) {
                ChatFacet.LABS -> baseDocs.filter { it.docType == "lab" }.forEach { raw.add(TimelineEntry.DocBubble(it, docHasFlag(it))) }
                ChatFacet.RX -> {
                    baseDocs.filter { it.docType == "prescription" }.forEach { raw.add(TimelineEntry.DocBubble(it, docHasFlag(it))) }
                    threadMeds.forEach { m -> raw.add(TimelineEntry.SystemEvent("med_${m.id}", "Active medicine: ${m.brandName}", m.createdAt.take(10).ifBlank { todayIso() }, isMed = true)) }
                }
                ChatFacet.FLAGGED -> baseDocs.filter(::docHasFlag).forEach { raw.add(TimelineEntry.DocBubble(it, true)) }
                ChatFacet.NOTES -> {
                    notes.forEach { raw.add(TimelineEntry.NoteBubble(it)) }
                    aiMessages.forEach { raw.add(TimelineEntry.AiBubble(it)) }
                }
                ChatFacet.ALL -> Unit
            }
        }

        // Chronological oldest -> newest with each DateDivider sitting right above its day's cards.
        // Rendered with reverseLayout = true so latest sits at the bottom right above the composer!
        val sorted = raw.sortedBy { it.sortDate }
        buildList {
            var lastDate = ""
            sorted.forEach { e ->
                if (e.sortDate.isNotBlank() && e.sortDate != lastDate) {
                    lastDate = e.sortDate
                    add(TimelineEntry.DateDivider(formatPrettyDate(e.sortDate), e.sortDate))
                }
                add(e)
            }
        }
    }
    val displayEntries = remember(entries) { entries.asReversed() }

    val q = searchText.trim().lowercase()
    val matchKeys = remember(displayEntries, q) {
        if (q.isEmpty()) emptyList()
        else displayEntries.filter { e ->
            when (e) {
                is TimelineEntry.DocBubble -> (e.doc.displayTitle + " " + e.doc.doctorName.orEmpty() + " " + e.doc.clinicName.orEmpty() + " " + e.doc.aiSummary.orEmpty() + " " + e.doc.note.orEmpty()).lowercase().contains(q)
                is TimelineEntry.BundleBubble -> (e.title + " " + e.meta + " " + e.docs.joinToString { it.displayTitle }).lowercase().contains(q)
                is TimelineEntry.NoteBubble -> e.note.text.lowercase().contains(q)
                is TimelineEntry.AiBubble -> (e.msg.question + " " + e.msg.answer).lowercase().contains(q)
                is TimelineEntry.SystemEvent -> e.text.lowercase().contains(q)
                is TimelineEntry.DateDivider -> false
            }
        }.map { it.key }
    }

    fun jumpToKey(targetKey: String) {
        val idx = displayEntries.indexOfFirst { it.key == targetKey }
        if (idx >= 0) {
            scope.launch {
                listState.animateScrollToItem(idx)
                highlightKey = targetKey
                delay(1400)
                if (highlightKey == targetKey) highlightKey = null
            }
        }
    }

    val pinnedDocs = remember(pinnedDocIds, baseDocs) {
        pinnedDocIds.mapNotNull { id -> baseDocs.firstOrNull { it.id == id } }
    }
    val deletableKeys = remember(displayEntries) {
        displayEntries.filter {
            it is TimelineEntry.DocBubble ||
                it is TimelineEntry.BundleBubble ||
                it is TimelineEntry.NoteBubble ||
                it is TimelineEntry.AiBubble
        }.map { it.key }
    }
    LaunchedEffect(deletableKeys) {
        if (selectedKeys.isNotEmpty()) {
            selectedKeys = selectedKeys.intersect(deletableKeys.toSet())
        }
    }
    val toggleSelect: (String) -> Unit = { key ->
        threadHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedKeys = if (key in selectedKeys) selectedKeys - key else selectedKeys + key
    }
    val startSelect: (String) -> Unit = { key ->
        threadHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
        selectedKeys = selectedKeys + key
    }

    BackHandler(enabled = inSelectMode) {
        selectedKeys = emptySet()
    }

    if (showDeleteConfirm && inSelectMode) {
        val pickedEntries = displayEntries.filter { it.key in selectedKeys }
        val docsToTrash = pickedEntries.flatMap { e ->
            when (e) {
                is TimelineEntry.DocBubble -> listOf(e.doc)
                is TimelineEntry.BundleBubble -> e.docs
                else -> emptyList()
            }
        }.distinctBy { it.id }
        val notesToDelete = pickedEntries.mapNotNull { (it as? TimelineEntry.NoteBubble)?.note?.id }
        val aiToDelete = pickedEntries.mapNotNull { (it as? TimelineEntry.AiBubble)?.msg?.id }
        val totalItems = docsToTrash.size + notesToDelete.size + aiToDelete.size
        val summaryParts = buildList {
            if (docsToTrash.isNotEmpty()) add("${docsToTrash.size} ${if (docsToTrash.size == 1) "report" else "reports"} to Recently Deleted")
            if (notesToDelete.isNotEmpty()) add("${notesToDelete.size} ${if (notesToDelete.size == 1) "note" else "notes"}")
            if (aiToDelete.isNotEmpty()) add("${aiToDelete.size} AI ${if (aiToDelete.size == 1) "reply" else "replies"}")
        }.joinToString(" and ")
        val confirmMsg = buildString {
            if (docsToTrash.isNotEmpty()) {
                append("Move $summaryParts? Reports can be restored anytime from Settings → Recently Deleted.")
            } else {
                append("Delete $summaryParts from this chat?")
            }
        }
        VaultConfirmDialog(
            title = if (totalItems == 1) "Delete selected item?" else "Delete $totalItems selected items?",
            message = confirmMsg,
            confirmLabel = if (docsToTrash.isNotEmpty()) "Delete" else "Remove",
            onConfirm = {
                docsToTrash.forEach { onTrashDoc(it) }
                notesToDelete.forEach { onDeleteNote(it) }
                aiToDelete.forEach { onDeleteAiMessage(it) }
                selectedKeys = emptySet()
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        // Thread Top App Bar (morphs cleanly into WhatsApp-style multi-select action bar!)
        AnimatedContent(
            targetState = inSelectMode,
            label = "chatTopBarMode",
        ) { selecting ->
            if (selecting) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(top = topInset + 6.dp, bottom = 8.dp, start = 6.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = { selectedKeys = emptySet() }) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Cancel selection",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = "${selectedKeys.size} selected",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            selectedKeys = if (selectedKeys.size == deletableKeys.size) {
                                emptySet()
                            } else {
                                deletableKeys.toSet()
                            }
                        },
                    ) {
                        Icon(
                            Icons.Outlined.SelectAll,
                            contentDescription = if (selectedKeys.size == deletableKeys.size) "Clear all" else "Select all",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete selected",
                            tint = vm.alertFg,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(top = topInset + 6.dp, bottom = 8.dp, start = 6.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (showBack) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(VaultRadius.Control))
                            .clickable(onClick = onOpenSummary)
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (thread.isClinic) vm.alertBg else MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                thread.isClinic -> Icon(Icons.Outlined.LocalHospital, contentDescription = null, tint = vm.alertFg, modifier = Modifier.size(18.dp))
                                thread.isAll -> Icon(Icons.Outlined.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                else -> Text(thread.initials, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = thread.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = thread.subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(onClick = { searchOpen = !searchOpen }) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "Search in chat",
                            tint = if (searchOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = onOpenSummary) {
                        Icon(
                            Icons.Outlined.BarChart,
                            contentDescription = "Summary and visuals",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = vm.border)

        // Compact Pinned Bar (max 3 records, tap cycles & jumps!)
        if (pinnedDocs.isNotEmpty()) {
            val activePin = pinnedDocs[pinIdx % pinnedDocs.size]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(vm.subtle)
                    .clickable {
                        jumpToKey("doc_${activePin.id}")
                        pinIdx = (pinIdx + 1) % pinnedDocs.size
                    }
                    .padding(horizontal = VaultSpace.Md, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(VaultRadius.Pill))
                        .background(MaterialTheme.colorScheme.primary),
                )
                Icon(Icons.Outlined.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pinnedDocs.size > 1) "Pinned (${(pinIdx % pinnedDocs.size) + 1}/${pinnedDocs.size})" else "Pinned",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${activePin.displayTitle} · ${shortDateLabel(activePin.effectiveDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text("Jump →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = vm.border)
        }

        // Collapsible Search + Faceted Filter Chips
        AnimatedVisibility(
            visible = searchOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = VaultSpace.Md, vertical = VaultSpace.Sm),
                verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(VaultRadius.Control))
                            .background(vm.subtle)
                            .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Control))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchText.isEmpty()) {
                                Text("Search ${thread.title}…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BasicTextField(
                                value = searchText,
                                onValueChange = {
                                    searchText = it
                                    matchIdx = 0
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (q.isNotEmpty()) {
                        Text(
                            text = if (matchKeys.isEmpty()) "0" else "${(matchIdx % matchKeys.size) + 1}/${matchKeys.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        IconButton(
                            onClick = {
                                if (matchKeys.isNotEmpty()) {
                                    matchIdx = (matchIdx - 1 + matchKeys.size) % matchKeys.size
                                    jumpToKey(matchKeys[matchIdx])
                                }
                            },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous match", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (matchKeys.isNotEmpty()) {
                                    matchIdx = (matchIdx + 1) % matchKeys.size
                                    jumpToKey(matchKeys[matchIdx])
                                }
                            },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Next match", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ChatFacet.entries) { f ->
                        val active = f == facet
                        Surface(
                            shape = RoundedCornerShape(VaultRadius.Pill),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else vm.border,
                                    RoundedCornerShape(VaultRadius.Pill),
                                )
                                .clip(RoundedCornerShape(VaultRadius.Pill))
                                .clickable { facet = f },
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = vm.border)
        }

        // 1-Tap Category Filter Strip (always reachable right under thread header!)
        if (baseDocs.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = VaultSpace.Md, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
            ) {
                items(ChatFacet.entries) { f ->
                    val active = f == facet
                    Surface(
                        shape = RoundedCornerShape(VaultRadius.Pill),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else vm.border,
                                RoundedCornerShape(VaultRadius.Pill),
                            )
                            .clip(RoundedCornerShape(VaultRadius.Pill))
                            .clickable { facet = f },
                    ) {
                        Text(
                            text = f.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = vm.border)
        }

        // Timeline Stream with subtle geometric health-vault wallpaper (latest at bottom, WhatsApp-style!)
        LazyColumn(
            state = listState,
            reverseLayout = displayEntries.isNotEmpty(),
            contentPadding = PaddingValues(horizontal = VaultSpace.Md, vertical = VaultSpace.Md),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .vaultChatWallpaper(vm.isDark),
        ) {
            if (displayEntries.isEmpty()) {
                item {
                    VaultEmptyState(
                        icon = Icons.Outlined.Description,
                        title = "No messages here yet",
                        subtitle = "Upload a report or add a quick caregiver note below.",
                        actionLabel = "Add Report",
                        onActionClick = onOpenAddSheet,
                    )
                }
            } else {
                items(displayEntries, key = { it.key }) { entry ->
                    val highlighted = highlightKey == entry.key || (matchKeys.isNotEmpty() && matchKeys.getOrNull(matchIdx % matchKeys.size) == entry.key)
                    when (entry) {
                        is TimelineEntry.DateDivider -> {
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.Center) {
                                Surface(
                                    shape = RoundedCornerShape(VaultRadius.Pill),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Pill)),
                                ) {
                                    Text(
                                        text = entry.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        is TimelineEntry.SystemEvent -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                Surface(
                                    shape = RoundedCornerShape(VaultRadius.Pill),
                                    color = vm.subtle,
                                    modifier = Modifier.border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Pill)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            if (entry.isMed) Icons.Outlined.Medication else Icons.Outlined.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(entry.text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        is TimelineEntry.BundleBubble -> {
                            val expanded = expandedBundles[entry.id] == true
                            val isSelected = entry.key in selectedKeys
                            val bShape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vm.isDark) 0.32f else 0.55f)
                                        else Color.Transparent,
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (inSelectMode) toggleSelect(entry.key)
                                        },
                                        onLongClick = { startSelect(entry.key) },
                                    ),
                            ) {
                            Surface(
                                shape = bShape,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .border(
                                        if (highlighted || isSelected) 1.5.dp else 1.dp,
                                        if (highlighted || isSelected) MaterialTheme.colorScheme.primary else vm.border,
                                        bShape,
                                    )
                                    .clip(bShape)
                                    .combinedClickable(
                                        onClick = {
                                            if (inSelectMode) toggleSelect(entry.key)
                                        },
                                        onLongClick = { startSelect(entry.key) },
                                    ),
                            ) {
                                Column(modifier = Modifier.padding(VaultSpace.Md), verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm)) {
                                        VaultIconTile(
                                            icon = Icons.Outlined.FolderOpen,
                                            tint = MaterialTheme.colorScheme.primary,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(entry.meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (isSelected) {
                                            Icon(
                                                Icons.Outlined.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    (if (expanded) entry.docs else entry.docs.take(2)).forEach { d ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(VaultRadius.Control))
                                                .background(vm.subtle)
                                                .combinedClickable(
                                                    onClick = {
                                                        if (inSelectMode) toggleSelect(entry.key) else onOpenDoc(d)
                                                    },
                                                    onLongClick = { startSelect(entry.key) },
                                                )
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = bundleRowTitle(d),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = docTypeLabel(d.docType),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    if (entry.docs.size > 2) {
                                        Text(
                                            text = if (expanded) "Collapse bundle" else "Show all ${entry.docs.size} files",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(VaultRadius.Pill))
                                                .clickable { expandedBundles[entry.id] = !expanded }
                                                .padding(vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            }
                        }

                        is TimelineEntry.DocBubble -> {
                            val d = entry.doc
                            val isPinned = d.id in pinnedDocIds
                            val isSelected = entry.key in selectedKeys
                            val (catFg, catBg) = categoryColors(d.docType, vm.isDark)
                            val shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
                            val borderColor = when {
                                highlighted || isSelected -> MaterialTheme.colorScheme.primary
                                entry.isFlagged -> vm.watchFg.copy(alpha = 0.55f)
                                else -> vm.border
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vm.isDark) 0.32f else 0.55f)
                                        else Color.Transparent,
                                    )
                                    .combinedClickable(
                                        onClick = { if (inSelectMode) toggleSelect(entry.key) else onOpenDoc(d) },
                                        onLongClick = { startSelect(entry.key) },
                                    ),
                            ) {
                            Surface(
                                shape = shape,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .border(if (highlighted || isSelected || entry.isFlagged) 1.5.dp else 1.dp, borderColor, shape)
                                    .clip(shape)
                                    .combinedClickable(
                                        onClick = { if (inSelectMode) toggleSelect(entry.key) else onOpenDoc(d) },
                                        onLongClick = { startSelect(entry.key) },
                                    ),
                            ) {
                                Column(modifier = Modifier.padding(VaultSpace.Md), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = catBg) {
                                            Text(
                                                text = docTypeLabel(d.docType),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = catFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                        if (thread.isAll) {
                                            Text(
                                                text = state.memberMap[d.memberId]?.fullName?.substringBefore(" ") ?: "Family",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        if (isSelected) {
                                            Icon(
                                                Icons.Outlined.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        } else {
                                            Icon(
                                                if (d.visibility.equals("private", true)) Icons.Outlined.Lock else Icons.Outlined.Public,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm)) {
                                        VaultIconTile(icon = chatIconForType(d.docType), tint = catFg, containerColor = catBg)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(d.displayTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            val meta = listOfNotNull(
                                                formatDoctorDisplay(d.doctorName),
                                                d.clinicName?.takeIf { it.isNotBlank() && !d.displayTitle.contains(it, ignoreCase = true) },
                                            ).joinToString(" · ")
                                            if (meta.isNotBlank()) {
                                                Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }

                                    cleanChatSummary(d.aiSummary)?.let { sum ->
                                        Text(sum, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }

                                    if (d.labValues.isNotEmpty()) {
                                        val deltas = labDeltas[d.id].orEmpty()
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            d.labValues.take(3).forEach { lab ->
                                                val (bg, fg) = when (lab.flag?.lowercase()) {
                                                    "high" -> vm.alertBg to vm.alertFg
                                                    "low" -> vm.watchBg to vm.watchFg
                                                    else -> vm.normalBg to vm.normalFg
                                                }
                                                val valText = deltas[lab.test] ?: "${lab.value}${lab.unit.orEmpty()}"
                                                Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = bg) {
                                                    Text(
                                                        text = "${lab.test}: $valText",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = fg,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(shortDateLabel(d.effectiveDate), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Icon(
                                                if (state.offlineNotice == null) Icons.Outlined.DoneAll else Icons.Outlined.Done,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = RoundedCornerShape(VaultRadius.Pill),
                                                color = if (isPinned) MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(VaultRadius.Pill))
                                                    .clickable { onTogglePin(d.id) },
                                            ) {
                                                Box(modifier = Modifier.size(width = 34.dp, height = 30.dp), contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Outlined.PushPin,
                                                        contentDescription = if (isPinned) "Unpin" else "Pin",
                                                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(VaultRadius.Pill),
                                                color = vm.subtle,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(VaultRadius.Pill))
                                                    .clickable {
                                                        replyDoc = d
                                                        noteMode = false
                                                    },
                                            ) {
                                                Box(modifier = Modifier.size(width = 34.dp, height = 30.dp), contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.AutoMirrored.Outlined.Reply,
                                                        contentDescription = "Ask AI about this",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(VaultRadius.Pill),
                                                color = vm.subtle,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(VaultRadius.Pill))
                                                    .clickable { onShareDoc(d) },
                                            ) {
                                                Box(modifier = Modifier.size(width = 34.dp, height = 30.dp), contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Outlined.Share,
                                                        contentDescription = "Share",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }

                        is TimelineEntry.NoteBubble -> {
                            val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
                            val isSelected = entry.key in selectedKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vm.isDark) 0.32f else 0.55f)
                                        else Color.Transparent,
                                    )
                                    .combinedClickable(
                                        onClick = { if (inSelectMode) toggleSelect(entry.key) },
                                        onLongClick = { startSelect(entry.key) },
                                    ),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Surface(
                                    shape = shape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vm.isDark) 0.72f else 0.9f),
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .border(
                                            if (highlighted || isSelected) 1.5.dp else 1.dp,
                                            if (highlighted || isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                            shape,
                                        ),
                                ) {
                                    Column(modifier = Modifier.padding(VaultSpace.Md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                            Text("Caregiver note", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Outlined.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Delete note",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(15.dp).clickable { onDeleteNote(entry.note.id) },
                                                )
                                            }
                                        }
                                        Text(entry.note.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }

                        is TimelineEntry.AiBubble -> {
                            val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
                            val isSelected = entry.key in selectedKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vm.isDark) 0.32f else 0.55f)
                                        else Color.Transparent,
                                    )
                                    .combinedClickable(
                                        onClick = { if (inSelectMode) toggleSelect(entry.key) },
                                        onLongClick = { startSelect(entry.key) },
                                    ),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Surface(
                                    shape = shape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vm.isDark) 0.55f else 0.72f),
                                    modifier = Modifier
                                        .widthIn(max = 310.dp)
                                        .border(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                                            shape,
                                        ),
                                ) {
                                    Column(modifier = Modifier.padding(VaultSpace.Md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                            Text("VaultMed AI", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Outlined.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Text("“${entry.msg.question}”", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(entry.msg.answer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                        if (entry.msg.citeDocId != null && entry.msg.citeLabel != null) {
                                            Surface(
                                                shape = RoundedCornerShape(VaultRadius.Pill),
                                                color = MaterialTheme.colorScheme.surface,
                                                modifier = Modifier
                                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(VaultRadius.Pill))
                                                    .clip(RoundedCornerShape(VaultRadius.Pill))
                                                    .clickable { jumpToKey("doc_${entry.msg.citeDocId}") },
                                            ) {
                                                Text(
                                                    text = "Source: ${entry.msg.citeLabel}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
        }

        // Reply-quote bar when asking AI about a specific report
        AnimatedVisibility(visible = replyDoc != null) {
            replyDoc?.let { r ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(vm.subtle)
                        .padding(horizontal = VaultSpace.Md, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                ) {
                    Box(modifier = Modifier.width(3.dp).height(24.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Asking AI about", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(r.displayTitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { replyDoc = null }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cancel quote", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Expandable pre-scoped Attach menu
        AnimatedVisibility(visible = attachOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = VaultSpace.Md, vertical = VaultSpace.Sm),
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            ) {
                ChatAttachTile(Icons.Outlined.DocumentScanner, "Scan", Modifier.weight(1f)) { attachOpen = false; onOpenAddSheet() }
                ChatAttachTile(Icons.Outlined.UploadFile, "Upload", Modifier.weight(1f)) { attachOpen = false; onOpenAddSheet() }
                ChatAttachTile(Icons.Outlined.Medication, "Med", Modifier.weight(1f)) { attachOpen = false; onOpenMedicines() }
                ChatAttachTile(Icons.Outlined.EditNote, "Note", Modifier.weight(1f)) { attachOpen = false; noteMode = true }
            }
        }

        // Single WhatsApp-style floating pill composer (Send tucked cleanly inside with concentric 5dp gap!)
        val density = LocalDensity.current
        val hapticComposer = LocalHapticFeedback.current
        val imeOpen = WindowInsets.ime.getBottom(density) > 0
        val navBarOnly = WindowInsets.navigationBars.exclude(WindowInsets.ime).asPaddingValues().calculateBottomPadding()
        val composerBottomPad = if (imeOpen) 8.dp else (maxOf(navBarOnly, bottomInset) + 8.dp)
        var composerFocused by remember { mutableStateOf(false) }

        val canSend = draft.trim().isNotEmpty() && !state.aiQuestionBusy
        val aiBusyHere = state.aiQuestionBusy && !noteMode
        val sendBgColor by animateColorAsState(
            targetValue = when {
                canSend || aiBusyHere -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = if (vm.isDark) 0.11f else 0.07f)
            },
            animationSpec = tween(160),
            label = "composerSendBg",
        )
        val sendIconColor by animateColorAsState(
            targetValue = when {
                canSend || aiBusyHere -> MaterialTheme.colorScheme.onPrimary
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f)
            },
            animationSpec = tween(160),
            label = "composerSendIcon",
        )
        val sendScale by animateFloatAsState(
            targetValue = if (canSend) 1f else 0.94f,
            animationSpec = VaultMotionTokens.spatialBouncy(),
            label = "composerSendScale",
        )
        val pillBorderColor by animateColorAsState(
            targetValue = if (composerFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else vm.border,
            animationSpec = tween(150),
            label = "composerPillBorder",
        )
        val submitDraft = {
            val text = draft.trim()
            if (text.isNotEmpty() && !state.aiQuestionBusy) {
                hapticComposer.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (noteMode) {
                    onAddNote(text)
                } else {
                    onAskAiInThread(text, replyDoc)
                    replyDoc = null
                }
                draft = ""
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .vaultChatWallpaper(vm.isDark)
                .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = composerBottomPad),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, pillBorderColor, RoundedCornerShape(26.dp))
                    .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Mode toggle (AI / Note)
                Surface(
                    shape = CircleShape,
                    color = if (noteMode) vm.normalBg else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            hapticComposer.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            noteMode = !noteMode
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (noteMode) Icons.Outlined.EditNote else Icons.Outlined.AutoAwesome,
                            contentDescription = if (noteMode) "Note mode" else "AI mode",
                            tint = if (noteMode) vm.normalFg else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                // Multi-line text input (expands smoothly up to 4 lines)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 4.dp, vertical = 9.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = if (noteMode) "Add caregiver note…" else "Ask AI about ${thread.title.substringBefore(" ")}…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = false,
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(onSend = { submitDraft() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { composerFocused = it.isFocused },
                    )
                }

                // Attach icon tucked right before Send (just like WhatsApp!)
                IconButton(
                    onClick = { attachOpen = !attachOpen },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        Icons.Outlined.AttachFile,
                        contentDescription = "Attach",
                        tint = if (attachOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Embedded concentric circular Send button (muted when empty, Lagoon active when text ready!)
                Surface(
                    shape = CircleShape,
                    color = sendBgColor,
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            scaleX = sendScale
                            scaleY = sendScale
                        }
                        .clip(CircleShape)
                        .clickable(enabled = canSend) { submitDraft() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (aiBusyHere) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = sendIconColor,
                            )
                        } else {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                contentDescription = if (canSend) "Send" else "Type a message to send",
                                tint = sendIconColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatAttachTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    Surface(
        shape = RoundedCornerShape(VaultRadius.Control),
        color = vm.subtle,
        modifier = modifier
            .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Control))
            .clip(RoundedCornerShape(VaultRadius.Control))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}
