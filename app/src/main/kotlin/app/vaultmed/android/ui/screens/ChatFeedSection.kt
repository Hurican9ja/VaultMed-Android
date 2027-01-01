package app.vaultmed.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vaultmed.android.data.DocFilter
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.data.docTypeLabel
import app.vaultmed.android.data.formatPrettyDate
import app.vaultmed.android.ui.components.StaggeredEntry
import app.vaultmed.android.ui.components.VaultEmptyState
import app.vaultmed.android.ui.components.VaultIconSize
import app.vaultmed.android.ui.components.VaultIconTile
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSectionHeader
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.main.VaultUiState
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import app.vaultmed.android.ui.theme.categoryColors

private fun chatDocIcon(docType: String): ImageVector = when (docType.lowercase()) {
    "lab" -> Icons.Outlined.Biotech
    "prescription" -> Icons.Outlined.Medication
    "discharge" -> Icons.Outlined.LocalHospital
    "scan" -> Icons.Outlined.Visibility
    "bill" -> Icons.AutoMirrored.Outlined.ReceiptLong
    else -> Icons.Outlined.Description
}

private val CHAT_QUICK_PROMPTS = listOf(
    "Latest HbA1c?",
    "Active medicines?",
    "Next doctor visit?",
)

/**
 * Rich conversational Family Feed for `FrontendMode.CHAT`:
 * member threads, quick Ask AI prompts, date dividers, avatar bubbles, lab flags, and inline actions.
 */
fun LazyListScope.chatFeedContent(
    state: VaultUiState,
    selectedThreadId: String?,
    onSelectThread: (String?) -> Unit,
    onSwitchToBento: () -> Unit,
    onOpenDoc: (DocumentDto) -> Unit,
    onShareDoc: (DocumentDto) -> Unit,
    onOpenDoctorCard: (MemberDto) -> Unit,
    onAskAi: (String) -> Unit,
    onOpenAddSheet: () -> Unit,
) {
    val activeMember = selectedThreadId?.let { state.memberMap[it] }
    val threadDocs = if (selectedThreadId == null) {
        state.snapshot.documents
    } else {
        state.snapshot.documents.filter { it.memberId == selectedThreadId }
    }

    // Header
    item(key = "chat_header") {
        VaultSectionHeader(
            title = activeMember?.let { "${it.fullName.substringBefore(" ")}'s Feed (${threadDocs.size})" }
                ?: "Family Feed (${threadDocs.size})",
            actionLabel = "Bento Home",
            onActionClick = onSwitchToBento,
        )
    }

    // Thread strip (All + Family member avatars with counts)
    if (state.snapshot.members.isNotEmpty()) {
        item(key = "chat_threads") {
            val vm = LocalVaultMedColors.current
            LazyRow(horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm)) {
                item(key = "thread_all") {
                    val selected = selectedThreadId == null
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
                            .clickable { onSelectThread(null) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = VaultSpace.Md),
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
                                text = "All (${state.snapshot.documents.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                items(state.snapshot.members, key = { it.id }) { member ->
                    val selected = selectedThreadId == member.id
                    val count = state.snapshot.documents.count { it.memberId == member.id }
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
                            .clickable { onSelectThread(if (selected) null else member.id) },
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
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = "$firstName · $count",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }

    // Compact member context card when inside a specific thread
    if (activeMember != null) {
        item(key = "chat_member_banner") {
            val vm = LocalVaultMedColors.current
            val meds = state.activeMedicines.count { it.memberId == activeMember.id }
            Surface(
                shape = RoundedCornerShape(VaultRadius.Card),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vm.isDark) 0.55f else 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), RoundedCornerShape(VaultRadius.Card))
                    .clip(RoundedCornerShape(VaultRadius.Card))
                    .clickable { onOpenDoctorCard(activeMember) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = VaultSpace.Md, vertical = VaultSpace.Sm),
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
                        text = "${activeMember.fullName} · $meds active meds",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Doctor Card →",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }

    // Quick Ask AI prompt chips
    item(key = "chat_prompts") {
        val vm = LocalVaultMedColors.current
        LazyRow(horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm)) {
            items(CHAT_QUICK_PROMPTS) { prompt ->
                Surface(
                    shape = RoundedCornerShape(VaultRadius.Pill),
                    color = vm.subtle,
                    modifier = Modifier
                        .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Pill))
                        .clip(RoundedCornerShape(VaultRadius.Pill))
                        .clickable { onAskAi(prompt) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = VaultSpace.Md, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    if (threadDocs.isEmpty()) {
        item(key = "chat_empty") {
            VaultEmptyState(
                icon = Icons.Outlined.Description,
                title = "No messages in this thread yet",
                subtitle = if (activeMember != null) {
                    "Upload a report for ${activeMember.fullName} to start their feed."
                } else {
                    "Scan a report or share a PDF to start the family feed."
                },
                actionLabel = "Add Report",
                onActionClick = onOpenAddSheet,
            )
        }
        return
    }

    val byDate = threadDocs.groupBy {
        it.effectiveDate.takeIf { d -> d.isNotBlank() }?.let(::formatPrettyDate) ?: "Undated"
    }
    var bubbleIdx = 0
    byDate.forEach { (dateLabel, docs) ->
        item(key = "chat_date_$dateLabel") {
            val vm = LocalVaultMedColors.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = VaultSpace.Xs),
                horizontalArrangement = Arrangement.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(VaultRadius.Pill),
                    color = vm.subtle,
                    modifier = Modifier.border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Pill)),
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = VaultSpace.Md, vertical = VaultSpace.Xs),
                    )
                }
            }
        }
        items(docs, key = { "chat_${it.id}" }) { doc ->
            val currentIdx = bubbleIdx++
            val member = state.memberMap[doc.memberId]
            StaggeredEntry(index = currentIdx.coerceAtMost(8)) {
                ChatDocumentBubble(
                    doc = doc,
                    memberName = member?.fullName ?: "Family",
                    initials = member?.initials ?: "FM",
                    onOpen = { onOpenDoc(doc) },
                    onShare = { onShareDoc(doc) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatDocumentBubble(
    doc: DocumentDto,
    memberName: String,
    initials: String,
    onOpen: () -> Unit,
    onShare: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val (catFg, catBg) = categoryColors(doc.docType, vm.isDark)
    val bubbleShape = RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 18.dp,
        bottomEnd = 18.dp,
        bottomStart = 18.dp,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
    ) {
        // Sender avatar
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        // Speech bubble card
        Surface(
            shape = bubbleShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier
                .weight(1f)
                .border(1.dp, vm.border, bubbleShape)
                .clip(bubbleShape)
                .clickable(onClick = onOpen),
        ) {
            Column(
                modifier = Modifier.padding(VaultSpace.Md),
                verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
            ) {
                // Sender + doc type badge + visibility icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Xs),
                ) {
                    Text(
                        text = memberName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(VaultRadius.Pill),
                        color = catBg,
                    ) {
                        Text(
                            text = docTypeLabel(doc.docType),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = catFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Icon(
                        imageVector = if (doc.visibility.equals("private", ignoreCase = true)) {
                            Icons.Outlined.Lock
                        } else {
                            Icons.Outlined.Public
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                }

                // Attachment preview strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VaultRadius.Control))
                        .background(vm.subtle)
                        .padding(VaultSpace.Sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
                ) {
                    VaultIconTile(
                        icon = chatDocIcon(doc.docType),
                        tint = catFg,
                        containerColor = catBg,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = listOfNotNull(
                            doc.doctorName?.takeIf { it.isNotBlank() }?.let { "Dr. $it" },
                            doc.clinicName?.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Summary snippet (if AI parsed one)
                if (!doc.aiSummary.isNullOrBlank()) {
                    Text(
                        text = doc.aiSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Lab value chips (up to 3)
                if (doc.labValues.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        doc.labValues.take(3).forEach { lab ->
                            val (bg, fg) = when (lab.flag?.lowercase()) {
                                "high" -> vm.alertBg to vm.alertFg
                                "low" -> vm.watchBg to vm.watchFg
                                else -> vm.normalBg to vm.normalFg
                            }
                            Surface(
                                shape = RoundedCornerShape(VaultRadius.Pill),
                                color = bg,
                            ) {
                                Text(
                                    text = "${lab.test}: ${lab.value}${lab.unit.orEmpty()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                // Footer: date + quick Share / Open actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = doc.effectiveDate.takeIf { it.isNotBlank() }?.let(::formatPrettyDate) ?: "Undated",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(VaultRadius.Pill))
                                .clickable(onClick = onShare)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = "Share",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(VaultRadius.Pill))
                                .clickable(onClick = onOpen)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = "Open",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
