package app.vaultmed.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.AllowedEmailDto
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.DocumentUpdateDto
import app.vaultmed.android.data.MedicineDto
import app.vaultmed.android.data.MedicineUpsertDto
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.data.docTypeLabel
import app.vaultmed.android.data.foodNoteLabel
import app.vaultmed.android.data.formatPrettyDate
import app.vaultmed.android.data.timingLabel
import app.vaultmed.android.ui.components.SlidingSegmentedPill
import app.vaultmed.android.ui.components.StaggeredEntry
import app.vaultmed.android.ui.components.VaultConfirmDialog
import app.vaultmed.android.ui.components.VaultMotionTokens
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.theme.LocalVaultMedColors

// ═════════════════════════════════════════════════════════════════════════════
// 1. MEDICINES MANAGER (Daily Routine + Full List + Add/Toggle/Delete)
// ═════════════════════════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicinesSheet(
    members: List<MemberDto>,
    medicines: List<MedicineDto>,
    memberMap: Map<String, MemberDto>,
    onCreate: (MedicineUpsertDto) -> Unit,
    onToggleActive: (MedicineDto) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIdx by remember { mutableIntStateOf(0) } // 0=Routine, 1=All, 2=Add

    // Add form state
    var selectedMemberId by remember(members) { mutableStateOf(members.firstOrNull()?.id.orEmpty()) }
    var brandName by remember { mutableStateOf("") }
    var strength by remember { mutableStateOf("") }
    var timingSet by remember { mutableStateOf(setOf("morning")) }
    var foodNote by remember { mutableStateOf("after_food") }

    var pendingDeleteMed by remember { mutableStateOf<MedicineDto?>(null) }
    pendingDeleteMed?.let { med ->
        VaultConfirmDialog(
            title = "Delete Medicine?",
            message = "Remove \"${med.brandName}\" from your family medicines?",
            onConfirm = { onDelete(med.id) },
            onDismiss = { pendingDeleteMed = null },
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
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VaultSpace.Lg)
                .padding(bottom = VaultSpace.Xl),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Md),
        ) {
            Text("Medicines", style = MaterialTheme.typography.headlineMedium)

            SlidingSegmentedPill(
                options = listOf("Routine", "All (${medicines.size})", "Add"),
                selectedIndex = tabIdx,
                onSelect = { tabIdx = it },
            )

            AnimatedContent(
                targetState = tabIdx,
                transitionSpec = {
                    (fadeIn(tween(150)) + expandVertically(VaultMotionTokens.spatialFast())) togetherWith
                        fadeOut(tween(110))
                },
                label = "medsTabTransition",
            ) { activeTabIdx ->
            Column(verticalArrangement = Arrangement.spacedBy(VaultSpace.Md)) {
            when (activeTabIdx) {
                0 -> {
                    val active = medicines.filter { it.active }
                    if (active.isEmpty()) {
                        Text(
                            "No active medicines yet. Tap Add above to record one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        listOf("morning", "afternoon", "night").forEach { slot ->
                            val slotMeds = active.filter { m -> m.timing.any { it.equals(slot, true) } }
                            if (slotMeds.isNotEmpty()) {
                                Text(
                                    text = timingLabel(slot).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                slotMeds.forEach { med ->
                                    MedicineManageRow(
                                        med = med,
                                        memberName = memberMap[med.memberId]?.fullName.orEmpty(),
                                        onToggleActive = { onToggleActive(med) },
                                        onDelete = { pendingDeleteMed = med },
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (medicines.isEmpty()) {
                        Text("No medicines saved.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        medicines.forEach { med ->
                            MedicineManageRow(
                                med = med,
                                memberName = memberMap[med.memberId]?.fullName.orEmpty(),
                                onToggleActive = { onToggleActive(med) },
                                onDelete = { pendingDeleteMed = med },
                            )
                        }
                    }
                }

                2 -> {
                    if (members.isEmpty()) {
                        Text("Add a family member first.", color = vm.alertFg)
                    } else {
                        Text("For Family Member", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(members, key = { it.id }) { m ->
                                val sel = m.id == selectedMemberId
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) MaterialTheme.colorScheme.primary else vm.subtle,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { selectedMemberId = m.id },
                                ) {
                                    Text(
                                        text = m.fullName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = brandName,
                            onValueChange = { brandName = it },
                            label = { Text("Medicine name") },
                            placeholder = { Text("e.g. Glycomet-GP 1") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = strength,
                            onValueChange = { strength = it },
                            label = { Text("Strength / Dose (optional)") },
                            placeholder = { Text("e.g. 500mg · 1 tab") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text("Timing", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("morning", "afternoon", "night").forEach { slot ->
                                val sel = slot in timingSet
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            timingSet = if (sel && timingSet.size > 1) timingSet - slot else timingSet + slot
                                        },
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = timingLabel(slot),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("before_food" to "Before food", "after_food" to "After food").forEach { (key, lbl) ->
                                val sel = key == foodNote
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { foodNote = key },
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = {
                                onCreate(
                                    MedicineUpsertDto(
                                        memberId = selectedMemberId,
                                        brandName = brandName.trim(),
                                        strength = strength.trim().takeIf { it.isNotBlank() },
                                        timing = timingSet.toList(),
                                        foodNote = foodNote,
                                    ),
                                )
                                brandName = ""
                                strength = ""
                                tabIdx = 0
                            },
                            enabled = brandName.isNotBlank() && selectedMemberId.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Medicine")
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
private fun MedicineManageRow(
    med: MedicineDto,
    memberName: String,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = vm.subtle,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Medication, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${med.brandName}${med.strength?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""}",
                    style = MaterialTheme.typography.titleMedium,
                )
                val info = listOfNotNull(
                    memberName.takeIf { it.isNotBlank() },
                    foodNoteLabel(med.foodNote).takeIf { it.isNotBlank() },
                    if (!med.active) "Paused" else null,
                ).joinToString(" · ")
                if (info.isNotBlank()) {
                    Text(info, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Switch(checked = med.active, onCheckedChange = { onToggleActive() })
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete medicine", tint = vm.alertFg)
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// 2. ADD / EDIT FAMILY MEMBER SHEET
// ═════════════════════════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberEditorSheet(
    editing: MemberDto?,
    onSave: (fullName: String, conditionsText: String, notes: String) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editing) { mutableStateOf(editing?.fullName.orEmpty()) }
    var conditions by remember(editing) { mutableStateOf(editing?.conditions?.joinToString(", ").orEmpty()) }
    var notes by remember(editing) { mutableStateOf(editing?.notes.orEmpty()) }

    var confirmRemove by remember { mutableStateOf(false) }
    if (confirmRemove && editing != null && onDelete != null) {
        VaultConfirmDialog(
            title = "Remove Member?",
            message = "Remove \"${editing.fullName}\" from your family list?",
            confirmLabel = "Remove",
            onConfirm = {
                onDelete(editing.id)
                onDismiss()
            },
            onDismiss = { confirmRemove = false },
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
                .animateContentSize(VaultMotionTokens.spatialDefault())
                .padding(horizontal = VaultSpace.Lg)
                .padding(bottom = VaultSpace.Xl),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Md),
        ) {
            StaggeredEntry(index = 0) {
                Text(
                    text = if (editing != null) "Edit Family Member" else "Add Family Member",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = conditions,
                onValueChange = { conditions = it },
                label = { Text("Conditions (comma-separated)") },
                placeholder = { Text("e.g. Diabetes, BP, Cataract") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Allergies / Notes (optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSave(name, conditions, notes) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(if (editing != null) "Save Changes" else "Add Member")
            }
            if (editing != null && onDelete != null) {
                OutlinedButton(
                    onClick = { confirmRemove = true },
                    shape = RoundedCornerShape(VaultRadius.Control),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = vm.alertFg),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Remove Member")
                }
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// 3. EDIT REPORT METADATA & VISIBILITY SHEET
// ═════════════════════════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditReportSheet(
    doc: DocumentDto,
    onSave: (DocumentUpdateDto) -> Unit,
    onDismiss: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var docType by remember(doc) { mutableStateOf(doc.docType) }
    var docDate by remember(doc) { mutableStateOf(doc.docDate.orEmpty()) }
    var doctor by remember(doc) { mutableStateOf(doc.doctorName.orEmpty()) }
    var clinic by remember(doc) { mutableStateOf(doc.clinicName.orEmpty()) }
    var note by remember(doc) { mutableStateOf(doc.note.orEmpty()) }
    var visibility by remember(doc) { mutableStateOf(doc.visibility.ifBlank { "public" }) }

    val types = listOf("lab" to "Lab", "prescription" to "Rx", "discharge" to "Discharge", "scan" to "Scan", "bill" to "Bill", "other" to "Other")
    val visOptions = listOf("public" to "Family", "space" to "Space", "private" to "Only Me")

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
                .animateContentSize(VaultMotionTokens.spatialDefault())
                .padding(horizontal = VaultSpace.Lg)
                .padding(bottom = VaultSpace.Xl),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StaggeredEntry(index = 0) {
                Text("Edit Report", style = MaterialTheme.typography.headlineMedium)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                types.forEach { (key, label) ->
                    val sel = key == docType
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) MaterialTheme.colorScheme.primary else vm.subtle,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { docType = key },
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            Text("Who can see this?", style = MaterialTheme.typography.labelLarge)
            SlidingSegmentedPill(
                options = visOptions.map { it.second },
                selectedIndex = visOptions.indexOfFirst { it.first == visibility }.coerceAtLeast(0),
                onSelect = { visibility = visOptions[it].first },
            )

            OutlinedTextField(
                value = docDate,
                onValueChange = { docDate = it },
                label = { Text("Report date (YYYY-MM-DD)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = doctor,
                onValueChange = { doctor = it },
                label = { Text("Doctor name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = clinic,
                onValueChange = { clinic = it },
                label = { Text("Clinic / Hospital / Lab") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note") },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onSave(
                        DocumentUpdateDto(
                            docType = docType,
                            docDate = docDate.trim().takeIf { it.isNotBlank() },
                            doctorName = doctor.trim().takeIf { it.isNotBlank() },
                            clinicName = clinic.trim().takeIf { it.isNotBlank() },
                            note = note.trim().takeIf { it.isNotBlank() },
                            visibility = visibility,
                        ),
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Save Changes")
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// 4. RECENTLY DELETED (TRASH) SHEET
// ═════════════════════════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashSheet(
    docs: List<DocumentDto>,
    busy: Boolean,
    onRestore: (String) -> Unit,
    onDeleteForever: (DocumentDto) -> Unit,
    onDismiss: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingPermanentDelete by remember { mutableStateOf<DocumentDto?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .animateContentSize(VaultMotionTokens.spatialDefault())
                .padding(horizontal = VaultSpace.Lg)
                .padding(bottom = VaultSpace.Xl),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Md),
        ) {
            StaggeredEntry(index = 0) {
                Text("Recently Deleted", style = MaterialTheme.typography.headlineMedium)
            }
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else if (docs.isEmpty()) {
                StaggeredEntry(index = 1) {
                    Text("Trash is empty.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                docs.forEachIndexed { idx, doc ->
                    StaggeredEntry(index = (idx + 1).coerceAtMost(8)) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = vm.subtle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(VaultMotionTokens.spatialDefault()),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.displayTitle, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${docTypeLabel(doc.docType)} · ${formatPrettyDate(doc.effectiveDate)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onRestore(doc.id) }) {
                                        Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = {
                                        pendingPermanentDelete = if (pendingPermanentDelete?.id == doc.id) null else doc
                                    }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete forever", tint = vm.alertFg)
                                    }
                                }
                                AnimatedVisibility(
                                    visible = pendingPermanentDelete?.id == doc.id,
                                    enter = expandVertically(VaultMotionTokens.spatialDefault()) + fadeIn(tween(140)),
                                    exit = shrinkVertically(VaultMotionTokens.spatialFast()) + fadeOut(tween(100)),
                                ) {
                                    Box(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                                        app.vaultmed.android.ui.components.HoldToDeleteButton(
                                            label = "Hold to Delete Forever",
                                            onConfirmed = {
                                                onDeleteForever(doc)
                                                pendingPermanentDelete = null
                                            },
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

// ═════════════════════════════════════════════════════════════════════════════
// 5. ADMIN: ALLOWED FAMILY EMAILS SHEET
// ═════════════════════════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllowedEmailsSheet(
    entries: List<AllowedEmailDto>,
    members: List<MemberDto> = emptyList(),
    busy: Boolean,
    statusMessage: String? = null,
    onAdd: (email: String, label: String) -> Unit,
    onToggleOwnSpace: (AllowedEmailDto) -> Unit,
    onRemove: (String) -> Unit,
    onApproveLink: (memberId: String, approve: Boolean) -> Unit = { _, _ -> },
    onLinkAccount: (email: String, memberId: String?) -> Unit = { _, _ -> },
    onMergeMembers: (sourceId: String, targetId: String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newEmail by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }
    var mergeSourceId by remember { mutableStateOf<String?>(null) }
    var mergeTargetId by remember { mutableStateOf<String?>(null) }
    val pendingLinkMembers = members.filter { !it.linkRequestedBy.isNullOrBlank() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .heightIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .animateContentSize(VaultMotionTokens.spatialDefault())
                .padding(horizontal = VaultSpace.Lg)
                .padding(bottom = VaultSpace.Xl),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StaggeredEntry(index = 0) {
                Text("Accounts & Access", style = MaterialTheme.typography.headlineMedium)
            }

            AnimatedVisibility(
                visible = !statusMessage.isNullOrBlank(),
                enter = expandVertically(VaultMotionTokens.spatialDefault()) + fadeIn(tween(140)),
                exit = shrinkVertically(VaultMotionTokens.spatialFast()) + fadeOut(tween(100)),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = statusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            if (pendingLinkMembers.isNotEmpty()) {
                HorizontalDivider(color = vm.border)
                Text("Pending Profile Link Requests", style = MaterialTheme.typography.titleMedium)
                pendingLinkMembers.forEach { pm ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Request to link: ${pm.fullName}", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { onApproveLink(pm.id, true) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) { Text("Approve") }
                                OutlinedButton(
                                    onClick = { onApproveLink(pm.id, false) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) { Text("Decline") }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = newEmail,
                onValueChange = { newEmail = it },
                label = { Text("Family email") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = newLabel,
                onValueChange = { newLabel = it },
                label = { Text("Full name (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onAdd(newEmail, newLabel)
                    newEmail = ""
                    newLabel = ""
                },
                enabled = newEmail.contains("@"),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Person")
            }

            HorizontalDivider(color = vm.border)

            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp))
            } else {
                entries.forEach { entry ->
                    Surface(shape = RoundedCornerShape(12.dp), color = vm.subtle, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.label?.takeIf { it.isNotBlank() } ?: entry.email, style = MaterialTheme.typography.titleMedium)
                                    Text(entry.email, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (entry.role != "admin") {
                                    TextButton(onClick = { onRemove(entry.email) }) {
                                        Text("Remove", color = vm.alertFg)
                                    }
                                }
                            }
                            if (entry.role != "admin") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Own Space permission", style = MaterialTheme.typography.labelMedium)
                                    Switch(checked = entry.canCreateSpace, onCheckedChange = { onToggleOwnSpace(entry) })
                                }
                            }
                            if (members.isNotEmpty()) {
                                Text(
                                    "Tap a profile to link (must sign in once first):",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    members.forEach { m ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .border(1.dp, vm.borderStrong, RoundedCornerShape(999.dp))
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { onLinkAccount(entry.email, m.id) },
                                        ) {
                                            Text(
                                                text = m.fullName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (members.size >= 2) {
                HorizontalDivider(color = vm.border)
                Text("Merge Duplicate Profiles", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Moves all reports & medicines from the duplicate profile into the kept one.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    members.forEach { m ->
                        val isSrc = mergeSourceId == m.id
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSrc) vm.alertBg else vm.subtle,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                mergeSourceId = if (isSrc) null else m.id
                                if (mergeTargetId == m.id) mergeTargetId = null
                            },
                        ) {
                            Text(
                                text = "From: ${m.fullName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSrc) vm.alertFg else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = mergeSourceId != null,
                    enter = expandVertically(VaultMotionTokens.spatialDefault()) + fadeIn(tween(140)),
                    exit = shrinkVertically(VaultMotionTokens.spatialFast()) + fadeOut(tween(100)),
                ) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        members.filter { it.id != mergeSourceId }.forEach { m ->
                            val isTgt = mergeTargetId == m.id
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isTgt) MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                                modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { mergeTargetId = m.id },
                            ) {
                                Text(
                                    text = "Into: ${m.fullName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isTgt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = mergeSourceId != null && mergeTargetId != null,
                    enter = expandVertically(VaultMotionTokens.spatialDefault()) + fadeIn(tween(140)),
                    exit = shrinkVertically(VaultMotionTokens.spatialFast()) + fadeOut(tween(100)),
                ) {
                    app.vaultmed.android.ui.components.HoldToDeleteButton(
                        label = "Hold to Merge Profiles",
                        holdingLabel = "Merging…",
                        onConfirmed = {
                            val src = mergeSourceId
                            val tgt = mergeTargetId
                            if (src != null && tgt != null) {
                                onMergeMembers(src, tgt)
                            }
                            mergeSourceId = null
                            mergeTargetId = null
                        },
                    )
                }
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// 6. HELP & SIMPLE GUIDE SHEET
// ═════════════════════════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpGuideSheet(
    onReplayTour: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(bottom = VaultSpace.Xl),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Sm),
        ) {
            Text("Simple Guide", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            StaggeredEntry(index = 0) {
                HelpLine("Add a report", "Tap + in the bottom bar to scan with your camera or pick photos/PDFs. Works offline too!", initiallyExpanded = true)
            }
            StaggeredEntry(index = 1) {
                HelpLine("Share from WhatsApp", "Open any report in WhatsApp → Share → VaultMed to file it in one tap.")
            }
            StaggeredEntry(index = 2) {
                HelpLine("Ask AI about records", "Type a question (e.g. \"latest blood sugar\") in the Home search box or inside any Chat thread.")
            }
            StaggeredEntry(index = 3) {
                HelpLine("Show Doctor Card", "Open Family → Doctor Card for a crisp summary of conditions, active medicines, and recent reports.")
            }
            StaggeredEntry(index = 4) {
                HelpLine("Medicine Reminders", "Turn on Daily Medicine Reminders in Settings for Morning, Afternoon & Night alerts.")
            }
            if (onReplayTour != null) {
                Spacer(Modifier.height(VaultSpace.Sm))
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onReplayTour()
                    },
                    shape = RoundedCornerShape(VaultRadius.Control),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Replay Welcome Tour")
                }
            }
        }
    }
}

@Composable
private fun HelpLine(
    title: String,
    body: String,
    initiallyExpanded: Boolean = false,
) {
    val vm = LocalVaultMedColors.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = VaultMotionTokens.spatialFast(),
        label = "helpChevron",
    )
    Surface(
        shape = RoundedCornerShape(VaultRadius.Control),
        color = vm.subtle,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VaultRadius.Control))
            .clickable { expanded = !expanded }
            .animateContentSize(VaultMotionTokens.spatialDefault()),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(
                    Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp).rotate(chevronRot),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(VaultMotionTokens.spatialDefault()) + fadeIn(tween(140)),
                exit = shrinkVertically(VaultMotionTokens.spatialFast()) + fadeOut(tween(100)),
            ) {
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
