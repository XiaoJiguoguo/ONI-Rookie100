package com.maoshi.core.battle

import com.maoshi.core.combo.ComboTracker
import com.maoshi.core.combo.ManaEscalation
import com.maoshi.core.model.Effect
import kotlin.random.Random

/** 纯函数战斗引擎：每次操作返回新的 BattleState */
object BattleEngine {

    fun start(config: BattleConfig, rng: Random): BattleState {
        val initial = BattleState(
            config = config,
            playerHp = config.playerMaxHp,
            playerArmor = 0,
            mana = config.maxMana,
            thorns = 0,
            drawPile = config.startingDeck.shuffled(rng),
            hand = emptyList(),
            discardPile = emptyList(),
            exhausted = emptyList(),
            enemy = EnemyState(def = config.enemy, hp = config.enemy.maxHp),
            cardsPlayedThisTurn = 0,
            comboSequence = emptyList(),
            turn = 1,
            phase = BattlePhase.PLAYER_TURN,
        )
        return draw(initial, config.drawPerTurn, rng)
    }

    /** 手牌当前费用（含内力递增） */
    fun cost(state: BattleState, handIndex: Int): Int =
        ManaEscalation.costOf(state.hand[handIndex], state.cardsPlayedThisTurn)

    fun canPlay(state: BattleState, handIndex: Int): Boolean =
        state.phase == BattlePhase.PLAYER_TURN &&
            handIndex in state.hand.indices &&
            cost(state, handIndex) <= state.mana

    /** 打出手牌；内力不足或战斗已结束时原样返回 */
    fun playCard(state: BattleState, handIndex: Int, rng: Random): BattleState {
        if (!canPlay(state, handIndex)) return state
        val card = state.hand[handIndex]

        var next = state.copy(
            mana = state.mana - cost(state, handIndex),
            hand = state.hand.filterIndexed { index, _ -> index != handIndex },
        )
        next = card.effects.fold(next) { acc, effect -> applyEffect(acc, effect, rng) }
        next = if (card.derived) {
            next.copy(exhausted = next.exhausted + card)
        } else {
            next.copy(discardPile = next.discardPile + card)
        }

        if (card.tag != null) {
            val tracker = ComboTracker(initial = next.comboSequence)
            val derived = tracker.onCardPlayed(card.tag)
            next = next.copy(comboSequence = tracker.sequence)
            if (derived != null) {
                next = next.copy(hand = next.hand + derived)
            }
        }
        if (ManaEscalation.countsTowardEscalation(card)) {
            next = next.copy(cardsPlayedThisTurn = next.cardsPlayedThisTurn + 1)
        }
        return next
    }

    /** 结束回合：弃手牌 → 敌人行动 → 开启新回合 */
    fun endTurn(state: BattleState, rng: Random): BattleState {
        if (state.phase != BattlePhase.PLAYER_TURN) return state

        var next = state.copy(
            hand = emptyList(),
            discardPile = state.discardPile + state.hand,
            comboSequence = emptyList(),
            enemy = state.enemy.copy(armor = 0),
        )

        next = when (val intent = next.enemy.intent) {
            is EnemyIntent.Attack -> {
                val afterHit = damagePlayer(next, intent.damage)
                if (next.thorns > 0) damageEnemy(afterHit, next.thorns) else afterHit
            }
            is EnemyIntent.Fortify ->
                next.copy(enemy = next.enemy.copy(armor = next.enemy.armor + intent.armor))
            is EnemyIntent.Charge -> next
        }
        next = next.copy(enemy = next.enemy.copy(moveIndex = next.enemy.moveIndex + 1))
        if (next.phase != BattlePhase.PLAYER_TURN) return next

        next = next.copy(
            turn = next.turn + 1,
            mana = next.config.maxMana,
            playerArmor = 0,
            thorns = 0,
            cardsPlayedThisTurn = 0,
        )
        return draw(next, next.config.drawPerTurn, rng)
    }

    /** 战败复活：恢复一半最大生命并重开一个玩家回合，敌人保持当前状态 */
    fun revive(state: BattleState, rng: Random): BattleState {
        if (state.phase != BattlePhase.LOST) return state
        val next = state.copy(
            playerHp = state.config.playerMaxHp / 2,
            playerArmor = 0,
            thorns = 0,
            mana = state.config.maxMana,
            cardsPlayedThisTurn = 0,
            comboSequence = emptyList(),
            hand = emptyList(),
            discardPile = state.discardPile + state.hand,
            phase = BattlePhase.PLAYER_TURN,
        )
        return draw(next, next.config.drawPerTurn, rng)
    }

    private fun applyEffect(state: BattleState, effect: Effect, rng: Random): BattleState =
        when (effect) {
            is Effect.Damage -> damageEnemy(state, effect.amount)
            is Effect.MultiDamage ->
                (1..effect.hits).fold(state) { acc, _ -> damageEnemy(acc, effect.amount) }
            is Effect.Armor -> state.copy(playerArmor = state.playerArmor + effect.amount)
            is Effect.Thorns -> state.copy(thorns = state.thorns + effect.amount)
            is Effect.Draw -> draw(state, effect.count, rng)
            is Effect.SelfDamage -> damagePlayer(state, effect.amount, ignoreArmor = true)
            is Effect.DrainMana -> state.copy(mana = 0)
            is Effect.Gamble -> {
                val branch = if (rng.nextDouble() < effect.successChance) {
                    effect.onSuccess
                } else {
                    effect.onFail
                }
                branch.fold(state) { acc, next -> applyEffect(acc, next, rng) }
            }
        }

    private fun damageEnemy(state: BattleState, amount: Int): BattleState {
        val enemy = state.enemy
        val absorbed = minOf(enemy.armor, amount)
        val hp = (enemy.hp - (amount - absorbed)).coerceAtLeast(0)
        val next = state.copy(enemy = enemy.copy(hp = hp, armor = enemy.armor - absorbed))
        return if (hp == 0) next.copy(phase = BattlePhase.WON) else next
    }

    private fun damagePlayer(state: BattleState, amount: Int, ignoreArmor: Boolean = false): BattleState {
        val absorbed = if (ignoreArmor) 0 else minOf(state.playerArmor, amount)
        val hp = (state.playerHp - (amount - absorbed)).coerceAtLeast(0)
        val next = state.copy(playerHp = hp, playerArmor = state.playerArmor - absorbed)
        return if (hp == 0) next.copy(phase = BattlePhase.LOST) else next
    }

    private fun draw(state: BattleState, count: Int, rng: Random): BattleState {
        var next = state
        repeat(count) {
            if (next.hand.size >= next.config.handLimit) return next
            if (next.drawPile.isEmpty()) {
                if (next.discardPile.isEmpty()) return next
                next = next.copy(
                    drawPile = next.discardPile.shuffled(rng),
                    discardPile = emptyList(),
                )
            }
            next = next.copy(
                hand = next.hand + next.drawPile.first(),
                drawPile = next.drawPile.drop(1),
            )
        }
        return next
    }
}
