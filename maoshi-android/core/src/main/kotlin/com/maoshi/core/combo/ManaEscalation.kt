package com.maoshi.core.combo

import com.maoshi.core.model.CardDef

/** 连招内力递增：第 1 张按基础费用，第 2 张 +1，第 3 张及以后 +2 封顶 */
object ManaEscalation {

    const val MAX_SURCHARGE = 2

    /** 本回合已打出 cardsPlayedThisTurn 张后，下一张牌的额外费用 */
    fun surcharge(cardsPlayedThisTurn: Int): Int =
        cardsPlayedThisTurn.coerceAtMost(MAX_SURCHARGE)

    fun costOf(card: CardDef, cardsPlayedThisTurn: Int): Int =
        if (card.derived) 0 else card.baseCost + surcharge(cardsPlayedThisTurn)

    /** 猫招不计入递增计数 */
    fun countsTowardEscalation(card: CardDef): Boolean = !card.derived
}
