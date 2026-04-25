package com.v2ray.ang.remnawave.hwid

import com.tencent.mmkv.MMKV
import com.v2ray.ang.remnawave.BuildConfigRemnawave.MMKV_ID_HWID
import com.v2ray.ang.remnawave.BuildConfigRemnawave.MMKV_KEY_HWID

internal object HwidStorage {
    private val mmkv: MMKV by lazy { MMKV.mmkvWithID(MMKV_ID_HWID, MMKV.MULTI_PROCESS_MODE) }

    fun read(): String? = runCatching { mmkv.decodeString(MMKV_KEY_HWID) }.getOrNull()

    fun write(value: String) {
        runCatching { mmkv.encode(MMKV_KEY_HWID, value) }
    }
}
