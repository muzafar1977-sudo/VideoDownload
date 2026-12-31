package com.example.data.engine

import android.content.Context
import com.example.data.i18n.AppStrings
import com.example.data.model.AudioFormat
import com.example.data.model.AudioQuality
import com.example.data.model.MediaInfo
import com.example.data.model.SupportedPlatform
import com.example.data.model.VideoQualityOption
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class LocalizedEngineException(
    val userMessage: String,
    val rawDebugError: String
) : Exception(userMessage)

sealed class EngineUpdateResult {
    data class Updated(val newVersion: String) : EngineUpdateResult()
    data class AlreadyUpToDate(val currentVersion: String) : EngineUpdateResult()
    data object Failed : EngineUpdateResult()
}

class MediaEngine(private val context: Context) {

    private val initMutex = Mutex()

    @Volatile
    var isInitialized: Boolean = false
        private set

    private val infoCache = ConcurrentHashMap<String, MediaInfo>()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun getCachedMediaInfo(url: String): MediaInfo? = infoCache[url]

    fun cacheMediaInfo(url: String, info: MediaInfo) {
        infoCache[url] = info
    }

    suspend fun ensureInitialized(): Boolean = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext true
        initMutex.withLock {
            if (isInitialized) return@withLock true
            try {
                YoutubeDL.getInstance().init(context)
                try {
                    FFmpeg.getInstance().init(context)
                } catch (_: Throwable) {
                    // FFmpeg optional fallback if unavailable on an ABI
                }
                isInitialized = true
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    fun getCurrentEngineVersion(): String {
        return try {
            YoutubeDL.getInstance().version(context) ?: "yt-dlp 0.18.1"
        } catch (_: Throwable) {
            "yt-dlp 0.18.1"
        }
    }

    /**
     * Resolves Facebook redirect URLs (facebook.com/share/v/, fb.watch, m.facebook.com)
     * to the final canonical video URL before handing to yt-dlp.
     */
    suspend fun resolveFinalUrl(
        inputUrl: String,
        platform: SupportedPlatform
    ): String = withContext(Dispatchers.IO) {
        val cleaned = PlatformUrlParser.cleanAndNormalize(inputUrl)
        if (platform != SupportedPlatform.FACEBOOK ||
            !PlatformUrlParser.needsFacebookRedirectResolution(cleaned)
        ) {
            return@withContext cleaned
        }

        // First convert m.facebook.com to www.facebook.com cleanly if not a share redirect
        val normalizedHostUrl = cleaned
            .replace("://m.facebook.com/", "://www.facebook.com/", ignoreCase = true)
            .replace("://mobile.facebook.com/", "://www.facebook.com/", ignoreCase = true)

        try {
            val request = Request.Builder()
                .url(normalizedHostUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val redirectedUrl = response.request.url.toString()
                val cleanedRedirect = PlatformUrlParser.cleanAndNormalize(redirectedUrl)

                // If HTTP redirect already landed on a reel/watch/videos page, use it
                if (!cleanedRedirect.contains("/share/", ignoreCase = true) &&
                    !cleanedRedirect.contains("fb.watch/", ignoreCase = true) &&
                    !cleanedRedirect.contains("/login", ignoreCase = true)
                ) {
                    return@withContext cleanedRedirect
                        .replace("://m.facebook.com/", "://www.facebook.com/", ignoreCase = true)
                }

                // Otherwise inspect HTML meta og:url or canonical link inside the first 128 KB
                val html = response.body?.string()?.take(131_072).orEmpty()
                val ogUrl = Regex(
                    """property=["']og:url["'][^>]*content=["']([^"']+)["']""",
                    RegexOption.IGNORE_CASE
                ).find(html)?.groupValues?.getOrNull(1)
                    ?: Regex(
                        """content=["']([^"']+)["'][^>]*property=["']og:url["']""",
                        RegexOption.IGNORE_CASE
                    ).find(html)?.groupValues?.getOrNull(1)
                    ?: Regex(
                        """rel=["']canonical["'][^>]*href=["']([^"']+)["']""",
                        RegexOption.IGNORE_CASE
                    ).find(html)?.groupValues?.getOrNull(1)

                if (!ogUrl.isNullOrBlank() &&
                    !ogUrl.contains("/share/", ignoreCase = true) &&
                    !ogUrl.contains("/login", ignoreCase = true)
                ) {
                    val decoded = ogUrl.replace("&amp;", "&")
                    return@withContext PlatformUrlParser.cleanAndNormalize(decoded)
                        .replace("://m.facebook.com/", "://www.facebook.com/", ignoreCase = true)
                }

                cleanedRedirect.replace("://m.facebook.com/", "://www.facebook.com/", ignoreCase = true)
            }
        } catch (_: Throwable) {
            normalizedHostUrl
        }
    }

    /**
     * Checks official yt-dlp GitHub Releases API and updates yt-dlp silently
     * via youtubedl-android UpdateChannel.STABLE (no new APK required).
     * Never crashes; preserves existing engine on any failure.
     */
    suspend fun checkAndUpdateEngine(): EngineUpdateResult = withContext(Dispatchers.IO) {
        try {
            val initialized = ensureInitialized()
            if (!initialized) return@withContext EngineUpdateResult.Failed

            val currentVersion = getCurrentEngineVersion()
            val latestTag = fetchLatestYtDlpReleaseTag()

            if (latestTag != null && currentVersion.contains(latestTag, ignoreCase = true)) {
                return@withContext EngineUpdateResult.AlreadyUpToDate(currentVersion)
            }

            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context,
                YoutubeDL.UpdateChannel.STABLE
            )
            when (status) {
                YoutubeDL.UpdateStatus.DONE -> {
                    val updatedVersion = getCurrentEngineVersion()
                    EngineUpdateResult.Updated(updatedVersion)
                }
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> {
                    EngineUpdateResult.AlreadyUpToDate(currentVersion)
                }
                null -> EngineUpdateResult.Failed
            }
        } catch (_: Throwable) {
            EngineUpdateResult.Failed
        }
    }

    private fun fetchLatestYtDlpReleaseTag(): String? {
        return try {
            val req = Request.Builder()
                .url("https://api.github.com/repos/yt-dlp/yt-dlp/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "VideoDownload-Android/1.3")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                JSONObject(body).optString("tag_name").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchMediaInfo(
        url: String,
        platform: SupportedPlatform,
        strings: AppStrings
    ): Result<MediaInfo> = withContext(Dispatchers.IO) {
        infoCache[url]?.let { return@withContext Result.success(it) }
        try {
            if (!ensureInitialized()) {
                return@withContext Result.failure(
                    LocalizedEngineException(strings.errEngineBusy, "yt-dlp init failed")
                )
            }

            val request = YoutubeDLRequest(url).apply {
                addOption("--dump-json")
                addOption("--no-playlist")
                addOption("--no-warnings")
                addOption("--socket-timeout", "15")
                if (platform == SupportedPlatform.TIKTOK) {
                    addOption("--extractor-args", "tiktok:api_hostname=api16-normal-c-useast1a.tiktokv.com")
                }
            }

            val info = YoutubeDL.getInstance().getInfo(request)
            val durationSec = info.duration.toLong().coerceAtLeast(0L)
            val formats = info.formats.orEmpty()
            val qualities = buildQualityOptions(formats, durationSec)

            val baseAudioSize = formats
                .filter { (it.vcodec == "none" || it.vcodec.isNullOrBlank()) && it.acodec != "none" }
                .maxOfOrNull { it.fileSize }
                ?.takeIf { it > 0L }
                ?: Formatters.estimateAudioSizeBytes(durationSec, 128)

            val rawTitle = info.title?.takeIf { it.isNotBlank() } ?: strings.platformName(platform)
            val cleanedTitle = Formatters.cleanVideoTitle(rawTitle, strings.platformName(platform))

            val mediaInfo = MediaInfo(
                url = url,
                platform = platform,
                title = cleanedTitle,
                uploader = info.uploader.orEmpty(),
                durationSeconds = durationSec,
                viewCount = (info.viewCount?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                uploadDate = Formatters.formatUploadDate(info.uploadDate.orEmpty()),
                thumbnailUrl = info.thumbnail,
                qualities = qualities,
                isAudioAvailable = true,
                estimatedAudioBytesBase = baseAudioSize
            )
            infoCache[url] = mediaInfo
            Result.success(mediaInfo)
        } catch (t: Throwable) {
            val raw = t.message?.trim().orEmpty().ifBlank { t.javaClass.simpleName }
            Result.failure(
                LocalizedEngineException(
                    userMessage = mapErrorToLocalized(raw, strings),
                    rawDebugError = raw.take(280)
                )
            )
        }
    }

    private fun buildQualityOptions(
        formats: List<VideoFormat>,
        durationSeconds: Long
    ): List<VideoQualityOption> {
        val targetHeights = listOf(1080, 720, 480, 360)
        val bestAudioSize = formats
            .filter { (it.vcodec == "none" || it.vcodec.isNullOrBlank()) && it.acodec != "none" }
            .maxOfOrNull { it.fileSize }
            ?.coerceAtLeast(0L) ?: 0L

        val available = targetHeights.mapNotNull { h ->
            val matching = formats.filter {
                it.height == h && it.vcodec != "none" && !it.vcodec.isNullOrBlank()
            }
            if (matching.isEmpty()) return@mapNotNull null
            val preferred = matching.maxByOrNull { f ->
                val mp4Bonus = if (f.ext == "mp4") 1_000_000_000L else 0L
                val combinedBonus = if (f.acodec != "none" && !f.acodec.isNullOrBlank()) 500_000_000L else 0L
                mp4Bonus + combinedBonus + f.fileSize.coerceAtLeast(0L)
            } ?: return@mapNotNull null

            val rawSize = when {
                preferred.fileSize > 0L -> preferred.fileSize
                preferred.fileSizeApproximate > 0L -> preferred.fileSizeApproximate
                else -> estimateVideoBytes(durationSeconds, h)
            }
            val needsMergeAudio = preferred.acodec == "none" || preferred.acodec.isNullOrBlank()
            val totalSize = if (needsMergeAudio) rawSize + bestAudioSize else rawSize

            val subLabel = when (h) {
                1080 -> "Full HD"
                720 -> "HD"
                else -> "SD"
            }

            VideoQualityOption(
                height = h,
                label = "${h}p",
                subLabel = subLabel,
                formatId = preferred.formatId.orEmpty(),
                estimatedSizeBytes = totalSize,
                isHd = h >= 720
            )
        }

        if (available.isNotEmpty()) return available

        val maxKnownSize = formats.maxOfOrNull {
            maxOf(it.fileSize, it.fileSizeApproximate)
        }?.takeIf { it > 0L } ?: estimateVideoBytes(durationSeconds, 720)

        return listOf(
            VideoQualityOption(
                height = 720,
                label = "720p",
                subLabel = "HD",
                formatId = "best",
                estimatedSizeBytes = maxKnownSize,
                isHd = true
            )
        )
    }

    private fun estimateVideoBytes(durationSeconds: Long, height: Int): Long {
        val secs = if (durationSeconds > 0) durationSeconds else 60L
        val kbps = when (height) {
            1080 -> 3800
            720 -> 2000
            480 -> 1000
            else -> 600
        }
        return (secs * kbps * 1000L) / 8L
    }

    fun buildDownloadRequest(
        taskId: String,
        url: String,
        platform: SupportedPlatform,
        outputDir: File,
        isAudio: Boolean,
        videoHeight: Int,
        audioFormat: AudioFormat,
        audioQuality: AudioQuality,
        desiredFileBase: String
    ): YoutubeDLRequest {
        val safeBase = Formatters.sanitizeFileName(desiredFileBase)
        return YoutubeDLRequest(url).apply {
            addOption("--no-playlist")
            addOption("--continue")
            addOption("--no-mtime")
            addOption("-o", File(outputDir, "${safeBase}_$taskId.%(ext)s").absolutePath)

            if (platform == SupportedPlatform.TIKTOK) {
                addOption("--format-sort", "vcodec:h264")
            }

            if (isAudio) {
                addOption("-x")
                addOption("--audio-format", audioFormat.extension)
                addOption("--audio-quality", "${audioQuality.kbps}K")
                addOption("--embed-thumbnail")
                addOption("--add-metadata")
            } else {
                addOption(
                    "-f",
                    "bestvideo[height<=$videoHeight][ext=mp4]+bestaudio[ext=m4a]/best[height<=$videoHeight][ext=mp4]/best[height<=$videoHeight]/best"
                )
                addOption("--merge-output-format", "mp4")
            }
        }
    }

    /**
     * Maps yt-dlp errors accurately to Kurdish/Arabic/English:
     * - Only shows private/login error when yt-dlp actually reports private or login required.
     * - Incomplete/invalid link -> "لینکەکە تەواو نییە، دووبارە کۆپی بکە"
     * - No internet -> "ئینتەرنێت نییە"
     */
    fun mapErrorToLocalized(rawMessage: String?, strings: AppStrings): String {
        val msg = rawMessage.orEmpty().lowercase()
        return when {
            msg.contains("private video") ||
                msg.contains("this video is private") ||
                msg.contains("login required") ||
                msg.contains("must be logged in") ||
                msg.contains("please log in") ||
                msg.contains("you need to log in") ||
                msg.contains("sign in to confirm") ||
                msg.contains("cookies required") ||
                msg.contains("use --cookies") ||
                msg.contains("members-only") ||
                msg.contains("members only") -> strings.errPrivateOrLogin

            msg.contains("unable to resolve host") ||
                msg.contains("no address associated") ||
                msg.contains("network is unreachable") ||
                msg.contains("failed to connect") ||
                msg.contains("connection refused") ||
                msg.contains("sockettimeoutexception") ||
                msg.contains("unknownhostexception") -> strings.errNetworkOffline

            msg.contains("unsupported url") ||
                msg.contains("is not a valid url") ||
                msg.contains("no video formats found") ||
                msg.contains("http error 404") ||
                msg.contains("cannot parse data") ||
                msg.contains("invalid url") -> strings.errInvalidLink

            msg.contains("ffmpeg") || msg.contains("postprocessing") -> strings.errExtractionFailed

            else -> strings.errDownloadFailed
        }
    }
}
