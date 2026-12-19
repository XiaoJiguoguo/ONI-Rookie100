package com.maoshi.core.analytics

import com.maoshi.core.storage.InMemoryKeyValueStore
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DailyActivityTest {

    @Test
    fun `首次启动不上报次日留存`() {
        val analytics = InMemoryAnalytics()
        activity(analytics, LocalDate.of(2026, 12, 20)).onAppStart()

        assertEquals(0, analytics.count(AnalyticsEvents.NEXT_DAY_RETENTION))
    }

    @Test
    fun `次日启动上报次日留存`() {
        val analytics = InMemoryAnalytics()
        val store = InMemoryKeyValueStore()
        var day = LocalDate.of(2026, 12, 20)

        DailyActivity(store, analytics) { day }.onAppStart()
        day = day.plusDays(1)
        DailyActivity(store, analytics) { day }.onAppStart()

        assertEquals(1, analytics.count(AnalyticsEvents.NEXT_DAY_RETENTION))
    }

    @Test
    fun `同日重复启动不上报次日留存`() {
        val analytics = InMemoryAnalytics()
        val store = InMemoryKeyValueStore()
        val day = LocalDate.of(2026, 12, 20)

        DailyActivity(store, analytics) { day }.onAppStart()
        DailyActivity(store, analytics) { day }.onAppStart()

        assertEquals(0, analytics.count(AnalyticsEvents.NEXT_DAY_RETENTION))
    }

    @Test
    fun `隔两天回归不算次日留存`() {
        val analytics = InMemoryAnalytics()
        val store = InMemoryKeyValueStore()
        var day = LocalDate.of(2026, 12, 20)

        DailyActivity(store, analytics) { day }.onAppStart()
        day = day.plusDays(2)
        DailyActivity(store, analytics) { day }.onAppStart()

        assertEquals(0, analytics.count(AnalyticsEvents.NEXT_DAY_RETENTION))
    }

    @Test
    fun `局数按天累计并在跨天重置`() {
        val analytics = InMemoryAnalytics()
        val store = InMemoryKeyValueStore()
        var day = LocalDate.of(2026, 12, 20)
        val activity = DailyActivity(store, analytics) { day }

        assertEquals(1, activity.onRunFinished())
        assertEquals(2, activity.onRunFinished())

        day = day.plusDays(1)

        assertEquals(1, activity.onRunFinished())
        assertEquals(
            listOf("1", "2", "1"),
            analytics.events
                .filter { it.name == AnalyticsEvents.RUNS_PER_DAY }
                .map { it.params["count"] },
        )
    }

    private fun activity(
        analytics: AnalyticsService,
        day: LocalDate,
    ) = DailyActivity(InMemoryKeyValueStore(), analytics) { day }
}
