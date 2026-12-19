package com.maoshi.core.model

data class CardDef(
    val id: String,
    val name: String,
    val tag: Tag?,
    val baseCost: Int,
    val effects: List<Effect> = emptyList(),
    /** 猫招：由连招衍生，0 费且不计入内力递增 */
    val derived: Boolean = false,
)
