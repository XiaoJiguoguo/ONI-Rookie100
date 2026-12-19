package com.maoshi.core.battle

import com.maoshi.core.model.CardDef
import com.maoshi.core.model.Effect
import com.maoshi.core.model.Tag
import kotlin.random.Random

internal val clawStrike = CardDef(
    id = "claw_strike",
    name = "爪击",
    tag = Tag.CLAW,
    baseCost = 1,
    effects = listOf(Effect.Damage(6)),
)

internal val tailGuard = CardDef(
    id = "tail_guard",
    name = "尾护",
    tag = Tag.TAIL,
    baseCost = 1,
    effects = listOf(Effect.Armor(5)),
)

internal val eyePoke = CardDef(
    id = "eye_poke",
    name = "瞳刺",
    tag = Tag.EYE,
    baseCost = 1,
    effects = listOf(Effect.Damage(4), Effect.Draw(1)),
)

internal val eyeGlare = CardDef(
    id = "eye_glare",
    name = "瞳瞪",
    tag = Tag.EYE,
    baseCost = 1,
    effects = listOf(Effect.Damage(4)),
)

internal val scroll = CardDef(
    id = "scroll",
    name = "卷轴",
    tag = null,
    baseCost = 1,
    effects = listOf(Effect.Draw(2)),
)

/** 直接构造一个可控的战斗状态，便于单测聚焦单个规则 */
internal fun newBattle(
    hand: List<CardDef> = emptyList(),
    drawPile: List<CardDef> = emptyList(),
    discardPile: List<CardDef> = emptyList(),
    mana: Int = BattleRules.MAX_MANA,
    playerHp: Int = BattleRules.PLAYER_MAX_HP,
    playerArmor: Int = 0,
    thorns: Int = 0,
    enemy: EnemyState = EnemyState(Enemies.GRUNT, hp = Enemies.GRUNT.maxHp),
    cardsPlayedThisTurn: Int = 0,
    comboSequence: List<Tag> = emptyList(),
): BattleState = BattleState(
    config = BattleConfig(startingDeck = emptyList(), enemy = enemy.def),
    playerHp = playerHp,
    playerArmor = playerArmor,
    mana = mana,
    thorns = thorns,
    drawPile = drawPile,
    hand = hand,
    discardPile = discardPile,
    exhausted = emptyList(),
    enemy = enemy,
    cardsPlayedThisTurn = cardsPlayedThisTurn,
    comboSequence = comboSequence,
    turn = 1,
    phase = BattlePhase.PLAYER_TURN,
)

internal fun BattleState.indexOf(cardId: String): Int = hand.indexOfFirst { it.id == cardId }

/** 让赌狗判定可控的随机源：洗牌相关的取值恒为 0 */
internal class FixedRollRandom(private val roll: Double) : Random() {
    override fun nextBits(bitCount: Int): Int = 0
    override fun nextDouble(): Double = roll
}
