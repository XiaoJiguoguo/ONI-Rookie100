package com.maoshi.core.battle

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class BattleLogTest {

    private val rng = Random(1)

    @Test
    fun `出牌与伤害会写入战报`() {
        val next = BattleEngine.playCard(newBattle(hand = listOf(clawStrike)), 0, rng)

        assertTrue(next.log.any { it.contains("打出「爪击」") })
        assertTrue(next.log.any { it.contains("-6 生命") })
    }

    @Test
    fun `连招触发会写入战报`() {
        var state = newBattle(hand = listOf(clawStrike, clawStrike, eyeGlare), mana = 6)
        repeat(3) { state = BattleEngine.playCard(state, 0, rng) }

        assertTrue(state.log.any { it.contains("猫势连招") && it.contains("连环猫爪") })
    }

    @Test
    fun `敌人行动与新回合会写入战报`() {
        val next = BattleEngine.endTurn(newBattle(), rng)

        assertTrue(next.log.any { it.startsWith(next.enemy.def.name) })
        assertTrue(next.log.any { it.contains("第 2 回合") })
    }

    @Test
    fun `战报长度有上限`() {
        var state = newBattle(playerHp = 9999, drawPile = List(40) { clawStrike })
        repeat(30) { state = BattleEngine.endTurn(state, rng) }

        assertTrue(state.log.size <= 60)
    }
}
