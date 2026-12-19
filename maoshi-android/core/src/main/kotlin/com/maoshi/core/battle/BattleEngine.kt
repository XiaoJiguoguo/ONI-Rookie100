package com.maoshi.core.battle

import com.maoshi.core.combo.ComboTracker
import com.maoshi.core.combo.ManaEscalation
import com.maoshi.core.model.Effect
import kotlin.random.Random

/** 纯函数战斗引擎：每次操作返回新的 BattleState */
object BattleEngine {

    private const val MAX_LOG = 60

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
            log = listOf("遭遇「${config.enemy.name}」", "—— 第 1 回合 ——"),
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
        val paid = cost(state, handIndex)

        var next = state.copy(
            mana = state.mana - paid,
            hand = state.hand.filterIndexed { index, _ -> index != handIndex },
        )
        next = append(next, "打出「${card.name}」（内力 -$paid）")
        next = card.effects.fold(next) { acc, effect -> applyEffect(acc, effect, rng) }
        next = if (card.derived) {
            append(next.copy(exhausted = next.exhausted + card), "「${card.name}」已消耗")
        } else {
            next.copy(discardPile = next.discardPile + card)
        }

        if (card.tag != null) {
            val tracker = ComboTracker(initial = next.comboSequence)
            val derived = tracker.onCardPlayed(card.tag)
            next = next.copy(comboSequence = tracker.sequence)
            if (derived != null) {
                next = append(
                    next.copy(hand = next.hand + derived),
                    "猫势连招 ${tracker.sequence.joinToString("→") { it.label }}！衍生「${derived.name}」",
                )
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
                val announced = append(next, "${next.enemy.def.name} 攻击 ${intent.damage}")
                val afterHit = damagePlayer(announced, intent.damage)
                if (announced.thorns > 0) damageEnemy(afterHit, announced.thorns) else afterHit
            }
            is EnemyIntent.Fortify ->
                append(
                    next.copy(enemy = next.enemy.copy(armor = next.enemy.armor + intent.armor)),
                    "${next.enemy.def.name} 加固 +${intent.armor}",
                )
            is EnemyIntent.Charge -> append(next, "${next.enemy.def.name} 蓄力，下回合重击")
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
        next = append(next, "—— 第 ${next.turn} 回合 ——")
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
        return draw(append(next, "复活：恢复 ${next.playerHp} 生命"), next.config.drawPerTurn, rng)
    }

    private fun applyEffect(state: BattleState, effect: Effect, rng: Random): BattleState =
        when (effect) {
            is Effect.Damage -> damageEnemy(state, effect.amount)
            is Effect.MultiDamage ->
                (1..effect.hits).fold(state) { acc, _ -> damageEnemy(acc, effect.amount) }
            is Effect.Armor ->
                append(state.copy(playerArmor = state.playerArmor + effect.amount), "→ 护甲 +${effect.amount}")
            is Effect.Thorns ->
                append(state.copy(thorns = state.thorns + effect.amount), "→ 反伤 +${effect.amount}")
            is Effect.Draw -> {
                val drawn = draw(state, effect.count, rng)
                val count = drawn.hand.size - state.hand.size
                append(drawn, if (count > 0) "→ 抽 $count 张" else "→ 牌库已空，抽不到牌")
            }
            is Effect.SelfDamage -> damagePlayer(state, effect.amount, ignoreArmor = true)
            is Effect.DrainMana -> append(state.copy(mana = 0), "→ 内力归零")
            is Effect.Gamble -> {
                val success = rng.nextDouble() < effect.successChance
                val branch = if (success) effect.onSuccess else effect.onFail
                val announced = append(state, if (success) "赌狗判定：成功" else "赌狗判定：失败")
                branch.fold(announced) { acc, next -> applyEffect(acc, next, rng) }
            }
        }

    private fun damageEnemy(state: BattleState, amount: Int): BattleState {
        val enemy = state.enemy
        val absorbed = minOf(enemy.armor, amount)
        val dealt = amount - absorbed
        val hp = (enemy.hp - dealt).coerceAtLeast(0)
        var next = state.copy(enemy = enemy.copy(hp = hp, armor = enemy.armor - absorbed))
        val absorbedText = if (absorbed > 0) "（护甲抵消 $absorbed）" else ""
        next = append(next, "→ ${enemy.def.name} -$dealt 生命$absorbedText")
        return if (hp == 0) append(next.copy(phase = BattlePhase.WON), "战斗胜利！") else next
    }

    private fun damagePlayer(state: BattleState, amount: Int, ignoreArmor: Boolean = false): BattleState {
        val absorbed = if (ignoreArmor) 0 else minOf(state.playerArmor, amount)
        val dealt = amount - absorbed
        val hp = (state.playerHp - dealt).coerceAtLeast(0)
        var next = state.copy(playerHp = hp, playerArmor = state.playerArmor - absorbed)
        next = append(
            next,
            if (ignoreArmor) {
                "→ 自损 $dealt 生命"
            } else {
                "→ 你 -$dealt 生命" + if (absorbed > 0) "（护甲抵消 $absorbed）" else ""
            },
        )
        return if (hp == 0) append(next.copy(phase = BattlePhase.LOST), "战斗失败") else next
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

    private fun append(state: BattleState, line: String): BattleState =
        state.copy(log = (state.log + line).takeLast(MAX_LOG))
}
