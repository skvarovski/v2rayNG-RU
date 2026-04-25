package com.v2ray.ang.remnawave.subscription

import android.os.Build
import androidx.annotation.VisibleForTesting
import androidx.annotation.WorkerThread
import com.v2ray.ang.remnawave.BuildConfigRemnawave.DEVICE_OS_ANDROID
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_ANNOUNCE
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_DEVICE_MODEL
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_DEVICE_OS
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_HWID
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_HWID_ACTIVE
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_HWID_MAX_DEVICES_REACHED
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_HWID_NOT_SUPPORTED
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_PROFILE_TITLE
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_PROFILE_UPDATE_INTERVAL
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_PROFILE_WEB_URL
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_REFILL_DATE
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_SUPPORT_URL
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_USERINFO
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HEADER_VER_OS
import com.v2ray.ang.remnawave.hwid.HwidProvider
import okhttp3.Credentials
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import android.util.Base64
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

object SubscriptionHttpClient {

    /**
     * Synchronous fetch — must be called off the main thread.
     *
     * @param url subscription URL
     * @param userAgent UA to send (must NOT be changed by the fork — keep upstream `v2rayNG/<ver>`)
     * @param proxyPort 0 = direct, else local HTTP proxy on 127.0.0.1
     * @param timeoutMs total call timeout
     * @param hwidOverride if non-null, used instead of HwidProvider.value (test seam only)
     */
    @WorkerThread
    fun fetch(
        url: String,
        userAgent: String?,
        proxyPort: Int = 0,
        proxyUsername: String? = null,
        proxyPassword: String? = null,
        timeoutMs: Long = 15_000L,
        hwidOverride: String? = null,
    ): SubscriptionFetchResult {
        val hwid = try {
            hwidOverride ?: HwidProvider.value
        } catch (t: HwidProvider.HwidUnavailableException) {
            return SubscriptionFetchResult.NetworkError(t)
        }

        val client = buildClient(proxyPort, proxyUsername, proxyPassword, timeoutMs)
        val request = Request.Builder()
            .url(url)
            .get()
            .header(HEADER_HWID, hwid)
            .header(HEADER_DEVICE_OS, DEVICE_OS_ANDROID)
            .header(HEADER_VER_OS, Build.VERSION.RELEASE.orEmpty())
            .header(HEADER_DEVICE_MODEL, deviceModel())
            .apply { if (!userAgent.isNullOrBlank()) header("User-Agent", userAgent) }
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val info = parseHeaders(response.headers)

                val notSupported = response.headers[HEADER_HWID_NOT_SUPPORTED]
                    ?.equals("true", ignoreCase = true) == true
                val maxDevices = response.headers[HEADER_HWID_MAX_DEVICES_REACHED]
                    ?.equals("true", ignoreCase = true) == true

                when {
                    !response.isSuccessful ->
                        SubscriptionFetchResult.NetworkError(
                            IOException("HTTP ${response.code}"),
                        )
                    notSupported ->
                        SubscriptionFetchResult.Denied(HwidDenialReason.NOT_SUPPORTED, info.announce)
                    maxDevices ->
                        SubscriptionFetchResult.Denied(HwidDenialReason.MAX_DEVICES_REACHED, info.announce)
                    body.isEmpty() ->
                        SubscriptionFetchResult.NetworkError(IOException("empty body"))
                    else ->
                        SubscriptionFetchResult.Success(body, info)
                }
            }
        } catch (t: Throwable) {
            SubscriptionFetchResult.NetworkError(t)
        }
    }

    private fun buildClient(
        proxyPort: Int,
        proxyUsername: String?,
        proxyPassword: String?,
        timeoutMs: Long,
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
        if (proxyPort > 0) {
            builder.proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", proxyPort)))
            if (!proxyUsername.isNullOrBlank() && !proxyPassword.isNullOrBlank()) {
                builder.proxyAuthenticator { _, response ->
                    if (response.request.header("Proxy-Authorization") != null) {
                        null
                    } else {
                        response.request.newBuilder()
                            .header("Proxy-Authorization", Credentials.basic(proxyUsername, proxyPassword))
                            .build()
                    }
                }
            }
        }
        return builder.build()
    }

    private fun deviceModel(): String {
        val brand = Build.BRAND.orEmpty()
        val model = Build.MODEL.orEmpty()
        return when {
            model.isBlank()                               -> brand.ifBlank { "Android" }
            brand.isBlank() || model.startsWith(brand, ignoreCase = true) -> model
            else                                          -> "$brand $model"
        }
    }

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
