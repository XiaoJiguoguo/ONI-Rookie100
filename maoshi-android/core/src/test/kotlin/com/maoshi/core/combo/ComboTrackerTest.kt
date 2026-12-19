package com.maoshi.core.combo

import com.maoshi.core.model.Tag
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ComboTrackerTest {

    private val tracker = ComboTracker()

    @Test
    fun `爪 爪 瞳 触发连环猫爪`() {
        assertNull(tracker.onCardPlayed(Tag.CLAW))
        assertNull(tracker.onCardPlayed(Tag.CLAW))
        assertEquals(DerivedCards.CHAIN_CLAW, tracker.onCardPlayed(Tag.EYE))
    }

    @Test
    fun `尾 尾 爪 触发摆尾`() {
        assertNull(tracker.onCardPlayed(Tag.TAIL))
        assertNull(tracker.onCardPlayed(Tag.TAIL))
        assertEquals(DerivedCards.TAIL_SWEEP, tracker.onCardPlayed(Tag.CLAW))
    }

    @Test
    fun `瞳 爪 尾 触发猫瞳开眼`() {
        assertNull(tracker.onCardPlayed(Tag.EYE))
        assertNull(tracker.onCardPlayed(Tag.CLAW))
        assertEquals(DerivedCards.EYE_OPEN, tracker.onCardPlayed(Tag.TAIL))
    }

    @Test
    fun `非配方序列不触发`() {
        assertNull(tracker.onCardPlayed(Tag.CLAW))
        assertNull(tracker.onCardPlayed(Tag.EYE))
        assertNull(tracker.onCardPlayed(Tag.CLAW))
    }

    @Test
    fun `只比对最近三张`() {
        tracker.onCardPlayed(Tag.CLAW)
        tracker.onCardPlayed(Tag.CLAW)
        tracker.onCardPlayed(Tag.CLAW)
        assertEquals(DerivedCards.CHAIN_CLAW, tracker.onCardPlayed(Tag.EYE))
        assertEquals(listOf(Tag.CLAW, Tag.CLAW, Tag.EYE), tracker.sequence)
    }

    @Test
    fun `回合结束清空序列`() {
        tracker.onCardPlayed(Tag.CLAW)
        tracker.onCardPlayed(Tag.CLAW)
        tracker.onTurnEnd()

        assertEquals(emptyList<Tag>(), tracker.sequence)
        assertNull(tracker.onCardPlayed(Tag.EYE))
    }
}
