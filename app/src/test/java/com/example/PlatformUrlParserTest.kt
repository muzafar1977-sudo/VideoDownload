package com.example

import com.example.data.engine.PlatformUrlParser
import com.example.data.model.SupportedPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformUrlParserTest {

    @Test
    fun normalizesRelativeFacebookShareLink() {
        val result = PlatformUrlParser.normalizeUrl("/share/v/1JUy9q6dgY")
        assertEquals("https://www.facebook.com/share/v/1JUy9q6dgY", result)
        assertEquals(SupportedPlatform.FACEBOOK, PlatformUrlParser.detectPlatform(result))
        assertTrue(PlatformUrlParser.needsFacebookRedirectResolution(result!!))
    }

    @Test
    fun normalizesWwwFacebookAndStripsTrackingParams() {
        val raw = "www.facebook.com/share/v/1JUy9q6dgY?mibextid=wwXIfr&sfnsn=mo&s=999"
        val result = PlatformUrlParser.normalizeUrl(raw)
        assertEquals("https://www.facebook.com/share/v/1JUy9q6dgY", result)
    }

    @Test
    fun keepsVideoIdQueryParamOnFacebookWatch() {
        val raw = "https://www.facebook.com/watch/?v=987654321&mibextid=abc&sfnsn=mo"
        val result = PlatformUrlParser.normalizeUrl(raw)
        assertEquals("https://www.facebook.com/watch/?v=987654321", result)
    }

    @Test
    fun normalizesRelativeReelAndVideosPaths() {
        assertEquals(
            "https://www.facebook.com/reel/123456",
            PlatformUrlParser.normalizeUrl("/reel/123456?mibextid=xyz")
        )
        assertEquals(
            "https://www.facebook.com/videos/555666",
            PlatformUrlParser.normalizeUrl("/videos/555666")
        )
    }

    @Test
    fun extractsFullUrlFromSharedMessage() {
        val shared = "Check this video https://www.facebook.com/share/v/1JUy9q6dgY?mibextid=abc!"
        assertEquals(
            "https://www.facebook.com/share/v/1JUy9q6dgY",
            PlatformUrlParser.extractFirstUrl(shared)
        )
    }

    @Test
    fun detectsFbWatchAndMobileFacebookRedirects() {
        val fbWatch = "https://fb.watch/testClip/"
        assertEquals(SupportedPlatform.FACEBOOK, PlatformUrlParser.detectPlatform(fbWatch))
        assertTrue(PlatformUrlParser.needsFacebookRedirectResolution(fbWatch))

        val mobileFb = "https://m.facebook.com/share/v/1JUy9q6dgY"
        assertEquals(SupportedPlatform.FACEBOOK, PlatformUrlParser.detectPlatform(mobileFb))
        assertTrue(PlatformUrlParser.needsFacebookRedirectResolution(mobileFb))
    }

    @Test
    fun rejectsUnsupportedPlatformsAndFlagsIncompleteFacebookLink() {
        assertNull(PlatformUrlParser.normalizeUrl("https://vimeo.com/12345"))
        assertTrue(PlatformUrlParser.isIncompleteFacebookLink("/share/v/"))
        assertTrue(PlatformUrlParser.isIncompleteFacebookLink("https://www.facebook.com"))
        assertFalse(PlatformUrlParser.isIncompleteFacebookLink("https://www.facebook.com/share/v/1JUy9q6dgY"))
    }
}
