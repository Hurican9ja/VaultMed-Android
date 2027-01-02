package app.vaultmed.android.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File
import java.util.UUID

@Serializable
data class QueuedUploadFile(
    val localFileName: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val pageOrder: Int,
)

@Serializable
data class QueuedUpload(
    val id: String,
    val memberId: String,
    val memberName: String,
    val docType: String,
    val docDate: String,
    val doctorName: String? = null,
    val clinicName: String? = null,
    val location: String? = null,
    val note: String? = null,
    val aiSummary: String? = null,
    val followUpDate: String? = null,
    val conditionTags: List<String> = emptyList(),
    val testTags: List<String> = emptyList(),
    val medicineTags: List<MedicineTagDto> = emptyList(),
    val visibility: String = "public",
    val labValues: List<LabValueDto> = emptyList(),
    val files: List<QueuedUploadFile>,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val status: String = "pending", // pending | uploading | failed
    val lastError: String? = null,
)

@Serializable
data class DocumentInsertDto(
    val id: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("doc_type") val docType: String,
    @SerialName("doc_date") val docDate: String?,
    @SerialName("doctor_name") val doctorName: String?,
    @SerialName("clinic_name") val clinicName: String?,
    val location: String? = null,
    @SerialName("condition_tags") val conditionTags: List<String> = emptyList(),
    @SerialName("test_tags") val testTags: List<String> = emptyList(),
    @SerialName("medicine_tags") val medicineTags: List<MedicineTagDto> = emptyList(),
    val readability: String = "full",
    val note: String?,
    val files: List<DocFileDto>,
    @SerialName("ai_summary") val aiSummary: String? = null,
    @SerialName("follow_up_date") val followUpDate: String? = null,
    @SerialName("lab_values") val labValues: List<LabValueDto> = emptyList(),
    val visibility: String = "public",
)

data class StagedLocalFile(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
)

object UploadQueueStore {
    private fun queueRoot(context: Context): File =
        File(context.filesDir, "upload_queue").apply { mkdirs() }

    private fun manifestFile(context: Context): File =
        File(queueRoot(context), "queue_manifest.json")

    fun docFolder(context: Context, docId: String): File =
        File(queueRoot(context), docId).apply { mkdirs() }

    fun stagedFile(context: Context, docId: String, localFileName: String): File =
        File(docFolder(context, docId), localFileName)

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw
            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .trim('_')
            .take(64)
        return cleaned.ifBlank { "report.pdf" }
    }

    fun inspectUri(context: Context, uri: Uri, fallbackMime: String = "application/octet-stream"): StagedLocalFile {
        val cr = context.contentResolver
        val resolvedMime = cr.getType(uri)?.takeIf { it.isNotBlank() } ?: fallbackMime
        var name = "report"
        var size = 0L

        runCatching {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        if (!name.contains(".")) {
            val ext = when {
                resolvedMime.contains("pdf", ignoreCase = true) -> ".pdf"
                resolvedMime.contains("png", ignoreCase = true) -> ".png"
                resolvedMime.contains("webp", ignoreCase = true) -> ".webp"
                else -> ".jpg"
            }
            name += ext
        }

        return StagedLocalFile(
            uri = uri,
            displayName = name,
            mimeType = resolvedMime,
            sizeBytes = size,
        )
    }

    suspend fun list(context: Context): List<QueuedUpload> = withContext(Dispatchers.IO) {
        runCatching {
            val f = manifestFile(context)
            if (!f.exists()) return@withContext emptyList()
            val text = f.readText(Charsets.UTF_8)
            if (text.isBlank()) return@withContext emptyList()
            SupabaseProvider.json.decodeFromString<List<QueuedUpload>>(text)
        }.getOrDefault(emptyList())
    }

    private suspend fun saveList(context: Context, items: List<QueuedUpload>) = withContext(Dispatchers.IO) {
        runCatching {
            val target = manifestFile(context)
            val tmp = File(queueRoot(context), "queue_manifest.tmp")
            tmp.writeText(SupabaseProvider.json.encodeToString(items), Charsets.UTF_8)
            tmp.renameTo(target)
        }
    }

    suspend fun stageUpload(
        context: Context,
        memberId: String,
        memberName: String,
        docType: String,
        docDate: String,
        doctorName: String?,
        clinicName: String?,
        note: String?,
        sources: List<StagedLocalFile>,
        aiSummary: String? = null,
        followUpDate: String? = null,
        location: String? = null,
        conditionTags: List<String> = emptyList(),
        testTags: List<String> = emptyList(),
        medicineTags: List<MedicineTagDto> = emptyList(),
        visibility: String = "public",
        labValues: List<LabValueDto> = emptyList(),
    ): Result<QueuedUpload> = withContext(Dispatchers.IO) {
        runCatching {
            require(sources.isNotEmpty()) { "Select or scan at least one file." }
            val docId = UUID.randomUUID().toString()
            val folder = docFolder(context, docId)
            val queuedFiles = mutableListOf<QueuedUploadFile>()

            sources.forEachIndexed { idx, src ->
                val safeName = sanitizeFileName(src.displayName)
                val prefix = String.format("%02d", idx + 1)
                val localName = "${prefix}_${safeName}"
                val dest = File(folder, localName)
                val input = context.contentResolver.openInputStream(src.uri)
                    ?: error("Could not read ${src.displayName}")
                input.use { inp ->
                    dest.outputStream().use { out -> inp.copyTo(out) }
                }
                queuedFiles.add(
                    QueuedUploadFile(
                        localFileName = localName,
                        originalName = src.displayName,
                        mimeType = src.mimeType,
                        sizeBytes = dest.length(),
                        pageOrder = idx,
                    ),
                )
            }

            val item = QueuedUpload(
                id = docId,
                memberId = memberId,
                memberName = memberName,
                docType = docType,
                docDate = docDate,
                doctorName = doctorName?.trim()?.takeIf { it.isNotBlank() },
                clinicName = clinicName?.trim()?.takeIf { it.isNotBlank() },
                location = location?.trim()?.takeIf { it.isNotBlank() },
                note = note?.trim()?.takeIf { it.isNotBlank() },
                aiSummary = aiSummary?.trim()?.takeIf { it.isNotBlank() },
                followUpDate = followUpDate?.trim()?.takeIf { it.isNotBlank() },
                conditionTags = conditionTags,
                testTags = testTags,
                medicineTags = medicineTags,
                visibility = visibility,
                labValues = labValues,
                files = queuedFiles,
            )

            val updated = list(context) + item
            saveList(context, updated)
            item
        }
    }

    suspend fun updateStatus(
        context: Context,
        docId: String,
        status: String,
        lastError: String? = null,
    ) {
        val current = list(context)
        val updated = current.map {
            if (it.id == docId) it.copy(status = status, lastError = lastError) else it
        }
        saveList(context, updated)
    }

    suspend fun remove(context: Context, docId: String) = withContext(Dispatchers.IO) {
        val remaining = list(context).filterNot { it.id == docId }
        saveList(context, remaining)
        runCatching {
            val folder = File(queueRoot(context), docId)
            if (folder.exists()) folder.deleteRecursively()
        }
    }

    suspend fun clearAll(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val root = queueRoot(context)
            if (root.exists()) root.deleteRecursively()
        }
    }
}
