package com.maoshi.core.battle

import com.maoshi.core.model.CardDef

data class BattleConfig(
    val startingDeck: List<CardDef>,
    val enemy: EnemyDef,
    val playerMaxHp: Int = BattleRules.PLAYER_MAX_HP,
    val maxMana: Int = BattleRules.MAX_MANA,
    val drawPerTurn: Int = BattleRules.DRAW_PER_TURN,
    val handLimit: Int = BattleRules.HAND_LIMIT,
)
