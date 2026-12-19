package com.maoshi.core.combo

import com.maoshi.core.model.CardDef
import com.maoshi.core.model.Tag
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ManaEscalationTest {

    private val clawStrike = CardDef(
        id = "claw_strike",
        name = "爪击",
        tag = Tag.CLAW,
        baseCost = 1,
    )

    @Test
    fun `第 1 张按基础费用`() {
        assertEquals(1, ManaEscalation.costOf(clawStrike, cardsPlayedThisTurn = 0))
    }

    @Test
    fun `第 2 张加 1`() {
        assertEquals(2, ManaEscalation.costOf(clawStrike, cardsPlayedThisTurn = 1))
    }

    @Test
    fun `第 3 张加 2`() {
        assertEquals(3, ManaEscalation.costOf(clawStrike, cardsPlayedThisTurn = 2))
    }

    @Test
    fun `第 4 张起封顶加 2`() {
        assertEquals(3, ManaEscalation.costOf(clawStrike, cardsPlayedThisTurn = 5))
    }

    @Test
    fun `猫招恒为 0 费`() {
        assertEquals(0, ManaEscalation.costOf(DerivedCards.CHAIN_CLAW, cardsPlayedThisTurn = 2))
    }

    @Test
    fun `猫招不计入递增`() {
        assertFalse(ManaEscalation.countsTowardEscalation(DerivedCards.TAIL_SWEEP))
        assertTrue(ManaEscalation.countsTowardEscalation(clawStrike))
    }
}
