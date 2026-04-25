package com.v2ray.ang.remnawave.subscription

import androidx.annotation.VisibleForTesting
import com.v2ray.ang.dto.SubscriptionItem
import com.v2ray.ang.handler.MmkvManager

internal object SubscriptionItemEnricher {

    /**
     * Loads the subscription identified by [guid], applies [info] to it,
     * persists the result via MmkvManager, and returns the updated item.
     * No-op when the guid is unknown.
     */
    fun applyProfileInfo(guid: String, info: RemnawaveProfileInfo): SubscriptionItem? {
        val current = MmkvManager.decodeSubscription(guid) ?: return null
        val (updated, _) = applyTo(current, info)
        MmkvManager.encodeSubscription(guid, updated)
        return updated
    }

    /**
     * Pure transform — visible for tests. Returns (updatedItem, isAnnounceChanged).
     */
    @VisibleForTesting
    fun applyTo(
        item: SubscriptionItem,
        info: RemnawaveProfileInfo,
    ): Pair<SubscriptionItem, Boolean> {
        var result = item.copy(
            remarks              = info.profileTitle ?: item.remarks,
            profileTitle         = info.profileTitle,
            supportUrl           = info.supportUrl,
            webPageUrl           = info.webPageUrl,
            userInfoDownload     = info.download,
            userInfoTotal        = info.total,
            userInfoExpire       = info.expireUnix,
            refillDate           = info.refillDateUnix,
            announceText         = info.announce,
        )

        val hours = info.updateIntervalHours
        if (hours != null && hours in 1..168) {
            result = result.copy(updateInterval = hours * 60)
        }

        val announceChanged = item.announceText != info.announce
        return result to announceChanged
    }
}
