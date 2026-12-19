package com.maoshi.core.battle

/** 敌人定义：moves 为固定循环的出招序列，蓄力后必须紧跟一次攻击 */
data class EnemyDef(
    val id: String,
    val name: String,
    val maxHp: Int,
    val moves: List<EnemyIntent>,
)

data class EnemyState(
    val def: EnemyDef,
    val hp: Int,
    val armor: Int = 0,
    val moveIndex: Int = 0,
) {
    val intent: EnemyIntent get() = def.moves[moveIndex % def.moves.size]
    val nextIntent: EnemyIntent get() = def.moves[(moveIndex + 1) % def.moves.size]
}
