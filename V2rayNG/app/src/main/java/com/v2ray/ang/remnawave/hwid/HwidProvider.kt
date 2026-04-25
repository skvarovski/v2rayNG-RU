package com.v2ray.ang.remnawave.hwid

import android.os.Build
import android.provider.Settings
import com.v2ray.ang.AngApplication
import com.v2ray.ang.remnawave.BuildConfigRemnawave.APP_SALT
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HWID_BRAND_FALLBACK
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HWID_BRAND_MAX
import com.v2ray.ang.remnawave.BuildConfigRemnawave.HWID_HASH_BYTES
import java.security.MessageDigest

/**
 * Source of x-hwid for every subscription request.
 * Lazy-singleton, MMKV-cached, fail-closed when ANDROID_ID is unavailable.
 */
object HwidProvider {

    @Volatile private var cached: String? = null

    /**
     * Computed once, then cached in MMKV and in memory.
     * Throws [HwidUnavailableException] when ANDROID_ID is null/blank.
     */
    val value: String
        get() = cached ?: synchronized(this) {
            cached ?: load().also { cached = it }
        }

    private fun load(): String {
        HwidStorage.read()?.takeIf { isWellFormed(it) }?.let { return it }
        val androidId = Settings.Secure.getString(
            AngApplication.application.contentResolver,
            Settings.Secure.ANDROID_ID,
        )
        val computed = computeFor(Build.BRAND, androidId)
        HwidStorage.write(computed)
        return computed
    }

    /** Pure function — testable in isolation. Visible for tests. */
    @JvmStatic
    fun computeFor(brand: String?, androidId: String?): String {
        val id = androidId?.takeIf { it.isNotBlank() }
            ?: throw HwidUnavailableException("ANDROID_ID is null or blank")

        val digest = try {
            MessageDigest.getInstance("SHA-256")
                .digest("$id:$APP_SALT".toByteArray(Charsets.UTF_8))
        } catch (t: Throwable) {
            throw HwidUnavailableException("SHA-256 unavailable: ${t.message}")
        }
        val hex = digest.take(HWID_HASH_BYTES).joinToString("") { "%02x".format(it) }

        val sanitizedBrand = brand.orEmpty()
            .lowercase()
            .filter { it.isLetterOrDigit() }
            .take(HWID_BRAND_MAX)
            .ifBlank { HWID_BRAND_FALLBACK }

        return "$sanitizedBrand-$hex"
    }

    private val WELL_FORMED = Regex("^[a-z0-9]+-[a-f0-9]{10}$")

    @JvmStatic
    fun isWellFormed(s: String): Boolean = WELL_FORMED.matches(s)

    class HwidUnavailableException(msg: String) : RuntimeException(msg)
}
