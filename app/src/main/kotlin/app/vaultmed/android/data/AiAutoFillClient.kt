package app.vaultmed.android.data

import android.content.Context
import android.util.Base64
import app.vaultmed.android.BuildConfig
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class ExtractedReportFields(
    val docType: String? = null,
    val docDate: String? = null,
    val doctorName: String? = null,
    val clinicName: String? = null,
    val note: String? = null,
    val aiSummary: String? = null,
    val followUpDate: String? = null,
    val labValues: List<LabValueDto> = emptyList(),
)

object AiAutoFillClient {
    private val endpoint: String
        get() = BuildConfig.AI_EXTRACT_URL.trim()
    private const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
    private const val MAX_INLINE_BYTES = 4_500_000L

    private const val EXTRACTION_PROMPT = """
Extract structured metadata from this medical document for a family health vault.
Return ONLY valid JSON with these exact keys (use null if missing):
{
  "doc_type": "lab" | "prescription" | "discharge" | "scan" | "bill" | "photo" | "other",
  "doc_date": "YYYY-MM-DD" or null,
  "doctor_name": string or null,
  "clinic_name": string or null,
  "follow_up_date": "YYYY-MM-DD" or null,
  "ai_summary": short 1-2 sentence plain-English summary (no medical advice) or null,
  "lab_values": [
    { "test": string, "value": string, "unit": string or null, "ref_range": string or null, "flag": "high" | "low" | "normal" | null }
  ]
}
"""

    suspend fun askVaultQuestion(
        question: String,
        members: List<MemberDto>,
        documents: List<DocumentDto>,
        medicines: List<MedicineDto>,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = SupabaseProvider.client.auth.currentAccessTokenOrNull()
                ?: error("Sign in again to ask AI.")
            val memberNames = members.associate { it.id to it.fullName }

            val contextText = buildString {
                appendLine("Family Members: ${members.joinToString(", ") { it.fullName }}")
                if (medicines.isNotEmpty()) {
                    appendLine("\nActive Medicines:")
                    medicines.filter { it.active }.take(30).forEach { m ->
                        val who = memberNames[m.memberId] ?: "Family"
                        appendLine("- [$who] ${m.brandName} ${m.strength.orEmpty()} (${m.timing.joinToString("/")}, ${foodNoteLabel(m.foodNote)})")
                    }
                }
                if (documents.isNotEmpty()) {
                    appendLine("\nSaved Medical Records (newest first):")
                    documents.take(25).forEach { d ->
                        val who = memberNames[d.memberId] ?: "Family"
                        val labs = d.labValues.take(8).joinToString(", ") { "${it.test}=${it.value}${it.unit.orEmpty()}${it.flag?.let { f -> "[$f]" } ?: ""}" }
                        appendLine("- [${d.effectiveDate}] $who · ${docTypeLabel(d.docType)} · ${d.displayTitle}${d.doctorName?.let { " · Dr. $it" } ?: ""}${d.aiSummary?.let { " · Summary: $it" } ?: ""}${if (labs.isNotBlank()) " · Labs: $labs" else ""}")
                    }
                }
            }.take(16000)

            val prompt = """
You are VaultMed's grounded family health records assistant.
Answer the user's question strictly using ONLY the saved records below. Do NOT give medical advice or diagnose.
If the answer isn't in the records, say so briefly. Keep it friendly, clear, and concise (2-4 sentences).
Return ONLY valid JSON: { "answer": "..." }

SAVED RECORDS:
$contextText

QUESTION: $question
""".trim()

            val reqJson = buildJsonObject {
                put("prompt", prompt)
                put("model", DEFAULT_MODEL)
                putJsonArray("inlineParts") {}
            }.toString()

            val endpointUrl = endpoint.ifBlank {
                error("AI endpoint isn't configured in this build. Set AI_EXTRACT_URL in local.properties.")
            }
            val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 35_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
            }
            conn.outputStream.use { it.write(reqJson.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                val errMsg = runCatching {
                    SupabaseProvider.json.parseToJsonElement(bodyText)
                        .jsonObject["error"]?.jsonPrimitive?.content
                }.getOrNull()
                error(errMsg ?: "AI error ($code)")
            }

            val wrapper = SupabaseProvider.json.parseToJsonElement(bodyText).jsonObject
            val rawInner = wrapper["text"]?.jsonPrimitive?.content
                ?: error("AI returned an empty response.")
            val cleaned = rawInner.trim()
                .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            runCatching {
                SupabaseProvider.json.parseToJsonElement(cleaned)
                    .jsonObject["answer"]?.jsonPrimitive?.content
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: cleaned
        }
    }

    suspend fun extractFromStagedFiles(
        context: Context,
        files: List<StagedLocalFile>,
    ): Result<ExtractedReportFields> = withContext(Dispatchers.IO) {
        runCatching {
            val token = SupabaseProvider.client.auth.currentAccessTokenOrNull()
                ?: error("Sign in again to use AI Auto-Fill.")

            val inlineParts = mutableListOf<JsonObject>()
            for (file in files.take(2)) {
                val bytes = context.contentResolver.openInputStream(file.uri)?.use { it.readBytes() }
                    ?: continue
                if (bytes.isEmpty() || bytes.size > MAX_INLINE_BYTES) continue
                val mime = if (file.mimeType.startsWith("image/") || file.mimeType == "application/pdf") {
                    file.mimeType
                } else {
                    continue
                }
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                inlineParts.add(
                    buildJsonObject {
                        put(
                            "inline_data",
                            buildJsonObject {
                                put("mime_type", mime)
                                put("data", b64)
                            },
                        )
                    },
                )
            }

            if (inlineParts.isEmpty()) {
                error("Attached file is too large (>4.5 MB) or unsupported for AI Auto-Fill.")
            }

            val reqJson = buildJsonObject {
                put("prompt", EXTRACTION_PROMPT)
                put("model", DEFAULT_MODEL)
                putJsonArray("inlineParts") {
                    inlineParts.forEach { add(it) }
                }
            }.toString()

            val endpointUrl = endpoint.ifBlank {
                error("AI endpoint isn't configured in this build. Set AI_EXTRACT_URL in local.properties.")
            }
            val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
            }

            conn.outputStream.use { out -> out.write(reqJson.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                val errMsg = runCatching {
                    SupabaseProvider.json.parseToJsonElement(bodyText)
                        .jsonObject["error"]?.jsonPrimitive?.content
                }.getOrNull()
                error(errMsg ?: "AI Auto-Fill error ($code)")
            }

            val wrapper = SupabaseProvider.json.parseToJsonElement(bodyText).jsonObject
            val rawInner = wrapper["text"]?.jsonPrimitive?.content
                ?: error("AI returned an empty response.")

            val cleaned = rawInner
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val obj = SupabaseProvider.json.parseToJsonElement(cleaned).jsonObject

            fun str(key: String): String? =
                runCatching { obj[key]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() && it != "null" } }
                    .getOrNull()

            val labs = runCatching {
                val arr = obj["lab_values"] as? JsonArray ?: return@runCatching emptyList()
                arr.mapNotNull { elem ->
                    val lo = elem as? JsonObject ?: return@mapNotNull null
                    val test = lo["test"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val value = lo["value"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    LabValueDto(
                        test = test,
                        value = value,
                        unit = lo["unit"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() && it != "null" },
                        refRange = lo["ref_range"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() && it != "null" },
                        flag = lo["flag"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() && it != "null" },
                    )
                }
            }.getOrDefault(emptyList())

            ExtractedReportFields(
                docType = str("doc_type"),
                docDate = str("doc_date"),
                doctorName = str("doctor_name"),
                clinicName = str("clinic_name"),
                aiSummary = str("ai_summary"),
                followUpDate = str("follow_up_date"),
                labValues = labs,
            )
        }
    }
}
