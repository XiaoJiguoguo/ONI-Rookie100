package com.maoshi.core.ad

import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrequencyCapTest {

    @Test
    fun `各点位独立计数`() {
        val cap = FrequencyCap(dailyLimit = 2)
        cap.consume(AdPlacement.REVIVE)

        assertEquals(1, cap.remaining(AdPlacement.REVIVE))
        assertEquals(2, cap.remaining(AdPlacement.REFRESH))
    }

    @Test
    fun `达到上限后不可再消耗`() {
        val cap = FrequencyCap(dailyLimit = 1)

        assertTrue(cap.canConsume(AdPlacement.REVIVE))
        cap.consume(AdPlacement.REVIVE)

        assertFalse(cap.canConsume(AdPlacement.REVIVE))
        assertEquals(0, cap.remaining(AdPlacement.REVIVE))
    }

    @Test
    fun `跨天重置计数`() {
        var day = LocalDate.of(2026, 12, 20)
        val cap = FrequencyCap(dailyLimit = 1, today = { day })

        cap.consume(AdPlacement.REVIVE)
        assertFalse(cap.canConsume(AdPlacement.REVIVE))

        day = day.plusDays(1)

        assertTrue(cap.canConsume(AdPlacement.REVIVE))
        assertEquals(1, cap.remaining(AdPlacement.REVIVE))
    }
}
