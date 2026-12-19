package com.maoshi.core.ad

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RewardedAdCoordinatorTest {

    @Test
    fun `加载成功并看完后发奖`() {
        val service = FakeAdService()
        val outcomes = request(RewardedAdCoordinator(service))

        assertEquals(listOf(RewardOutcome.Rewarded), outcomes)
        assertEquals(1, service.loadCount)
        assertEquals(1, service.showCount)
    }

    @Test
    fun `加载失败时不展示也不发奖`() {
        val service = FakeAdService(loadResult = LoadResult.Failed("no fill"))
        val outcomes = request(RewardedAdCoordinator(service))

        assertEquals(listOf(RewardOutcome.Unavailable("no fill")), outcomes)
        assertEquals(0, service.showCount)
    }

    @Test
    fun `展示失败不发奖`() {
        val service = FakeAdService(showResult = ShowResult.Failed("timeout"))

        assertEquals(listOf(RewardOutcome.Unavailable("timeout")), request(RewardedAdCoordinator(service)))
    }

    @Test
    fun `中途关闭不发奖`() {
        val service = FakeAdService(showResult = ShowResult.Skipped)

        assertEquals(listOf(RewardOutcome.Skipped), request(RewardedAdCoordinator(service)))
    }

    @Test
    fun `重复完成回调只发一次奖`() {
        val cap = FrequencyCap(dailyLimit = 3)
        val service = FakeAdService(showCallbackCount = 2)
        val outcomes = request(RewardedAdCoordinator(service, frequencyCap = cap))

        assertEquals(listOf(RewardOutcome.Rewarded), outcomes)
        assertEquals(2, cap.remaining(AdPlacement.REVIVE))
    }

    @Test
    fun `同一 callbackId 再次请求不重复发奖`() {
        val service = FakeAdService()
        val coordinator = RewardedAdCoordinator(service)

        assertEquals(listOf(RewardOutcome.Rewarded), request(coordinator, callbackId = "cb-1"))
        assertEquals(listOf(RewardOutcome.Duplicate), request(coordinator, callbackId = "cb-1"))
        assertEquals(1, service.showCount)
    }

    @Test
    fun `不同 callbackId 各自发奖`() {
        val cap = FrequencyCap(dailyLimit = 3)
        val coordinator = RewardedAdCoordinator(FakeAdService(), frequencyCap = cap)

        assertEquals(listOf(RewardOutcome.Rewarded), request(coordinator, callbackId = "cb-1"))
        assertEquals(listOf(RewardOutcome.Rewarded), request(coordinator, callbackId = "cb-2"))
        assertEquals(1, cap.remaining(AdPlacement.REVIVE))
    }

    @Test
    fun `达到每日上限后不再加载广告`() {
        val cap = FrequencyCap(dailyLimit = 1)
        val service = FakeAdService()
        val coordinator = RewardedAdCoordinator(service, frequencyCap = cap)

        assertEquals(listOf(RewardOutcome.Rewarded), request(coordinator, callbackId = "cb-1"))
        assertEquals(listOf(RewardOutcome.CapReached(1)), request(coordinator, callbackId = "cb-2"))
        assertEquals(1, service.loadCount)
    }

    @Test
    fun `加载失败不消耗频控`() {
        val cap = FrequencyCap(dailyLimit = 1)
        val service = FakeAdService(loadResult = LoadResult.Failed("no fill"))
        val coordinator = RewardedAdCoordinator(service, frequencyCap = cap)

        assertEquals(listOf(RewardOutcome.Unavailable("no fill")), request(coordinator, callbackId = "cb-1"))

        service.loadResult = LoadResult.Ready
        assertEquals(listOf(RewardOutcome.Rewarded), request(coordinator, callbackId = "cb-2"))
    }

    @Test
    fun `加载阶段抛异常时兜底为不可用`() {
        val throwing = object : AdService {
            override fun load(placement: AdPlacement, callbackId: String, onResult: (LoadResult) -> Unit) {
                throw IllegalStateException("sdk boom")
            }

            override fun show(placement: AdPlacement, callbackId: String, onResult: (ShowResult) -> Unit) {
                throw IllegalStateException("sdk boom")
            }
        }

        assertEquals(listOf(RewardOutcome.Unavailable("sdk boom")), request(RewardedAdCoordinator(throwing)))
    }

    @Test
    fun `展示阶段抛异常时兜底为不可用`() {
        val service = object : AdService {
            override fun load(placement: AdPlacement, callbackId: String, onResult: (LoadResult) -> Unit) {
                onResult(LoadResult.Ready)
            }

            override fun show(placement: AdPlacement, callbackId: String, onResult: (ShowResult) -> Unit) {
                throw IllegalStateException("show boom")
            }
        }

        assertEquals(listOf(RewardOutcome.Unavailable("show boom")), request(RewardedAdCoordinator(service)))
    }

    @Test
    fun `未接入的 TapADN 适配器返回不可用而不崩溃`() {
        val adapter = TapAdnAdapter(appId = "", placementIds = emptyMap())
        val outcomes = request(RewardedAdCoordinator(adapter))

        assertEquals(1, outcomes.size)
        assertTrue(outcomes.first() is RewardOutcome.Unavailable)
    }

    private fun request(
        coordinator: RewardedAdCoordinator,
        placement: AdPlacement = AdPlacement.REVIVE,
        callbackId: String = "cb-1",
    ): List<RewardOutcome> {
        val outcomes = mutableListOf<RewardOutcome>()
        coordinator.request(placement, callbackId) { outcomes += it }
        return outcomes
    }
}
