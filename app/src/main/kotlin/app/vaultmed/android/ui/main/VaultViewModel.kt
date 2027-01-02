package app.vaultmed.android.ui.main

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import app.vaultmed.android.data.AiAutoFillClient
import app.vaultmed.android.data.AllowedEmailDto
import app.vaultmed.android.data.AppPreferences
import app.vaultmed.android.data.DocFilter
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.DocumentUpdateDto
import app.vaultmed.android.data.ExtractedReportFields
import app.vaultmed.android.data.FrontendMode
import app.vaultmed.android.data.LabTrendSeries
import app.vaultmed.android.data.MedicineDto
import app.vaultmed.android.data.MedicineTagDto
import app.vaultmed.android.data.MedicineUpsertDto
import app.vaultmed.android.data.MemberDto
import app.vaultmed.android.data.MonthUploadCount
import app.vaultmed.android.data.OnDeviceOcrHelper
import app.vaultmed.android.data.QueuedUpload
import app.vaultmed.android.data.RefreshResult
import app.vaultmed.android.data.StagedLocalFile
import app.vaultmed.android.data.SupabaseProvider
import app.vaultmed.android.data.UploadQueueStore
import app.vaultmed.android.data.UploadWorker
import app.vaultmed.android.data.UserPrefs
import app.vaultmed.android.data.VaultRepository
import app.vaultmed.android.data.VaultSnapshot
import app.vaultmed.android.widget.WidgetPrefs
import app.vaultmed.android.reminders.MedicineReminderScheduler
import app.vaultmed.android.update.AppUpdateInfo
import app.vaultmed.android.update.AppUpdater
import app.vaultmed.android.update.UpdateCheckResult
import app.vaultmed.android.ui.viewer.ViewerTarget
import java.io.File
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

sealed interface AuthGate {
    data object Booting : AuthGate
    data object SignedOut : AuthGate
    data class AccessDenied(val email: String) : AuthGate
    data object Locked : AuthGate
    data object Ready : AuthGate
}

@Immutable
data class VaultUiState(
    val gate: AuthGate = AuthGate.Booting,
    val prefs: UserPrefs = UserPrefs(),
    val snapshot: VaultSnapshot = VaultSnapshot(),
    val isRefreshing: Boolean = false,
    val isManualRefreshing: Boolean = false,
    val offlineNotice: String? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val otpSentToEmail: String? = null,
    val searchQuery: String = "",
    val activeFilter: DocFilter = DocFilter.ALL,
    val selectedMemberId: String? = null,
    // Precomputed immutable views (zero work during scroll frames!)
    val memberMap: Map<String, MemberDto> = emptyMap(),
    val filteredDocuments: List<DocumentDto> = emptyList(),
    val activeMedicines: List<MedicineDto> = emptyList(),
    val labTrends: List<LabTrendSeries> = emptyList(),
    val monthlyUploads: List<MonthUploadCount> = emptyList(),
    val upcomingFollowUps: List<DocumentDto> = emptyList(),
    val categoryCounts: Map<String, Int> = emptyMap(),
    // Active modals & sheets
    val selectedDoc: DocumentDto? = null,
    val editingDoc: DocumentDto? = null,
    val doctorCardMember: MemberDto? = null,
    val viewerTarget: ViewerTarget? = null,
    val openingFile: Boolean = false,
    val showAddSheet: Boolean = false,
    val showMedicinesSheet: Boolean = false,
    val showAddMemberSheet: Boolean = false,
    val editingMember: MemberDto? = null,
    val showTrashSheet: Boolean = false,
    val trashDocs: List<DocumentDto> = emptyList(),
    val trashBusy: Boolean = false,
    val showAllowedEmailsSheet: Boolean = false,
    val allowedEmails: List<AllowedEmailDto> = emptyList(),
    val allowedEmailsBusy: Boolean = false,
    val showHelpSheet: Boolean = false,
    // AI Q&A
    val aiQuestionBusy: Boolean = false,
    val aiQuestionAnswer: String? = null,
    val aiQuestionError: String? = null,
    // Upload queue & staging
    val stagedFiles: List<StagedLocalFile> = emptyList(),
    val stagingBusy: Boolean = false,
    val stagingError: String? = null,
    val aiBusy: Boolean = false,
    val extractedAi: ExtractedReportFields? = null,
    val queuedUploads: List<QueuedUpload> = emptyList(),
    // In-app GitHub Releases updater
    val updateChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val updateDownloadProgress: Float? = null,
    val downloadedUpdateFile: File? = null,
    val updateStatusMessage: String? = null,
    val needsInstallPermission: Boolean = false,
    val actionMessage: String? = null,
) {
    val isAdmin: Boolean
        get() = snapshot.userRole.equals("admin", ignoreCase = true)
}

class VaultViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = VaultRepository(app)
    private val prefsStore = AppPreferences(app)

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private var hasUnlockedThisProcess = false
    private var initialBootDone = false
    private var backgroundedAtMs = 0L
    private var suppressLockUntilMs = 0L

    /**
     * Never expose raw Supabase HTTP URLs, headers, or Bearer JWT tokens in Snackbars/UI.
     */
    private fun friendlyError(err: Throwable, fallback: String): String {
        val raw = err.message.orEmpty()
        return when {
            raw.contains("has not signed in yet", ignoreCase = true) ->
                "That person hasn't signed in yet. Ask them to sign in once, then try linking again."
            raw.contains("Only family admins", ignoreCase = true) ->
                "Only family admins can do that."
            raw.contains("already linked", ignoreCase = true) ||
                raw.contains("duplicate key", ignoreCase = true) ->
                "That Health Profile is already linked to another account."
            raw.contains("PGRST202", ignoreCase = true) ||
                raw.contains("Could not find the function", ignoreCase = true) ->
                "Database migration 0012 isn't applied yet. Run it in Supabase SQL Editor."
            raw.contains("Health Profile not found", ignoreCase = true) ->
                "Health Profile not found. Pull to refresh and try again."
            raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("SocketException", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true) ->
                "No internet connection. Please try again."
            raw.contains("URL:", ignoreCase = true) ||
                raw.contains("Headers:", ignoreCase = true) ||
                raw.contains("Bearer ", ignoreCase = true) ||
                raw.contains("Authorization", ignoreCase = true) ||
                raw.length > 140 -> fallback
            raw.isNotBlank() -> raw
            else -> fallback
        }
    }

    init {
        viewModelScope.launch {
            prefsStore.prefsFlow.collect { prefs ->
                _uiState.update { it.copy(prefs = prefs) }
                WidgetPrefs.syncFromApp(
                    context = getApplication(),
                    darkTheme = prefs.darkTheme,
                    dynamicColor = prefs.dynamicColor,
                    hideDetails = prefs.hideWidgetDetails,
                )
            }
        }
        observeSession()
        observeUploadQueue()
        viewModelScope.launch {
            val saved = prefsStore.prefsFlow.first()
            val elapsedMs = System.currentTimeMillis() - saved.lastUpdateCheckMs
            if (elapsedMs > 24L * 60L * 60L * 1000L) {
                checkForAppUpdate(manual = false)
            }
        }
    }

    private fun recompute(state: VaultUiState): VaultUiState {
        val docs = state.snapshot.documents
        val members = state.snapshot.members
        val meds = state.snapshot.medicines
        val mMap = members.associateBy { it.id }
        val q = state.searchQuery.trim().lowercase()
        val memberId = state.selectedMemberId
        val typeKey = state.activeFilter.key

        val filtered = docs.filter { doc ->
            val matchesMember = memberId == null || doc.memberId == memberId
            val matchesType = typeKey == null || if (typeKey == "other") {
                doc.docType !in listOf("lab", "prescription", "discharge", "scan", "bill")
            } else {
                doc.docType == typeKey
            }
            if (!matchesMember || !matchesType) return@filter false
            if (q.isEmpty()) return@filter true
            val memberName = mMap[doc.memberId]?.fullName?.lowercase().orEmpty()
            doc.displayTitle.lowercase().contains(q) ||
                memberName.contains(q) ||
                doc.doctorName?.lowercase()?.contains(q) == true ||
                doc.clinicName?.lowercase()?.contains(q) == true ||
                doc.note?.lowercase()?.contains(q) == true ||
                doc.aiSummary?.lowercase()?.contains(q) == true ||
                doc.conditionTags.any { it.lowercase().contains(q) } ||
                doc.testTags.any { it.lowercase().contains(q) } ||
                doc.medicineTags.any { it.name.lowercase().contains(q) } ||
                doc.labValues.any { it.test.lowercase().contains(q) }
        }

        val counts = mutableMapOf<String, Int>()
        docs.forEach { d ->
            val key = if (d.docType in listOf("lab", "prescription", "discharge", "scan", "bill")) d.docType else "other"
            counts[key] = (counts[key] ?: 0) + 1
        }

        val activeMeds = meds.filter { it.active }
        val memberScopedDocs = if (memberId == null) docs else docs.filter { it.memberId == memberId }

        return state.copy(
            memberMap = mMap,
            filteredDocuments = filtered,
            activeMedicines = activeMeds,
            labTrends = VaultRepository.extractLabTrends(docs, memberId),
            monthlyUploads = VaultRepository.monthlyUploads(memberScopedDocs),
            upcomingFollowUps = docs.filter { !it.followUpDate.isNullOrBlank() }.sortedBy { it.followUpDate },
            categoryCounts = counts,
        )
    }

    private fun observeSession() {
        if (!SupabaseProvider.isConfigured) {
            _uiState.update {
                it.copy(
                    gate = AuthGate.SignedOut,
                    authError = "Supabase credentials are missing from local.properties.",
                )
            }
            return
        }

        viewModelScope.launch {
            val savedPrefs = prefsStore.prefsFlow.first()
            val cached = repo.readCached()
            if (cached != null && cached.userEmail.isNotBlank()) {
                // Instant <100ms cold start: show cached vault immediately while Auth refreshes!
                val initialGate = if (savedPrefs.biometricLockEnabled && !hasUnlockedThisProcess) {
                    AuthGate.Locked
                } else {
                    hasUnlockedThisProcess = true
                    AuthGate.Ready
                }
                initialBootDone = true
                if (!savedPrefs.hasSeenIntro) {
                    viewModelScope.launch { prefsStore.setHasSeenIntro(true) }
                }
                _uiState.update { recompute(it.copy(snapshot = cached, gate = initialGate)) }
            } else if (cached != null) {
                _uiState.update { recompute(it.copy(snapshot = cached)) }
            }

            SupabaseProvider.client.auth.sessionStatus.collect { status ->
                val currentPrefs = _uiState.value.prefs
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val lockEnabled = currentPrefs.biometricLockEnabled || savedPrefs.biometricLockEnabled
                        val mustStayLocked = lockEnabled && !hasUnlockedThisProcess
                        initialBootDone = true
                        if (!currentPrefs.hasSeenIntro) {
                            viewModelScope.launch { prefsStore.setHasSeenIntro(true) }
                        }
                        if (mustStayLocked) {
                            _uiState.update { it.copy(gate = AuthGate.Locked, authBusy = false, authError = null) }
                        } else {
                            hasUnlockedThisProcess = true
                            _uiState.update { it.copy(gate = AuthGate.Ready, authBusy = false, authError = null) }
                        }
                        refreshVault()
                    }

                    is SessionStatus.NotAuthenticated -> {
                        initialBootDone = true
                        hasUnlockedThisProcess = false
                        _uiState.update { it.copy(gate = AuthGate.SignedOut, authBusy = false) }
                    }

                    is SessionStatus.Initializing -> {
                        if (!initialBootDone) {
                            _uiState.update { it.copy(gate = AuthGate.Booting) }
                        }
                    }

                    is SessionStatus.RefreshFailure -> {
                        initialBootDone = true
                        val fallback = repo.readCached()
                        if (fallback != null && fallback.userEmail.isNotBlank()) {
                            val lockEnabled = currentPrefs.biometricLockEnabled || savedPrefs.biometricLockEnabled
                            val gate = if (lockEnabled && !hasUnlockedThisProcess) {
                                AuthGate.Locked
                            } else {
                                AuthGate.Ready
                            }
                            _uiState.update {
                                recompute(
                                    it.copy(
                                        gate = gate,
                                        snapshot = fallback,
                                        offlineNotice = "Offline · showing saved records",
                                    ),
                                )
                            }
                        } else {
                            _uiState.update { it.copy(gate = AuthGate.SignedOut) }
                        }
                    }
                }
            }
        }
    }

    private fun observeUploadQueue() {
        val app = getApplication<Application>()
        viewModelScope.launch {
            reloadQueue()
            WorkManager.getInstance(app)
                .getWorkInfosForUniqueWorkFlow("vaultmed_upload_queue")
                .collect { infos ->
                    val finished = infos.any { it.state == WorkInfo.State.SUCCEEDED }
                    reloadQueue()
                    if (finished && _uiState.value.gate is AuthGate.Ready) {
                        refreshVault()
                    }
                }
        }
    }

    fun reloadQueue() {
        viewModelScope.launch {
            val items = UploadQueueStore.list(getApplication())
            _uiState.update { it.copy(queuedUploads = items) }
        }
    }

    fun onBiometricUnlocked() {
        hasUnlockedThisProcess = true
        backgroundedAtMs = 0L
        _uiState.update { it.copy(gate = AuthGate.Ready) }
    }

    /** Record when app moves to background (ignore scanner/picker/installer prompts). */
    fun onAppBackgrounded() {
        if (_uiState.value.gate == AuthGate.Ready) {
            backgroundedAtMs = System.currentTimeMillis()
        }
    }

    /** Re-lock on foreground if App Lock is enabled and app was away > 2 seconds. */
    fun onAppForegrounded() {
        val now = System.currentTimeMillis()
        if (now < suppressLockUntilMs) {
            backgroundedAtMs = 0L
            return
        }
        val bgAt = backgroundedAtMs
        backgroundedAtMs = 0L
        if (bgAt > 0L &&
            (now - bgAt) > 2_000L &&
            _uiState.value.prefs.biometricLockEnabled &&
            _uiState.value.gate == AuthGate.Ready
        ) {
            hasUnlockedThisProcess = false
            _uiState.update { it.copy(gate = AuthGate.Locked) }
        }
    }

    /** Briefly suppress re-lock when launching external camera/picker/share/installer intents. */
    fun suppressNextLock(durationMs: Long = 30_000L) {
        suppressLockUntilMs = System.currentTimeMillis() + durationMs
    }

    // ── Auth ──────────────────────────────────────────────────────────────────
    fun sendEmailOtp(email: String, fullName: String? = null) {
        val clean = email.trim()
        if (clean.isBlank() || !clean.contains("@")) {
            _uiState.update { it.copy(authError = "Enter a valid family email address.") }
            return
        }
        viewModelScope.launch {
            if (!fullName.isNullOrBlank()) {
                prefsStore.setPendingSignupName(fullName.trim())
            }
            _uiState.update { it.copy(authBusy = true, authError = null) }
            repo.sendEmailOtp(clean)
                .onSuccess {
                    _uiState.update { it.copy(authBusy = false, otpSentToEmail = clean.lowercase(), authError = null) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authBusy = false, authError = friendlyError(err, "Could not send code.")) }
                }
        }
    }

    fun verifyEmailOtp(code: String) {
        val email = _uiState.value.otpSentToEmail ?: return
        val clean = code.trim()
        if (clean.length < 6) {
            _uiState.update { it.copy(authError = "Enter the 6-digit code from your email.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null) }
            repo.verifyEmailOtp(email, clean)
                .onSuccess {
                    hasUnlockedThisProcess = true
                    val pendingName = _uiState.value.prefs.pendingSignupName
                    if (pendingName.isNotBlank()) {
                        viewModelScope.launch {
                            repo.saveMyDisplayName(pendingName)
                            prefsStore.setPendingSignupName("")
                        }
                    }
                    _uiState.update { it.copy(authBusy = false, otpSentToEmail = null, authError = null) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authBusy = false, authError = friendlyError(err, "Invalid or expired code.")) }
                }
        }
    }

    fun resetOtpStep() = _uiState.update { it.copy(otpSentToEmail = null, authError = null) }

    fun signInWithGoogle() {
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null) }
            repo.signInWithGoogle()
                .onFailure { err ->
                    _uiState.update { it.copy(authBusy = false, authError = friendlyError(err, "Could not open Google sign-in.")) }
                }
                .onSuccess { _uiState.update { it.copy(authBusy = false) } }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            hasUnlockedThisProcess = false
            repo.signOut()
            _uiState.update { VaultUiState(gate = AuthGate.SignedOut, prefs = it.prefs) }
        }
    }

    // ── Sync & Filters ────────────────────────────────────────────────────────
    fun refreshVault(manual: Boolean = false) {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, isManualRefreshing = manual) }
            when (val res = repo.refreshVault()) {
                is RefreshResult.Success -> {
                    _uiState.update { state ->
                        val keepSelected = state.selectedMemberId?.takeIf { id ->
                            res.snapshot.members.any { it.id == id }
                        }
                        recompute(
                            state.copy(
                                snapshot = res.snapshot,
                                isRefreshing = false,
                                isManualRefreshing = false,
                                offlineNotice = null,
                                selectedMemberId = keepSelected,
                                gate = if (state.gate is AuthGate.AccessDenied) AuthGate.Ready else state.gate,
                            ),
                        )
                    }
                }

                is RefreshResult.AccessDenied -> {
                    _uiState.update {
                        it.copy(isRefreshing = false, isManualRefreshing = false, gate = AuthGate.AccessDenied(res.email))
                    }
                }

                is RefreshResult.Failure -> {
                    _uiState.update {
                        recompute(
                            it.copy(
                                isRefreshing = false,
                                isManualRefreshing = false,
                                snapshot = res.cached ?: it.snapshot,
                                offlineNotice = if (res.cached != null) "Offline · showing saved records" else res.message,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun setSearchQuery(q: String) = _uiState.update {
        recompute(it.copy(searchQuery = q, aiQuestionAnswer = null, aiQuestionError = null))
    }

    fun setFilter(filter: DocFilter) = _uiState.update { recompute(it.copy(activeFilter = filter)) }
    fun selectMember(memberId: String?) = _uiState.update { recompute(it.copy(selectedMemberId = memberId)) }
    fun openDocument(doc: DocumentDto?) = _uiState.update { it.copy(selectedDoc = doc) }
    fun openEditDocument(doc: DocumentDto?) = _uiState.update { it.copy(editingDoc = doc, selectedDoc = null) }
    fun openDoctorCard(member: MemberDto?) = _uiState.update { it.copy(doctorCardMember = member) }
    fun clearActionMessage() = _uiState.update { it.copy(actionMessage = null) }

    // ── Ask AI Q&A ────────────────────────────────────────────────────────────
    fun askAi(question: String) {
        val clean = question.trim()
        if (clean.length < 3 || _uiState.value.aiQuestionBusy) return
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(aiQuestionBusy = true, aiQuestionAnswer = null, aiQuestionError = null) }
            AiAutoFillClient.askVaultQuestion(clean, s.snapshot.members, s.snapshot.documents, s.snapshot.medicines)
                .onSuccess { ans ->
                    _uiState.update { it.copy(aiQuestionBusy = false, aiQuestionAnswer = ans) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(aiQuestionBusy = false, aiQuestionError = friendlyError(err, "Could not answer right now.")) }
                }
        }
    }

    fun clearAiAnswer() = _uiState.update { it.copy(aiQuestionAnswer = null, aiQuestionError = null) }

    // ── Medicines Sheet & CRUD ────────────────────────────────────────────────
    fun openMedicinesSheet(open: Boolean) = _uiState.update { it.copy(showMedicinesSheet = open) }

    fun createMedicine(dto: MedicineUpsertDto) {
        viewModelScope.launch {
            repo.createMedicine(dto)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = "Medicine added.") }
                    refreshVault()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not save medicine.")) }
                }
        }
    }

    fun toggleMedicineActive(med: MedicineDto) {
        viewModelScope.launch {
            repo.toggleMedicineActive(med.id, !med.active)
                .onSuccess { refreshVault() }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not update medicine.")) }
                }
        }
    }

    fun deleteMedicine(id: String) {
        viewModelScope.launch {
            repo.deleteMedicine(id)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = "Medicine deleted.") }
                    refreshVault()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not delete medicine.")) }
                }
        }
    }

    // ── Family Members CRUD ───────────────────────────────────────────────────
    fun openAddMemberSheet(editing: MemberDto? = null) =
        _uiState.update { it.copy(showAddMemberSheet = true, editingMember = editing) }

    fun closeAddMemberSheet() =
        _uiState.update { it.copy(showAddMemberSheet = false, editingMember = null) }

    fun saveMember(fullName: String, conditionsText: String, notes: String) {
        if (fullName.isBlank()) return
        val conditions = conditionsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val editing = _uiState.value.editingMember
        viewModelScope.launch {
            val res = if (editing != null) {
                repo.updateMember(editing.id, fullName, conditions, notes)
            } else {
                repo.createMember(fullName, conditions, notes)
            }
            res.onSuccess {
                closeAddMemberSheet()
                _uiState.update { it.copy(actionMessage = if (editing != null) "Member updated." else "Member added.") }
                refreshVault()
            }.onFailure { err ->
                _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not save member.")) }
            }
        }
    }

    fun deleteMember(id: String) {
        viewModelScope.launch {
            repo.deleteMember(id)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = "Member removed.") }
                    refreshVault()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not remove member.")) }
                }
        }
    }

    // ── Document Edit & Trash ─────────────────────────────────────────────────
    fun updateDocument(docId: String, dto: DocumentUpdateDto) {
        viewModelScope.launch {
            repo.updateDocument(docId, dto)
                .onSuccess {
                    _uiState.update { it.copy(editingDoc = null, actionMessage = "Report updated.") }
                    refreshVault()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not update report.")) }
                }
        }
    }

    fun moveDocumentToTrash(doc: DocumentDto) {
        viewModelScope.launch {
            repo.softDeleteDocument(doc.id)
                .onSuccess {
                    _uiState.update { it.copy(selectedDoc = null, actionMessage = "Moved to Recently Deleted.") }
                    refreshVault()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not delete report.")) }
                }
        }
    }

    fun openTrashSheet(open: Boolean) {
        _uiState.update { it.copy(showTrashSheet = open) }
        if (open) loadTrash()
    }

    private fun loadTrash() {
        viewModelScope.launch {
            _uiState.update { it.copy(trashBusy = true) }
            repo.fetchTrashDocuments()
                .onSuccess { docs -> _uiState.update { it.copy(trashDocs = docs, trashBusy = false) } }
                .onFailure { _uiState.update { it.copy(trashBusy = false) } }
        }
    }

    fun restoreFromTrash(id: String) {
        viewModelScope.launch {
            repo.restoreDocument(id)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = "Report restored.") }
                    loadTrash()
                    refreshVault()
                }
        }
    }

    fun deleteForever(doc: DocumentDto) {
        viewModelScope.launch {
            repo.deleteDocumentForever(doc)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = "Deleted permanently.") }
                    loadTrash()
                }
        }
    }

    // ── Admin Allowed Emails ──────────────────────────────────────────────────
    fun openAllowedEmailsSheet(open: Boolean) {
        if (open && !_uiState.value.isAdmin) return
        _uiState.update { it.copy(showAllowedEmailsSheet = open) }
        if (open) loadAllowedEmails()
    }

    private fun loadAllowedEmails() {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(allowedEmailsBusy = true) }
            repo.fetchAllowedEmails()
                .onSuccess { list -> _uiState.update { it.copy(allowedEmails = list, allowedEmailsBusy = false) } }
                .onFailure { _uiState.update { it.copy(allowedEmailsBusy = false) } }
        }
    }

    fun addAllowedEmail(email: String, label: String) {
        if (!_uiState.value.isAdmin || !email.contains("@")) return
        viewModelScope.launch {
            repo.addAllowedEmail(email, label)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = "Family email added.") }
                    loadAllowedEmails()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not add email.")) }
                }
        }
    }

    fun toggleCanCreateSpace(entry: AllowedEmailDto) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            repo.toggleCanCreateSpace(entry.email, !entry.canCreateSpace)
                .onSuccess { loadAllowedEmails() }
        }
    }

    fun removeAllowedEmail(email: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            repo.removeAllowedEmail(email)
                .onSuccess { loadAllowedEmails() }
        }
    }

    fun openHelpSheet(open: Boolean) = _uiState.update { it.copy(showHelpSheet = open) }

    // ── Calendar Export ───────────────────────────────────────────────────────
    fun addFollowUpToCalendar(isoDate: String, title: String, clinic: String?) {
        runCatching {
            val ld = LocalDate.parse(isoDate.trim().take(10))
            val startMs = ld.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, "Doctor Visit: $title")
                if (!clinic.isNullOrBlank()) {
                    putExtra(CalendarContract.Events.EVENT_LOCATION, clinic)
                }
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMs + 60L * 60L * 1000L)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            suppressNextLock(60_000L)
            getApplication<Application>().startActivity(intent)
        }.onFailure {
            _uiState.update { it.copy(actionMessage = "Could not open Calendar app.") }
        }
    }

    // ── Add / Upload Sheet & AI Extraction ────────────────────────────────────
    fun openAddSheet(initialFiles: List<StagedLocalFile> = emptyList()) {
        _uiState.update { state ->
            state.copy(
                showAddSheet = true,
                stagingError = null,
                stagedFiles = if (initialFiles.isNotEmpty()) state.stagedFiles + initialFiles else state.stagedFiles,
            )
        }
    }

    fun closeAddSheet() = _uiState.update {
        it.copy(showAddSheet = false, stagingError = null, stagedFiles = emptyList(), aiBusy = false, extractedAi = null)
    }

    fun runAiAutoFill() {
        val files = _uiState.value.stagedFiles
        if (files.isEmpty() || _uiState.value.aiBusy) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(aiBusy = true, stagingError = null) }
            AiAutoFillClient.extractFromStagedFiles(app, files)
                .onSuccess { extracted -> _uiState.update { it.copy(aiBusy = false, extractedAi = extracted) } }
                .onFailure { err ->
                    // Free offline fallback: try on-device ML Kit OCR so the report is still searchable offline!
                    val ocrText = files.firstOrNull { it.mimeType.startsWith("image/") }
                        ?.let { OnDeviceOcrHelper.recognizeText(app, it.uri) }
                    if (!ocrText.isNullOrBlank()) {
                        _uiState.update {
                            it.copy(
                                aiBusy = false,
                                extractedAi = ExtractedReportFields(aiSummary = ocrText.take(300)),
                                actionMessage = "Used offline OCR text (AI server unavailable).",
                            )
                        }
                    } else {
                        _uiState.update { it.copy(aiBusy = false, stagingError = friendlyError(err, "AI could not read file.")) }
                    }
                }
        }
    }

    fun addStagedFiles(files: List<StagedLocalFile>) {
        if (files.isEmpty()) return
        _uiState.update { it.copy(stagedFiles = it.stagedFiles + files, stagingError = null, showAddSheet = true) }
    }

    fun removeStagedFile(index: Int) {
        _uiState.update { state ->
            val mutable = state.stagedFiles.toMutableList()
            if (index in mutable.indices) mutable.removeAt(index)
            state.copy(stagedFiles = mutable)
        }
    }

    fun stageAndEnqueueUpload(
        memberId: String,
        docType: String,
        docDate: String,
        doctorName: String,
        clinicName: String,
        note: String,
        visibility: String = "public",
        followUpDate: String? = null,
        location: String? = null,
        conditionTags: List<String> = emptyList(),
        testTags: List<String> = emptyList(),
        medicineTags: List<MedicineTagDto> = emptyList(),
    ) {
        val state = _uiState.value
        val member = state.snapshot.members.firstOrNull { it.id == memberId } ?: return
        if (state.stagedFiles.isEmpty()) return
        val app = getApplication<Application>()
        val extracted = state.extractedAi
        viewModelScope.launch {
            _uiState.update { it.copy(stagingBusy = true, stagingError = null) }
            UploadQueueStore.stageUpload(
                context = app,
                memberId = member.id,
                memberName = member.fullName,
                docType = docType,
                docDate = docDate,
                doctorName = doctorName,
                clinicName = clinicName,
                note = note,
                sources = state.stagedFiles,
                aiSummary = extracted?.aiSummary,
                followUpDate = followUpDate?.trim()?.takeIf { it.isNotBlank() } ?: extracted?.followUpDate,
                location = location,
                conditionTags = conditionTags,
                testTags = testTags,
                medicineTags = medicineTags,
                visibility = visibility,
                labValues = extracted?.labValues ?: emptyList(),
            ).onSuccess {
                UploadWorker.enqueue(app)
                reloadQueue()
                _uiState.update {
                    it.copy(
                        stagingBusy = false,
                        showAddSheet = false,
                        stagedFiles = emptyList(),
                        extractedAi = null,
                        actionMessage = "Saved to upload queue — syncing now.",
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(stagingBusy = false, stagingError = friendlyError(err, "Save failed.")) }
            }
        }
    }

    fun retryQueuedUploads() {
        UploadWorker.enqueue(getApplication())
        _uiState.update { it.copy(actionMessage = "Retrying uploads…") }
    }

    fun cancelQueuedUpload(docId: String) {
        viewModelScope.launch {
            UploadQueueStore.remove(getApplication(), docId)
            reloadQueue()
        }
    }

    // ── Viewer & Preferences ──────────────────────────────────────────────────
    fun openInAppViewer(title: String, path: String, mimeType: String) =
        _uiState.update { it.copy(viewerTarget = ViewerTarget(title, path, mimeType)) }

    fun closeInAppViewer() = _uiState.update { it.copy(viewerTarget = null) }
    suspend fun getSignedUrl(path: String): Result<String> = repo.createSignedUrl(path)

    fun handleSharedUris(context: Context, uris: List<Uri>, fallbackMime: String?) {
        if (uris.isEmpty()) return
        addStagedFiles(uris.map { UploadQueueStore.inspectUri(context, it, fallbackMime ?: "application/octet-stream") })
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setDarkTheme(enabled) }
        WidgetPrefs.setDarkTheme(getApplication(), enabled)
    }
    fun setLargeText(enabled: Boolean) { viewModelScope.launch { prefsStore.setLargeText(enabled) } }
    fun setFrontendMode(mode: FrontendMode) { viewModelScope.launch { prefsStore.setFrontendMode(mode) } }
    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setBiometricLock(enabled)
            hasUnlockedThisProcess = true
            _uiState.update {
                it.copy(
                    actionMessage = if (enabled) {
                        "App Lock enabled. VaultMed locks when you leave or reopen."
                    } else {
                        "App Lock turned off."
                    },
                )
            }
        }
    }
    fun setBlockScreenshots(enabled: Boolean) { viewModelScope.launch { prefsStore.setBlockScreenshots(enabled) } }
    fun setHideWidgetDetails(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setHideWidgetDetails(enabled) }
        WidgetPrefs.setHideDetails(getApplication(), enabled)
    }
    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setDynamicColor(enabled) }
        WidgetPrefs.setDynamicColor(getApplication(), enabled)
    }
    fun completeFreshIntro() { viewModelScope.launch { prefsStore.setHasSeenIntro(true) } }
    fun completeOrientation() { viewModelScope.launch { prefsStore.setHasSeenOrientation(true) } }
    fun replayOrientation() { viewModelScope.launch { prefsStore.setHasSeenOrientation(false) } }

    fun linkAccountToMember(email: String, memberId: String?) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            repo.adminLinkAccountToMember(email, memberId)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = "Health Profile link updated.") }
                    refreshVault()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not link account.")) }
                }
        }
    }

    fun requestLinkToMember(memberId: String) {
        viewModelScope.launch {
            repo.requestMemberLink(memberId)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = "Link request sent to family admin.") }
                    refreshVault()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not request link.")) }
                }
        }
    }

    fun approveLinkForMember(memberId: String, approve: Boolean) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            repo.approveMemberLink(memberId, approve)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = if (approve) "Profile link approved." else "Request declined.") }
                    refreshVault()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not update request.")) }
                }
        }
    }

    fun mergeDuplicateMembers(sourceId: String, targetId: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            repo.mergeDuplicateMembers(sourceId, targetId)
                .onSuccess {
                    _uiState.update { it.copy(actionMessage = "Health Profiles merged cleanly.") }
                    refreshVault()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionMessage = friendlyError(err, "Could not merge profiles.")) }
                }
        }
    }

    fun setMedReminders(enabled: Boolean) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            prefsStore.setMedReminders(enabled)
            if (enabled) {
                MedicineReminderScheduler.scheduleDaily(app)
                _uiState.update { it.copy(actionMessage = "Daily reminders set (8:00 AM, 1:30 PM, 9:00 PM).") }
            } else {
                MedicineReminderScheduler.cancelAll(app)
                _uiState.update { it.copy(actionMessage = "Medicine reminders turned off.") }
            }
        }
    }

    fun sendTestReminder() {
        MedicineReminderScheduler.sendTestNow(getApplication())
        _uiState.update { it.copy(actionMessage = "Test reminder sent.") }
    }

    fun openReportFile(path: String, mimeType: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(openingFile = true) }
            repo.createSignedUrl(path)
                .onSuccess { signedUrl ->
                    _uiState.update { it.copy(openingFile = false) }
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(Uri.parse(signedUrl), mimeType.ifBlank { "*/*" })
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { getApplication<Application>().startActivity(intent) }
                        .onFailure {
                            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(signedUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { getApplication<Application>().startActivity(fallback) }
                                .onFailure {
                                    _uiState.update { s -> s.copy(actionMessage = "No viewer app found.") }
                                }
                        }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(openingFile = false, actionMessage = friendlyError(err, "Could not open file.")) }
                }
        }
    }

    fun shareText(text: String, title: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            suppressNextLock(30_000L)
            getApplication<Application>().startActivity(
                Intent.createChooser(send, title).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
            )
        }
    }

    // ── In-App GitHub Releases Updater ────────────────────────────────────────
    fun checkForAppUpdate(manual: Boolean = true) {
        if (_uiState.value.updateChecking || _uiState.value.updateDownloadProgress != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(updateChecking = true, updateStatusMessage = null) }
            when (val res = AppUpdater.checkForUpdate()) {
                is UpdateCheckResult.Available -> {
                    prefsStore.setLastUpdateCheckMs(System.currentTimeMillis())
                    _uiState.update {
                        it.copy(
                            updateChecking = false,
                            availableUpdate = res.info,
                            updateStatusMessage = "v${res.info.versionName} is ready to download.",
                        )
                    }
                }

                UpdateCheckResult.UpToDate -> {
                    prefsStore.setLastUpdateCheckMs(System.currentTimeMillis())
                    _uiState.update {
                        it.copy(
                            updateChecking = false,
                            availableUpdate = null,
                            downloadedUpdateFile = null,
                            updateStatusMessage = if (manual) "You're on the latest version." else null,
                        )
                    }
                }

                is UpdateCheckResult.Error -> {
                    _uiState.update {
                        it.copy(
                            updateChecking = false,
                            updateStatusMessage = if (manual) res.message else null,
                        )
                    }
                }
            }
        }
    }

    fun startAppUpdateDownload() {
        val app = getApplication<Application>()
        val existing = _uiState.value.downloadedUpdateFile
        if (existing != null && existing.exists()) {
            installDownloadedApk(app, existing)
            return
        }
        val info = _uiState.value.availableUpdate ?: return
        if (_uiState.value.updateDownloadProgress != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(updateDownloadProgress = 0f, updateStatusMessage = "Downloading v${info.versionName}…") }
            AppUpdater.downloadApk(app, info) { progress ->
                _uiState.update { it.copy(updateDownloadProgress = progress) }
            }.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(
                        updateDownloadProgress = null,
                        downloadedUpdateFile = apkFile,
                        updateStatusMessage = "Ready to install v${info.versionName}.",
                    )
                }
                installDownloadedApk(app, apkFile)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        updateDownloadProgress = null,
                        updateStatusMessage = friendlyError(err, "Download failed. Please try again."),
                    )
                }
            }
        }
    }

    private fun installDownloadedApk(app: Application, apkFile: File) {
        if (!AppUpdater.canInstallPackages(app)) {
            _uiState.update { it.copy(needsInstallPermission = true) }
            return
        }
        suppressNextLock(60_000L)
        AppUpdater.launchInstaller(app, apkFile).onFailure {
            _uiState.update { it.copy(updateStatusMessage = "Couldn't open the Android installer.") }
        }
    }

    fun openInstallPermissionSettings() {
        _uiState.update { it.copy(needsInstallPermission = false) }
        suppressNextLock(60_000L)
        AppUpdater.openInstallPermissionSettings(getApplication())
    }

    fun dismissInstallPermissionPrompt() {
        _uiState.update { it.copy(needsInstallPermission = false) }
    }

    fun dismissAvailableUpdate() {
        val code = _uiState.value.availableUpdate?.versionCode ?: return
        viewModelScope.launch {
            prefsStore.setDismissedUpdateVersionCode(code)
            _uiState.update { it.copy(actionMessage = "You can install it anytime in Settings → App Updates.") }
        }
    }
}
