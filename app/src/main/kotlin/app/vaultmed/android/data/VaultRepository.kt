package app.vaultmed.android.data

import android.content.Context
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.Serializable
import java.time.Instant
import kotlin.time.Duration.Companion.minutes

@Serializable
data class MemberUpsertDto(
    @SerialName("full_name") val fullName: String,
    val conditions: List<String> = emptyList(),
    val notes: String? = null,
)

@Serializable
data class MedicineUpsertDto(
    @SerialName("member_id") val memberId: String,
    @SerialName("brand_name") val brandName: String,
    @SerialName("generic_salt") val genericSalt: String? = null,
    val strength: String? = null,
    val form: String = "tablet",
    val timing: List<String> = listOf("morning"),
    @SerialName("food_note") val foodNote: String = "after_food",
    val active: Boolean = true,
    val notes: String? = null,
)

@Serializable
data class DocumentUpdateDto(
    @SerialName("doc_type") val docType: String,
    @SerialName("doc_date") val docDate: String?,
    @SerialName("doctor_name") val doctorName: String?,
    @SerialName("clinic_name") val clinicName: String?,
    val note: String?,
    val visibility: String,
)

@Serializable
data class AllowedEmailInsertDto(
    val email: String,
    val label: String?,
    val role: String = "member",
    @SerialName("can_create_space") val canCreateSpace: Boolean = false,
)

sealed interface RefreshResult {
    data class Success(val snapshot: VaultSnapshot) : RefreshResult
    data class AccessDenied(val email: String) : RefreshResult
    data class Failure(val message: String, val cached: VaultSnapshot?) : RefreshResult
}

class VaultRepository(private val appContext: Context) {
    private val cache = LocalVaultCache(appContext.applicationContext)
    private val client get() = SupabaseProvider.client

    suspend fun readCached(): VaultSnapshot? = cache.read()
    suspend fun clearCache() {
        cache.clear()
        app.vaultmed.android.ui.viewer.ViewedFilesCache.clearAll(appContext)
        UploadQueueStore.clearAll(appContext)
        app.vaultmed.android.widget.VaultMedWidgetProvider.refreshAll(appContext)
    }

    fun currentEmail(): String? =
        runCatching { client.auth.currentUserOrNull()?.email?.trim()?.lowercase() }.getOrNull()

    suspend fun sendEmailOtp(email: String): Result<Unit> = runCatching {
        val clean = email.trim().lowercase()
        client.auth.signInWith(OTP) {
            this.email = clean
            createUser = true
        }
    }

    suspend fun verifyEmailOtp(email: String, code: String): Result<Unit> = runCatching {
        client.auth.verifyEmailOtp(
            type = OtpType.Email.EMAIL,
            email = email.trim().lowercase(),
            token = code.trim(),
        )
    }

    suspend fun signInWithGoogle(): Result<Unit> = runCatching {
        client.auth.signInWith(Google)
    }

    suspend fun signOut() {
        runCatching { client.auth.signOut() }
        clearCache()
    }

    suspend fun refreshVault(): RefreshResult {
        val cached = cache.read()
        val email = currentEmail()
            ?: return RefreshResult.Failure("Not signed in.", cached)

        return try {
            val allowedList = runCatching {
                client.postgrest.from("allowed_emails")
                    .select()
                    .decodeList<AllowedEmailDto>()
            }.getOrDefault(emptyList())

            val allowedEntry = allowedList.firstOrNull { it.email.trim().lowercase() == email }
            if (allowedList.isNotEmpty() && allowedEntry == null) {
                return RefreshResult.AccessDenied(email)
            }

            val members = client.postgrest.from("members")
                .select { order("full_name", order = Order.ASCENDING) }
                .decodeList<MemberDto>()

            val documents = client.postgrest.from("documents")
                .select {
                    order("doc_date", order = Order.DESCENDING)
                    order("created_at", order = Order.DESCENDING)
                }
                .decodeList<DocumentDto>()
                .filter { it.deletedAt.isNullOrBlank() }

            val medicines = client.postgrest.from("medicines")
                .select { order("brand_name", order = Order.ASCENDING) }
                .decodeList<MedicineDto>()
                .filter { it.deletedAt.isNullOrBlank() }

            val currentUid = runCatching { client.auth.currentUserOrNull()?.id }.getOrNull()
            val snapshot = VaultSnapshot(
                userId = currentUid,
                userEmail = email,
                userLabel = allowedEntry?.label,
                userRole = allowedEntry?.role ?: "member",
                members = members,
                documents = documents,
                medicines = medicines,
                syncedAtEpochMs = System.currentTimeMillis(),
            )
            cache.write(snapshot)
            app.vaultmed.android.widget.VaultMedWidgetProvider.refreshAll(appContext)
            RefreshResult.Success(snapshot)
        } catch (t: Throwable) {
            val msg = t.message?.takeIf { it.isNotBlank() } ?: "Could not reach VaultMed server."
            if (msg.contains("permission denied", ignoreCase = true) ||
                msg.contains("row-level security", ignoreCase = true)
            ) {
                RefreshResult.AccessDenied(email)
            } else {
                RefreshResult.Failure(msg, cached)
            }
        }
    }

    // ── Members CRUD ──────────────────────────────────────────────────────────
    suspend fun createMember(fullName: String, conditions: List<String>, notes: String?): Result<Unit> = runCatching {
        client.postgrest.from("members").insert(
            MemberUpsertDto(
                fullName = fullName.trim(),
                conditions = conditions,
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
            ),
        )
    }

    suspend fun updateMember(id: String, fullName: String, conditions: List<String>, notes: String?): Result<Unit> = runCatching {
        client.postgrest.from("members").update(
            MemberUpsertDto(
                fullName = fullName.trim(),
                conditions = conditions,
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
            ),
        ) {
            filter { eq("id", id) }
        }
    }

    suspend fun deleteMember(id: String): Result<Unit> = runCatching {
        client.postgrest.from("members").delete {
            filter { eq("id", id) }
        }
    }

    // ── Medicines CRUD ────────────────────────────────────────────────────────
    suspend fun createMedicine(dto: MedicineUpsertDto): Result<Unit> = runCatching {
        client.postgrest.from("medicines").insert(dto)
    }

    suspend fun toggleMedicineActive(id: String, active: Boolean): Result<Unit> = runCatching {
        client.postgrest.from("medicines").update({
            set("active", active)
        }) {
            filter { eq("id", id) }
        }
    }

    suspend fun deleteMedicine(id: String): Result<Unit> = runCatching {
        client.postgrest.from("medicines").delete {
            filter { eq("id", id) }
        }
    }

    // ── Documents Edit / Trash / Visibility ───────────────────────────────────
    suspend fun updateDocument(id: String, dto: DocumentUpdateDto): Result<Unit> = runCatching {
        client.postgrest.from("documents").update(dto) {
            filter { eq("id", id) }
        }
    }

    suspend fun softDeleteDocument(id: String): Result<Unit> = runCatching {
        val nowIso = Instant.now().toString()
        client.postgrest.from("documents").update({
            set("deleted_at", nowIso)
        }) {
            filter { eq("id", id) }
        }
    }

    suspend fun fetchTrashDocuments(): Result<List<DocumentDto>> = runCatching {
        client.postgrest.from("documents")
            .select { order("deleted_at", order = Order.DESCENDING) }
            .decodeList<DocumentDto>()
            .filter { !it.deletedAt.isNullOrBlank() }
    }

    suspend fun restoreDocument(id: String): Result<Unit> = runCatching {
        client.postgrest.from("documents").update({
            set("deleted_at", null as String?)
        }) {
            filter { eq("id", id) }
        }
    }

    suspend fun deleteDocumentForever(doc: DocumentDto): Result<Unit> = runCatching {
        val paths = doc.files.map { it.path }.filter { it.isNotBlank() }
        if (paths.isNotEmpty()) {
            runCatching { client.storage.from("medical-docs").delete(paths) }
        }
        client.postgrest.from("documents").delete {
            filter { eq("id", doc.id) }
        }
    }

    // ── Admin Allowed Emails ──────────────────────────────────────────────────
    suspend fun fetchAllowedEmails(): Result<List<AllowedEmailDto>> = runCatching {
        client.postgrest.from("allowed_emails")
            .select { order("email", order = Order.ASCENDING) }
            .decodeList<AllowedEmailDto>()
    }

    suspend fun addAllowedEmail(email: String, label: String?): Result<Unit> = runCatching {
        client.postgrest.from("allowed_emails").insert(
            AllowedEmailInsertDto(
                email = email.trim().lowercase(),
                label = label?.trim()?.takeIf { it.isNotBlank() },
            ),
        )
    }

    suspend fun toggleCanCreateSpace(email: String, canCreate: Boolean): Result<Unit> = runCatching {
        client.postgrest.from("allowed_emails").update({
            set("can_create_space", canCreate)
        }) {
            filter { eq("email", email) }
        }
    }

    suspend fun saveMyDisplayName(name: String): Result<Unit> = runCatching {
        val clean = name.trim().take(80)
        if (clean.isBlank()) return@runCatching
        client.auth.updateUser {
            data = buildJsonObject { put("full_name", clean) }
        }
        runCatching {
            client.postgrest.rpc(
                function = "update_my_display_name",
                parameters = buildJsonObject { put("p_name", clean) },
            )
        }
    }

    suspend fun removeAllowedEmail(email: String): Result<Unit> = runCatching {
        client.postgrest.from("allowed_emails").delete {
            filter { eq("email", email) }
        }
    }

    // ── Phase 12: Account <-> Health Profile Linking & Duplicate Merge ────────
    suspend fun adminLinkAccountToMember(email: String, memberId: String?): Result<Unit> = runCatching {
        client.postgrest.rpc(
            function = "admin_link_account_to_member",
            parameters = buildJsonObject {
                put("p_email", email.trim().lowercase())
                if (memberId != null) put("p_member_id", memberId) else put("p_member_id", JsonNull)
            },
        )
    }

    suspend fun requestMemberLink(memberId: String): Result<Unit> = runCatching {
        client.postgrest.rpc(
            function = "request_member_link",
            parameters = buildJsonObject { put("p_member_id", memberId) },
        )
    }

    suspend fun approveMemberLink(memberId: String, approve: Boolean): Result<Unit> = runCatching {
        client.postgrest.rpc(
            function = "approve_member_link",
            parameters = buildJsonObject {
                put("p_member_id", memberId)
                put("p_approve", approve)
            },
        )
    }

    suspend fun mergeDuplicateMembers(sourceId: String, targetId: String): Result<Unit> = runCatching {
        client.postgrest.rpc(
            function = "merge_duplicate_members",
            parameters = buildJsonObject {
                put("p_source_id", sourceId)
                put("p_target_id", targetId)
            },
        )
    }

    suspend fun createSignedUrl(path: String): Result<String> = runCatching {
        client.storage.from("medical-docs").createSignedUrl(path = path, expiresIn = 15.minutes)
    }

    companion object {
        private val NUMBER_REGEX = Regex("-?\\d+(?:\\.\\d+)?")
        private val RANGE_REGEX = Regex("(-?\\d+(?:\\.\\d+)?)\\s*[-–to]+\\s*(-?\\d+(?:\\.\\d+)?)")
        private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        fun extractLabTrends(docs: List<DocumentDto>, memberId: String?): List<LabTrendSeries> {
            val filtered = docs.filter { memberId == null || it.memberId == memberId }
            val buckets = linkedMapOf<String, MutableList<Pair<LabValueDto, DocumentDto>>>()

            filtered.forEach { doc ->
                doc.labValues.forEach { lab ->
                    val name = lab.test.trim()
                    if (name.isBlank()) return@forEach
                    val numMatch = NUMBER_REGEX.find(lab.value) ?: return@forEach
                    numMatch.value.toFloatOrNull() ?: return@forEach
                    val key = name.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                    buckets.getOrPut(key) { mutableListOf() }.add(lab to doc)
                }
            }

            return buckets.mapNotNull { (key, entries) ->
                if (entries.isEmpty()) return@mapNotNull null
                val sorted = entries.sortedBy { it.second.effectiveDate }
                val first = sorted.last().first
                val refMatch = first.refRange?.let { RANGE_REGEX.find(it) }
                val low = refMatch?.groupValues?.getOrNull(1)?.toFloatOrNull()
                val high = refMatch?.groupValues?.getOrNull(2)?.toFloatOrNull()

                val points = sorted.mapNotNull { (lab, doc) ->
                    val num = NUMBER_REGEX.find(lab.value)?.value?.toFloatOrNull() ?: return@mapNotNull null
                    LabTrendPoint(
                        docId = doc.id,
                        date = doc.effectiveDate,
                        numericValue = num,
                        rawValue = lab.value,
                        flag = lab.flag,
                    )
                }.distinctBy { it.date + "_" + it.numericValue }

                if (points.isEmpty()) return@mapNotNull null

                LabTrendSeries(
                    testKey = key,
                    testLabel = first.test.trim(),
                    unit = first.unit?.takeIf { it.isNotBlank() },
                    normalLow = low,
                    normalHigh = high,
                    refRangeText = first.refRange?.takeIf { it.isNotBlank() },
                    points = points,
                )
            }.sortedWith(
                compareByDescending<LabTrendSeries> { it.points.size >= 2 }
                    .thenByDescending { it.points.size }
                    .thenBy { it.testLabel },
            )
        }

        fun monthlyUploads(docs: List<DocumentDto>, limit: Int = 6): List<MonthUploadCount> {
            val counts = docs
                .mapNotNull { it.effectiveDate.takeIf { d -> d.length >= 7 }?.substring(0, 7) }
                .groupingBy { it }
                .eachCount()
                .toSortedMap()

            return counts.entries.toList().takeLast(limit).map { (ym, count) ->
                val monthIdx = ym.substringAfter("-").toIntOrNull()?.minus(1)
                val label = if (monthIdx != null && monthIdx in 0..11) MONTHS[monthIdx] else ym
                MonthUploadCount(monthKey = ym, label = label, count = count)
            }
        }

        fun buildReportShareText(doc: DocumentDto, memberName: String): String = buildString {
            appendLine("VaultMed Record — $memberName")
            appendLine("${doc.displayTitle} (${docTypeLabel(doc.docType)})")
            if (doc.effectiveDate.isNotBlank()) appendLine("Date: ${formatPrettyDate(doc.effectiveDate)}")
            if (!doc.doctorName.isNullOrBlank()) appendLine("Doctor: ${doc.doctorName}")
            if (!doc.clinicName.isNullOrBlank()) appendLine("Clinic: ${doc.clinicName}")
            if (!doc.aiSummary.isNullOrBlank()) {
                appendLine()
                appendLine("Summary: ${doc.aiSummary}")
            }
            if (doc.labValues.isNotEmpty()) {
                appendLine()
                appendLine("Lab Results:")
                doc.labValues.forEach { lv ->
                    val flagSuffix = lv.flag?.uppercase()?.let { " [$it]" } ?: ""
                    val unitSuffix = lv.unit?.let { " $it" } ?: ""
                    appendLine("• ${lv.test}: ${lv.value}$unitSuffix$flagSuffix")
                }
            }
            if (doc.medicineTags.isNotEmpty()) {
                appendLine()
                appendLine("Medicines: ${doc.medicineTags.joinToString(", ") { it.name }}")
            }
            if (!doc.followUpDate.isNullOrBlank()) {
                appendLine()
                appendLine("Follow-up: ${formatPrettyDate(doc.followUpDate)}")
            }
        }.trim()

        fun buildMemberSummaryText(
            member: MemberDto,
            docs: List<DocumentDto>,
            meds: List<MedicineDto>,
        ): String = buildString {
            appendLine("Health Card — ${member.fullName}")
            if (member.conditions.isNotEmpty()) {
                appendLine("Conditions: ${member.conditions.joinToString(", ")}")
            }
            val activeMeds = meds.filter { it.active }
            if (activeMeds.isNotEmpty()) {
                appendLine()
                appendLine("Active Medicines (${activeMeds.size}):")
                activeMeds.forEach { m ->
                    val timing = m.timing.joinToString("/") { timingLabel(it) }
                    val strength = m.strength?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
                    appendLine("• ${m.brandName}$strength${if (timing.isNotBlank()) " — $timing" else ""}")
                }
            }
            if (docs.isNotEmpty()) {
                appendLine()
                appendLine("Recent Records (${docs.size} total):")
                docs.take(5).forEach { d ->
                    appendLine("• ${formatPrettyDate(d.effectiveDate)}: ${d.displayTitle} (${docTypeLabel(d.docType)})")
                }
            }
        }.trim()
    }
}
