package com.maoshi.core.battle

import com.maoshi.core.model.CardDef
import com.maoshi.core.model.Tag

enum class BattlePhase {
    PLAYER_TURN,
    WON,
    LOST,
}

data class BattleState(
    val config: BattleConfig,
    val playerHp: Int,
    val playerArmor: Int,
    val mana: Int,
    /** 本回合受击反伤 */
    val thorns: Int,
    val drawPile: List<CardDef>,
    val hand: List<CardDef>,
    val discardPile: List<CardDef>,
    /** 猫招打出后本场战斗消耗 */
    val exhausted: List<CardDef>,
    val enemy: EnemyState,
    val cardsPlayedThisTurn: Int,
    /** 本回合连招窗口内的标签序列 */
    val comboSequence: List<Tag>,
    val turn: Int,
    val phase: BattlePhase,
    /** 战报：按时间追加，最新在末尾 */
    val log: List<String> = emptyList(),
)
