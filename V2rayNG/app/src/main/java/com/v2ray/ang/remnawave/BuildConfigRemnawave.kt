package com.v2ray.ang.remnawave

/**
 * Centralised, never-change-without-thinking constants for the Remnawave HWID
 * subsystem. Anything user-visible (UI strings) lives in res/values/strings_remnawave.xml.
 *
 * APP_SALT MUST NEVER CHANGE in a published build: rotating it gives every
 * existing user a brand-new HWID and consumes one device slot per user.
 */
internal object BuildConfigRemnawave {
    const val APP_SALT            = "skvarovski.v2rayng.v1"
    const val MMKV_ID_HWID        = "RW_HWID"
    const val MMKV_KEY_HWID       = "hwid"
    const val MMKV_KEY_DISMISSED_ANNOUNCE_HASH = "rw_dismissed_announce_hash"
    const val HWID_HASH_BYTES     = 5            // → 10 hex chars
    const val HWID_BRAND_MAX      = 12
    const val HWID_BRAND_FALLBACK = "unknown"

    const val HEADER_HWID            = "x-hwid"
    const val HEADER_DEVICE_OS       = "x-device-os"
    const val HEADER_VER_OS          = "x-ver-os"
    const val HEADER_DEVICE_MODEL    = "x-device-model"
    const val HEADER_HWID_ACTIVE     = "x-hwid-active"
    const val HEADER_HWID_LIMIT      = "x-hwid-limit"
    const val HEADER_HWID_NOT_SUPPORTED       = "x-hwid-not-supported"
    const val HEADER_HWID_MAX_DEVICES_REACHED = "x-hwid-max-devices-reached"
    const val HEADER_PROFILE_TITLE   = "profile-title"
    const val HEADER_SUPPORT_URL     = "support-url"
    const val HEADER_PROFILE_WEB_URL = "profile-web-page-url"
    const val HEADER_PROFILE_UPDATE_INTERVAL = "profile-update-interval"
    const val HEADER_USERINFO        = "subscription-userinfo"
    const val HEADER_REFILL_DATE     = "subscription-refill-date"
    const val HEADER_ANNOUNCE        = "announce"

    const val DEVICE_OS_ANDROID = "Android"
    const val MSG_HWID_DENIED   = 80    // outside upstream range 1..74

    const val ANNOUNCE_DISPLAY_MAX_CHARS = 1024
}
