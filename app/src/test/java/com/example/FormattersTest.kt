package com.example

import com.example.data.engine.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {

    @Test
    fun cleansFacebookViewsAndReactionsFromTitle() {
        val raw = "48K views · 1.8K reactions | Beautiful Kurdistan Nature | Facebook"
        assertEquals("Beautiful Kurdistan Nature", Formatters.cleanVideoTitle(raw))
    }

    @Test
    fun cleansFacebookStatsWithCommentsAndShares() {
        val raw = "1.2M views · 54K reactions · 2.1K comments | New Kurdish Song"
        assertEquals("New Kurdish Song", Formatters.cleanVideoTitle(raw))
    }

    @Test
    fun cleansTrailingFacebookStatsAndSuffix() {
        val raw = "Funny Clip | 12K views · 900 likes | Reels"
        assertEquals("Funny Clip", Formatters.cleanVideoTitle(raw))
    }

    @Test
    fun sanitizeFileNameRemovesInvalidCharsStatsAndHashtag() {
        val raw = "48K views · 1.8K reactions | #My/Best:Video*Ever?\"<Test>|Name"
        val sanitized = Formatters.sanitizeFileName(raw)
        assertFalse(sanitized.contains('#'))
        assertFalse(sanitized.contains('/'))
        assertFalse(sanitized.contains('\\'))
        assertFalse(sanitized.contains(':'))
        assertFalse(sanitized.contains('*'))
        assertFalse(sanitized.contains('?'))
        assertFalse(sanitized.contains('"'))
        assertFalse(sanitized.contains('<'))
        assertFalse(sanitized.contains('>'))
        assertFalse(sanitized.contains('|'))
        assertFalse(sanitized.contains("views"))
        assertFalse(sanitized.contains("reactions"))
        assertTrue(sanitized.contains("My"))
        assertTrue(sanitized.contains("Name"))
    }

    @Test
    fun sanitizeFileNameCapsLengthAt60Chars() {
        val longTitle = "A".repeat(120)
        val sanitized = Formatters.sanitizeFileName(longTitle)
        assertEquals(60, sanitized.length)
    }

    @Test
    fun sanitizeFileNameFallsBackWhenOnlyStatsOrSymbols() {
        assertEquals("video_download", Formatters.sanitizeFileName("12K views · 300 reactions"))
        assertEquals("video_download", Formatters.sanitizeFileName("# / \\ : * ? \" < > |"))
    }
}
