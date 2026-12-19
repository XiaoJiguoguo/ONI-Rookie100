package com.maoshi.core.combo

import com.maoshi.core.model.CardDef
import com.maoshi.core.model.Tag

/** 记录本回合已打出牌的标签序列，命中配方时给出衍生猫招 */
class ComboTracker(
    private val recipes: List<ComboRecipe> = ComboRegistry.recipes,
    initial: List<Tag> = emptyList(),
) {

    private val windowSize = recipes.maxOf { it.sequence.size }
    private val buffer = ArrayDeque<Tag>()

    init {
        initial.takeLast(windowSize).forEach { buffer.addLast(it) }
    }

    /** 当前窗口内的标签序列 */
    val sequence: List<Tag> get() = buffer.toList()

    /** 记录一张带标签的牌；最近 windowSize 个标签命中配方时返回对应猫招 */
    fun onCardPlayed(tag: Tag): CardDef? {
        buffer.addLast(tag)
        while (buffer.size > windowSize) {
            buffer.removeFirst()
        }
        val recent = buffer.toList()
        return recipes.firstOrNull { it.sequence == recent }?.derivedCard
    }

    fun onTurnEnd() {
        buffer.clear()
    }
}
