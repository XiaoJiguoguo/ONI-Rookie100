package com.maoshi.core.ad

import com.maoshi.core.storage.KeyValueStore
import java.time.LocalDate

/** 每日频控：按自然日统计每个点位的发奖次数，上限可配置 */
class FrequencyCap(
    val dailyLimit: Int = DEFAULT_DAILY_LIMIT,
    private val store: KeyValueStore? = null,
    private val today: () -> LocalDate = { LocalDate.now() },
) {

    private var day: LocalDate = today()
    private val counts = mutableMapOf<AdPlacement, Int>()

    init {
        val savedDay = store?.read(KEY_DAY)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (savedDay == day) {
            store?.read(KEY_COUNTS)?.lineSequence()?.forEach { line ->
                val name = line.substringBefore("=")
                val value = line.substringAfter("=", "").toIntOrNull()
                val placement = AdPlacement.entries.firstOrNull { it.name == name }
                if (placement != null && value != null) {
                    counts[placement] = value
                }
            }
        } else {
            persist()
        }
    }

    fun remaining(placement: AdPlacement): Int {
        rollDay()
        return (dailyLimit - (counts[placement] ?: 0)).coerceAtLeast(0)
    }

    fun canConsume(placement: AdPlacement): Boolean = remaining(placement) > 0

    fun consume(placement: AdPlacement) {
        rollDay()
        counts[placement] = (counts[placement] ?: 0) + 1
        persist()
    }

    private fun rollDay() {
        val now = today()
        if (now != day) {
            day = now
            counts.clear()
            persist()
        }
    }

    private fun persist() {
        store?.write(KEY_DAY, day.toString())
        store?.write(KEY_COUNTS, counts.entries.joinToString("\n") { "${it.key.name}=${it.value}" })
    }

    companion object {
        const val DEFAULT_DAILY_LIMIT = 3
        private const val KEY_DAY = "ad_cap_day"
        private const val KEY_COUNTS = "ad_cap_counts"
    }
}
