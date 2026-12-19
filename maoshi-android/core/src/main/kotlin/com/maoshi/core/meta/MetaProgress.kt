package com.maoshi.core.meta

import com.maoshi.core.build.Hero
import com.maoshi.core.build.Heroes
import com.maoshi.core.storage.KeyValueStore

/** 局外进度：小鱼干余额与已解锁的猫侠客 */
class MetaProgress(private val store: KeyValueStore) {

    var fish: Int = store.read(KEY_FISH)?.toIntOrNull() ?: 0
        private set

    private val unlockedIds: MutableSet<String> = store.read(KEY_UNLOCKED)
        ?.split(",")
        ?.filter { it.isNotEmpty() }
        ?.toMutableSet()
        ?: mutableSetOf(DEFAULT_UNLOCKED)

    init {
        persist()
    }

    fun isUnlocked(hero: Hero): Boolean = hero.id in unlockedIds

    fun addFish(amount: Int) {
        fish += amount
        persist()
    }

    /** 支付小鱼干解锁侠客；已解锁或余额不足返回 false */
    fun unlock(hero: Hero): Boolean {
        if (isUnlocked(hero) || fish < hero.unlockPrice) return false
        fish -= hero.unlockPrice
        unlockedIds += hero.id
        persist()
        return true
    }

    private fun persist() {
        store.write(KEY_FISH, fish.toString())
        store.write(KEY_UNLOCKED, unlockedIds.joinToString(","))
    }

    private companion object {
        const val KEY_FISH = "meta_fish"
        const val KEY_UNLOCKED = "meta_unlocked_heroes"
        val DEFAULT_UNLOCKED = Heroes.SNOW_CLAW.id
    }
}
