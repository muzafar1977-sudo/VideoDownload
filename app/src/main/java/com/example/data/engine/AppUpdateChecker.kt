package com.example.data.engine

import com.example.BuildConfig
import com.example.data.model.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Checks your GitHub Releases page for newer APK versions.
 * Replace GITHUB_RELEASES_API with your own repository after uploading the project ZIP to GitHub.
 */
object AppUpdateChecker {

    private const val GITHUB_RELEASES_API =
        "https://api.github.com/repos/muzafar1977/video-download-kurdish/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(GITHUB_RELEASES_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "VideoDownload-Android/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext Result.success(
                        AppUpdateInfo(
                            latestVersion = BuildConfig.VERSION_NAME,
                            currentVersion = BuildConfig.VERSION_NAME,
                            releaseNotes = "",
                            downloadUrl = "",
                            isUpdateAvailable = false
                        )
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("HTTP ${response.code}"))
                }
                val body = response.body?.string() ?: return@withContext Result.failure(Exception("Empty"))
                val json = JSONObject(body)
                val tag = json.optString("tag_name").trimStart('v', 'V')
                val notes = json.optString("body")
                val assets = json.optJSONArray("assets")
                var apkUrl = json.optString("html_url")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name").lowercase()
                        if (name.endsWith(".apk")) {
                            apkUrl = asset.optString("browser_download_url", apkUrl)
                            break
                        }
                    }
                }
                val isNewer = isVersionNewer(tag, BuildConfig.VERSION_NAME)
                Result.success(
                    AppUpdateInfo(
                        latestVersion = tag.ifBlank { BuildConfig.VERSION_NAME },
                        currentVersion = BuildConfig.VERSION_NAME,
                        releaseNotes = notes,
                        downloadUrl = apkUrl,
                        isUpdateAvailable = isNewer
                    )
                )
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun isVersionNewer(remote: String, local: String): Boolean {
        if (remote.isBlank()) return false
        val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val lParts = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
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
