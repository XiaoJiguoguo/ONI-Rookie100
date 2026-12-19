package com.maoshi.core.combo

import com.maoshi.core.model.CardDef
import com.maoshi.core.model.Effect

/** 三个流派各自的 0 费衍生猫招 */
object DerivedCards {

    /** 爪猫连击流：爪→爪→瞳 */
    val CHAIN_CLAW = CardDef(
        id = "chain_claw",
        name = "连环猫爪",
        tag = null,
        baseCost = 0,
        effects = listOf(Effect.MultiDamage(amount = 4, hits = 3)),
        derived = true,
    )

    /** 尾猫反伤流：尾→尾→爪 */
    val TAIL_SWEEP = CardDef(
        id = "tail_sweep",
        name = "摆尾",
        tag = null,
        baseCost = 0,
        effects = listOf(Effect.Armor(amount = 8), Effect.Thorns(amount = 4)),
        derived = true,
    )

    /** 瞳猫赌狗流：瞳→爪→尾 */
    val EYE_OPEN = CardDef(
        id = "eye_open",
        name = "猫瞳·开眼",
        tag = null,
        baseCost = 0,
        effects = listOf(
            Effect.Gamble(
                successChance = 0.7,
                onSuccess = listOf(Effect.Damage(amount = 20)),
                onFail = listOf(Effect.SelfDamage(amount = 8), Effect.DrainMana),
            ),
        ),
        derived = true,
    )
}
