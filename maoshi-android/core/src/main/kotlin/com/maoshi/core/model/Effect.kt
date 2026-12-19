package com.maoshi.core.model

/** 卡牌效果，Step 2 的战斗引擎负责执行 */
sealed interface Effect {

    /** 对敌人造成一次伤害 */
    data class Damage(val amount: Int) : Effect

    /** 对敌人造成多段伤害 */
    data class MultiDamage(val amount: Int, val hits: Int) : Effect

    /** 获得护甲 */
    data class Armor(val amount: Int) : Effect

    /** 本回合受击时反弹伤害 */
    data class Thorns(val amount: Int) : Effect

    /** 抽牌 */
    data class Draw(val count: Int) : Effect

    /** 自身损失生命 */
    data class SelfDamage(val amount: Int) : Effect

    /** 本回合内力归零 */
    data object DrainMana : Effect

    /** 赌狗效果：按概率走成功或失败分支 */
    data class Gamble(
        val successChance: Double,
        val onSuccess: List<Effect>,
        val onFail: List<Effect>,
    ) : Effect
}
