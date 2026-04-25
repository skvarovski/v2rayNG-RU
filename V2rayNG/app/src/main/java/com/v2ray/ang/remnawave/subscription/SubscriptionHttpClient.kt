package com.v2ray.ang.remnawave.subscription

import androidx.annotation.VisibleForTesting
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_ANNOUNCE
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_HWID_ACTIVE
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_PROFILE_TITLE
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_PROFILE_UPDATE_INTERVAL
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_PROFILE_WEB_URL
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_REFILL_DATE
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_SUPPORT_URL
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_USERINFO
import okhttp3.Headers
import android.util.Base64

object SubscriptionHttpClient {

    // fetch(...) is added in Task 7. The parsers below are pure and tested standalone.

    @VisibleForTesting
    fun parseHeaders(headers: Headers): RemnawaveProfileInfo {
        val title       = decodeBase64Header(headers[HEADER_PROFILE_TITLE])
        val support     = headers[HEADER_SUPPORT_URL]?.takeIf { isHttpUrl(it) }
        val webPage     = headers[HEADER_PROFILE_WEB_URL]?.takeIf { isHttpUrl(it) }
        val intervalHrs = headers[HEADER_PROFILE_UPDATE_INTERVAL]?.toIntOrNull()
        val refillUnix  = headers[HEADER_REFILL_DATE]?.toLongOrNull()
        val announce    = decodeBase64Header(headers[HEADER_ANNOUNCE])
        val hwidActive  = headers[HEADER_HWID_ACTIVE]?.equals("true", ignoreCase = true) == true
        val (dl, tot, exp) = parseUserinfo(headers[HEADER_USERINFO].orEmpty())

        return RemnawaveProfileInfo(
            profileTitle        = title,
            supportUrl          = support,
            webPageUrl          = webPage,
            updateIntervalHours = intervalHrs,
            download            = dl,
            total               = tot,
            expireUnix          = exp,
            refillDateUnix      = refillUnix,
            announce            = announce,
            hwidActive          = hwidActive,
        )
    }

    @VisibleForTesting
    fun parseUserinfo(raw: String): Triple<Long, Long, Long> {
        val map = raw.split(';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull {
                val idx = it.indexOf('=')
                if (idx <= 0) null else it.substring(0, idx).lowercase() to it.substring(idx + 1)
            }
            .toMap()
        return Triple(
            map["download"]?.toLongOrNull() ?: 0L,
            map["total"]?.toLongOrNull()    ?: 0L,
            map["expire"]?.toLongOrNull()   ?: 0L,
        )
    }

    @VisibleForTesting
    fun decodeBase64Header(raw: String?): String? {
        if (raw == null || !raw.startsWith("base64:")) return null
        val payload = raw.removePrefix("base64:")
        return runCatching { String(Base64.decode(payload, Base64.DEFAULT), Charsets.UTF_8) }
            .getOrNull()
    }

    private fun isHttpUrl(s: String): Boolean =
        s.startsWith("http://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true)
}
