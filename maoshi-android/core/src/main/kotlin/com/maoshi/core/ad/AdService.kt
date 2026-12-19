package com.maoshi.core.ad

/**
 * 广告服务抽象：加载与展示分离，SDK 可替换。
 *
 * callbackId 由调用方生成并保证唯一，是奖励幂等的唯一键。
 * 实现方不得抛异常打断游戏流程，失败一律通过回调返回。
 */
interface AdService {

    fun load(placement: AdPlacement, callbackId: String, onResult: (LoadResult) -> Unit)

    fun show(placement: AdPlacement, callbackId: String, onResult: (ShowResult) -> Unit)
}
