package com.maoshi.core.battle

/** 敌人意图：提前一回合展示，回合结束时执行 */
sealed interface EnemyIntent {

    /** 攻击玩家 */
    data class Attack(val damage: Int) : EnemyIntent

    /** 自身获得护甲 */
    data class Fortify(val armor: Int) : EnemyIntent

    /** 本回合蓄力不行动，下一回合重击 */
    data object Charge : EnemyIntent
}
