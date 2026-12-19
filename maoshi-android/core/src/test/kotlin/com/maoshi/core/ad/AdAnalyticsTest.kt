package com.maoshi.core.ad

import com.maoshi.core.analytics.AnalyticsEvents
import com.maoshi.core.analytics.InMemoryAnalytics
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AdAnalyticsTest {

    @Test
    fun `成功流程依次上报加载展示完成与发奖`() {
        val analytics = InMemoryAnalytics()
        RewardedAdCoordinator(FakeAdService(), analytics = analytics)
            .request(AdPlacement.REVIVE, "cb-1") {}

        assertEquals(
            listOf(
                AnalyticsEvents.AD_LOAD,
                AnalyticsEvents.AD_SHOW,
                AnalyticsEvents.AD_COMPLETE,
                AnalyticsEvents.AD_REWARD,
            ),
            analytics.events.map { it.name },
        )
        assertEquals("REVIVE", analytics.events.first().params["placement"])
        assertEquals("ready", analytics.events.first().params["result"])
    }

    @Test
    fun `加载失败只上报加载事件`() {
        val analytics = InMemoryAnalytics()
        RewardedAdCoordinator(
            FakeAdService(loadResult = LoadResult.Failed("no fill")),
            analytics = analytics,
        ).request(AdPlacement.REFRESH, "cb-1") {}

        assertEquals(listOf(AnalyticsEvents.AD_LOAD), analytics.events.map { it.name })
        assertEquals("failed", analytics.events.first().params["result"])
        assertEquals("no fill", analytics.events.first().params["reason"])
    }

    @Test
    fun `中途关闭不上报完成与发奖`() {
        val analytics = InMemoryAnalytics()
        RewardedAdCoordinator(
            FakeAdService(showResult = ShowResult.Skipped),
            analytics = analytics,
        ).request(AdPlacement.RESULT_DOUBLE, "cb-1") {}

        assertEquals(
            listOf(AnalyticsEvents.AD_LOAD, AnalyticsEvents.AD_SHOW),
            analytics.events.map { it.name },
        )
    }

    @Test
    fun `重复完成回调只上报一次完成与发奖`() {
        val analytics = InMemoryAnalytics()
        RewardedAdCoordinator(
            FakeAdService(showCallbackCount = 2),
            analytics = analytics,
        ).request(AdPlacement.REVIVE, "cb-1") {}

        assertEquals(1, analytics.count(AnalyticsEvents.AD_COMPLETE))
        assertEquals(1, analytics.count(AnalyticsEvents.AD_REWARD))
    }

    @Test
    fun `超频控不上报任何广告事件`() {
        val analytics = InMemoryAnalytics()
        val coordinator = RewardedAdCoordinator(
            FakeAdService(),
            frequencyCap = FrequencyCap(dailyLimit = 1),
            analytics = analytics,
        )

        coordinator.request(AdPlacement.REVIVE, "cb-1") {}
        val before = analytics.events.size
        coordinator.request(AdPlacement.REVIVE, "cb-2") {}

        assertEquals(before, analytics.events.size)
    }
}
