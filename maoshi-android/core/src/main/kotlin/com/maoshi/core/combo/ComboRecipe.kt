package com.maoshi.core.combo

import com.maoshi.core.model.CardDef
import com.maoshi.core.model.Tag

/** 一条连招配方：按顺序打出 sequence 中的标签，衍生 derivedCard */
data class ComboRecipe(
    val id: String,
    val sequence: List<Tag>,
    val derivedCard: CardDef,
)
