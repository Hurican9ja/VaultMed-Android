package app.vaultmed.android.ui.main

import android.app.Activity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.vaultmed.android.data.DocFilter
import app.vaultmed.android.data.StagedLocalFile
import app.vaultmed.android.data.UploadQueueStore
import app.vaultmed.android.data.VaultRepository
import app.vaultmed.android.ui.components.VaultConfirmDialog
import app.vaultmed.android.ui.components.VaultEaseOut
import app.vaultmed.android.ui.components.VaultHaptics
import app.vaultmed.android.ui.components.VaultMotionTokens
import app.vaultmed.android.ui.components.VaultRadius
import app.vaultmed.android.ui.components.prefersReducedMotion
import app.vaultmed.android.ui.components.vaultTactilePress
import app.vaultmed.android.ui.screens.AddReportSheet
import app.vaultmed.android.ui.screens.AllowedEmailsSheet
import app.vaultmed.android.ui.screens.DoctorCardSheet
import app.vaultmed.android.ui.screens.EditReportSheet
import app.vaultmed.android.ui.screens.FamilyTab
import app.vaultmed.android.ui.screens.HelpGuideSheet
import app.vaultmed.android.ui.screens.HomeTab
import app.vaultmed.android.ui.screens.MedicinesSheet
import app.vaultmed.android.ui.screens.MemberEditorSheet
import app.vaultmed.android.ui.screens.ReportDetailSheet
import app.vaultmed.android.ui.screens.SettingsTab
import app.vaultmed.android.ui.screens.StatsTab
import app.vaultmed.android.ui.screens.TrashSheet
import app.vaultmed.android.ui.theme.LocalVaultMedColors
import app.vaultmed.android.ui.viewer.ReportViewerDialog
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class VaultTab(
    val label: String,
    val icon: ImageVector,
) {
    Home("Home", Icons.Rounded.GridView),
    Stats("Stats", Icons.Rounded.BarChart),
    Family("Family", Icons.Rounded.People),
    Settings("Settings", Icons.Rounded.Tune),
}

@Composable
fun MainScreen(
    state: VaultUiState,
    darkTheme: Boolean,
    biometricsSupported: Boolean,
    viewModel: VaultViewModel,
    pendingWidgetRoute: String? = null,
    onConsumeWidgetRoute: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val reducedMotion = remember { prefersReducedMotion(context) }

    var activeTab by rememberSaveable { mutableStateOf(VaultTab.Home) }
    var showTourOverlay by remember { mutableStateOf(false) }
    var chatThreadOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Circular Dark Mode reveal wipe state (GPU-only Canvas veil)
    val wipeProgress = remember { Animatable(0f) }
    var wipeColor by remember { mutableStateOf(Color.Transparent) }
    var wipeActive by remember { mutableStateOf(false) }
    val triggerDarkModeWipe: () -> Unit = {
        val nextDark = !darkTheme
        if (reducedMotion || wipeActive) {
            viewModel.setDarkTheme(nextDark)
        } else {
            wipeColor = if (nextDark) Color(0xFF0E1316) else Color(0xFFF6F9FA)
            wipeActive = true
            scope.launch {
                wipeProgress.snapTo(0f)
                wipeProgress.animateTo(0.55f, tween(210, easing = VaultEaseOut))
                viewModel.setDarkTheme(nextDark)
                wipeProgress.animateTo(1f, tween(250, easing = VaultEaseOut))
                wipeActive = false
                wipeProgress.snapTo(0f)
            }
        }
    }

    // Zero-recomposition-spam scroll tracking: only flip Compose State when hysteresis threshold crosses!
    var navCollapsed by remember { mutableStateOf(false) }
    var scrollAccum by remember { mutableFloatStateOf(0f) }
    var scrollTick by remember { mutableIntStateOf(0) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < -2f) {
                    scrollAccum = (scrollAccum + (-dy)).coerceAtMost(200f)
                    if (scrollAccum > 48f && !navCollapsed) {
                        navCollapsed = true
                        scrollTick++
                    }
                } else if (dy > 2f) {
                    scrollAccum = (scrollAccum - dy).coerceAtLeast(0f)
                    if (scrollAccum < 12f && navCollapsed) {
                        navCollapsed = false
                    }
                }
                return Offset.Zero
            }
        }
    }

    // Auto-expand smoothly when scrolling stops
    LaunchedEffect(scrollTick) {
        if (scrollTick > 0 && navCollapsed) {
            delay(560L)
            navCollapsed = false
            scrollAccum = 0f
        }
    }

    // Always expand on tab change
    LaunchedEffect(activeTab) {
        navCollapsed = false
        scrollAccum = 0f
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val files = uris.map { uri -> UploadQueueStore.inspectUri(context, uri) }
            viewModel.addStagedFiles(files)
        }
    }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val staged = mutableListOf<StagedLocalFile>()
            val pdf = scanResult?.pdf
            if (pdf != null) {
                staged.add(
                    StagedLocalFile(
                        uri = pdf.uri,
                        displayName = "scan_${System.currentTimeMillis()}.pdf",
                        mimeType = "application/pdf",
                        sizeBytes = 0L,
                    ),
                )
            } else {
                scanResult?.pages?.forEachIndexed { idx, page ->
                    staged.add(
                        StagedLocalFile(
                            uri = page.imageUri,
                            displayName = "scan_page_${idx + 1}.jpg",
                            mimeType = "image/jpeg",
                            sizeBytes = 0L,
                        ),
                    )
                }
            }
            if (staged.isNotEmpty()) viewModel.addStagedFiles(staged)
        }
    }

    fun launchDocumentScanner() {
        val host = activity ?: return
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(20)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF,
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
            )
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(host)
            .addOnSuccessListener { intentSender ->
                viewModel.suppressNextLock(60_000L)
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener {
                scope.launch {
                    snackbarHostState.showSnackbar("Scanner unavailable — opening Photos / PDF picker.")
                }
                viewModel.suppressNextLock(60_000L)
                filePickerLauncher.launch(arrayOf("image/*", "application/pdf"))
            }
    }

    LaunchedEffect(state.actionMessage, state.showAllowedEmailsSheet) {
        val msg = state.actionMessage ?: return@LaunchedEffect
        if (state.showAllowedEmailsSheet) return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    LaunchedEffect(pendingWidgetRoute) {
        val route = pendingWidgetRoute ?: return@LaunchedEffect
        when {
            route == "home" || route == "search" -> activeTab = VaultTab.Home
            route == "stats" -> activeTab = VaultTab.Stats
            route == "scan" -> {
                activeTab = VaultTab.Home
                launchDocumentScanner()
            }
            route == "upload" -> {
                activeTab = VaultTab.Home
                viewModel.suppressNextLock(60_000L)
                filePickerLauncher.launch(arrayOf("image/*", "application/pdf"))
            }
            route == "meds" -> viewModel.openMedicinesSheet(true)
            route == "doctor" -> state.snapshot.members.firstOrNull()?.let { viewModel.openDoctorCard(it) }
            route.startsWith("member:") -> {
                val memberId = route.removePrefix("member:")
                viewModel.selectMember(memberId)
                activeTab = VaultTab.Home
            }
            route.startsWith("doc:") -> {
                val docId = route.removePrefix("doc:")
                activeTab = VaultTab.Home
                state.snapshot.documents.firstOrNull { it.id == docId }?.let { viewModel.openDocument(it) }
            }
        }
        onConsumeWidgetRoute()
    }

    val hasActiveFilter = state.searchQuery.isNotBlank() ||
        state.activeFilter != DocFilter.ALL ||
        state.selectedMemberId != null
    val backAnim = remember { Animatable(0f) }
    var backSwipeEdge by remember { mutableIntStateOf(0) }
    PredictiveBackHandler(enabled = activeTab != VaultTab.Home || hasActiveFilter) { progress ->
        try {
            progress.collect { event ->
                backSwipeEdge = event.swipeEdge
                backAnim.snapTo(event.progress)
            }
            backAnim.snapTo(0f)
            if (hasActiveFilter && activeTab == VaultTab.Home) {
                viewModel.setSearchQuery("")
                viewModel.setFilter(DocFilter.ALL)
                viewModel.selectMember(null)
            } else {
                activeTab = VaultTab.Home
            }
        } catch (_: CancellationException) {
            backAnim.animateTo(0f, VaultMotionTokens.spatialFast())
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Scaffold(
            modifier = Modifier.fillMaxSize().nestedScroll(nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding().padding(bottom = 84.dp),
                ) { data ->
                    androidx.compose.material3.Snackbar(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(VaultRadius.Control),
                        containerColor = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    ) {
                        Text(
                            text = data.visuals.message,
                            maxLines = 3,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
            },
        ) { _ ->
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val enterOffset: (Int) -> Int = { if (forward) it / 14 else -it / 14 }
                        val exitOffset: (Int) -> Int = { if (forward) -it / 18 else it / 18 }
                        (slideInHorizontally(VaultMotionTokens.spatialDefault(), enterOffset) + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(VaultMotionTokens.spatialFast(), exitOffset) + fadeOut(tween(120)))
                    }
                },
                label = "tabTransition",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = if (reducedMotion) 0f else backAnim.value
                        if (p > 0f) {
                            val s = 1f - 0.05f * p
                            scaleX = s
                            scaleY = s
                            alpha = 1f - 0.08f * p
                            val dir = if (backSwipeEdge == 0) 1f else -1f
                            translationX = dir * p * 24.dp.toPx()
                            shape = RoundedCornerShape((p * 20f).dp)
                            clip = true
                        }
                    },
            ) { tab ->
                when (tab) {
                    VaultTab.Home -> HomeTab(
                        state = state,
                        onRefresh = { viewModel.refreshVault(manual = true) },
                        onSearchChange = viewModel::setSearchQuery,
                        onFilterChange = viewModel::setFilter,
                        onSelectMember = { id ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.selectMember(id)
                        },
                        onModeChange = viewModel::setFrontendMode,
                        onChatThreadOpenChanged = { open -> chatThreadOpen = open },
                        onOpenDoc = viewModel::openDocument,
                        onShareDoc = { doc ->
                            val who = state.memberMap[doc.memberId]?.fullName ?: "Family"
                            viewModel.shareText(VaultRepository.buildReportShareText(doc, who), doc.displayTitle)
                        },
                        onTrashDoc = viewModel::moveDocumentToTrash,
                        onOpenDoctorCard = viewModel::openDoctorCard,
                        onOpenFamilyTab = { activeTab = VaultTab.Family },
                        onOpenStats = { activeTab = VaultTab.Stats },
                        onOpenMedicines = { viewModel.openMedicinesSheet(true) },
                        onOpenAddSheet = { viewModel.openAddSheet() },
                        onAskAi = viewModel::askAi,
                        onClearAi = viewModel::clearAiAnswer,
                        onAddToCalendar = viewModel::addFollowUpToCalendar,
                        onRetryQueue = viewModel::retryQueuedUploads,
                        onCancelQueued = viewModel::cancelQueuedUpload,
                        onInstallUpdate = viewModel::startAppUpdateDownload,
                        onDismissUpdate = viewModel::dismissAvailableUpdate,
                    )

                    VaultTab.Stats -> StatsTab(
                        state = state,
                        onRefresh = { viewModel.refreshVault(manual = true) },
                        onSelectMember = viewModel::selectMember,
                        onOpenDoc = viewModel::openDocument,
                    )

                    VaultTab.Family -> FamilyTab(
                        state = state,
                        onRefresh = { viewModel.refreshVault(manual = true) },
                        onOpenDoctorCard = viewModel::openDoctorCard,
                        onViewMemberDocs = { memberId ->
                            viewModel.selectMember(memberId)
                            activeTab = VaultTab.Home
                        },
                        onAddMember = { viewModel.openAddMemberSheet() },
                        onEditMember = { m -> viewModel.openAddMemberSheet(m) },
                        onRequestLink = viewModel::requestLinkToMember,
                    )

                    VaultTab.Settings -> SettingsTab(
                        state = state,
                        darkTheme = darkTheme,
                        biometricsSupported = biometricsSupported,
                        onToggleDarkTheme = triggerDarkModeWipe,
                        onToggleLargeText = { viewModel.setLargeText(!state.prefs.largeText) },
                        onToggleBiometricLock = viewModel::setBiometricLock,
                        onToggleMedReminders = viewModel::setMedReminders,
                        onSendTestReminder = viewModel::sendTestReminder,
                        onToggleBlockScreenshots = viewModel::setBlockScreenshots,
                        onToggleHideWidgetDetails = viewModel::setHideWidgetDetails,
                        onToggleDynamicColor = viewModel::setDynamicColor,
                        onSelectFrontendMode = viewModel::setFrontendMode,
                        onSyncNow = { viewModel.refreshVault(manual = true) },
                        onSignOut = viewModel::signOut,
                        onOpenMedicines = { viewModel.openMedicinesSheet(true) },
                        onOpenTrash = { viewModel.openTrashSheet(true) },
                        onOpenAllowedEmails = { viewModel.openAllowedEmailsSheet(true) },
                        onOpenHelp = { viewModel.openHelpSheet(true) },
                        onCheckForUpdate = { viewModel.checkForAppUpdate(manual = true) },
                        onInstallUpdate = viewModel::startAppUpdateDownload,
                    )
                }
            }
        }

        // Hide global bottom nav bar AND status-bar backdrop inside an open Chat thread
        // (ChatThreadPane owns its own edge-to-edge surface header behind the status bar — zero seam!)
        val hideNavBar = activeTab == VaultTab.Home &&
            state.prefs.frontendMode == app.vaultmed.android.data.FrontendMode.CHAT &&
            chatThreadOpen

        // Clean solid status-bar backdrop + soft 18dp fade below on scrollable card tabs
        if (!hideNavBar) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to MaterialTheme.colorScheme.background,
                                0.45f to MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                                1.0f to Color.Transparent,
                            ),
                        ),
                )
            }
        }

        // Floating Collapsible Pill Bottom Navigation Bar (fully edge-to-edge — cards glide underneath!)
        // Collapses to icon-only pill while scrolling down; expands when scroll stops or scrolls up!
        AnimatedVisibility(
            visible = !hideNavBar,
            enter = if (reducedMotion) fadeIn(tween(0)) else slideInVertically(VaultMotionTokens.spatialDefault()) { it } + fadeIn(tween(160)),
            exit = if (reducedMotion) fadeOut(tween(0)) else slideOutVertically(VaultMotionTokens.spatialFast()) { it } + fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            FloatingCollapsibleNavBar(
                activeTab = activeTab,
                collapsed = navCollapsed,
                addOpen = state.showAddSheet,
                reducedMotion = reducedMotion,
                onSelectTab = { tab ->
                    activeTab = tab
                    if (tab != VaultTab.Home) chatThreadOpen = false
                    navCollapsed = false
                    scrollAccum = 0f
                },
                onAddClick = {
                    viewModel.openAddSheet()
                },
            )
        }

        // Circular Dark Mode reveal wipe overlay
        if (wipeActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = wipeProgress.value
                val origin = Offset(size.width * 0.86f, size.height * 0.42f)
                val maxR = kotlin.math.hypot(size.width, size.height)
                val expand = (p / 0.55f).coerceIn(0f, 1f)
                val fadeOut = if (p > 0.55f) 1f - ((p - 0.55f) / 0.45f) else 1f
                drawCircle(
                    color = wipeColor.copy(alpha = fadeOut * 0.94f),
                    radius = maxR * expand,
                    center = origin,
                )
            }
        }
    }

    // Modals & Sheets
    if (state.showAddSheet) {
        val linkedDefaultId = state.selectedMemberId
            ?: state.snapshot.members.firstOrNull {
                !it.linkedUserId.isNullOrBlank() && it.linkedUserId == state.snapshot.userId
            }?.id
        AddReportSheet(
            members = state.snapshot.members,
            defaultMemberId = linkedDefaultId,
            stagedFiles = state.stagedFiles,
            busy = state.stagingBusy,
            aiBusy = state.aiBusy,
            extractedAi = state.extractedAi,
            errorMessage = state.stagingError,
            onScanDocument = { launchDocumentScanner() },
            onPickFiles = {
                viewModel.suppressNextLock(60_000L)
                filePickerLauncher.launch(arrayOf("image/*", "application/pdf"))
            },
            onRemoveStagedFile = viewModel::removeStagedFile,
            onRunAiAutoFill = viewModel::runAiAutoFill,
            onSubmit = viewModel::stageAndEnqueueUpload,
            onDismiss = viewModel::closeAddSheet,
        )
    }

    val selectedDoc = state.selectedDoc
    if (selectedDoc != null) {
        val memberName = state.memberMap[selectedDoc.memberId]?.fullName ?: "Family"
        ReportDetailSheet(
            doc = selectedDoc,
            memberName = memberName,
            openingFile = state.openingFile,
            onDismiss = { viewModel.openDocument(null) },
            onPreviewFile = { title, path, mime -> viewModel.openInAppViewer(title, path, mime) },
            onOpenFileExternal = viewModel::openReportFile,
            onShareSummary = {
                val summary = VaultRepository.buildReportShareText(selectedDoc, memberName)
                viewModel.shareText(summary, selectedDoc.displayTitle)
            },
            onEdit = { viewModel.openEditDocument(selectedDoc) },
            onDelete = { viewModel.moveDocumentToTrash(selectedDoc) },
            onAddToCalendar = {
                selectedDoc.followUpDate?.let { dt ->
                    viewModel.addFollowUpToCalendar(dt, selectedDoc.displayTitle, selectedDoc.clinicName)
                }
            },
        )
    }

    state.editingDoc?.let { doc ->
        EditReportSheet(
            doc = doc,
            onSave = { dto -> viewModel.updateDocument(doc.id, dto) },
            onDismiss = { viewModel.openEditDocument(null) },
        )
    }

    if (state.showMedicinesSheet) {
        MedicinesSheet(
            members = state.snapshot.members,
            medicines = state.snapshot.medicines,
            memberMap = state.memberMap,
            onCreate = viewModel::createMedicine,
            onToggleActive = viewModel::toggleMedicineActive,
            onDelete = viewModel::deleteMedicine,
            onDismiss = { viewModel.openMedicinesSheet(false) },
        )
    }

    if (state.showAddMemberSheet) {
        MemberEditorSheet(
            editing = state.editingMember,
            onSave = viewModel::saveMember,
            onDelete = viewModel::deleteMember,
            onDismiss = viewModel::closeAddMemberSheet,
        )
    }

    if (state.showTrashSheet) {
        TrashSheet(
            docs = state.trashDocs,
            busy = state.trashBusy,
            onRestore = viewModel::restoreFromTrash,
            onDeleteForever = viewModel::deleteForever,
            onDismiss = { viewModel.openTrashSheet(false) },
        )
    }

    if (state.showAllowedEmailsSheet) {
        AllowedEmailsSheet(
            entries = state.allowedEmails,
            members = state.snapshot.members,
            busy = state.allowedEmailsBusy,
            statusMessage = state.actionMessage,
            onAdd = viewModel::addAllowedEmail,
            onToggleOwnSpace = viewModel::toggleCanCreateSpace,
            onRemove = viewModel::removeAllowedEmail,
            onApproveLink = viewModel::approveLinkForMember,
            onLinkAccount = viewModel::linkAccountToMember,
            onMergeMembers = viewModel::mergeDuplicateMembers,
            onDismiss = {
                viewModel.clearActionMessage()
                viewModel.openAllowedEmailsSheet(false)
            },
        )
    }

    if (state.showHelpSheet) {
        HelpGuideSheet(
            onReplayTour = { showTourOverlay = true },
            onDismiss = { viewModel.openHelpSheet(false) },
        )
    }

    if (showTourOverlay) {
        app.vaultmed.android.ui.auth.OrientationScreen(
            replayMode = true,
            onCreateAccount = { showTourOverlay = false },
            onSignIn = { showTourOverlay = false },
            onSkip = { showTourOverlay = false },
        )
    }

    if (state.needsInstallPermission) {
        VaultConfirmDialog(
            title = "Allow App Updates",
            message = "Android needs one-time permission for VaultMed to install updates. Enable \"Allow from this source\", then come back and tap Install.",
            confirmLabel = "Open Settings",
            onConfirm = viewModel::openInstallPermissionSettings,
            onDismiss = viewModel::dismissInstallPermissionPrompt,
        )
    }

    val viewerTarget = state.viewerTarget
    if (viewerTarget != null) {
        ReportViewerDialog(
            target = viewerTarget,
            getSignedUrl = viewModel::getSignedUrl,
            onOpenExternal = { viewModel.openReportFile(viewerTarget.storagePath, viewerTarget.mimeType) },
            onDismiss = viewModel::closeInAppViewer,
        )
    }

    val doctorMember = state.doctorCardMember
    if (doctorMember != null) {
        val memberDocs = state.snapshot.documents.filter { it.memberId == doctorMember.id }
        val memberMeds = state.snapshot.medicines.filter { it.memberId == doctorMember.id }
        DoctorCardSheet(
            member = doctorMember,
            docs = memberDocs,
            meds = memberMeds,
            onDismiss = { viewModel.openDoctorCard(null) },
            onShare = {
                val summary = VaultRepository.buildMemberSummaryText(doctorMember, memberDocs, memberMeds)
                viewModel.shareText(summary, "Health Card — ${doctorMember.fullName}")
            },
        )
    }
}

@Composable
private fun FloatingCollapsibleNavBar(
    activeTab: VaultTab,
    collapsed: Boolean,
    addOpen: Boolean,
    reducedMotion: Boolean,
    onSelectTab: (VaultTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm = LocalVaultMedColors.current
    val topRim = vm.cardTopHighlight
    val view = LocalView.current
    val density = LocalDensity.current

    // Single unified 5-slot pill: Home · Stats · Add (+) · Family · Settings
    val activeSlotIndex = when (activeTab) {
        VaultTab.Home -> 0
        VaultTab.Stats -> 1
        VaultTab.Family -> 3
        VaultTab.Settings -> 4
    }

    val dpAnimSpec = if (reducedMotion) {
        tween<androidx.compose.ui.unit.Dp>(0)
    } else {
        spring(stiffness = 460f, dampingRatio = 0.84f)
    }

    // Equal concentric padding (6.dp on all 4 sides) so active pill never touches outer edge
    val pillPad = 6.dp
    val barHeight by animateDpAsState(targetValue = if (collapsed) 56.dp else 64.dp, animationSpec = dpAnimSpec, label = "barH")
    val outerHorizontalPad by animateDpAsState(targetValue = if (collapsed) 28.dp else 16.dp, animationSpec = dpAnimSpec, label = "outerH")

    Surface(
        shape = RoundedCornerShape(VaultRadius.Pill),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (vm.isDark) 8.dp else 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = outerHorizontalPad)
            .height(barHeight)
            .border(
                width = 0.75.dp,
                color = if (vm.isDark) vm.borderStrong else vm.border,
                shape = RoundedCornerShape(VaultRadius.Pill),
            )
            .drawBehind {
                if (vm.isDark) {
                    drawLine(
                        color = topRim,
                        start = Offset(28.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width - 28.dp.toPx(), 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(pillPad),
        ) {
            val slotCount = 5
            val tabWidth = maxWidth / slotCount
            val tabWidthPx = with(density) { tabWidth.toPx() }
            val indicatorPx by animateFloatAsState(
                targetValue = tabWidthPx * activeSlotIndex,
                animationSpec = if (reducedMotion) tween(0) else spring(stiffness = 520f, dampingRatio = 0.82f),
                label = "activePillX",
            )

            // Single smooth GPU sliding active capsule across the 5-slot unified bar
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = indicatorPx }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(VaultRadius.Pill))
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                val items: List<Triple<String, ImageVector, () -> Unit>> = listOf(
                    Triple(VaultTab.Home.label, VaultTab.Home.icon) {
                        if (activeTab != VaultTab.Home) VaultHaptics.tick(view)
                        onSelectTab(VaultTab.Home)
                    },
                    Triple(VaultTab.Stats.label, VaultTab.Stats.icon) {
                        if (activeTab != VaultTab.Stats) VaultHaptics.tick(view)
                        onSelectTab(VaultTab.Stats)
                    },
                    Triple("Add", Icons.Rounded.Add) {
                        VaultHaptics.tick(view)
                        onAddClick()
                    },
                    Triple(VaultTab.Family.label, VaultTab.Family.icon) {
                        if (activeTab != VaultTab.Family) VaultHaptics.tick(view)
                        onSelectTab(VaultTab.Family)
                    },
                    Triple(VaultTab.Settings.label, VaultTab.Settings.icon) {
                        if (activeTab != VaultTab.Settings) VaultHaptics.tick(view)
                        onSelectTab(VaultTab.Settings)
                    },
                )

                items.forEachIndexed { slotIdx, (label, icon, onClick) ->
                    val selected = slotIdx == activeSlotIndex
                    val isAddSlot = slotIdx == 2
                    val interaction = remember { MutableInteractionSource() }
                    val fg by animateColorAsState(
                        targetValue = if (selected || (isAddSlot && addOpen)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = if (reducedMotion) tween(0) else VaultMotionTokens.effectsFast(),
                        label = "tabFg_$slotIdx",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.14f else 1f,
                        animationSpec = if (reducedMotion) tween(0) else VaultMotionTokens.spatialBouncy(),
                        label = "tabScale_$slotIdx",
                    )
                    val addRotation by animateFloatAsState(
                        targetValue = if (isAddSlot && addOpen) 45f else 0f,
                        animationSpec = if (reducedMotion) tween(0) else VaultMotionTokens.spatialDefault(),
                        label = "addRot",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .vaultTactilePress(interaction, scaleDown = 0.94f)
                            .clip(RoundedCornerShape(VaultRadius.Pill))
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = onClick,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = fg,
                            modifier = Modifier
                                .size(if (collapsed) 22.dp else 20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    rotationZ = addRotation
                                },
                        )
                        AnimatedVisibility(
                            visible = !collapsed,
                            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(140)) + expandVertically(),
                            exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(90)) + shrinkVertically(),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = fg,
                                maxLines = 1,
                                modifier = Modifier.padding(top = 1.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
