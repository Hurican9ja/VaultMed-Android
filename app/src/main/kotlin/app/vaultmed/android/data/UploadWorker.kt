package app.vaultmed.android.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

class UploadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!SupabaseProvider.isConfigured) return@withContext Result.failure()

        // Ensure auth session is loaded when worker wakes in background
        runCatching { SupabaseProvider.client.auth.loadFromStorage() }
        if (SupabaseProvider.client.auth.currentUserOrNull() == null) {
            return@withContext Result.retry()
        }

        val queue = UploadQueueStore.list(applicationContext)
        if (queue.isEmpty()) return@withContext Result.success()

        var anyFailed = false
        for (item in queue) {
            UploadQueueStore.updateStatus(applicationContext, item.id, "uploading")
            val uploadedPaths = mutableListOf<String>()
            try {
                val docFiles = mutableListOf<DocFileDto>()
                for ((idx, fileMeta) in item.files.withIndex()) {
                    val file = UploadQueueStore.stagedFile(applicationContext, item.id, fileMeta.localFileName)
                    if (!file.exists()) {
                        error("Staged file missing: ${fileMeta.originalName}")
                    }
                    val bytes = file.readBytes()
                    val shortId = UUID.randomUUID().toString().replace("-", "").take(6)
                    val safeName = UploadQueueStore.sanitizeFileName(fileMeta.originalName)
                    val prefix = String.format("%02d", idx + 1)
                    val storagePath = "${item.memberId}/${item.id}/${prefix}_${shortId}_${safeName}"
                    val contentType = runCatching { ContentType.parse(fileMeta.mimeType) }
                        .getOrDefault(ContentType.Application.OctetStream)

                    SupabaseProvider.client.storage.from("medical-docs").upload(
                        path = storagePath,
                        data = bytes,
                    ) {
                        this.contentType = contentType
                        upsert = false
                    }
                    uploadedPaths.add(storagePath)

                    docFiles.add(
                        DocFileDto(
                            path = storagePath,
                            mimeType = fileMeta.mimeType,
                            originalName = fileMeta.originalName,
                            sizeBytes = fileMeta.sizeBytes,
                            pageOrder = fileMeta.pageOrder,
                        ),
                    )
                }

                val payload = DocumentInsertDto(
                    id = item.id,
                    memberId = item.memberId,
                    docType = item.docType,
                    docDate = item.docDate.ifBlank { null },
                    doctorName = item.doctorName,
                    clinicName = item.clinicName,
                    location = item.location,
                    conditionTags = item.conditionTags,
                    testTags = item.testTags,
                    medicineTags = item.medicineTags,
                    note = item.note,
                    files = docFiles,
                    aiSummary = item.aiSummary,
                    followUpDate = item.followUpDate,
                    labValues = item.labValues,
                    visibility = item.visibility,
                )

                SupabaseProvider.client.postgrest.from("documents").insert(payload)
                UploadQueueStore.remove(applicationContext, item.id)
            } catch (t: Throwable) {
                if (uploadedPaths.isNotEmpty()) {
                    runCatching {
                        SupabaseProvider.client.storage.from("medical-docs").delete(uploadedPaths)
                    }
                }
                UploadQueueStore.updateStatus(
                    context = applicationContext,
                    docId = item.id,
                    status = "failed",
                    lastError = t.message?.take(120) ?: "Upload failed — will retry when online",
                )
                anyFailed = true
            }
        }

        if (anyFailed) Result.retry() else Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "vaultmed_upload_queue"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<UploadWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }
}
