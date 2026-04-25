package com.v2ray.ang.remnawave.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.v2ray.ang.R
import com.v2ray.ang.remnawave.hwid.HwidProvider

object HwidInfoPreference {

    fun show(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        val hwid = runCatching { HwidProvider.value }.getOrNull()
        if (hwid == null) {
            MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.rw_pref_hwid_info_title)
                .setMessage(R.string.rw_hwid_unavailable)
                .setPositiveButton(R.string.rw_hwid_denial_btn_ok, null)
                .show()
            return
        }
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.rw_pref_hwid_info_title)
            .setMessage(hwid)
            .setPositiveButton(R.string.rw_hwid_denial_btn_copy_hwid) { _, _ ->
                val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("HWID", hwid))
                android.widget.Toast.makeText(activity, R.string.rw_hwid_copied, android.widget.Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.rw_hwid_denial_btn_ok, null)
            .show()
    }
}
