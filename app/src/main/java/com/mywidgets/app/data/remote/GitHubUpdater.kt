package com.mywidgets.app.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.mywidgets.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionName: String,
    val downloadUrl: String,
    val notes: String,
    val isNewer: Boolean
)

class GitHubUpdater {

    companion object {
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/blinoed-UWU/MyWidgets/releases/latest"

        /**
         * Pure-Kotlin semver comparison handling leading 'v'/'V' and pre-release suffixes like '1.4.0-rc1'.
         */
        fun isVersionNewer(remote: String, local: String): Boolean {
            val rParts = remote.trim().trimStart('v', 'V').split(".")
                .map { it.trim().takeWhile { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
            val lParts = local.trim().trimStart('v', 'V').split(".")
                .map { it.trim().takeWhile { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
            val maxLen = maxOf(rParts.size, lParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }
    }

    suspend fun checkForUpdate(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MyWidgets/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code == 404) {
                    return@runCatching ReleaseInfo(
                        versionName = BuildConfig.VERSION_NAME,
                        downloadUrl = "",
                        notes = "",
                        isNewer = false
                    )
                }
                if (code == 403) {
                    throw IllegalStateException("Лимит запросов GitHub API. Попробуйте чуть позже.")
                }
                if (code !in 200..299) {
                    throw IllegalStateException("GitHub API вернул код $code")
                }

                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", BuildConfig.VERSION_NAME).trimStart('v', 'V')
                val notes = json.optString("body", "")
                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            break
                        }
                    }
                }

                ReleaseInfo(
                    versionName = tag,
                    downloadUrl = apkUrl,
                    notes = notes,
                    isNewer = apkUrl.isNotBlank() && isVersionNewer(tag, BuildConfig.VERSION_NAME)
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                withContext(Dispatchers.Main) {
                    context.startActivity(permIntent)
                }
                throw IllegalStateException("Разрешите установку из этого источника и нажмите «Установить» снова")
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val tmpFile = File(updatesDir, "MyWidgets-latest.apk.tmp")
            val apkFile = File(updatesDir, "MyWidgets-latest.apk")
            if (tmpFile.exists()) tmpFile.delete()

            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 20_000
                readTimeout = 45_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "MyWidgets/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Ошибка загрузки APK (${conn.responseCode})")
                }

                val total = conn.contentLengthLong
                var downloaded = 0L
                var lastReportedPct = -1f
                conn.inputStream.use { input ->
                    tmpFile.outputStream().use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            val pct = if (total > 0L) {
                                (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            } else {
                                (downloaded.toFloat() / (downloaded + 512_000L)).coerceIn(0.05f, 0.95f)
                            }
                            if (pct - lastReportedPct >= 0.02f || pct >= 1f) {
                                lastReportedPct = pct
                                withContext(Dispatchers.Main) { onProgress(pct) }
                            }
                        }
                        output.flush()
                    }
                }
                withContext(Dispatchers.Main) { onProgress(1f) }
            } finally {
                conn.disconnect()
            }

            // Validate downloaded APK integrity before handing to Android PackageInstaller
            if (!tmpFile.exists() || tmpFile.length() < 100_000L) {
                tmpFile.delete()
                throw IllegalStateException("Файл обновления повреждён или загружен не полностью")
            }
            val magic = ByteArray(2)
            tmpFile.inputStream().use { it.read(magic) }
            if (magic[0] != 'P'.code.toByte() || magic[1] != 'K'.code.toByte()) {
                tmpFile.delete()
                throw IllegalStateException("Загруженный файл не является корректным APK")
            }

            @Suppress("DEPRECATION")
            val archiveInfo = context.packageManager.getPackageArchiveInfo(tmpFile.absolutePath, 0)
            if (archiveInfo == null || archiveInfo.packageName != context.packageName) {
                tmpFile.delete()
                throw IllegalStateException("APK не соответствует пакету ${context.packageName}")
            }

            if (apkFile.exists()) apkFile.delete()
            if (!tmpFile.renameTo(apkFile)) {
                tmpFile.copyTo(apkFile, overwrite = true)
                tmpFile.delete()
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(installIntent)
            }
        }
    }
}
