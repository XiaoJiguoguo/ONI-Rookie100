package com.maoshi.core.analytics

/** 内存实现：MVP 与测试用，事件按顺序留存 */
class InMemoryAnalytics : AnalyticsService {

    private val recorded = mutableListOf<AnalyticsEvent>()

    val events: List<AnalyticsEvent> get() = recorded.toList()

    override fun track(event: AnalyticsEvent) {
        recorded += event
    }

    fun count(name: String): Int = recorded.count { it.name == name }
}
