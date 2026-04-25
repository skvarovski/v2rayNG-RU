package com.v2ray.ang.remnawave.subscription

sealed class SubscriptionFetchResult {
    data class Success(val body: String, val info: RemnawaveProfileInfo) : SubscriptionFetchResult()
    data class Denied(val reason: HwidDenialReason, val announce: String?) : SubscriptionFetchResult()
    data class NetworkError(val cause: Throwable) : SubscriptionFetchResult()
}
