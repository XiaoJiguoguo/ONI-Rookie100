package com.maoshi.core.analytics

import com.maoshi.core.storage.KeyValueStore
import java.time.LocalDate

/** 跨天状态：最近活跃日期与当日局数，用于次日留存与局数/日 */
class DailyActivity(
    private val store: KeyValueStore,
    private val analytics: AnalyticsService,
    private val today: () -> LocalDate = { LocalDate.now() },
) {

    /** 启动时调用：昨天活跃过且今天再次启动，即为次日留存 */
    fun onAppStart() {
        val now = today()
        val last = store.read(KEY_LAST_ACTIVE)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (last?.plusDays(1) == now) {
            analytics.track(AnalyticsEvent(AnalyticsEvents.NEXT_DAY_RETENTION))
        }
        store.write(KEY_LAST_ACTIVE, now.toString())
    }

    /** 一局结束时调用，返回当日累计局数 */
    fun onRunFinished(): Int {
        val now = today().toString()
        val count = if (store.read(KEY_RUN_DATE) == now) {
            (store.read(KEY_RUN_COUNT)?.toIntOrNull() ?: 0) + 1
        } else {
            1
        }
        store.write(KEY_RUN_DATE, now)
        store.write(KEY_RUN_COUNT, count.toString())
        analytics.track(AnalyticsEvent(AnalyticsEvents.RUNS_PER_DAY, mapOf("count" to count.toString())))
        return count
    }

    private companion object {
        const val KEY_LAST_ACTIVE = "last_active_date"
        const val KEY_RUN_DATE = "run_date"
        const val KEY_RUN_COUNT = "run_count"
    }
}
