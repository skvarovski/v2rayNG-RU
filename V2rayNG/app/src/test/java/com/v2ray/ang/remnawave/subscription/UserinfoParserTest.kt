package com.v2ray.ang.remnawave.subscription

import org.junit.Assert.assertEquals
import org.junit.Test

class UserinfoParserTest {

    private fun parse(s: String) = SubscriptionHttpClient.parseUserinfo(s)

    @Test
    fun `parses canonical 4-key line`() {
        val (d, t, e) = parse("upload=0; download=12345678; total=107374182400; expire=1798761600")
        assertEquals(12_345_678L, d)
        assertEquals(107_374_182_400L, t)
        assertEquals(1_798_761_600L, e)
    }

    @Test
    fun `accepts no-space separator`() {
        val (d, t, e) = parse("upload=0;download=1;total=2;expire=3")
        assertEquals(1L, d); assertEquals(2L, t); assertEquals(3L, e)
    }

    @Test
    fun `is case-insensitive on keys`() {
        val (d, t, e) = parse("DOWNLOAD=10; TOTAL=20; EXPIRE=30")
        assertEquals(10L, d); assertEquals(20L, t); assertEquals(30L, e)
    }

    @Test
    fun `defaults missing keys to zero`() {
        val (d, t, e) = parse("upload=5")
        assertEquals(0L, d); assertEquals(0L, t); assertEquals(0L, e)
    }

    @Test
    fun `treats non-numeric values as zero`() {
        val (d, t, e) = parse("download=abc; total=; expire=oops")
        assertEquals(0L, d); assertEquals(0L, t); assertEquals(0L, e)
    }

    @Test
    fun `tolerates trailing semicolon`() {
        val (d, _, _) = parse("download=42;")
        assertEquals(42L, d)
    }

    @Test
    fun `ignores unknown keys`() {
        val (d, _, _) = parse("download=7; weird=stuff; another=42")
        assertEquals(7L, d)
    }

    @Test
    fun `empty string yields zeroes`() {
        val (d, t, e) = parse("")
        assertEquals(0L, d); assertEquals(0L, t); assertEquals(0L, e)
    }
}
