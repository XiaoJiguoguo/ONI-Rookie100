package com.maoshi.core.battle

import com.maoshi.core.combo.DerivedCards
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.random.Random

class EnemyActionTest {

    private val rng = Random(42)

    @Test
    fun `敌人攻击被护甲吸收`() {
        val next = BattleEngine.endTurn(newBattle(playerArmor = 5), rng)

        assertEquals(57, next.playerHp)
        assertEquals(0, next.playerArmor)
    }

    @Test
    fun `反伤在敌人攻击时生效`() {
        val next = BattleEngine.endTurn(newBattle(thorns = 4), rng)

        assertEquals(52, next.playerHp)
        assertEquals(26, next.enemy.hp)
        assertEquals(0, next.thorns)
    }

    @Test
    fun `敌人加固获得护甲并吸收玩家伤害`() {
        val charging = newBattle(enemy = EnemyState(Enemies.GRUNT, hp = 30, moveIndex = 1))
        val fortified = BattleEngine.endTurn(charging, rng)
        assertEquals(6, fortified.enemy.armor)

        val hit = BattleEngine.playCard(
            fortified.copy(hand = listOf(DerivedCards.CHAIN_CLAW)),
            0,
            rng,
        )
        assertEquals(24, hit.enemy.hp)
        assertEquals(0, hit.enemy.armor)
    }

    @Test
    fun `敌人护甲在下次行动时清零`() {
        val state = newBattle(enemy = EnemyState(Enemies.GRUNT, hp = 30, armor = 6, moveIndex = 1))
        val next = BattleEngine.endTurn(state, rng)

        assertEquals(6, next.enemy.armor)
    }

    @Test
    fun `蓄力回合不行动下一回合重击`() {
        val charging = newBattle(enemy = EnemyState(Enemies.GRUNT, hp = 30, moveIndex = 2))
        val afterCharge = BattleEngine.endTurn(charging, rng)

        assertEquals(BattleRules.PLAYER_MAX_HP, afterCharge.playerHp)
        assertEquals(EnemyIntent.Attack(12), afterCharge.enemy.intent)

        val afterHeavy = BattleEngine.endTurn(afterCharge, rng)
        assertEquals(BattleRules.PLAYER_MAX_HP - 12, afterHeavy.playerHp)
    }

    @Test
    fun `敌人出招按固定循环推进`() {
        var state = newBattle()
        val intents = mutableListOf<EnemyIntent>()
        repeat(5) {
            intents += state.enemy.intent
            state = BattleEngine.endTurn(state, rng)
        }

        assertEquals(
            listOf(
                EnemyIntent.Attack(8),
                EnemyIntent.Fortify(6),
                EnemyIntent.Charge,
                EnemyIntent.Attack(12),
                EnemyIntent.Attack(8),
            ),
            intents,
        )
    }
}
