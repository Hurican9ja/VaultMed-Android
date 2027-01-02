package app.vaultmed.android.ui.screens

import android.app.Activity
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.data.MedicineDto
import app.vaultmed.android.data.docTypeLabel
import app.vaultmed.android.data.foodNoteLabel
import app.vaultmed.android.data.formatPrettyDate
import app.vaultmed.android.data.timingLabel
import app.vaultmed.android.ui.components.StaggeredEntry
import app.vaultmed.android.ui.components.StatusKind
import app.vaultmed.android.ui.components.StatusPill
import app.vaultmed.android.ui.components.VaultConfirmDialog
import app.vaultmed.android.ui.components.VaultMotionTokens
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.theme.LocalVaultMedColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportDetailSheet(
    doc: DocumentDto,
    memberName: String,
    openingFile: Boolean,
    onDismiss: () -> Unit,
    onPreviewFile: (title: String, path: String, mimeType: String) -> Unit,
    onOpenFileExternal: (path: String, mimeType: String) -> Unit,
    onShareSummary: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onAddToCalendar: () -> Unit = {},
) {
    val vm = LocalVaultMedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        VaultConfirmDialog(
            title = "Move to Recently Deleted?",
            message = "You can restore \"${doc.displayTitle}\" anytime from Settings → Recently Deleted.",
            confirmLabel = "Move to Trash",
            onConfirm = onDelete,
            onDismiss = { confirmDelete = false },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VaultSpace.Lg)
                .padding(bottom = VaultSpace.Xl)
                .animateContentSize(VaultMotionTokens.spatialDefault()),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Md),
        ) {
            StaggeredEntry(index = 0) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = docTypeLabel(doc.docType),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = doc.displayTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = listOfNotNull(
                        memberName.takeIf { it.isNotBlank() },
                        doc.effectiveDate.takeIf { it.isNotBlank() }?.let(::formatPrettyDate),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            }

            // Metadata Rows
            val metaPairs = listOfNotNull(
                doc.doctorName?.takeIf { it.isNotBlank() }?.let { Icons.Outlined.Person to "Dr. ${it.removePrefix("Dr. ").removePrefix("Dr ")}" },
                doc.clinicName?.takeIf { it.isNotBlank() }?.let { Icons.Outlined.LocalHospital to it },
                doc.followUpDate?.takeIf { it.isNotBlank() }?.let { Icons.Outlined.CalendarMonth to "Follow-up: ${formatPrettyDate(it)}" },
            )
            if (metaPairs.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = vm.subtle,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        metaPairs.forEach { (icon, text) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(text = text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            if (!doc.aiSummary.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Summary", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = doc.aiSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (doc.labValues.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lab Results (${doc.labValues.size})", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, vm.border, RoundedCornerShape(20.dp)),
                    ) {
                        Column {
                            doc.labValues.forEachIndexed { idx, lab ->
                                if (idx > 0) HorizontalDivider(color = vm.border)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lab.test, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        if (!lab.refRange.isNullOrBlank()) {
                                            Text(
                                                "Ref: ${lab.refRange}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${lab.value}${lab.unit?.let { " $it" } ?: ""}",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        when (lab.flag?.lowercase()) {
                                            "high" -> StatusPill("High", StatusKind.ALERT)
                                            "low" -> StatusPill("Low", StatusKind.WATCH)
                                            "normal" -> StatusPill("Normal", StatusKind.NORMAL)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (doc.medicineTags.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Medicines Mentioned", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        doc.medicineTags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = tag.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (!doc.note.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Notes", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = doc.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Primary actions: In-app native preview + external open + Share summary
            if (doc.files.isNotEmpty()) {
                doc.files.sortedBy { it.pageOrder }.forEachIndexed { i, file ->
                    val label = if (doc.files.size == 1) "View Original Report" else "View Page ${i + 1}"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onPreviewFile(doc.displayTitle, file.path, file.mimeType) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(label, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { onOpenFileExternal(file.path, file.mimeType) },
                            enabled = !openingFile,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            if (openingFile && i == 0) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open externally", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onShareSummary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share Summary")
            }

            if (!doc.followUpDate.isNullOrBlank()) {
                OutlinedButton(
                    onClick = onAddToCalendar,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add Follow-Up to Calendar")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(VaultSpace.Sm), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(VaultRadius.Control),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(VaultSpace.Sm))
                    Text("Edit")
                }
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    shape = RoundedCornerShape(VaultRadius.Control),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = vm.alertFg),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(VaultSpace.Sm))
                    Text("Delete")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DoctorCardSheet(
    member: MemberDto,
    docs: List<DocumentDto>,
    meds: List<MedicineDto>,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeMeds = meds.filter { it.active }
    val activity = LocalContext.current as? Activity

    // Auto-boost screen brightness for effortless doctor reading; restore on exit
    DisposableEffect(Unit) {
        val window = activity?.window
        val previous = window?.attributes?.screenBrightness
        if (window != null) {
            val lp = window.attributes
            lp.screenBrightness = 0.9f
            window.attributes = lp
        }
        onDispose {
            if (window != null && previous != null) {
                val lp = window.attributes
                lp.screenBrightness = previous
                window.attributes = lp
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VaultSpace.Lg)
                .padding(bottom = VaultSpace.Xl)
                .animateContentSize(VaultMotionTokens.spatialDefault()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "SHOW TO DOCTOR",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = member.fullName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "${docs.size} reports · ${activeMeds.size} active medicines",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }

            if (member.conditions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Known Conditions", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        member.conditions.forEach { cond ->
                            Surface(shape = RoundedCornerShape(VaultRadius.Pill), color = vm.subtle) {
                                Text(
                                    text = cond,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = VaultSpace.Md, vertical = VaultSpace.Xs),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Current Medicines (${activeMeds.size})", style = MaterialTheme.typography.titleMedium)
                if (activeMeds.isEmpty()) {
                    Text(
                        "No active medicines recorded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = vm.subtle,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            activeMeds.forEach { med ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Medication,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "${med.brandName}${med.strength?.let { " $it" } ?: ""}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        val details = listOfNotNull(
                                            med.timing.joinToString(" · ") { timingLabel(it) }.takeIf { it.isNotBlank() },
                                            foodNoteLabel(med.foodNote).takeIf { it.isNotBlank() },
                                        ).joinToString(" — ")
                                        if (details.isNotBlank()) {
                                            Text(
                                                text = details,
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
            }

            if (docs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recent Reports", style = MaterialTheme.typography.titleMedium)
                    docs.take(5).forEach { doc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(vm.subtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = doc.displayTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = doc.effectiveDate.takeIf { it.isNotBlank() }?.let(::formatPrettyDate).orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onShare,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share Health Card", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
