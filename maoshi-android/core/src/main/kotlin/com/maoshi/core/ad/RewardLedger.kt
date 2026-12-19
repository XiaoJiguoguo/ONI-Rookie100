package com.maoshi.core.ad

/** 奖励发放账本：以 callbackId 为唯一键，保证同一回调不会重复发奖 */
class RewardLedger {

    private val granted = mutableSetOf<String>()

    fun hasGranted(callbackId: String): Boolean = callbackId in granted

    /** 首次发放返回 true，重复发放返回 false */
    fun grantOnce(callbackId: String): Boolean = granted.add(callbackId)
}
