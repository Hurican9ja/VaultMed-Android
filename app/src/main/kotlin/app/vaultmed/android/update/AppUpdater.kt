package app.vaultmed.android.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import app.vaultmed.android.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

@Immutable
data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String,
    val sha256: String? = null,
    val sizeBytes: Long = 0L,
)

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Lightweight, zero-dependency GitHub Releases self-updater.
 *
 * Supports two release formats on the configured repo (`BuildConfig.UPDATE_GITHUB_REPO`):
 * 1. Preferred: attach `latest.json` ({ versionCode, versionName, apkUrl, sha256?, notes? })
 *    alongside the `.apk` asset — compares exact integer `versionCode`.
 * 2. Fallback: reads `tag_name` (e.g. `v8.6`) and picks the first `.apk` asset from the
 *    GitHub latest release API response (uses GitHub's native `digest` field for SHA-256).
 */
object AppUpdater {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_UPDATE_AGE_DIR = "updates"
    private const val UPDATE_FILENAME = "vaultmed-update.apk"

    suspend fun checkForUpdate(repoSlug: String = BuildConfig.UPDATE_GITHUB_REPO): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val cleanRepo = repoSlug.trim().trim('/')
            if (!cleanRepo.contains('/')) {
                return@withContext UpdateCheckResult.Error("Update source is not configured.")
            }

            try {
                val apiUrl = "https://api.github.com/repos/$cleanRepo/releases/latest"
                val conn = openGet(apiUrl)
                val code = conn.responseCode
                if (code == 404) {
                    return@withContext UpdateCheckResult.UpToDate
                }
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("Couldn't check updates right now (HTTP $code).")
                }

                val body = conn.inputStream.bufferedReader().use { it.readText() }.trimStart('\uFEFF')
                conn.disconnect()

                val json = JSONObject(body)
                val assets = json.optJSONArray("assets") ?: JSONArray()

                // 1. Prefer exact `latest.json` manifest when attached to the release
                val manifestAsset = findAsset(assets) { it.equals("latest.json", ignoreCase = true) }
                if (manifestAsset != null) {
                    val manifestUrl = manifestAsset.optString("browser_download_url")
                    if (manifestUrl.startsWith("https://")) {
                        val mConn = openGet(manifestUrl)
                        if (mConn.responseCode in 200..299) {
                            val mText = mConn.inputStream.bufferedReader().use { it.readText() }.trimStart('\uFEFF')
                            mConn.disconnect()
                            val mJson = JSONObject(mText)
                            val remoteCode = mJson.optInt("versionCode", 0)
                            val remoteName = mJson.optString("versionName").ifBlank { json.optString("tag_name").removePrefix("v") }
                            val apkUrl = mJson.optString("apkUrl").ifBlank {
                                findAsset(assets) { it.endsWith(".apk", ignoreCase = true) }
                                    ?.optString("browser_download_url")
                                    .orEmpty()
                            }
                            if (remoteCode > BuildConfig.VERSION_CODE && apkUrl.startsWith("https://")) {
                                return@withContext UpdateCheckResult.Available(
                                    AppUpdateInfo(
                                        versionCode = remoteCode,
                                        versionName = remoteName,
                                        apkUrl = apkUrl,
                                        notes = mJson.optString("notes").ifBlank { json.optString("body").trim() },
                                        sha256 = mJson.optString("sha256").takeIf { it.length == 64 },
                                        sizeBytes = mJson.optLong("sizeBytes", 0L),
                                    ),
                                )
                            }
                            return@withContext UpdateCheckResult.UpToDate
                        }
                        mConn.disconnect()
                    }
                }

                // 2. Fallback: compare semver `tag_name` against BuildConfig.VERSION_NAME
                val rawTag = json.optString("tag_name").trim()
                val remoteName = rawTag.removePrefix("v").removePrefix("V")
                val apkAsset = findAsset(assets) { it.endsWith(".apk", ignoreCase = true) }
                val apkUrl = apkAsset?.optString("browser_download_url").orEmpty()
                if (apkAsset != null && apkUrl.startsWith("https://") && isVersionNewer(remoteName, BuildConfig.VERSION_NAME)) {
                    val nativeDigest = apkAsset.optString("digest")
                        .takeIf { it.startsWith("sha256:", ignoreCase = true) }
                        ?.substringAfter(':')
                        ?.takeIf { it.length == 64 }
                    return@withContext UpdateCheckResult.Available(
                        AppUpdateInfo(
                            versionCode = BuildConfig.VERSION_CODE + 1,
                            versionName = remoteName,
                            apkUrl = apkUrl,
                            notes = json.optString("body").trim().ifBlank { "Bug fixes and improvements." },
                            sha256 = nativeDigest,
                            sizeBytes = apkAsset.optLong("size", 0L),
                        ),
                    )
                }

                UpdateCheckResult.UpToDate
            } catch (_: Exception) {
                UpdateCheckResult.Error("Couldn't reach GitHub Releases. Check your connection.")
            }
        }

    suspend fun downloadApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(info.apkUrl.startsWith("https://")) { "Update URL must use HTTPS." }

            val dir = File(context.cacheDir, MAX_UPDATE_AGE_DIR).apply {
                if (exists()) listFiles()?.forEach { it.delete() } else mkdirs()
            }
            val outFile = File(dir, UPDATE_FILENAME)
            val digest = MessageDigest.getInstance("SHA-256")

            val conn = openGet(info.apkUrl, followRedirects = true)
            val status = conn.responseCode
            if (status !in 200..299) {
                conn.disconnect()
                error("Download failed (HTTP $status).")
            }

            val total = conn.contentLengthLong.takeIf { it > 0L } ?: info.sizeBytes
            var downloaded = 0L
            var lastReported = -1

            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (total > 0L) {
                            val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct / 100f)
                            }
                        }
                    }
                    output.flush()
                }
            }
            conn.disconnect()

            val expected = info.sha256?.lowercase()
            if (expected != null) {
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (actual != expected) {
                    outFile.delete()
                    error("Downloaded file failed safety verification. Please try again.")
                }
            }

            onProgress(1f)
            outFile
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun openGet(urlString: String, followRedirects: Boolean = true): HttpURLConnection {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = followRedirects
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "VaultMed-Android/${BuildConfig.VERSION_NAME}")
        }
        conn.connect()
        return conn
    }

    private fun findAsset(assets: JSONArray, match: (String) -> Boolean): JSONObject? {
        for (i in 0 until assets.length()) {
            val obj = assets.optJSONObject(i) ?: continue
            val name = obj.optString("name")
            if (match(name)) return obj
        }
        return null
    }

    internal fun isVersionNewer(remote: String, local: String): Boolean {
        val r = remote.split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val l = local.split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        if (r.isEmpty()) return false
        val maxLen = maxOf(r.size, l.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }
}
