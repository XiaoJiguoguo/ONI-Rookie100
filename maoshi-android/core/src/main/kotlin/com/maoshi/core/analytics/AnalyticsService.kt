package com.maoshi.core.analytics

interface AnalyticsService {
    fun track(event: AnalyticsEvent)
}

/** 不上报任何事件，用于默认装配与纯逻辑测试 */
object NoOpAnalytics : AnalyticsService {
    override fun track(event: AnalyticsEvent) = Unit
}
