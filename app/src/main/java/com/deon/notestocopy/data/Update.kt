package com.deon.notestocopy.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * In-app update via a small JSON file on the website:
 * https://deepakdeon.in/notestocopy/latest.json
 *
 * {
 *   "versionName": "1.1.0",
 *   "versionCode": 2,
 *   "apkUrl": "https://deepakdeon.in/notestocopy/NotesToCopy-1.1.0.apk",
 *   "sha256": "<hex sha256 of the APK>",
 *   "changelog": "What changed…"
 * }
 *
 * The APK is downloaded to the app cache, its SHA-256 is verified against
 * the JSON, and the system installer is launched (never a silent install).
 */
data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val sha256: String,
    val changelog: String
)

object UpdateChecker {

    const val LATEST_JSON_URL = "https://deepakdeon.in/notestocopy/latest.json"

    /** Parse and validate latest.json. Throws with a readable message. */
    fun parse(json: String): UpdateInfo {
        val root = try {
            Json.parse(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("Update info is not valid JSON.")
        }
        val obj = root as? Map<*, *>
            ?: throw IllegalArgumentException("Update info is invalid.")
        val versionName = (obj["versionName"] as? String)?.trim().orEmpty()
        val versionCode = (obj["versionCode"] as? Number)?.toInt() ?: 0
        val apkUrl = (obj["apkUrl"] as? String)?.trim().orEmpty()
        val sha256 = (obj["sha256"] as? String)?.trim()?.lowercase().orEmpty()
        val changelog = (obj["changelog"] as? String)?.trim().orEmpty()
        if (versionName.isEmpty() || versionCode <= 0) {
            throw IllegalArgumentException("Update info has no version.")
        }
        if (!apkUrl.startsWith("https://")) {
            throw IllegalArgumentException("Update download link is not secure.")
        }
        if (sha256.length != 64 || sha256.any { it !in '0'..'9' && it !in 'a'..'f' }) {
            throw IllegalArgumentException("Update info has no valid checksum.")
        }
        return UpdateInfo(versionName, versionCode, apkUrl, sha256, changelog)
    }

    fun isNewer(info: UpdateInfo, installedVersionCode: Long): Boolean =
        info.versionCode.toLong() > installedVersionCode

    /** Fetch latest.json over HTTPS. Throws on any network/parse failure. */
    suspend fun fetch(): UpdateInfo = withContext(Dispatchers.IO) {
        val connection = URL(LATEST_JSON_URL).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", "NotesToCopy-Android")
            connection.setRequestProperty("Cache-Control", "no-cache")
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("Update check failed (HTTP $code).")
            }
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parse(text)
        } finally {
            connection.disconnect()
        }
    }

    /** Installed versionCode read from the package manager, never hardcoded. */
    fun installedVersionCode(context: Context): Long {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    fun installedVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
}

/** Downloads an update APK to the cache and verifies its SHA-256. */
class UpdateDownloader(private val context: Context) {

    /**
     * Download [info]'s APK, reporting progress as 0f..1f (or null when the
     * server does not send a content length). Returns the verified file.
     * Throws on network failure or checksum mismatch (file deleted).
     */
    suspend fun download(
        info: UpdateInfo,
        onProgress: (Float?) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, "NotesToCopy-${info.versionName}.apk")
        val connection = URL(info.apkUrl).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", "NotesToCopy-Android")
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("Download failed (HTTP $code).")
            }
            val total = connection.contentLengthLong
            var downloaded = 0L
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress(if (total > 0) downloaded.toFloat() / total else null)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        val actualSha = sha256Hex(file)
        if (!actualSha.equals(info.sha256, ignoreCase = true)) {
            file.delete()
            throw IllegalStateException(
                "Downloaded file did not match its checksum, so it was deleted. Please try again."
            )
        }
        file
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

enum class InstallResult { LAUNCHED, NEEDS_PERMISSION }

/** Launches the system installer for a downloaded update APK. */
object UpdateInstaller {

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    /**
     * Open the system package installer. Returns NEEDS_PERMISSION when the
     * "install unknown apps" permission has not been granted yet — the UI
     * then explains and offers [openInstallPermissionSettings].
     */
    fun install(context: Context, apkFile: File): InstallResult {
        if (!canInstall(context)) return InstallResult.NEEDS_PERMISSION
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return InstallResult.LAUNCHED
    }

    /** Open the system "install unknown apps" settings for this app. */
    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
