package com.example.data.engine

import com.example.data.i18n.AppStrings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
            mb >= 1.0 -> if (mb >= 100) String.format(Locale.US, "%.0f MB", mb)
                         else String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 MB/s"
        val mbPerSec = bytesPerSec / (1024.0 * 1024.0)
        return if (mbPerSec >= 0.1) {
            String.format(Locale.US, "%.1f MB/s", mbPerSec)
        } else {
            String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1024.0)
        }
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return "00:00"
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun formatViews(count: Long, viewsLabel: String): String {
        if (count <= 0L) return "— $viewsLabel"
        val formatted = when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
        return "$formatted $viewsLabel"
    }

    fun formatRelativeDate(millis: Long, strings: AppStrings): String {
        if (millis <= 0L) return ""
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = millis }
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))
        return when {
            now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) ->
                "${strings.todayLabel} $timeFmt"
            now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                abs(now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)) == 1 ->
                "${strings.yesterdayLabel} $timeFmt"
            else -> SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
        }
    }

    fun formatUploadDate(raw: String): String {
        if (raw.length == 8 && raw.all { it.isDigit() }) {
            return "${raw.substring(0, 4)}/${raw.substring(4, 6)}/${raw.substring(6, 8)}"
        }
        return raw
    }

    private val fbStatsSegmentRegex = Regex(
        """^\s*(?:\d+(?:[.,]\d+)?\s*[KMB]?\s*(?:views?|reactions?|likes?|comments?|shares?|plays?|watching|بینین|کارلێک|کۆمێنت|مشاهدة|تفاعل|إعجاب|تعليق|مشاركة)\s*[·•,|\-–—]*\s*)+$""",
        RegexOption.IGNORE_CASE
    )
    private val fbInlineStatsRegex = Regex(
        """\b\d+(?:[.,]\d+)?\s*[KMB]?\s*(?:views?|reactions?|likes?|comments?|shares?|plays?)\b(?:\s*[·•,|\-–—]\s*\d+(?:[.,]\d+)?\s*[KMB]?\s*(?:views?|reactions?|likes?|comments?|shares?|plays?)\b)*""",
        RegexOption.IGNORE_CASE
    )
    private val trailingPlatformRegex = Regex(
        """\s*[|\-–—•·]\s*(?:facebook|watch|reels?|on facebook|فەیسبووک|فيسبوك)\s*$""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Cleans noisy video titles (especially Facebook titles like
     * "48K views · 1.8K reactions | Real video title | Facebook").
     */
    fun cleanVideoTitle(raw: String, fallback: String = "video_download"): String {
        if (raw.isBlank()) return fallback
        var cleaned = raw.replace(Regex("[\\r\\n\\t]+"), " ").trim()

        // Split on '|' and remove segments that are purely Facebook stats or platform suffixes
        if (cleaned.contains('|')) {
            val parts = cleaned.split('|')
                .map { it.trim() }
                .filter { part ->
                    part.isNotBlank() &&
                        !fbStatsSegmentRegex.matches(part) &&
                        !part.equals("facebook", ignoreCase = true) &&
                        !part.equals("reels", ignoreCase = true) &&
                        !part.equals("reel", ignoreCase = true) &&
                        !part.equals("on facebook", ignoreCase = true)
                }
            if (parts.isNotEmpty()) {
                cleaned = parts.joinToString(" - ")
            }
        }

        // Remove any remaining inline view/reaction/comment/share counters
        cleaned = fbInlineStatsRegex.replace(cleaned, " ")
        cleaned = trailingPlatformRegex.replace(cleaned, "")
        cleaned = cleaned
            .replace(Regex("""^[\s·•|,\-–—.:]+|[\s·•|,\-–—.:]+$"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()

        return cleaned.ifBlank { fallback }
    }

    fun sanitizeFileName(raw: String, fallback: String = "video_download"): String {
        val cleaned = cleanVideoTitle(raw, fallback)
            .replace(Regex("[#/\\\\:*?\"<>|\\r\\n\\t]+"), " ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .trim('.')
            .take(60)
            .trim()
            .trim('.')
        return cleaned.ifBlank { fallback }
    }

    fun estimateAudioSizeBytes(durationSeconds: Long, kbps: Int): Long {
        val secs = if (durationSeconds > 0) durationSeconds else 180L
        return (secs * kbps * 1000L) / 8L
    }
}
