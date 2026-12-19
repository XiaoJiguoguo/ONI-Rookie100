package com.maoshi.core.battle

import com.maoshi.core.combo.DerivedCards
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.random.Random

class EffectTest {

    private val rng = Random(42)

    @Test
    fun `开眼成功造成高额伤害`() {
        val state = newBattle(hand = listOf(DerivedCards.EYE_OPEN))
        val next = BattleEngine.playCard(state, 0, FixedRollRandom(roll = 0.1))

        assertEquals(10, next.enemy.hp)
        assertEquals(BattleRules.MAX_MANA, next.mana)
    }

    @Test
    fun `开眼失败自损并清空内力`() {
        val state = newBattle(hand = listOf(DerivedCards.EYE_OPEN))
        val next = BattleEngine.playCard(state, 0, FixedRollRandom(roll = 0.9))

        assertEquals(Enemies.GRUNT.maxHp, next.enemy.hp)
        assertEquals(BattleRules.PLAYER_MAX_HP - 8, next.playerHp)
        assertEquals(0, next.mana)
    }

    @Test
    fun `开眼失败自损无视护甲`() {
        val state = newBattle(hand = listOf(DerivedCards.EYE_OPEN), playerHp = 30, playerArmor = 20)
        val next = BattleEngine.playCard(state, 0, FixedRollRandom(roll = 0.9))

        assertEquals(22, next.playerHp)
        assertEquals(20, next.playerArmor)
    }

    @Test
    fun `开眼失败自损可致死`() {
        val state = newBattle(hand = listOf(DerivedCards.EYE_OPEN), playerHp = 5)
        val next = BattleEngine.playCard(state, 0, FixedRollRandom(roll = 0.9))

        assertEquals(BattlePhase.LOST, next.phase)
    }

    @Test
    fun `多段伤害逐段结算`() {
        val state = newBattle(
            hand = listOf(DerivedCards.CHAIN_CLAW),
            enemy = EnemyState(Enemies.GRUNT, hp = 10),
        )
        val next = BattleEngine.playCard(state, 0, rng)

        assertEquals(0, next.enemy.hp)
        assertEquals(BattlePhase.WON, next.phase)
    }

    @Test
    fun `摆尾同时给护甲与反伤`() {
        val state = newBattle(hand = listOf(DerivedCards.TAIL_SWEEP))
        val next = BattleEngine.playCard(state, 0, rng)

        assertEquals(8, next.playerArmor)
        assertEquals(4, next.thorns)
    }
}
