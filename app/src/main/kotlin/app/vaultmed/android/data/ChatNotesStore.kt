package app.vaultmed.android.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CaregiverNote(
    val id: String,
    val threadId: String,
    val text: String,
    val isoDate: String,
    val createdAtMs: Long,
)

@Serializable
data class DoctorQuestion(
    val id: String,
    val threadId: String,
    val text: String,
    val done: Boolean = false,
)

@Serializable
private data class ChatLocalState(
    val notes: List<CaregiverNote> = emptyList(),
    val questions: List<DoctorQuestion> = emptyList(),
    val pinnedByThread: Map<String, List<String>> = emptyMap(),
)

/**
 * Lightweight on-device store for Chat caregiver notes, Doctor Questions checklists,
 * and per-thread pinned report IDs (max 3 per thread). Zero schema migration required.
 */
object ChatLocalStore {
    private const val PREFS_NAME = "vaultmed_chat_local_v1"
    private const val KEY_STATE = "state_json"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun read(context: Context): ChatLocalState = runCatching {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STATE, null) ?: return ChatLocalState()
        json.decodeFromString<ChatLocalState>(raw)
    }.getOrDefault(ChatLocalState())

    private fun write(context: Context, state: ChatLocalState) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STATE, json.encodeToString(state))
            .apply()
    }

    fun notes(context: Context): List<CaregiverNote> = read(context).notes

    fun addNote(context: Context, note: CaregiverNote): List<CaregiverNote> {
        val s = read(context)
        val updated = s.notes + note
        write(context, s.copy(notes = updated))
        return updated
    }

    fun deleteNote(context: Context, noteId: String): List<CaregiverNote> {
        val s = read(context)
        val updated = s.notes.filterNot { it.id == noteId }
        write(context, s.copy(notes = updated))
        return updated
    }

    fun questions(context: Context): List<DoctorQuestion> = read(context).questions

    fun addQuestion(context: Context, q: DoctorQuestion): List<DoctorQuestion> {
        val s = read(context)
        val updated = s.questions + q
        write(context, s.copy(questions = updated))
        return updated
    }

    fun toggleQuestion(context: Context, id: String): List<DoctorQuestion> {
        val s = read(context)
        val updated = s.questions.map { if (it.id == id) it.copy(done = !it.done) else it }
        write(context, s.copy(questions = updated))
        return updated
    }

    fun deleteQuestion(context: Context, id: String): List<DoctorQuestion> {
        val s = read(context)
        val updated = s.questions.filterNot { it.id == id }
        write(context, s.copy(questions = updated))
        return updated
    }

    fun pinnedMap(context: Context): Map<String, List<String>> = read(context).pinnedByThread

    fun togglePin(context: Context, threadId: String, docId: String): Map<String, List<String>> {
        val s = read(context)
        val existing = s.pinnedByThread[threadId].orEmpty()
        val next = if (docId in existing) {
            existing - docId
        } else {
            (listOf(docId) + existing).take(3) // WhatsApp-style max 3 pinned items
        }
        val map = s.pinnedByThread.toMutableMap().apply { put(threadId, next) }
        write(context, s.copy(pinnedByThread = map))
        return map
    }
}
