package app.vaultmed.android.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.ExtractedReportFields
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.data.StagedLocalFile
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ADD_DOC_TYPES = listOf(
    "lab" to "Lab Test",
    "prescription" to "Rx",
    "discharge" to "Discharge",
    "scan" to "Scan",
    "bill" to "Bill",
    "other" to "Other",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReportSheet(
    members: List<MemberDto>,
    defaultMemberId: String?,
    stagedFiles: List<StagedLocalFile>,
    busy: Boolean,
    aiBusy: Boolean,
    extractedAi: ExtractedReportFields?,
    errorMessage: String?,
    onScanDocument: () -> Unit,
    onPickFiles: () -> Unit,
    onRemoveStagedFile: (Int) -> Unit,
    onRunAiAutoFill: () -> Unit,
    onSubmit: (memberId: String, docType: String, docDate: String, doctor: String, clinic: String, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var selectedMemberId by remember(defaultMemberId, members) {
        mutableStateOf(
            defaultMemberId?.takeIf { id -> members.any { it.id == id } }
                ?: members.firstOrNull()?.id.orEmpty(),
        )
    }
    var docType by remember { mutableStateOf("lab") }
    var docDate by remember { mutableStateOf(today) }
    var doctor by remember { mutableStateOf("") }
    var clinic by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(extractedAi) {
        extractedAi ?: return@LaunchedEffect
        extractedAi.docType?.takeIf { t -> ADD_DOC_TYPES.any { it.first == t } }?.let { docType = it }
        extractedAi.docDate?.takeIf { it.isNotBlank() }?.let { docDate = it }
        extractedAi.doctorName?.takeIf { it.isNotBlank() }?.let { doctor = it }
        extractedAi.clinicName?.takeIf { it.isNotBlank() }?.let { clinic = it }
        if (note.isBlank() && !extractedAi.aiSummary.isNullOrBlank()) {
            note = extractedAi.aiSummary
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Add Report", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Saves safely on your phone even offline and uploads automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Capture / Pick Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onScanDocument,
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Icon(Icons.Outlined.DocumentScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onPickFiles,
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Photos / PDF", fontWeight = FontWeight.SemiBold)
                }
            }

            // Staged Files Preview
            if (stagedFiles.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Attached (${stagedFiles.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    stagedFiles.forEachIndexed { idx, file ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = vm.subtle,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val sizeLabel = if (file.sizeBytes > 0L) {
                                        "${(file.sizeBytes / 1024).coerceAtLeast(1)} KB"
                                    } else {
                                        file.mimeType.substringAfter("/")
                                    }
                                    Text(
                                        text = sizeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onRemoveStagedFile(idx) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove file")
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onRunAiAutoFill,
                        enabled = !aiBusy && !busy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        if (aiBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Reading report with Gemini AI…")
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (extractedAi != null) {
                                    "Re-run AI Auto-Fill (${extractedAi.labValues.size} labs found)"
                                } else {
                                    "Auto-Fill with AI"
                                },
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (extractedAi != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = vm.normalBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Filled from AI · ${extractedAi.labValues.size} lab values & summary will save with this report.",
                                style = MaterialTheme.typography.labelMedium,
                                color = vm.normalFg,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }

            // Member Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Family Member", style = MaterialTheme.typography.labelLarge)
                if (members.isEmpty()) {
                    Text(
                        "Sync your vault first to load family members.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = vm.alertFg,
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(members, key = { it.id }) { m ->
                            val selected = m.id == selectedMemberId
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .border(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else vm.border,
                                        RoundedCornerShape(999.dp),
                                    )
                                    .clickable { selectedMemberId = m.id },
                            ) {
                                Text(
                                    text = m.fullName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Document Type Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Report Type", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ADD_DOC_TYPES) { (key, label) ->
                        val selected = key == docType
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else vm.border,
                                    RoundedCornerShape(999.dp),
                                )
                                .clickable { docType = key },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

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
                label = { Text("Doctor name (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = clinic,
                onValueChange = { clinic = it },
                label = { Text("Clinic / Hospital / Lab (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Short note (optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (!errorMessage.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = vm.alertBg, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelLarge,
                        color = vm.alertFg,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = { onSubmit(selectedMemberId, docType, docDate, doctor, clinic, note) },
                enabled = !busy && stagedFiles.isNotEmpty() && selectedMemberId.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving to Upload Queue…")
                } else {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save & Upload Report", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
