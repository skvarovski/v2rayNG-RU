package com.v2ray.ang.dto

data class SubscriptionItem(
    var remarks: String = "",
    var url: String = "",
    var enabled: Boolean = true,
    val addedTime: Long = System.currentTimeMillis(),
    var lastUpdated: Long = -1,
    var autoUpdate: Boolean = false,
    val updateInterval: Int? = null,
    var prevProfile: String? = null,
    var nextProfile: String? = null,
    var filter: String? = null,
    var allowInsecureUrl: Boolean = false,
    var userAgent: String? = null,
    // REMNAWAVE-HWID: extended fields populated from response headers (all nullable / safe defaults).
    var profileTitle: String?     = null,
    var supportUrl: String?       = null,
    var webPageUrl: String?       = null,
    var userInfoDownload: Long    = 0L,
    var userInfoTotal: Long       = 0L,
    var userInfoExpire: Long      = 0L,
    var refillDate: Long?         = null,
    var announceText: String?     = null,
    var lastSeenAnnounceHash: String? = null,
)

