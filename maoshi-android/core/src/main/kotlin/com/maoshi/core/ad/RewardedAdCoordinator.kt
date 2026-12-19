package com.maoshi.core.ad

import com.maoshi.core.analytics.AnalyticsEvent
import com.maoshi.core.analytics.AnalyticsEvents
import com.maoshi.core.analytics.AnalyticsService
import com.maoshi.core.analytics.NoOpAnalytics

sealed interface RewardOutcome {
    /** 看完广告，奖励已发放 */
    data object Rewarded : RewardOutcome

    /** 该 callbackId 已发过奖 */
    data object Duplicate : RewardOutcome

    /** 中途关闭，未发奖 */
    data object Skipped : RewardOutcome

    /** 今日该点位已达上限 */
    data class CapReached(val dailyLimit: Int) : RewardOutcome

    /** 加载或展示失败，游戏流程应继续 */
    data class Unavailable(val reason: String) : RewardOutcome
}

/**
 * 激励广告流程：频控 → 加载 → 展示 → 幂等发奖。
 *
 * 每次 request 只结算一次；广告服务抛异常或失败时返回 [RewardOutcome.Unavailable]，绝不阻断游戏。
 */
class RewardedAdCoordinator(
    private val service: AdService,
    private val ledger: RewardLedger = RewardLedger(),
    private val frequencyCap: FrequencyCap = FrequencyCap(),
    private val analytics: AnalyticsService = NoOpAnalytics,
) {

    fun request(placement: AdPlacement, callbackId: String, onOutcome: (RewardOutcome) -> Unit) {
        var settled = false
        fun settle(outcome: RewardOutcome) {
            if (!settled) {
                settled = true
                onOutcome(outcome)
            }
        }

        when {
            ledger.hasGranted(callbackId) -> settle(RewardOutcome.Duplicate)
            !frequencyCap.canConsume(placement) ->
                settle(RewardOutcome.CapReached(frequencyCap.dailyLimit))
            else -> {
                try {
                    service.load(placement, callbackId) { result ->
                        when (result) {
                            is LoadResult.Failed -> {
                                track(
                                    AnalyticsEvents.AD_LOAD,
                                    placement,
                                    "result" to "failed",
                                    "reason" to result.reason,
                                )
                                settle(RewardOutcome.Unavailable(result.reason))
                            }
                            LoadResult.Ready -> {
                                track(AnalyticsEvents.AD_LOAD, placement, "result" to "ready")
                                show(placement, callbackId, ::settle)
                            }
                        }
                    }
                } catch (error: Exception) {
                    track(AnalyticsEvents.AD_LOAD, placement, "result" to "error")
                    settle(RewardOutcome.Unavailable(error.message ?: "广告加载异常"))
                }
            }
        }
    }

    private fun show(
        placement: AdPlacement,
        callbackId: String,
        settle: (RewardOutcome) -> Unit,
    ) {
        track(AnalyticsEvents.AD_SHOW, placement)
        try {
            service.show(placement, callbackId) { result ->
                when (result) {
                    ShowResult.Completed ->
                        if (ledger.grantOnce(callbackId)) {
                            frequencyCap.consume(placement)
                            track(AnalyticsEvents.AD_COMPLETE, placement)
                            track(AnalyticsEvents.AD_REWARD, placement)
                            settle(RewardOutcome.Rewarded)
                        } else {
                            settle(RewardOutcome.Duplicate)
                        }
                    ShowResult.Skipped -> settle(RewardOutcome.Skipped)
                    is ShowResult.Failed -> settle(RewardOutcome.Unavailable(result.reason))
                }
            }
        } catch (error: Exception) {
            settle(RewardOutcome.Unavailable(error.message ?: "广告展示异常"))
        }
    }

    private fun track(name: String, placement: AdPlacement, vararg params: Pair<String, String>) {
        analytics.track(AnalyticsEvent(name, mapOf("placement" to placement.name) + params))
    }
}
