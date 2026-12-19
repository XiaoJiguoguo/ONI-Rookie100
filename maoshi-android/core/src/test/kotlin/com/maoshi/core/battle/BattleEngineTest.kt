package com.maoshi.core.battle

import com.maoshi.core.combo.DerivedCards
import com.maoshi.core.model.CardDef
import com.maoshi.core.model.Tag
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class BattleEngineTest {

    private val rng = Random(42)

    @Test
    fun `开局抽牌并给满内力`() {
        val config = BattleConfig(startingDeck = List(10) { clawStrike }, enemy = Enemies.GRUNT)
        val state = BattleEngine.start(config, rng)

        assertEquals(BattleRules.DRAW_PER_TURN, state.hand.size)
        assertEquals(5, state.drawPile.size)
        assertEquals(BattleRules.MAX_MANA, state.mana)
        assertEquals(BattleRules.PLAYER_MAX_HP, state.playerHp)
        assertEquals(EnemyIntent.Attack(8), state.enemy.intent)
        assertEquals(BattlePhase.PLAYER_TURN, state.phase)
    }

    @Test
    fun `出牌扣内力并结算伤害`() {
        val state = newBattle(hand = listOf(clawStrike))
        val next = BattleEngine.playCard(state, 0, rng)

        assertEquals(2, next.mana)
        assertEquals(24, next.enemy.hp)
        assertEquals(emptyList<CardDef>(), next.hand)
        assertEquals(listOf(clawStrike), next.discardPile)
        assertEquals(1, next.cardsPlayedThisTurn)
    }

    @Test
    fun `费用随本回合已打出张数递增`() {
        val state = newBattle(hand = listOf(clawStrike, tailGuard, eyePoke))
        assertEquals(1, BattleEngine.cost(state, 0))

        val afterFirst = BattleEngine.playCard(state, 0, rng)
        assertEquals(2, BattleEngine.cost(afterFirst, 0))

        val afterSecond = BattleEngine.playCard(afterFirst, 0, rng)
        assertEquals(3, BattleEngine.cost(afterSecond, 0))
    }

    @Test
    fun `内力不足时出牌无效`() {
        val state = newBattle(hand = listOf(clawStrike), mana = 0)

        assertFalse(BattleEngine.canPlay(state, 0))
        assertEquals(state, BattleEngine.playCard(state, 0, rng))
    }

    @Test
    fun `连招命中衍生 0 费猫招`() {
        var state = newBattle(hand = listOf(clawStrike, clawStrike, eyeGlare), mana = 6)
        repeat(3) { state = BattleEngine.playCard(state, 0, rng) }

        assertEquals(listOf(Tag.CLAW, Tag.CLAW, Tag.EYE), state.comboSequence)
        assertEquals(listOf(DerivedCards.CHAIN_CLAW), state.hand)
        assertEquals(0, BattleEngine.cost(state, 0))
    }

    @Test
    fun `猫招打出后消耗且不计入递增`() {
        val state = newBattle(
            hand = listOf(DerivedCards.CHAIN_CLAW, clawStrike),
            cardsPlayedThisTurn = 2,
        )
        val next = BattleEngine.playCard(state, 0, rng)

        assertEquals(18, next.enemy.hp)
        assertEquals(2, next.cardsPlayedThisTurn)
        assertEquals(listOf(DerivedCards.CHAIN_CLAW), next.exhausted)
        assertTrue(next.discardPile.isEmpty())
    }

    @Test
    fun `敌人生命归零即胜利且不再操作`() {
        val state = newBattle(
            hand = listOf(clawStrike),
            enemy = EnemyState(Enemies.GRUNT, hp = 6),
        )
        val won = BattleEngine.playCard(state, 0, rng)

        assertEquals(BattlePhase.WON, won.phase)
        assertEquals(0, won.enemy.hp)
        assertEquals(won, BattleEngine.playCard(won, 0, rng))
        assertEquals(won, BattleEngine.endTurn(won, rng))
    }

    @Test
    fun `玩家生命归零即失败`() {
        val state = newBattle(playerHp = 5)
        val lost = BattleEngine.endTurn(state, rng)

        assertEquals(BattlePhase.LOST, lost.phase)
        assertEquals(0, lost.playerHp)
    }

    @Test
    fun `回合结束弃手牌清连招并回满内力`() {
        val state = newBattle(
            hand = listOf(clawStrike, tailGuard),
            drawPile = List(5) { eyePoke },
            comboSequence = listOf(Tag.CLAW),
            playerArmor = 5,
            thorns = 4,
        )
        val next = BattleEngine.endTurn(state, rng)

        assertEquals(2, next.turn)
        assertEquals(BattleRules.MAX_MANA, next.mana)
        assertEquals(0, next.playerArmor)
        assertEquals(0, next.thorns)
        assertEquals(0, next.cardsPlayedThisTurn)
        assertTrue(next.comboSequence.isEmpty())
        assertEquals(listOf(clawStrike, tailGuard), next.discardPile)
        assertEquals(5, next.hand.size)
    }

    @Test
    fun `牌库抽空时洗回弃牌堆`() {
        val state = newBattle(hand = listOf(eyePoke), discardPile = listOf(tailGuard))
        val next = BattleEngine.playCard(state, 0, rng)

        assertEquals(listOf(tailGuard), next.hand)
        assertEquals(listOf(eyePoke), next.discardPile)
        assertTrue(next.drawPile.isEmpty())
    }

    @Test
    fun `战败复活恢复一半生命并重抽手牌`() {
        val lost = BattleEngine.endTurn(
            newBattle(hand = listOf(clawStrike), drawPile = List(5) { eyeGlare }, playerHp = 5),
            rng,
        )
        assertEquals(BattlePhase.LOST, lost.phase)

        val revived = BattleEngine.revive(lost, rng)

        assertEquals(BattlePhase.PLAYER_TURN, revived.phase)
        assertEquals(BattleRules.PLAYER_MAX_HP / 2, revived.playerHp)
        assertEquals(BattleRules.MAX_MANA, revived.mana)
        assertEquals(0, revived.playerArmor)
        assertEquals(BattleRules.DRAW_PER_TURN, revived.hand.size)
    }

    @Test
    fun `未战败时复活无效`() {
        val state = newBattle(hand = listOf(clawStrike))

        assertEquals(state, BattleEngine.revive(state, rng))
    }

    @Test
    fun `手牌达到上限后不再抽牌`() {
        val state = newBattle(
            hand = List(9) { clawStrike } + scroll,
            drawPile = listOf(tailGuard, eyePoke),
        )
        val next = BattleEngine.playCard(state, 9, rng)

        assertEquals(BattleRules.HAND_LIMIT, next.hand.size)
        assertEquals(1, next.drawPile.size)
    }
}
