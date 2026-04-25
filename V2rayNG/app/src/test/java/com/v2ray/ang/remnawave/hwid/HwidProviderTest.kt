package com.v2ray.ang.remnawave.hwid

import com.v2ray.ang.remnawave.BuildConfigRemnawave.APP_SALT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class HwidProviderTest {

    private val pattern = Regex("^[a-z0-9]+-[a-f0-9]{10}$")

    @Test
    fun `computeFor returns brand-hex form`() {
        val hwid = HwidProvider.computeFor(brand = "Google", androidId = "abc123")
        assertTrue("'$hwid' must match $pattern", pattern.matches(hwid))
        assertEquals("google", hwid.substringBefore('-'))
    }

    @Test
    fun `computeFor is deterministic for same inputs`() {
        val a = HwidProvider.computeFor(brand = "Google", androidId = "abc123")
        val b = HwidProvider.computeFor(brand = "Google", androidId = "abc123")
        assertEquals(a, b)
    }

    @Test
    fun `computeFor differs for different androidId`() {
        val a = HwidProvider.computeFor(brand = "Google", androidId = "abc123")
        val b = HwidProvider.computeFor(brand = "Google", androidId = "abc124")
        assertTrue(a != b)
    }

    @Test
    fun `computeFor lowercases and strips non-alphanumerics from brand`() {
        val hwid = HwidProvider.computeFor(brand = "OnePlus 9 Pro!", androidId = "x")
        assertEquals("oneplus9pro", hwid.substringBefore('-'))
    }

    @Test
    fun `computeFor caps brand to 12 chars`() {
        val hwid = HwidProvider.computeFor(brand = "abcdefghijklmnop", androidId = "x")
        assertEquals("abcdefghijkl", hwid.substringBefore('-'))
    }

    @Test
    fun `computeFor returns 'unknown' brand for blank input`() {
        val hwid = HwidProvider.computeFor(brand = "", androidId = "x")
        assertEquals("unknown", hwid.substringBefore('-'))
    }

    @Test
    fun `computeFor returns 'unknown' brand for non-alphanumeric-only input`() {
        val hwid = HwidProvider.computeFor(brand = "!!!", androidId = "x")
        assertEquals("unknown", hwid.substringBefore('-'))
    }

    @Test
    fun `computeFor hashes androidId+salt with SHA-256 and takes first 5 bytes`() {
        val androidId = "abc123"
        val expectedHex = MessageDigest.getInstance("SHA-256")
            .digest("$androidId:$APP_SALT".toByteArray())
            .take(5)
            .joinToString("") { "%02x".format(it) }
        val hwid = HwidProvider.computeFor("Google", androidId)
        assertEquals(expectedHex, hwid.substringAfter('-'))
    }

    @Test
    fun `computeFor throws when androidId is null`() {
        assertThrows(HwidProvider.HwidUnavailableException::class.java) {
            HwidProvider.computeFor("Google", null)
        }
    }

    @Test
    fun `computeFor throws when androidId is blank`() {
        assertThrows(HwidProvider.HwidUnavailableException::class.java) {
            HwidProvider.computeFor("Google", "   ")
        }
    }

    @Test
    fun `isWellFormed accepts canonical values`() {
        assertTrue(HwidProvider.isWellFormed("google-3a9c1e8b7f"))
        assertTrue(HwidProvider.isWellFormed("unknown-0123456789"))
    }

    @Test
    fun `isWellFormed rejects malformed values`() {
        listOf(
            "",
            "google",
            "google-",
            "Google-3a9c1e8b7f",     // uppercase brand
            "google-3A9C1E8B7F",     // uppercase hex
            "google-3a9c1e8b7",      // 9 hex chars
            "google-3a9c1e8b7fa",    // 11 hex chars
            "google_3a9c1e8b7f",
        ).forEach { assertTrue("'$it' must be rejected", !HwidProvider.isWellFormed(it)) }
    }
}
