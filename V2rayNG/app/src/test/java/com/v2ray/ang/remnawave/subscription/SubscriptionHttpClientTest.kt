package com.v2ray.ang.remnawave.subscription

import android.util.Base64
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.MockedStatic
import org.mockito.Mockito.mockStatic

class SubscriptionHttpClientTest {

    private lateinit var server: MockWebServer
    private lateinit var mockBase64: MockedStatic<Base64>

    @Before fun setUp() {
        server = MockWebServer()
        server.start()
        mockBase64 = mockStatic(Base64::class.java)
        mockBase64.`when`<ByteArray> {
            Base64.decode(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyInt())
        }.thenAnswer { invocation ->
            java.util.Base64.getDecoder().decode(invocation.arguments[0] as String)
        }
    }

    @After fun tearDown() {
        server.shutdown()
        mockBase64.close()
    }

    private val canonicalUrl get() = server.url("/abcd1234").toString()

    @Test
    fun `success returns body and parsed info`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("content-type", "application/json")
                .setHeader("profile-title", "base64:QWxpY2UgUHJv")
                .setHeader("subscription-userinfo", "upload=0; download=10; total=100; expire=1800000000")
                .setHeader("x-hwid-active", "true")
                .setBody("{\"outbounds\":[]}"),
        )
        val res = SubscriptionHttpClient.fetch(canonicalUrl, "v2rayNG/1.0", hwidOverride = "test-hwid")
        assertTrue(res is SubscriptionFetchResult.Success)
        val s = res as SubscriptionFetchResult.Success
        assertEquals("{\"outbounds\":[]}", s.body)
        assertEquals("Alice Pro", s.info.profileTitle)
        assertEquals(10L, s.info.download)
        assertTrue(s.info.hwidActive)
    }

    @Test
    fun `request carries the four hwid headers`() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("ok"))
        SubscriptionHttpClient.fetch(canonicalUrl, "v2rayNG/1.0", hwidOverride = "test-hwid")
        val req = server.takeRequest()
        assertEquals("test-hwid", req.getHeader("x-hwid"))
        assertEquals("Android", req.getHeader("x-device-os"))
        assertNotNull(req.getHeader("x-ver-os"))
        assertNotNull(req.getHeader("x-device-model"))
        assertEquals("v2rayNG/1.0", req.getHeader("User-Agent"))
    }

    @Test
    fun `denied with x-hwid-not-supported`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("x-hwid-active", "true")
                .setHeader("x-hwid-not-supported", "true")
                .setHeader("announce", "base64:UGxlYXNlIHVwZGF0ZS4=")
                .setBody(""),
        )
        val res = SubscriptionHttpClient.fetch(canonicalUrl, "ua", hwidOverride = "test-hwid")
        assertTrue(res is SubscriptionFetchResult.Denied)
        val d = res as SubscriptionFetchResult.Denied
        assertEquals(HwidDenialReason.NOT_SUPPORTED, d.reason)
        assertEquals("Please update.", d.announce)
    }

    @Test
    fun `denied with x-hwid-max-devices-reached`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("x-hwid-active", "true")
                .setHeader("x-hwid-max-devices-reached", "true")
                .setBody(""),
        )
        val res = SubscriptionHttpClient.fetch(canonicalUrl, "ua", hwidOverride = "test-hwid")
        assertTrue(res is SubscriptionFetchResult.Denied)
        val d = res as SubscriptionFetchResult.Denied
        assertEquals(HwidDenialReason.MAX_DEVICES_REACHED, d.reason)
        assertNull(d.announce)
    }

    @Test
    fun `denial flag wins over body`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("x-hwid-active", "true")
                .setHeader("x-hwid-max-devices-reached", "true")
                .setBody("{\"outbounds\":[\"would-be-applied\"]}"),
        )
        val res = SubscriptionHttpClient.fetch(canonicalUrl, "ua", hwidOverride = "test-hwid")
        assertTrue(res is SubscriptionFetchResult.Denied)
    }

    @Test
    fun `empty body without HWID flag becomes NetworkError`() {
        server.enqueue(MockResponse().setResponseCode(200).setBody(""))
        val res = SubscriptionHttpClient.fetch(canonicalUrl, "ua", hwidOverride = "test-hwid")
        assertTrue(res is SubscriptionFetchResult.NetworkError)
    }

    @Test
    fun `4xx becomes NetworkError`() {
        server.enqueue(MockResponse().setResponseCode(404).setBody(""))
        val res = SubscriptionHttpClient.fetch(canonicalUrl, "ua", hwidOverride = "test-hwid")
        assertTrue(res is SubscriptionFetchResult.NetworkError)
    }

    @Test
    fun `connection failure becomes NetworkError`() {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val res = SubscriptionHttpClient.fetch(canonicalUrl, "ua", hwidOverride = "test-hwid")
        assertTrue(res is SubscriptionFetchResult.NetworkError)
    }
}
