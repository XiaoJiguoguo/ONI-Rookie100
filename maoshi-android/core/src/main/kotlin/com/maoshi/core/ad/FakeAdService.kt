package com.maoshi.core.ad

/** 测试与 MVP 闭环用的假实现：可脚本化加载/展示结果与重复回调 */
class FakeAdService(
    var loadResult: LoadResult = LoadResult.Ready,
    var showResult: ShowResult = ShowResult.Completed,
    var showCallbackCount: Int = 1,
) : AdService {

    var loadCount = 0
        private set

    var showCount = 0
        private set

    override fun load(placement: AdPlacement, callbackId: String, onResult: (LoadResult) -> Unit) {
        loadCount++
        onResult(loadResult)
    }

    override fun show(placement: AdPlacement, callbackId: String, onResult: (ShowResult) -> Unit) {
        showCount++
        repeat(showCallbackCount) { onResult(showResult) }
    }
}
