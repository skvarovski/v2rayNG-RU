package com.v2ray.ang.remnawave.subscription

import android.util.Base64
import okhttp3.Headers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.MockedStatic
import org.mockito.Mockito.mockStatic

class HeaderParserTest {

    private lateinit var mockBase64: MockedStatic<Base64>

    @Before
    fun setUp() {
        mockBase64 = mockStatic(Base64::class.java)
        mockBase64.`when`<ByteArray> { Base64.decode(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyInt()) }
            .thenAnswer { invocation ->
                java.util.Base64.getDecoder().decode(invocation.arguments[0] as String)
            }
    }

    @After
    fun tearDown() {
        mockBase64.close()
    }

    private fun headers(vararg pairs: Pair<String, String>): Headers =
        Headers.Builder().apply { pairs.forEach { (k, v) -> add(k, v) } }.build()

    @Test
    fun `decodes profile-title with base64 prefix`() {
        // base64 of "Alice Pro" = QWxpY2UgUHJv
        val info = SubscriptionHttpClient.parseHeaders(
            headers("profile-title" to "base64:QWxpY2UgUHJv"),
        )
        assertEquals("Alice Pro", info.profileTitle)
    }

    @Test
    fun `profile-title without base64 prefix is dropped`() {
        val info = SubscriptionHttpClient.parseHeaders(headers("profile-title" to "Alice Pro"))
        assertNull(info.profileTitle)
    }

    @Test
    fun `profile-title with invalid base64 is dropped`() {
        val info = SubscriptionHttpClient.parseHeaders(headers("profile-title" to "base64:!!!"))
        assertNull(info.profileTitle)
    }

    @Test
    fun `picks up support-url and profile-web-page-url when http`() {
        val info = SubscriptionHttpClient.parseHeaders(
            headers(
                "support-url" to "https://t.me/x",
                "profile-web-page-url" to "https://sub.example.com/abc",
            ),
        )
        assertEquals("https://t.me/x", info.supportUrl)
        assertEquals("https://sub.example.com/abc", info.webPageUrl)
    }

    @Test
    fun `drops non-http URLs`() {
        val info = SubscriptionHttpClient.parseHeaders(
            headers(
                "support-url" to "javascript:alert(1)",
                "profile-web-page-url" to "ftp://x/y",
            ),
        )
        assertNull(info.supportUrl)
        assertNull(info.webPageUrl)
    }

    @Test
    fun `parses subscription-userinfo`() {
        val info = SubscriptionHttpClient.parseHeaders(
            headers("subscription-userinfo" to "upload=0; download=12; total=100; expire=1800000000"),
        )
        assertEquals(12L, info.download)
        assertEquals(100L, info.total)
        assertEquals(1_800_000_000L, info.expireUnix)
    }

    @Test
    fun `parses subscription-refill-date`() {
        val info = SubscriptionHttpClient.parseHeaders(
            headers("subscription-refill-date" to "1801305600"),
        )
        assertEquals(1_801_305_600L, info.refillDateUnix)
    }

    @Test
    fun `non-integer refill-date becomes null`() {
        val info = SubscriptionHttpClient.parseHeaders(
            headers("subscription-refill-date" to "soon"),
        )
        assertNull(info.refillDateUnix)
    }

    @Test
    fun `parses profile-update-interval as hours`() {
        val info = SubscriptionHttpClient.parseHeaders(
            headers("profile-update-interval" to "12"),
        )
        assertEquals(12, info.updateIntervalHours)
    }

    @Test
    fun `non-integer profile-update-interval becomes null`() {
        val info = SubscriptionHttpClient.parseHeaders(
            headers("profile-update-interval" to "twelve"),
        )
        assertNull(info.updateIntervalHours)
    }

    @Test
    fun `decodes announce with base64 prefix`() {
        // base64 of "Hello" = SGVsbG8=
        val info = SubscriptionHttpClient.parseHeaders(headers("announce" to "base64:SGVsbG8="))
        assertEquals("Hello", info.announce)
    }

    @Test
    fun `recognises x-hwid-active true`() {
        val info = SubscriptionHttpClient.parseHeaders(headers("x-hwid-active" to "true"))
        assertTrue(info.hwidActive)
    }

    @Test
    fun `x-hwid-active absent means false`() {
        val info = SubscriptionHttpClient.parseHeaders(headers())
        assertFalse(info.hwidActive)
    }

    @Test
    fun `non-Remnawave server yields all defaults`() {
        val info = SubscriptionHttpClient.parseHeaders(
            headers("content-type" to "application/json"),
        )
        assertNull(info.profileTitle); assertNull(info.supportUrl); assertNull(info.webPageUrl)
        assertNull(info.updateIntervalHours); assertNull(info.refillDateUnix); assertNull(info.announce)
        assertEquals(0L, info.download); assertEquals(0L, info.total); assertEquals(0L, info.expireUnix)
        assertFalse(info.hwidActive)
    }
}
