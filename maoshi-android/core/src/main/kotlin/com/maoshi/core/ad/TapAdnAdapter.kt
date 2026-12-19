package com.maoshi.core.ad

/**
 * TapADN 激励视频适配器骨架。
 *
 * 接入前需要补齐：媒体 appId、三个激励视频代码位，以及 TapADN SDK 依赖。
 * 接入时把 SDK 回调映射成 [LoadResult] / [ShowResult]，并保持「不抛异常」的约定。
 */
class TapAdnAdapter(
    private val appId: String,
    private val placementIds: Map<AdPlacement, String>,
) : AdService {

    override fun load(placement: AdPlacement, callbackId: String, onResult: (LoadResult) -> Unit) {
        // TODO: 调用 TapADN SDK 加载激励视频，成功回调 LoadResult.Ready，失败回调 LoadResult.Failed
        onResult(LoadResult.Failed("TapADN 尚未接入"))
    }

    override fun show(placement: AdPlacement, callbackId: String, onResult: (ShowResult) -> Unit) {
        // TODO: 调用 TapADN SDK 展示激励视频，看完回调 ShowResult.Completed，中途关闭回调 ShowResult.Skipped
        onResult(ShowResult.Failed("TapADN 尚未接入"))
    }
}
