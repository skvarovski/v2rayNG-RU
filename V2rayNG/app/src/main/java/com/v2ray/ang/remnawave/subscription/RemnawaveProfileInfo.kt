package com.v2ray.ang.remnawave.subscription

/** Decoded view of every Remnawave response header we care about. */
data class RemnawaveProfileInfo(
    val profileTitle: String?      = null,
    val supportUrl: String?        = null,
    val webPageUrl: String?        = null,
    val updateIntervalHours: Int?  = null,
    val download: Long             = 0L,
    val total: Long                = 0L,     // 0 = unlimited
    val expireUnix: Long           = 0L,     // 0 = no expiry
    val refillDateUnix: Long?      = null,
    val announce: String?          = null,   // already base64-decoded UTF-8
    val hwidActive: Boolean        = false,
)
