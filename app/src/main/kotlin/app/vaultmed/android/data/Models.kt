package app.vaultmed.android.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MedicineTagDto(
    val name: String = "",
    val source: String = "printed",
)

@Serializable
data class LabValueDto(
    val test: String = "",
    val value: String = "",
    val unit: String? = null,
    @SerialName("ref_range") val refRange: String? = null,
    val flag: String? = null,
)

@Serializable
data class DocFileDto(
    val path: String = "",
    @SerialName("mime_type") val mimeType: String = "application/octet-stream",
    @SerialName("original_name") val originalName: String = "",
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    @SerialName("page_order") val pageOrder: Int = 0,
    val width: Int? = null,
    val height: Int? = null,
)

@Serializable
data class MemberDto(
    val id: String = "",
    @SerialName("full_name") val fullName: String = "",
    val aliases: List<String> = emptyList(),
    val conditions: List<String> = emptyList(),
    val notes: String? = null,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("space_id") val spaceId: String? = null,
    @SerialName("linked_user_id") val linkedUserId: String? = null,
    @SerialName("link_requested_by") val linkRequestedBy: String? = null,
    @SerialName("link_requested_at") val linkRequestedAt: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
) {
    val initials: String
        get() {
            val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.isEmpty() -> "FM"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
            }
        }
}

@Serializable
data class DocumentDto(
    val id: String = "",
    @SerialName("member_id") val memberId: String = "",
    @SerialName("doc_type") val docType: String = "other",
    @SerialName("doc_date") val docDate: String? = null,
    @SerialName("patient_name_raw") val patientNameRaw: String? = null,
    @SerialName("doctor_name") val doctorName: String? = null,
    @SerialName("clinic_name") val clinicName: String? = null,
    val location: String? = null,
    @SerialName("condition_tags") val conditionTags: List<String> = emptyList(),
    @SerialName("test_tags") val testTags: List<String> = emptyList(),
    @SerialName("medicine_tags") val medicineTags: List<MedicineTagDto> = emptyList(),
    val readability: String = "full",
    val note: String? = null,
    val files: List<DocFileDto> = emptyList(),
    @SerialName("lab_values") val labValues: List<LabValueDto> = emptyList(),
    @SerialName("follow_up_date") val followUpDate: String? = null,
    @SerialName("ai_summary") val aiSummary: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
    val visibility: String = "public",
    @SerialName("space_id") val spaceId: String? = null,
    @SerialName("shared_with_emails") val sharedWithEmails: List<String>? = null,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
) {
    val effectiveDate: String
        get() = docDate?.takeIf { it.isNotBlank() } ?: createdAt.take(10)

    val displayTitle: String
        get() = when {
            !clinicName.isNullOrBlank() && docType == "discharge" -> "$clinicName Discharge"
            testTags.isNotEmpty() -> testTags.take(2).joinToString(" · ")
            !doctorName.isNullOrBlank() -> "Dr. ${doctorName.removePrefix("Dr. ").removePrefix("Dr ")}"
            !clinicName.isNullOrBlank() -> clinicName
            !note.isNullOrBlank() -> note.take(48)
            else -> docTypeLabel(docType)
        }
}

@Serializable
data class MedicineDto(
    val id: String = "",
    @SerialName("member_id") val memberId: String = "",
    @SerialName("brand_name") val brandName: String = "",
    @SerialName("generic_salt") val genericSalt: String? = null,
    val strength: String? = null,
    val form: String = "tablet",
    @SerialName("condition_tag") val conditionTag: String? = null,
    val timing: List<String> = emptyList(),
    @SerialName("food_note") val foodNote: String = "none",
    val active: Boolean = true,
    @SerialName("strip_photo_path") val stripPhotoPath: String? = null,
    @SerialName("source_doc_id") val sourceDocId: String? = null,
    val notes: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("space_id") val spaceId: String? = null,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class AllowedEmailDto(
    val email: String = "",
    val label: String? = null,
    val role: String = "member",
    @SerialName("can_create_space") val canCreateSpace: Boolean = false,
)

@Serializable
data class VaultSnapshot(
    val userId: String? = null,
    val userEmail: String = "",
    val userLabel: String? = null,
    val userRole: String = "member",
    val members: List<MemberDto> = emptyList(),
    val documents: List<DocumentDto> = emptyList(),
    val medicines: List<MedicineDto> = emptyList(),
    val syncedAtEpochMs: Long = 0L,
)

enum class FrontendMode(val key: String, val label: String, val subtitle: String) {
    DEFAULT("default", "Default", "Clean bento overview"),
    BINDER("binder", "Binder", "Member folders & timeline"),
    CHAT("chat", "Chat", "WhatsApp-style timelines"),
    ;

    companion object {
        fun fromKey(key: String?): FrontendMode =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class DocFilter(val key: String?, val label: String) {
    ALL(null, "All"),
    LAB("lab", "Labs"),
    PRESCRIPTION("prescription", "Rx"),
    DISCHARGE("discharge", "Discharge"),
    SCAN("scan", "Scans"),
    BILL("bill", "Bills"),
    OTHER("other", "Other"),
}

data class LabTrendPoint(
    val docId: String,
    val date: String,
    val numericValue: Float,
    val rawValue: String,
    val flag: String?,
)

data class LabTrendSeries(
    val testKey: String,
    val testLabel: String,
    val unit: String?,
    val normalLow: Float?,
    val normalHigh: Float?,
    val refRangeText: String?,
    val points: List<LabTrendPoint>,
) {
    val latest: LabTrendPoint get() = points.last()
    val delta: Float? get() = if (points.size >= 2) points.last().numericValue - points[points.lastIndex - 1].numericValue else null
}

data class MonthUploadCount(
    val monthKey: String,
    val label: String,
    val count: Int,
)

fun formatPrettyDate(isoDate: String): String {
    val clean = isoDate.trim().take(10)
    val parts = clean.split("-")
    if (parts.size != 3) return isoDate
    val y = parts[0]
    val m = parts[1].toIntOrNull() ?: return isoDate
    val d = parts[2].toIntOrNull() ?: return isoDate
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val mName = months.getOrNull(m - 1) ?: return isoDate
    return "$d $mName $y"
}

fun docTypeLabel(type: String): String = when (type) {
    "lab" -> "Lab Test"
    "prescription" -> "Prescription"
    "discharge" -> "Discharge"
    "scan" -> "Scan"
    "bill" -> "Hospital Bill"
    "photo" -> "Photo"
    else -> "Record"
}

fun foodNoteLabel(note: String): String = when (note) {
    "before_food" -> "Before food"
    "after_food" -> "After food"
    "any" -> "Any time"
    else -> ""
}

fun timingLabel(timing: String): String = when (timing.lowercase()) {
    "morning" -> "Morning"
    "afternoon" -> "Afternoon"
    "night" -> "Night"
    else -> timing.replaceFirstChar { it.uppercase() }
}
