package com.maoshi.core.combo

import com.maoshi.core.model.Tag

object ComboRegistry {

    val recipes: List<ComboRecipe> = listOf(
        ComboRecipe(
            id = "claw_claw_eye",
            sequence = listOf(Tag.CLAW, Tag.CLAW, Tag.EYE),
            derivedCard = DerivedCards.CHAIN_CLAW,
        ),
        ComboRecipe(
            id = "tail_tail_claw",
            sequence = listOf(Tag.TAIL, Tag.TAIL, Tag.CLAW),
            derivedCard = DerivedCards.TAIL_SWEEP,
        ),
        ComboRecipe(
            id = "eye_claw_tail",
            sequence = listOf(Tag.EYE, Tag.CLAW, Tag.TAIL),
            derivedCard = DerivedCards.EYE_OPEN,
        ),
    )
}
