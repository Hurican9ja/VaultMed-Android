package app.vaultmed.android.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File

class LocalVaultCache(private val context: Context) {
    private val cacheFile: File
        get() = File(context.filesDir, "vault_cache_v2.json")

    suspend fun read(): VaultSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            if (!cacheFile.exists()) return@withContext null
            val raw = cacheFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) return@withContext null
            SupabaseProvider.json.decodeFromString<VaultSnapshot>(raw)
        }.getOrNull()
    }

    suspend fun write(snapshot: VaultSnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = SupabaseProvider.json.encodeToString(snapshot)
            val tmp = File(context.filesDir, "vault_cache_v2.tmp")
            tmp.writeText(encoded, Charsets.UTF_8)
            tmp.renameTo(cacheFile)
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching {
            if (cacheFile.exists()) cacheFile.delete()
        }
    }
}
