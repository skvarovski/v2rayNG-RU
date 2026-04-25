package com.v2ray.ang.remnawave.ui

import android.view.View
import android.widget.Button
import android.widget.TextView
import com.tencent.mmkv.MMKV
import com.v2ray.ang.R
import com.v2ray.ang.remnawave.BuildConfigRemnawave.ANNOUNCE_DISPLAY_MAX_CHARS
import com.v2ray.ang.remnawave.BuildConfigRemnawave.MMKV_ID_HWID
import com.v2ray.ang.remnawave.BuildConfigRemnawave.MMKV_KEY_DISMISSED_ANNOUNCE_HASH
import java.security.MessageDigest

class AnnounceBanner(private val container: View) {

    private val text = container.findViewById<TextView>(R.id.rw_announce_text)
    private val dismiss = container.findViewById<Button>(R.id.rw_announce_dismiss)
    private val mmkv: MMKV by lazy { MMKV.mmkvWithID(MMKV_ID_HWID, MMKV.MULTI_PROCESS_MODE) }

    init {
        dismiss.setOnClickListener {
            val hash = container.tag as? String ?: return@setOnClickListener
            mmkv.encode(MMKV_KEY_DISMISSED_ANNOUNCE_HASH, hash)
            hide()
        }
    }

    fun showIfNew(announce: String?) {
        container.post {
            if (announce.isNullOrBlank()) {
                hide()
                return@post
            }
            val hash = sha1(announce)
            container.tag = hash
            if (mmkv.decodeString(MMKV_KEY_DISMISSED_ANNOUNCE_HASH) == hash) {
                hide()
                return@post
            }
            text.text = announce.take(ANNOUNCE_DISPLAY_MAX_CHARS)
            container.visibility = View.VISIBLE
        }
    }

    fun hide() {
        container.post { container.visibility = View.GONE }
    }

    private fun sha1(s: String): String {
        val d = MessageDigest.getInstance("SHA-1").digest(s.toByteArray(Charsets.UTF_8))
        return d.joinToString("") { "%02x".format(it) }
    }
}
