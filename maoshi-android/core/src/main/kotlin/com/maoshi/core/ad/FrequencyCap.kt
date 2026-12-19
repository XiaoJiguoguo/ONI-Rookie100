package com.maoshi.core.ad

import java.time.LocalDate

/** 每日频控：按自然日统计每个点位的发奖次数，上限可配置 */
class FrequencyCap(
    val dailyLimit: Int = DEFAULT_DAILY_LIMIT,
    private val today: () -> LocalDate = { LocalDate.now() },
) {

    private var day: LocalDate = today()
    private val counts = mutableMapOf<AdPlacement, Int>()

    fun remaining(placement: AdPlacement): Int {
        rollDay()
        return (dailyLimit - (counts[placement] ?: 0)).coerceAtLeast(0)
    }

    fun canConsume(placement: AdPlacement): Boolean = remaining(placement) > 0

    fun consume(placement: AdPlacement) {
        rollDay()
        counts[placement] = (counts[placement] ?: 0) + 1
    }

    private fun rollDay() {
        val now = today()
        if (now != day) {
            day = now
            counts.clear()
        }
    }

    companion object {
        const val DEFAULT_DAILY_LIMIT = 3
    }
}
