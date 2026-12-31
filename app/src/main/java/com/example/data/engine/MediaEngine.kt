package com.example.data.engine

import android.content.Context
import android.util.Log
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val rawDebugError: String,
    val needsInstagramLogin: Boolean = false
) : Exception(userMessage)

sealed class EngineUpdateResult {
    data class Updated(val newVersion: String) : EngineUpdateResult()
    data class AlreadyUpToDate(val currentVersion: String) : EngineUpdateResult()
    data object Failed : EngineUpdateResult()
}

sealed class EngineInitState {
    data object Idle : EngineInitState()
    data object Initializing : EngineInitState()
    data object Ready : EngineInitState()
    data class Failed(val errorMessage: String) : EngineInitState()
}

class MediaEngine(private val context: Context) {

    companion object {
        private const val TAG = "MediaEngine"
        const val MOBILE_BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    }

    private val initMutex = Mutex()

    private val _initState = MutableStateFlow<EngineInitState>(EngineInitState.Idle)
    val initState: StateFlow<EngineInitState> = _initState.asStateFlow()

    @Volatile
    var isInitialized: Boolean = false
        private set

    @Volatile
    var lastInitError: String? = null
        private set

    private val infoCache = ConcurrentHashMap<String, MediaInfo>()

    private data class SnapchatResolution(
        val originalUrl: String,
        val resolvedUrl: String,
        val httpCode: Int,
        val cookieHeader: String,
        val htmlBody: String?
    )

    private val snapchatResolutions = ConcurrentHashMap<String, SnapchatResolution>()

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
            _initState.value = EngineInitState.Initializing
            var lastError: Throwable? = null
            // Attempt initialization once, and retry once automatically on failure
            for (attempt in 1..2) {
                try {
                    Log.i(TAG, "Initializing YoutubeDL (attempt $attempt/2) on ${Thread.currentThread().name}")
                    YoutubeDL.getInstance().init(context.applicationContext)
                    try {
                        FFmpeg.getInstance().init(context.applicationContext)
                    } catch (ffErr: Throwable) {
                        Log.e(TAG, "FFmpeg init failed (non-fatal): ${formatThrowableChain(ffErr)}", ffErr)
                    }
                    isInitialized = true
                    lastInitError = null
                    _initState.value = EngineInitState.Ready
                    Log.i(TAG, "YoutubeDL initialized successfully on attempt $attempt")
                    return@withLock true
                } catch (t: Throwable) {
                    lastError = t
                    val detail = formatThrowableChain(t)
                    Log.e(TAG, "yt-dlp init failed (attempt $attempt/2): $detail", t)
                    if (attempt == 1) {
                        delay(500L)
                    }
                }
            }
            val fullError = lastError?.let { formatThrowableChain(it) } ?: "Unknown yt-dlp init error"
            lastInitError = fullError
            _initState.value = EngineInitState.Failed(fullError)
            false
        }
    }

    private fun formatThrowableChain(throwable: Throwable): String {
        val parts = mutableListOf<String>()
        var current: Throwable? = throwable
        var depth = 0
        while (current != null && depth < 5) {
            val msg = current.message?.trim().orEmpty()
            parts.add(
                if (msg.isNotEmpty()) "${current.javaClass.name}: $msg"
                else current.javaClass.name
            )
            val next = current.cause
            current = if (next === current) null else next
            depth++
        }
        return parts.joinToString(" | Caused by: ")
    }

    fun getCurrentEngineVersion(): String {
        return try {
            YoutubeDL.getInstance().version(context.applicationContext)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: "unknown"
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to read yt-dlp version: ${t.message}")
            "unknown"
        }
    }

    suspend fun reinitializeAfterUpdate(): Boolean = withContext(Dispatchers.IO) {
        initMutex.withLock {
            isInitialized = false
            lastInitError = null
            _initState.value = EngineInitState.Initializing
            try {
                YoutubeDL.getInstance().init(context.applicationContext)
                try {
                    FFmpeg.getInstance().init(context.applicationContext)
                } catch (ffErr: Throwable) {
                    Log.e(TAG, "FFmpeg re-init failed (non-fatal): ${formatThrowableChain(ffErr)}", ffErr)
                }
                infoCache.clear()
                isInitialized = true
                _initState.value = EngineInitState.Ready
                Log.i(TAG, "YoutubeDL re-initialized after update; version=${getCurrentEngineVersion()}")
                true
            } catch (t: Throwable) {
                val fullError = formatThrowableChain(t)
                lastInitError = fullError
                _initState.value = EngineInitState.Failed(fullError)
                Log.e(TAG, "YoutubeDL re-init after update failed: $fullError", t)
                false
            }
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

        if (platform == SupportedPlatform.SNAPCHAT &&
            PlatformUrlParser.needsSnapchatRedirectResolution(cleaned)
        ) {
            return@withContext resolveSnapchatShortLink(cleaned)
        }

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
     * Resolves Snapchat short links manually with followRedirects=false (up to 5 hops),
     * mobile Chrome User-Agent + Accept-Language: en, collecting cookies across redirects.
     * On HTTP 404, retries with/without www. and with/without trailing slash.
     */
    private fun resolveSnapchatShortLink(originalUrl: String): String {
        val resolution = resolveSnapchatWithDetails(originalUrl)
        snapchatResolutions[originalUrl] = resolution
        snapchatResolutions[resolution.resolvedUrl] = resolution
        Log.i(
            TAG,
            "Snapchat resolve complete: original=$originalUrl | resolved=${resolution.resolvedUrl} | HTTP=${resolution.httpCode}"
        )
        return resolution.resolvedUrl
    }

    private fun buildSnapchatUrlVariants(url: String): List<String> {
        val variants = linkedSetOf<String>()
        fun addSlashVariants(u: String) {
            variants.add(u)
            val qIdx = u.indexOf('?')
            val base = if (qIdx >= 0) u.substring(0, qIdx) else u
            val query = if (qIdx >= 0) u.substring(qIdx) else ""
            if (base.endsWith("/")) {
                variants.add(base.trimEnd('/') + query)
            } else {
                variants.add("$base/$query")
            }
        }
        addSlashVariants(url)
        val wwwVariant = when {
            url.contains("://www.snapchat.com", ignoreCase = true) ->
                url.replace("://www.snapchat.com", "://snapchat.com", ignoreCase = true)
            url.contains("://snapchat.com", ignoreCase = true) ->
                url.replace("://snapchat.com", "://www.snapchat.com", ignoreCase = true)
            else -> null
        }
        if (wwwVariant != null) {
            addSlashVariants(wwwVariant)
        }
        return variants.toList()
    }

    private fun resolveSnapchatWithDetails(originalUrl: String): SnapchatResolution {
        val noRedirectClient = httpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        val candidates = buildSnapchatUrlVariants(originalUrl)
        var bestResult = SnapchatResolution(
            originalUrl = originalUrl,
            resolvedUrl = originalUrl,
            httpCode = 0,
            cookieHeader = "",
            htmlBody = null
        )

        for (candidate in candidates) {
            val cookieMap = linkedMapOf<String, String>()
            var currentUrl = candidate
            var lastCode = 0
            var lastHtml: String? = null
            var hop = 0

            try {
                while (hop < 5) {
                    val reqBuilder = Request.Builder()
                        .url(currentUrl)
                        .header("User-Agent", MOBILE_BROWSER_USER_AGENT)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                        .header("Accept-Language", "en")
                        .get()
                    if (cookieMap.isNotEmpty()) {
                        reqBuilder.header(
                            "Cookie",
                            cookieMap.entries.joinToString("; ") { "${it.key}=${it.value}" }
                        )
                    }

                    var nextLocation: String? = null
                    noRedirectClient.newCall(reqBuilder.build()).execute().use { resp ->
                        lastCode = resp.code
                        // Capture cookies from Set-Cookie headers across redirect hops
                        for (setCookie in resp.headers("Set-Cookie")) {
                            val pair = setCookie.substringBefore(';').trim()
                            val eqIdx = pair.indexOf('=')
                            if (eqIdx > 0) {
                                cookieMap[pair.substring(0, eqIdx).trim()] =
                                    pair.substring(eqIdx + 1).trim()
                            }
                        }

                        if (resp.code in 300..399) {
                            val loc = resp.header("Location")?.trim()
                            if (!loc.isNullOrBlank()) {
                                nextLocation = try {
                                    java.net.URI(currentUrl).resolve(loc).toString()
                                } catch (_: Exception) {
                                    loc
                                }
                            }
                        } else {
                            lastHtml = resp.body?.string()
                        }
                    }

                    Log.i(TAG, "Snapchat hop $hop: $currentUrl -> HTTP $lastCode (Location=${nextLocation ?: "none"})")

                    val next = nextLocation
                    if (next != null) {
                        currentUrl = next
                        hop++
                    } else {
                        break
                    }
                }

                // If final HTML contains canonical/og:url and we are still on /t/, check it
                val htmlStr = lastHtml
                if (!htmlStr.isNullOrBlank() &&
                    (currentUrl.contains("snapchat.com/t/", ignoreCase = true) ||
                        currentUrl.contains("t.snapchat.com/", ignoreCase = true))
                ) {
                    val canonical = extractMetaContent(htmlStr, "og:url")
                        ?: Regex("""rel=["']canonical["'][^>]*href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                            .find(htmlStr)?.groupValues?.getOrNull(1)
                    if (!canonical.isNullOrBlank() && canonical.contains("snapchat.com", ignoreCase = true)) {
                        currentUrl = unescapeHtmlJsonUrl(canonical)
                    }
                }

                val cookiesHeader = cookieMap.entries.joinToString("; ") { "${it.key}=${it.value}" }
                val res = SnapchatResolution(
                    originalUrl = originalUrl,
                    resolvedUrl = currentUrl,
                    httpCode = lastCode,
                    cookieHeader = cookiesHeader,
                    htmlBody = htmlStr
                )
                bestResult = res

                // Success: landed on real /spotlight/ or /@user/ page or HTTP 200
                if (lastCode in 200..299 && !currentUrl.contains("/t/", ignoreCase = true)) {
                    return res
                }
                if (lastCode in 200..299) {
                    return res
                }
                if (lastCode != 404) {
                    // For non-404 errors (e.g. 403/500) keep checking next variant only if /t/
                    if (!candidate.contains("/t/", ignoreCase = true)) {
                        return res
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Snapchat resolve attempt failed for $candidate: ${t.message}", t)
                bestResult = bestResult.copy(
                    resolvedUrl = currentUrl,
                    httpCode = if (lastCode != 0) lastCode else bestResult.httpCode
                )
            }
        }
        return bestResult
    }

    /**
     * Checks official yt-dlp GitHub Releases API and updates yt-dlp silently
     * via youtubedl-android UpdateChannel.STABLE (no new APK required).
     * Waits for any active download to finish before replacing and re-initializing the engine.
     * Never crashes; preserves existing engine on any failure.
     */
    suspend fun checkAndUpdateEngine(
        waitIfDownloading: suspend () -> Unit = {}
    ): EngineUpdateResult = withContext(Dispatchers.IO) {
        try {
            val initialized = ensureInitialized()
            if (!initialized) return@withContext EngineUpdateResult.Failed

            val currentVersion = getCurrentEngineVersion()
            val latestTag = fetchLatestYtDlpReleaseTag()
            Log.i(TAG, "yt-dlp update check: current=$currentVersion, latest=$latestTag")

            if (latestTag != null && currentVersion != "unknown" &&
                currentVersion.contains(latestTag, ignoreCase = true)
            ) {
                return@withContext EngineUpdateResult.AlreadyUpToDate(currentVersion)
            }

            // Do not interrupt active downloads — finish them with the old engine first
            waitIfDownloading()

            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context.applicationContext,
                YoutubeDL.UpdateChannel.STABLE
            )
            when (status) {
                YoutubeDL.UpdateStatus.DONE -> {
                    reinitializeAfterUpdate()
                    val updatedVersion = getCurrentEngineVersion().takeIf { it != "unknown" }
                        ?: latestTag
                        ?: currentVersion
                    Log.i(TAG, "yt-dlp updated successfully to $updatedVersion")
                    EngineUpdateResult.Updated(updatedVersion)
                }
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> {
                    val actualVersion = getCurrentEngineVersion().takeIf { it != "unknown" }
                        ?: currentVersion
                    EngineUpdateResult.AlreadyUpToDate(actualVersion)
                }
                null -> EngineUpdateResult.Failed
            }
        } catch (t: Throwable) {
            Log.w(TAG, "yt-dlp background update failed (keeping old engine): ${t.message}", t)
            EngineUpdateResult.Failed
        }
    }

    private fun fetchLatestYtDlpReleaseTag(): String? {
        return try {
            val req = Request.Builder()
                .url("https://api.github.com/repos/yt-dlp/yt-dlp/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "VideoDownload-Android/1.7")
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
        strings: AppStrings,
        originalUrl: String = url
    ): Result<MediaInfo> = withContext(Dispatchers.IO) {
        infoCache[url]?.let { return@withContext Result.success(it) }
        try {
            if (!ensureInitialized()) {
                val initDetail = lastInitError ?: "Unknown initialization error"
                Log.e(TAG, "fetchMediaInfo aborted; yt-dlp init failed: $initDetail")
                return@withContext Result.failure(
                    LocalizedEngineException(
                        userMessage = strings.errEngineBusy,
                        rawDebugError = "yt-dlp init failed: $initDetail"
                    )
                )
            }

            val igCookieFile = if (platform == SupportedPlatform.INSTAGRAM) {
                InstagramCookieManager.getExistingCookieFile(context)
            } else null

            val request = YoutubeDLRequest(url).apply {
                addOption("--dump-json")
                addOption("--no-playlist")
                addOption("--no-warnings")
                addOption("--socket-timeout", "15")
                if (platform == SupportedPlatform.TIKTOK) {
                    addOption("--extractor-args", "tiktok:api_hostname=api16-normal-c-useast1a.tiktokv.com")
                }
                if (platform == SupportedPlatform.INSTAGRAM && igCookieFile != null) {
                    addOption("--cookies", igCookieFile.absolutePath)
                }
                if (platform == SupportedPlatform.SNAPCHAT) {
                    addOption("--user-agent", MOBILE_BROWSER_USER_AGENT)
                    addOption("--add-header", "Accept-Language:en")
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
            val fullRaw = formatFullYtDlpError(
                t.message?.trim().orEmpty().ifBlank { t.javaClass.simpleName }
            )
            Log.e(TAG, "fetchMediaInfo failed for $platform ($url):\n$fullRaw", t)

            // If Instagram is not logged in, show Kurdish login message + button instead of traceback
            if (platform == SupportedPlatform.INSTAGRAM &&
                InstagramCookieManager.getExistingCookieFile(context) == null &&
                (isInstagramCookiesError(fullRaw) || fullRaw.contains("Traceback", ignoreCase = true))
            ) {
                return@withContext Result.failure(
                    LocalizedEngineException(
                        userMessage = strings.errInstagramNeedsLogin,
                        rawDebugError = "",
                        needsInstagramLogin = true
                    )
                )
            }

            // Snapchat fallback: reuse redirect cookies/headers/HTML, parse .mp4 and __NEXT_DATA__ JSON
            if (platform == SupportedPlatform.SNAPCHAT) {
                val resInfo = snapchatResolutions[url] ?: snapchatResolutions[originalUrl]
                val fallback = extractSnapchatFallback(url, strings, resInfo)
                val fallbackInfo = fallback.getOrNull()
                if (fallbackInfo != null) {
                    infoCache[url] = fallbackInfo
                    return@withContext Result.success(fallbackInfo)
                }
                val fbErr = fallback.exceptionOrNull()?.message.orEmpty().ifBlank { "no direct mp4 found" }
                val httpCodeText = resInfo?.httpCode?.takeIf { it > 0 }?.toString() ?: "N/A"
                val diagnostic = buildString {
                    append("Original: ").append(originalUrl)
                    append("\nResolved: ").append(resInfo?.resolvedUrl ?: url)
                    append("\nHTTP: ").append(httpCodeText)
                    append("\nyt-dlp: ").append(fullRaw.take(500))
                    append("\nFallback: ").append(fbErr.take(260))
                }
                Log.e(TAG, "Snapchat analysis failed:\n$diagnostic")
                return@withContext Result.failure(
                    LocalizedEngineException(
                        userMessage = mapErrorToLocalized(fullRaw, strings),
                        rawDebugError = diagnostic
                    )
                )
            }

            Result.failure(
                LocalizedEngineException(
                    userMessage = mapErrorToLocalized(fullRaw, strings),
                    rawDebugError = fullRaw
                )
            )
        }
    }

    /**
     * Extracts the full meaningful yt-dlp error message so Python Tracebacks never get cut off
     * before the final ERROR: / Exception line.
     */
    fun formatFullYtDlpError(raw: String): String {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return "Unknown yt-dlp error"
        val lines = cleaned.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (cleaned.length <= 1200) return lines.joinToString("\n")

        val errorLines = lines.filter {
            it.startsWith("ERROR:", ignoreCase = true) ||
                it.startsWith("WARNING:", ignoreCase = true) ||
                it.contains("ExtractorError", ignoreCase = true) ||
                it.contains("DownloadError", ignoreCase = true) ||
                it.contains("HTTP Error", ignoreCase = true) ||
                it.contains("KeyError", ignoreCase = true) ||
                it.contains("JSONDecodeError", ignoreCase = true)
        }
        val tailLines = lines.takeLast(8)
        val combined = (errorLines + tailLines).distinct()
        return combined.joinToString("\n").takeLast(1200)
    }

    private fun isInstagramCookiesError(raw: String): Boolean {
        val lower = raw.lowercase()
        return lower.contains("empty media response") ||
            lower.contains("use --cookies") ||
            lower.contains("--cookies-from-browser") ||
            lower.contains("login required") ||
            lower.contains("rate-limit") ||
            lower.contains("checkpoint") ||
            lower.contains("you need to log in") ||
            lower.contains("please log in") ||
            lower.contains("requested content is not available") ||
            lower.contains("http error 401") ||
            lower.contains("http error 403") ||
            lower.contains("http error 429") ||
            lower.contains("not granting access") ||
            lower.contains("redirected to login")
    }

    /**
     * Parses a Snapchat web page HTML (including __NEXT_DATA__ JSON) for direct .mp4 URLs.
     * Reuses cookies/headers/HTML captured during redirect resolution whenever available.
     */
    suspend fun extractSnapchatFallback(
        resolvedUrl: String,
        strings: AppStrings
    ): Result<MediaInfo> = extractSnapchatFallback(resolvedUrl, strings, snapchatResolutions[resolvedUrl])

    private suspend fun extractSnapchatFallback(
        resolvedUrl: String,
        strings: AppStrings,
        cachedResolution: SnapchatResolution?
    ): Result<MediaInfo> = withContext(Dispatchers.IO) {
        try {
            var finalUrl = cachedResolution?.resolvedUrl ?: resolvedUrl
            var html = cachedResolution?.htmlBody.orEmpty()
            var httpCode = cachedResolution?.httpCode ?: 0
            val cookieHeader = cachedResolution?.cookieHeader.orEmpty()

            if (html.isBlank()) {
                val reqBuilder = Request.Builder()
                    .url(finalUrl)
                    .header("User-Agent", MOBILE_BROWSER_USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "en")
                    .get()
                if (cookieHeader.isNotBlank()) {
                    reqBuilder.header("Cookie", cookieHeader)
                }

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    httpCode = resp.code
                    finalUrl = resp.request.url.toString()
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Snapchat page returned HTTP ${resp.code}")
                        )
                    }
                    html = resp.body?.string().orEmpty()
                }
            } else if (httpCode >= 400) {
                return@withContext Result.failure(
                    IllegalStateException("Snapchat page returned HTTP $httpCode")
                )
            }

            if (html.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Snapchat page HTML is empty (HTTP $httpCode)"))
            }

            // 1. Search __NEXT_DATA__ JSON first, then fallback to raw HTML regexes
            val nextDataInfo = parseSnapchatNextData(html)
            val mp4Url = nextDataInfo?.first ?: extractSnapchatMp4Url(html)
                ?: return@withContext Result.failure(
                    IllegalStateException("No direct .mp4 URL in HTML or __NEXT_DATA__ (HTTP $httpCode)")
                )

            val rawTitle = nextDataInfo?.second?.takeIf { it.isNotBlank() }
                ?: extractMetaContent(html, "og:title")
                ?: Regex("""<title[^>]*>([^<]+)</title>""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1)?.trim()
                ?: strings.platformName(SupportedPlatform.SNAPCHAT)
            val cleanTitle = Formatters.cleanVideoTitle(rawTitle, strings.platformName(SupportedPlatform.SNAPCHAT))
            val thumbnail = nextDataInfo?.third?.takeIf { it.isNotBlank() }
                ?: extractMetaContent(html, "og:image")?.let(::unescapeHtmlJsonUrl)
            val durationMs = Regex(""""durationMs"\s*:\s*(\d+)""").find(html)?.groupValues?.getOrNull(1)?.toLongOrNull()
            val durationSec = if (durationMs != null && durationMs > 0L) durationMs / 1000L else 0L

            val estSize = estimateVideoBytes(durationSec, 720)
            val mediaInfo = MediaInfo(
                url = finalUrl,
                platform = SupportedPlatform.SNAPCHAT,
                title = cleanTitle,
                uploader = "",
                durationSeconds = durationSec,
                viewCount = 0L,
                uploadDate = "",
                thumbnailUrl = thumbnail,
                qualities = listOf(
                    VideoQualityOption(
                        height = 720,
                        label = "720p",
                        subLabel = "HD",
                        formatId = "direct_mp4",
                        estimatedSizeBytes = estSize,
                        isHd = true
                    )
                ),
                isAudioAvailable = true,
                estimatedAudioBytesBase = Formatters.estimateAudioSizeBytes(durationSec, 128),
                directMediaUrl = mp4Url
            )
            Log.i(TAG, "Snapchat fallback extracted mp4 URL successfully from $finalUrl")
            Result.success(mediaInfo)
        } catch (t: Throwable) {
            Log.e(TAG, "Snapchat HTML fallback failed: ${t.message}", t)
            Result.failure(t)
        }
    }

    /**
     * Parses <script id="__NEXT_DATA__" type="application/json"> for direct .mp4 media URL, title, and thumbnail.
     */
    private fun parseSnapchatNextData(html: String): Triple<String?, String?, String?>? {
        val scriptJson = Regex(
            """<script[^>]*id=["']__NEXT_DATA__["'][^>]*>(.*?)</script>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        ).find(html)?.groupValues?.getOrNull(1)?.trim() ?: return null

        var foundMp4: String? = null
        var foundTitle: String? = null
        var foundThumb: String? = null

        fun scan(node: Any?, parentKey: String = "") {
            if (node == null) return
            when (node) {
                is JSONObject -> {
                    val keys = node.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = node.opt(key)
                        val lowerKey = key.lowercase()
                        if (value is String) {
                            val clean = unescapeHtmlJsonUrl(value)
                            val isHttp = clean.startsWith("https://", ignoreCase = true) ||
                                clean.startsWith("http://", ignoreCase = true)
                            if (foundMp4 == null && isHttp &&
                                (clean.contains(".mp4", ignoreCase = true) ||
                                    ((lowerKey.contains("mediaurl") || lowerKey == "contenturl" || lowerKey == "videourl" || lowerKey == "snapmediaurl") &&
                                        clean.contains("sc-cdn", ignoreCase = true)))
                            ) {
                                foundMp4 = clean
                            }
                            if (foundThumb == null && isHttp &&
                                (lowerKey.contains("thumbnail") || lowerKey.contains("previewurl"))
                            ) {
                                foundThumb = clean
                            }
                            if (foundTitle == null && clean.isNotBlank() &&
                                (lowerKey == "title" || lowerKey == "caption" || lowerKey == "description") &&
                                !clean.startsWith("http", ignoreCase = true)
                            ) {
                                foundTitle = clean
                            }
                        } else {
                            scan(value, lowerKey)
                        }
                    }
                }
                is org.json.JSONArray -> {
                    for (i in 0 until node.length()) {
                        scan(node.opt(i), parentKey)
                    }
                }
            }
        }

        return try {
            scan(JSONObject(scriptJson))
            if (foundMp4 != null || foundTitle != null || foundThumb != null) {
                Triple(foundMp4, foundTitle, foundThumb)
            } else null
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractSnapchatMp4Url(html: String): String? {
        val patterns = listOf(
            Regex(""""snapMediaUrl"\s*:\s*"([^"]+)""""),
            Regex(""""mediaUrls"\s*:\s*\[[^\]]*?"(https?:[^"]+?\.mp4[^"]*)""""),
            Regex(""""mediaUrls"\s*:\s*\[\s*"(https?:[^"]+)""""),
            Regex(""""contentUrl"\s*:\s*"(https?:[^"]+?\.mp4[^"]*)""""),
            Regex(""""videoUrl"\s*:\s*"(https?:[^"]+?\.mp4[^"]*)""""),
            Regex("""property=["']og:video(?::secure_url|:url)?["'][^>]*content=["'](https?:[^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""content=["'](https?:[^"']+)["'][^>]*property=["']og:video(?::secure_url|:url)?["']""", RegexOption.IGNORE_CASE),
            Regex("""(https?://[^\s"'<>\\]*sc-cdn\.net[^\s"'<>\\]*\.mp4[^\s"'<>\\]*)""", RegexOption.IGNORE_CASE),
            Regex("""(https?://[^\s"'<>\\]+\.mp4(?:\?[^\s"'<>\\]*)?)""", RegexOption.IGNORE_CASE)
        )
        for (regex in patterns) {
            for (match in regex.findAll(html)) {
                val candidate = unescapeHtmlJsonUrl(match.groupValues[1])
                if (candidate.startsWith("https://", ignoreCase = true) ||
                    candidate.startsWith("http://", ignoreCase = true)
                ) {
                    return candidate
                }
            }
        }
        return null
    }

    private fun extractMetaContent(html: String, propertyName: String): String? {
        val escaped = Regex.escape(propertyName)
        return Regex(
            """property=["']$escaped["'][^>]*content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.getOrNull(1)
            ?: Regex(
                """content=["']([^"']+)["'][^>]*property=["']$escaped["']""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.getOrNull(1)
    }

    private fun unescapeHtmlJsonUrl(raw: String): String {
        return raw
            .replace("\\u002F", "/", ignoreCase = true)
            .replace("\\u0026", "&", ignoreCase = true)
            .replace("\\u003D", "=", ignoreCase = true)
            .replace("\\/", "/")
            .replace("&amp;", "&")
            .trim()
    }

    /**
     * Downloads a direct media URL (used by the Snapchat HTML .mp4 fallback) via OkHttp.
     */
    suspend fun downloadDirectMedia(
        mediaUrl: String,
        outputFile: File,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long, speedBytesPerSec: Long, etaSeconds: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val downloadClient = httpClient.newBuilder()
                .readTimeout(60, TimeUnit.SECONDS)
                .connectTimeout(15, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder()
                .url(mediaUrl)
                .header("User-Agent", MOBILE_BROWSER_USER_AGENT)
                .header("Accept", "*/*")
                .build()

            downloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Direct media HTTP ${resp.code}")
                    )
                }
                val body = resp.body ?: return@withContext Result.failure(
                    IllegalStateException("Empty media response body")
                )
                val total = body.contentLength().coerceAtLeast(-1L)
                val startTime = System.currentTimeMillis()
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)
                var lastReport = 0L

                body.byteStream().use { input ->
                    outputFile.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastReport >= 250L) {
                                lastReport = now
                                val elapsedSec = ((now - startTime) / 1000.0).coerceAtLeast(0.25)
                                val speed = (downloaded / elapsedSec).toLong()
                                val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 50
                                val eta = if (total > 0L && speed > 0L) ((total - downloaded).coerceAtLeast(0L) / speed) else 0L
                                onProgress(pct, downloaded, if (total > 0L) total else downloaded, speed, eta)
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(100, downloaded, downloaded, 0L, 0L)
                Result.success(outputFile)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Direct media download failed: ${t.message}", t)
            Result.failure(t)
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

            if (platform == SupportedPlatform.INSTAGRAM) {
                InstagramCookieManager.getExistingCookieFile(context)?.let { cookieFile ->
                    addOption("--cookies", cookieFile.absolutePath)
                }
            }

            if (platform == SupportedPlatform.SNAPCHAT) {
                addOption("--user-agent", MOBILE_BROWSER_USER_AGENT)
                addOption("--add-header", "Accept-Language:en")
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
