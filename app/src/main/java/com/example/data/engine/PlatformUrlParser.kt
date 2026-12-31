package com.example.data.engine

import com.example.data.model.SupportedPlatform
import java.net.URI

/**
 * Strictly detects ONLY Facebook, YouTube, Instagram, TikTok, and Snapchat URLs.
 * Normalizes partial Facebook links (/share/, /reel/, /watch, /videos/), www. prefixes,
 * and strips tracking query parameters (?mibextid=, ?sfnsn=, &s=, etc.).
 */
object PlatformUrlParser {

    private val fullUrlRegex = Regex("""https?://[^\s<>"'\]\)]+""", RegexOption.IGNORE_CASE)
    private val wwwOrDomainRegex = Regex(
        """(?:www\.|m\.|mobile\.|fb\.watch|facebook\.com|youtube\.com|youtu\.be|instagram\.com|tiktok\.com|snapchat\.com)[^\s<>"'\]\)]*""",
        RegexOption.IGNORE_CASE
    )
    private val facebookRelativeRegex = Regex(
        """^/(?:share|reel|watch|videos)(?:/|\?|$)[^\s<>"'\]\)]*""",
        RegexOption.IGNORE_CASE
    )

    private val trackingParams = setOf(
        "mibextid", "sfnsn", "s", "rdid", "share_url", "ref", "refid",
        "__tn__", "extid", "fs", "app", "paipv", "eav"
    )

    fun extractFirstUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val trimmed = text.trim()

        // 1. Full http/https URL in text
        fullUrlRegex.find(trimmed)?.value?.let {
            return cleanAndNormalize(it.trimEnd('.', ',', ';', '!', '?'))
        }

        // 2. Relative Facebook path like /share/v/1JUy9q6dgY
        val relativeLine = trimmed.lineSequence()
            .map { it.trim() }
            .firstOrNull { facebookRelativeRegex.containsMatchIn(it) }
        if (relativeLine != null) {
            return cleanAndNormalize("https://www.facebook.com$relativeLine")
        }

        // 3. Domain/www link missing scheme (e.g., www.facebook.com/share/v/..., fb.watch/...)
        wwwOrDomainRegex.find(trimmed)?.value?.let {
            return cleanAndNormalize("https://${it.trimEnd('.', ',', ';', '!', '?')}")
        }

        return null
    }

    /**
     * Normalizes a raw pasted or typed URL string before preview/analyzing.
     * - Starts with /share/, /reel/, /watch, /videos/ -> prepends https://www.facebook.com
     * - Starts with www. -> prepends https://
     * - Strips tracking parameters (?mibextid=, ?sfnsn=, &s=, etc.)
     */
    fun normalizeUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val trimmed = rawText.trim()

        val withScheme = when {
            facebookRelativeRegex.containsMatchIn(trimmed) -> "https://www.facebook.com$trimmed"
            trimmed.startsWith("www.", ignoreCase = true) -> "https://$trimmed"
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            else -> extractFirstUrl(trimmed) ?: run {
                if (trimmed.contains(".") && !trimmed.contains(" ")) "https://$trimmed" else return null
            }
        }

        val cleaned = cleanAndNormalize(withScheme)
        return if (detectPlatform(cleaned) != null) cleaned else null
    }

    /**
     * Strips tracking query parameters while keeping full domain, path, and real video params (like ?v=).
     */
    fun cleanAndNormalize(rawUrl: String): String {
        var url = rawUrl.trim().trimEnd('.', ',', ';', '!', '?')

        if (facebookRelativeRegex.containsMatchIn(url)) {
            url = "https://www.facebook.com$url"
        } else if (url.startsWith("www.", ignoreCase = true)) {
            url = "https://$url"
        } else if (!url.startsWith("http://", ignoreCase = true) &&
            !url.startsWith("https://", ignoreCase = true)
        ) {
            url = "https://$url"
        }

        // Never truncate or strip query parameters from Snapchat URLs
        if (url.contains("snapchat.com", ignoreCase = true)) {
            return url
        }

        // Remove fragment only if empty
        val hashIndex = url.indexOf('#')
        val withoutFragment = if (hashIndex >= 0) url.substring(0, hashIndex) else url

        val qIndex = withoutFragment.indexOf('?')
        if (qIndex < 0) return withoutFragment

        val base = withoutFragment.substring(0, qIndex)
        val rawQuery = withoutFragment.substring(qIndex + 1)
        if (rawQuery.isBlank()) return base

        val keptParams = rawQuery.split('&')
            .filter { it.isNotBlank() }
            .filterNot { part ->
                val key = part.substringBefore('=').lowercase()
                key in trackingParams
            }

        return if (keptParams.isEmpty()) base else "$base?${keptParams.joinToString("&")}"
    }

    fun detectPlatform(rawText: String?): SupportedPlatform? {
        if (rawText.isNullOrBlank()) return null
        val candidate = cleanAndNormalize(
            fullUrlRegex.find(rawText.trim())?.value ?: rawText.trim()
        )
        val host = try {
            URI(candidate).host
                ?.lowercase()
                ?.removePrefix("www.")
                ?.removePrefix("m.")
                ?.removePrefix("mobile.")
                ?.removePrefix("web.")
        } catch (_: Exception) {
            null
        } ?: return null

        return when {
            host == "youtu.be" ||
                host.endsWith("youtube.com") ||
                host.endsWith("youtube-nocookie.com") -> SupportedPlatform.YOUTUBE

            host == "fb.watch" ||
                host == "fb.com" ||
                host.endsWith("facebook.com") ||
                host.endsWith("fb.me") -> SupportedPlatform.FACEBOOK

            host.endsWith("instagram.com") ||
                host == "instagr.am" -> SupportedPlatform.INSTAGRAM

            host.endsWith("tiktok.com") ||
                host.endsWith("musical.ly") -> SupportedPlatform.TIKTOK

            host.endsWith("snapchat.com") ||
                host == "t.snapchat.com" -> SupportedPlatform.SNAPCHAT

            else -> null
        }
    }

    fun isIncompleteFacebookLink(rawText: String): Boolean {
        val t = rawText.trim()
        if (t.isEmpty()) return false
        return t.equals("https://www.facebook.com", ignoreCase = true) ||
            t.equals("https://facebook.com", ignoreCase = true) ||
            t.equals("http://facebook.com", ignoreCase = true) ||
            t == "/share/" || t == "/share/v/" || t == "/reel/" || t == "/watch"
    }

    fun needsFacebookRedirectResolution(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("facebook.com/share/") ||
            lower.contains("fb.watch/") ||
            lower.contains("m.facebook.com/") ||
            lower.contains("fb.me/")
    }

    fun needsSnapchatRedirectResolution(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("snapchat.com/t/") ||
            lower.contains("t.snapchat.com/") ||
            (lower.contains("snapchat.com") && !lower.contains("/spotlight/") && !lower.contains("/@") && !lower.contains("/p/"))
    }
}
