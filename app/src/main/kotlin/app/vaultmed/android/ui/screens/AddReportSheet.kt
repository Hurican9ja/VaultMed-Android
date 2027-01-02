package app.vaultmed.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.ExtractedReportFields
import app.vaultmed.android.data.MedicineTagDto
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.data.StagedLocalFile
import app.vaultmed.android.ui.components.CheckmarkDraw
import app.vaultmed.android.ui.components.VaultHaptics
import app.vaultmed.android.ui.components.VaultMotionTokens
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.VaultSpace
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val ADD_DOC_TYPES = listOf(
    "lab" to "Lab Test",
    "prescription" to "Rx",
    "discharge" to "Discharge",
    "scan" to "Scan",
    "bill" to "Bill",
    "other" to "Other",
)

private fun parseTags(raw: String): List<String> =
    raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()

private fun isoFromMillis(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(millis))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onSubmit: (
        memberId: String,
        docType: String,
        docDate: String,
        doctor: String,
        clinic: String,
        note: String,
        visibility: String,
        followUpDate: String?,
        location: String?,
        conditionTags: List<String>,
        testTags: List<String>,
        medicineTags: List<MedicineTagDto>,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val vm = LocalVaultMedColors.current
    val view = LocalView.current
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

    // Collapsible "More options" (Web parity without cluttering default flow!)
    var showMore by remember { mutableStateOf(false) }
    var visibility by remember { mutableStateOf("public") }
    var followUpDate by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var conditionTagsText by remember { mutableStateOf("") }
    var testTagsText by remember { mutableStateOf("") }
    var medTagsText by remember { mutableStateOf("") }

    var showReportDatePicker by remember { mutableStateOf(false) }
    var showFollowUpPicker by remember { mutableStateOf(false) }

    LaunchedEffect(extractedAi) {
        extractedAi ?: return@LaunchedEffect
        extractedAi.docType?.takeIf { t -> ADD_DOC_TYPES.any { it.first == t } }?.let { docType = it }
        extractedAi.docDate?.takeIf { it.isNotBlank() }?.let { docDate = it }
        extractedAi.doctorName?.takeIf { it.isNotBlank() }?.let { doctor = it }
        extractedAi.clinicName?.takeIf { it.isNotBlank() }?.let { clinic = it }
        extractedAi.followUpDate?.takeIf { it.isNotBlank() }?.let { followUpDate = it }
        if (note.isBlank() && !extractedAi.aiSummary.isNullOrBlank()) {
            note = extractedAi.aiSummary
        }
    }

    if (showReportDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showReportDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { docDate = isoFromMillis(it) }
                        showReportDatePicker = false
                    },
                ) { Text("Use Date") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showFollowUpPicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showFollowUpPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { followUpDate = isoFromMillis(it) }
                        showFollowUpPicker = false
                    },
                ) { Text("Set Follow-up") }
            },
            dismissButton = {
                TextButton(onClick = { showFollowUpPicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    val moreChevronRot by animateFloatAsState(
        targetValue = if (showMore) 180f else 0f,
        animationSpec = VaultMotionTokens.spatialFast(),
        label = "moreChevron",
    )
    val extraCount = listOf(
        visibility != "public",
        followUpDate.isNotBlank(),
        location.isNotBlank(),
        conditionTagsText.isNotBlank(),
        testTagsText.isNotBlank(),
        medTagsText.isNotBlank(),
    ).count { it }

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
                .padding(bottom = 28.dp)
                .animateContentSize(animationSpec = VaultMotionTokens.spatialDefault()),
            verticalArrangement = Arrangement.spacedBy(VaultSpace.Md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Add Report", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Saves safely on your phone even offline and uploads automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Capture / Pick Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VaultSpace.Md),
            ) {
                Button(
                    onClick = onScanDocument,
                    enabled = !busy,
                    shape = RoundedCornerShape(VaultRadius.Control),
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Icon(Icons.Outlined.DocumentScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onPickFiles,
                    enabled = !busy,
                    shape = RoundedCornerShape(VaultRadius.Control),
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Photos / PDF", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }

            // Staged Files Preview (+ subtle AI shimmer sweep while parsing!)
            if (stagedFiles.isNotEmpty()) {
                val shimmerBrush = if (aiBusy) {
                    val inf = rememberInfiniteTransition(label = "aiShimmer")
                    val tx by inf.animateFloat(
                        initialValue = -240f,
                        targetValue = 900f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1200, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "shimmerX",
                    )
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), Color.Transparent),
                        startX = tx,
                        endX = tx + 240f,
                    )
                } else {
                    null
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Attached (${stagedFiles.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    stagedFiles.forEachIndexed { idx, file ->
                        Surface(
                            shape = RoundedCornerShape(VaultRadius.Control),
                            color = vm.subtle,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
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
                                if (shimmerBrush != null) {
                                    Box(modifier = Modifier.matchParentSize().background(shimmerBrush))
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onRunAiAutoFill,
                        enabled = !aiBusy && !busy,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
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
                                    "Re-run AI Auto-Fill (${extractedAi.labValues.size} labs)"
                                } else {
                                    "Auto-Fill with AI"
                                },
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (extractedAi != null) {
                        Surface(
                            shape = RoundedCornerShape(VaultRadius.Control),
                            color = vm.normalBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CheckmarkDraw(color = vm.normalFg, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Filled from AI · ${extractedAi.labValues.size} lab values & summary ready.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vm.normalFg,
                                )
                            }
                        }
                    }
                }
            }

            // Member Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                shape = RoundedCornerShape(VaultRadius.Pill),
                                color = if (selected) MaterialTheme.colorScheme.primary else vm.subtle,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(VaultRadius.Pill))
                                    .border(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else vm.border,
                                        RoundedCornerShape(VaultRadius.Pill),
                                    )
                                    .clickable {
                                        VaultHaptics.tick(view)
                                        selectedMemberId = m.id
                                    },
                            ) {
                                Text(
                                    text = m.fullName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Document Type Picker — FlowRow so "Other" NEVER clips!
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Report Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ADD_DOC_TYPES.forEach { (key, label) ->
                        val selected = key == docType
                        Surface(
                            shape = RoundedCornerShape(VaultRadius.Pill),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                            modifier = Modifier
                                .clip(RoundedCornerShape(VaultRadius.Pill))
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else vm.border,
                                    RoundedCornerShape(VaultRadius.Pill),
                                )
                                .clickable {
                                    VaultHaptics.tick(view)
                                    docType = key
                                },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Report Date with native DatePicker trigger
            OutlinedTextField(
                value = docDate,
                onValueChange = { docDate = it },
                label = { Text("Report date") },
                trailingIcon = {
                    IconButton(onClick = { showReportDatePicker = true }) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pick report date", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(VaultRadius.Control),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = doctor,
                onValueChange = { doctor = it },
                label = { Text("Doctor name (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(VaultRadius.Control),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = clinic,
                onValueChange = { clinic = it },
                label = { Text("Clinic / Hospital / Lab (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(VaultRadius.Control),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Short note (optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(VaultRadius.Control),
                modifier = Modifier.fillMaxWidth(),
            )

            // Collapsible "More options" toggle (Web parity without visual bloat!)
            Surface(
                shape = RoundedCornerShape(VaultRadius.Control),
                color = vm.subtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, vm.border, RoundedCornerShape(VaultRadius.Control))
                    .clip(RoundedCornerShape(VaultRadius.Control))
                    .clickable {
                        VaultHaptics.tick(view)
                        showMore = !showMore
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (extraCount > 0) "More options ($extraCount set)" else "More options",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (showMore) "Hide" else "Privacy, tags & follow-up",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp).rotate(moreChevronRot),
                    )
                }
            }

            AnimatedVisibility(
                visible = showMore,
                enter = expandVertically(VaultMotionTokens.spatialDefault()) + fadeIn(VaultMotionTokens.effectsFast()),
                exit = shrinkVertically(VaultMotionTokens.spatialFast()) + fadeOut(VaultMotionTokens.effectsFast()),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(VaultSpace.Md)) {
                    // Visibility (Everyone / Only Me)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Who can view this report?", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("public", "Everyone", Icons.Outlined.Public),
                                Triple("private", "Only Me", Icons.Outlined.Lock),
                            ).forEach { (key, label, icon) ->
                                val selected = visibility == key
                                Surface(
                                    shape = RoundedCornerShape(VaultRadius.Pill),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else vm.subtle,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(VaultRadius.Pill))
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else vm.border,
                                            RoundedCornerShape(VaultRadius.Pill),
                                        )
                                        .clickable {
                                            VaultHaptics.tick(view)
                                            visibility = key
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = followUpDate,
                        onValueChange = { followUpDate = it },
                        label = { Text("Follow-up date (optional)") },
                        placeholder = { Text("YYYY-MM-DD") },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (followUpDate.isNotBlank()) {
                                    IconButton(onClick = { followUpDate = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear follow-up")
                                    }
                                }
                                IconButton(onClick = { showFollowUpPicker = true }) {
                                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pick follow-up date", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location / City (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = conditionTagsText,
                        onValueChange = { conditionTagsText = it },
                        label = { Text("Condition tags (comma separated)") },
                        placeholder = { Text("e.g. Diabetes, Cataract") },
                        singleLine = true,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = testTagsText,
                        onValueChange = { testTagsText = it },
                        label = { Text("Test tags (comma separated)") },
                        placeholder = { Text("e.g. HbA1c, CBC, Lipid") },
                        singleLine = true,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = medTagsText,
                        onValueChange = { medTagsText = it },
                        label = { Text("Medicine tags (comma separated)") },
                        placeholder = { Text("e.g. Metformin, Vitamin D3") },
                        singleLine = true,
                        shape = RoundedCornerShape(VaultRadius.Control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(VaultRadius.Control), color = vm.alertBg, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelLarge,
                        color = vm.alertFg,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        selectedMemberId,
                        docType,
                        docDate,
                        doctor,
                        clinic,
                        note,
                        visibility,
                        followUpDate.takeIf { it.isNotBlank() },
                        location.takeIf { it.isNotBlank() },
                        parseTags(conditionTagsText),
                        parseTags(testTagsText),
                        parseTags(medTagsText).map { MedicineTagDto(name = it, source = "manual") },
                    )
                },
                enabled = !busy && stagedFiles.isNotEmpty() && selectedMemberId.isNotBlank(),
                shape = RoundedCornerShape(VaultRadius.Control),
                modifier = Modifier.fillMaxWidth().height(52.dp),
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
