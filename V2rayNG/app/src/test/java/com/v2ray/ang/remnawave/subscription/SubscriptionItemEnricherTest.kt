package com.v2ray.ang.remnawave.subscription

import com.v2ray.ang.dto.SubscriptionItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubscriptionItemEnricherTest {

    private fun base() = SubscriptionItem(remarks = "old", url = "https://x")

    @Test
    fun `profileTitle overrides remarks and persists in profileTitle`() {
        val (sub, _) = SubscriptionItemEnricher.applyTo(
            base(),
            RemnawaveProfileInfo(profileTitle = "Alice Pro"),
        )
        assertEquals("Alice Pro", sub.remarks)
        assertEquals("Alice Pro", sub.profileTitle)
    }

    @Test
    fun `null profileTitle keeps existing remarks`() {
        val (sub, _) = SubscriptionItemEnricher.applyTo(
            base(),
            RemnawaveProfileInfo(profileTitle = null),
        )
        assertEquals("old", sub.remarks)
        assertNull(sub.profileTitle)
    }

    @Test
    fun `traffic-expire-refill copied verbatim`() {
        val (sub, _) = SubscriptionItemEnricher.applyTo(
            base(),
            RemnawaveProfileInfo(download = 10, total = 100, expireUnix = 200, refillDateUnix = 300),
        )
        assertEquals(10L, sub.userInfoDownload)
        assertEquals(100L, sub.userInfoTotal)
        assertEquals(200L, sub.userInfoExpire)
        assertEquals(300L, sub.refillDate)
    }

    @Test
    fun `support and webPage URLs copied`() {
        val (sub, _) = SubscriptionItemEnricher.applyTo(
            base(),
            RemnawaveProfileInfo(supportUrl = "https://t.me/x", webPageUrl = "https://w/x"),
        )
        assertEquals("https://t.me/x", sub.supportUrl)
        assertEquals("https://w/x", sub.webPageUrl)
    }

    @Test
    fun `update interval applied in minutes when within 1 to 168 hours`() {
        val (sub, _) = SubscriptionItemEnricher.applyTo(
            base(),
            RemnawaveProfileInfo(updateIntervalHours = 12),
        )
        assertEquals(12 * 60, sub.updateInterval)
    }

    @Test
    fun `update interval below 1 hour is ignored`() {
        val (sub, _) = SubscriptionItemEnricher.applyTo(
            base().copy(updateInterval = 999),
            RemnawaveProfileInfo(updateIntervalHours = 0),
        )
        assertEquals(999, sub.updateInterval)
    }

    @Test
    fun `update interval above 168 hours is ignored`() {
        val (sub, _) = SubscriptionItemEnricher.applyTo(
            base().copy(updateInterval = 999),
            RemnawaveProfileInfo(updateIntervalHours = 169),
        )
        assertEquals(999, sub.updateInterval)
    }

    @Test
    fun `announce text stored verbatim`() {
        val (sub, _) = SubscriptionItemEnricher.applyTo(
            base(),
            RemnawaveProfileInfo(announce = "hello"),
        )
        assertEquals("hello", sub.announceText)
    }

    @Test
    fun `lastSeenAnnounceHash is left untouched`() {
        val (sub, _) = SubscriptionItemEnricher.applyTo(
            base().copy(lastSeenAnnounceHash = "previous"),
            RemnawaveProfileInfo(announce = "hello"),
        )
        assertEquals("previous", sub.lastSeenAnnounceHash)
    }
}
