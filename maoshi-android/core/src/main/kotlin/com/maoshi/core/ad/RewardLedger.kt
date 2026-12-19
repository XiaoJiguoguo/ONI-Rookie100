package com.maoshi.core.ad

import com.maoshi.core.storage.KeyValueStore

/** 奖励发放账本：以 callbackId 为唯一键，保证同一回调不会重复发奖 */
class RewardLedger(private val store: KeyValueStore? = null) {

    private val granted = mutableSetOf<String>()

    init {
        store?.read(KEY)
            ?.lineSequence()
            ?.filter { it.isNotEmpty() }
            ?.forEach { granted += it }
    }

    fun hasGranted(callbackId: String): Boolean = callbackId in granted

    /** 首次发放返回 true，重复发放返回 false */
    fun grantOnce(callbackId: String): Boolean {
        if (!granted.add(callbackId)) return false
        store?.write(KEY, granted.joinToString("\n"))
        return true
    }

    private companion object {
        const val KEY = "ad_granted_callbacks"
    }
}
