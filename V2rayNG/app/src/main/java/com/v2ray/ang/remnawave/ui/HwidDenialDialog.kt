package com.v2ray.ang.remnawave.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.LayoutInflater
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.v2ray.ang.R
import com.v2ray.ang.remnawave.hwid.HwidProvider
import com.v2ray.ang.remnawave.subscription.HwidDenialReason

object HwidDenialDialog {

    /** Safe to call when [activity] is finishing — guards internally. */
    fun show(activity: Activity, reason: HwidDenialReason, announce: String?, onRetry: () -> Unit) {
        if (activity.isFinishing || activity.isDestroyed) return

        val titleRes = when (reason) {
            HwidDenialReason.MAX_DEVICES_REACHED -> R.string.rw_hwid_denial_title_max_devices
            HwidDenialReason.NOT_SUPPORTED       -> R.string.rw_hwid_denial_title_not_supported
        }
        val defaultBodyRes = when (reason) {
            HwidDenialReason.MAX_DEVICES_REACHED -> R.string.rw_hwid_denial_default_max_devices
            HwidDenialReason.NOT_SUPPORTED       -> R.string.rw_hwid_denial_default_not_supported
        }
        val body = announce?.takeIf { it.isNotBlank() }
            ?.take(com.v2ray.ang.remnawave.BuildConfigRemnawave.ANNOUNCE_DISPLAY_MAX_CHARS)
            ?: activity.getString(defaultBodyRes)

        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_hwid_denial, null)
        view.findViewById<TextView>(R.id.rw_hwid_denial_text).text = body

        MaterialAlertDialogBuilder(activity)
            .setTitle(titleRes)
            .setView(view)
            .setPositiveButton(R.string.rw_hwid_denial_btn_retry) { d, _ -> d.dismiss(); onRetry() }
            .setNeutralButton(R.string.rw_hwid_denial_btn_copy_hwid) { _, _ -> copyHwid(activity) }
            .setNegativeButton(R.string.rw_hwid_denial_btn_ok, null)
            .show()
    }

    private fun copyHwid(activity: Activity) {
        val hwid = runCatching { HwidProvider.value }.getOrNull()
        if (hwid == null) {
            android.widget.Toast.makeText(activity, R.string.rw_hwid_unavailable, android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("HWID", hwid))
        android.widget.Toast.makeText(activity, R.string.rw_hwid_copied, android.widget.Toast.LENGTH_SHORT).show()
    }
}
