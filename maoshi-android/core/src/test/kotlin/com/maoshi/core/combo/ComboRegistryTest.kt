package com.maoshi.core.combo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ComboRegistryTest {

    @Test
    fun `三个流派各有一条配方`() {
        assertEquals(3, ComboRegistry.recipes.size)
        assertEquals(3, ComboRegistry.recipes.map { it.sequence }.toSet().size)
    }

    @Test
    fun `猫招无标签且为 0 费`() {
        ComboRegistry.recipes.forEach { recipe ->
            assertNull(recipe.derivedCard.tag)
            assertEquals(0, recipe.derivedCard.baseCost)
            assertTrue(recipe.derivedCard.derived)
        }
    }
}
