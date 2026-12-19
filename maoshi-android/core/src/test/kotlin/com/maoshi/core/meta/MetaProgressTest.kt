package com.maoshi.core.meta

import com.maoshi.core.build.Heroes
import com.maoshi.core.storage.InMemoryKeyValueStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MetaProgressTest {

    @Test
    fun `初始默认解锁雪爪且鱼干为 0`() {
        val meta = MetaProgress(InMemoryKeyValueStore())

        assertEquals(0, meta.fish)
        assertTrue(meta.isUnlocked(Heroes.SNOW_CLAW))
        assertFalse(meta.isUnlocked(Heroes.BLACK_TAIL))
    }

    @Test
    fun `小鱼干与解锁状态可持久化`() {
        val store = InMemoryKeyValueStore()
        MetaProgress(store).addFish(120)

        val reopened = MetaProgress(store)

        assertEquals(120, reopened.fish)
        assertTrue(reopened.unlock(Heroes.BLACK_TAIL))
        assertEquals(120 - Heroes.BLACK_TAIL.unlockPrice, reopened.fish)
        assertTrue(MetaProgress(store).isUnlocked(Heroes.BLACK_TAIL))
    }

    @Test
    fun `鱼干不足或已解锁时解锁失败`() {
        val meta = MetaProgress(InMemoryKeyValueStore())

        assertFalse(meta.unlock(Heroes.NIGHT_EYE))

        meta.addFish(500)

        assertTrue(meta.unlock(Heroes.NIGHT_EYE))
        assertFalse(meta.unlock(Heroes.NIGHT_EYE))
        assertFalse(meta.unlock(Heroes.SNOW_CLAW))
    }
}
