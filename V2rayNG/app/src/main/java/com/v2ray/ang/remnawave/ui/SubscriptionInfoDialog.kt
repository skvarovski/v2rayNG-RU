package com.v2ray.ang.remnawave.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.v2ray.ang.R
import com.v2ray.ang.handler.MmkvManager
import java.util.Date

object SubscriptionInfoDialog {

    fun show(activity: Activity, subscriptionGuid: String) {
        if (activity.isFinishing || activity.isDestroyed) return

        val sub = MmkvManager.decodeSubscription(subscriptionGuid)
        if (sub == null) {
            Toast.makeText(activity, R.string.rw_sub_info_not_found, Toast.LENGTH_SHORT).show()
            return
        }

        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_subscription_info, null)
        val traffic = view.findViewById<TextView>(R.id.rw_sub_info_traffic)
        val bar     = view.findViewById<ProgressBar>(R.id.rw_sub_info_traffic_bar)
        val expire  = view.findViewById<TextView>(R.id.rw_sub_info_expire)
        val refill  = view.findViewById<TextView>(R.id.rw_sub_info_refill)

        if (sub.userInfoTotal == 0L) {
            traffic.text = activity.getString(R.string.rw_sub_info_traffic_unlimited, formatBytes(sub.userInfoDownload))
            bar.visibility = View.GONE
        } else {
            traffic.text = activity.getString(
                R.string.rw_sub_info_traffic,
                formatBytes(sub.userInfoDownload),
                formatBytes(sub.userInfoTotal),
            )
            bar.max = 100
            bar.progress = ((sub.userInfoDownload * 100.0) / sub.userInfoTotal)
                .coerceIn(0.0, 100.0).toInt()
        }

        expire.text = if (sub.userInfoExpire == 0L) {
            activity.getString(R.string.rw_sub_info_no_expiry)
        } else {
            activity.getString(
                R.string.rw_sub_info_expire,
                DateUtils.formatDateTime(
                    activity,
                    sub.userInfoExpire * 1000L,
                    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_TIME,
                ),
            )
        }

        val refillUnix = sub.refillDate
        if (refillUnix != null && refillUnix > 0L) {
            val deltaMs = refillUnix * 1000L - System.currentTimeMillis()
            refill.visibility = View.VISIBLE
            refill.text = activity.getString(
                R.string.rw_sub_info_refill,
                DateUtils.formatElapsedTime(maxOf(deltaMs / 1000L, 0L)),
            )
        } else {
            refill.visibility = View.GONE
        }

        val builder = MaterialAlertDialogBuilder(activity)
            .setTitle(sub.profileTitle ?: sub.remarks.ifBlank { activity.getString(R.string.rw_sub_info_title) })
            .setView(view)
            .setNegativeButton(R.string.rw_sub_info_btn_close, null)

        sub.supportUrl?.let { url ->
            builder.setNeutralButton(R.string.rw_sub_info_btn_support) { _, _ ->
                openUrl(activity, url)
            }
        }
        sub.webPageUrl?.let { url ->
            builder.setPositiveButton(R.string.rw_sub_info_btn_open_browser) { _, _ ->
                openUrl(activity, url)
            }
        }
        builder.show()
    }

    private fun openUrl(activity: Activity, url: String) {
        runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KiB", "MiB", "GiB", "TiB")
        var value = bytes.toDouble(); var idx = 0
        while (value >= 1024 && idx < units.lastIndex) { value /= 1024; idx++ }
        return "%.2f %s".format(value, units[idx])
    }
}
