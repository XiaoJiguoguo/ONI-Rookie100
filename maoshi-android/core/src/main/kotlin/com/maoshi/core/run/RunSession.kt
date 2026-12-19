package com.maoshi.core.run

import com.maoshi.core.ad.AdPlacement
import com.maoshi.core.ad.RewardOutcome
import com.maoshi.core.ad.RewardedAdCoordinator
import com.maoshi.core.analytics.AnalyticsEvent
import com.maoshi.core.analytics.AnalyticsEvents
import com.maoshi.core.analytics.AnalyticsService
import com.maoshi.core.battle.BattleConfig
import com.maoshi.core.battle.BattleEngine
import com.maoshi.core.battle.BattlePhase
import com.maoshi.core.battle.BattleState
import com.maoshi.core.battle.Enemies
import com.maoshi.core.build.Hero
import com.maoshi.core.model.CardDef
import kotlin.random.Random

enum class RunPhase {
    /** 战斗中 */
    BATTLE,

    /** 胜利后三选一 */
    REWARD,

    /** 战败，可看广告复活 */
    REVIVE,

    /** 结算 */
    SETTLEMENT,
}

data class RunState(
    val hero: Hero,
    val deck: List<CardDef>,
    val stageIndex: Int,
    val battle: BattleState,
    val phase: RunPhase,
    val rewardChoices: List<CardDef>,
    val reviveUsed: Boolean,
    val cleared: Boolean,
    val doubled: Boolean,
)

/** 一局游戏：喽啰 → 精英 → 首领，胜利后三选一，战败可复活一次，结算可翻倍 */
class RunSession(
    val hero: Hero,
    private val runId: String,
    private val ads: RewardedAdCoordinator,
    private val analytics: AnalyticsService,
    private val rng: Random,
) {

    private var callbackSeq = 0

    private var _state: RunState = RunState(
        hero = hero,
        deck = hero.startingDeck,
        stageIndex = 0,
        battle = BattleEngine.start(
            BattleConfig(startingDeck = hero.startingDeck, enemy = STAGES[0]),
            rng,
        ),
        phase = RunPhase.BATTLE,
        rewardChoices = emptyList(),
        reviveUsed = false,
        cleared = false,
        doubled = false,
    )

    val state: RunState get() = _state

    /** 本局小鱼干：通关 20、战败 5，翻倍后 ×2 */
    val fishEarned: Int
        get() = (if (_state.cleared) FISH_CLEARED else FISH_DEFEATED) * (if (_state.doubled) 2 else 1)

    fun playCard(handIndex: Int) {
        if (_state.phase != RunPhase.BATTLE) return
        update(BattleEngine.playCard(_state.battle, handIndex, rng))
    }

    fun endTurn() {
        if (_state.phase != RunPhase.BATTLE) return
        update(BattleEngine.endTurn(_state.battle, rng))
    }

    /** 三选一：选中的牌加入牌组并进入下一场战斗 */
    fun chooseReward(index: Int) {
        if (_state.phase != RunPhase.REWARD) return
        val card = _state.rewardChoices.getOrNull(index) ?: return
        _state = _state.copy(deck = _state.deck + card, stageIndex = _state.stageIndex + 1)
        startBattle()
    }

    /** 看广告重抽三选一候选 */
    fun refreshRewards(onDone: (RewardOutcome) -> Unit = {}) {
        if (_state.phase != RunPhase.REWARD) return
        ads.request(AdPlacement.REFRESH, nextCallbackId(AdPlacement.REFRESH)) { outcome ->
            if (outcome is RewardOutcome.Rewarded) {
                analytics.track(AnalyticsEvent(AnalyticsEvents.REFRESH_COUNT))
                _state = _state.copy(rewardChoices = drawRewards())
            }
            onDone(outcome)
        }
    }

    /** 看广告复活：恢复一半最大生命并重开一个回合 */
    fun revive(onDone: (RewardOutcome) -> Unit = {}) {
        if (_state.phase != RunPhase.REVIVE) return
        ads.request(AdPlacement.REVIVE, nextCallbackId(AdPlacement.REVIVE)) { outcome ->
            if (outcome is RewardOutcome.Rewarded) {
                analytics.track(AnalyticsEvent(AnalyticsEvents.REVIVE_COUNT))
                _state = _state.copy(
                    battle = BattleEngine.revive(_state.battle, rng),
                    phase = RunPhase.BATTLE,
                    reviveUsed = true,
                )
            } else {
                _state = _state.copy(phase = RunPhase.SETTLEMENT)
            }
            onDone(outcome)
        }
    }

    /** 放弃复活，直接结算 */
    fun declineRevive() {
        if (_state.phase == RunPhase.REVIVE) {
            _state = _state.copy(phase = RunPhase.SETTLEMENT)
        }
    }

    /** 看广告把小干鱼翻倍 */
    fun doubleSettlement(onDone: (RewardOutcome) -> Unit = {}) {
        if (_state.phase != RunPhase.SETTLEMENT) return
        analytics.track(AnalyticsEvent(AnalyticsEvents.RESULT_DOUBLE_CLICK))
        ads.request(AdPlacement.RESULT_DOUBLE, nextCallbackId(AdPlacement.RESULT_DOUBLE)) { outcome ->
            if (outcome is RewardOutcome.Rewarded) {
                _state = _state.copy(doubled = true)
            }
            onDone(outcome)
        }
    }

    private fun update(battle: BattleState) {
        _state = when (battle.phase) {
            BattlePhase.PLAYER_TURN -> _state.copy(battle = battle)
            BattlePhase.WON ->
                if (_state.stageIndex < STAGES.lastIndex) {
                    _state.copy(battle = battle, phase = RunPhase.REWARD, rewardChoices = drawRewards())
                } else {
                    _state.copy(battle = battle, phase = RunPhase.SETTLEMENT, cleared = true)
                }
            BattlePhase.LOST -> _state.copy(
                battle = battle,
                phase = if (_state.reviveUsed) RunPhase.SETTLEMENT else RunPhase.REVIVE,
            )
        }
    }

    private fun startBattle() {
        _state = _state.copy(
            battle = BattleEngine.start(
                BattleConfig(startingDeck = _state.deck, enemy = STAGES[_state.stageIndex]),
                rng,
            ),
            phase = RunPhase.BATTLE,
            rewardChoices = emptyList(),
        )
    }

    private fun drawRewards(): List<CardDef> =
        hero.startingDeck.distinct().shuffled(rng).take(REWARD_CHOICES)

    private fun nextCallbackId(placement: AdPlacement): String =
        "$runId-${placement.name}-${callbackSeq++}"

    companion object {
        val STAGES = listOf(Enemies.GRUNT, Enemies.ELITE, Enemies.BOSS)
        const val REWARD_CHOICES = 3
        const val FISH_CLEARED = 20
        const val FISH_DEFEATED = 5
    }
}
