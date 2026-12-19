package com.maoshi.core.run

import com.maoshi.core.ad.AdService
import com.maoshi.core.ad.FakeAdService
import com.maoshi.core.ad.LoadResult
import com.maoshi.core.ad.RewardedAdCoordinator
import com.maoshi.core.analytics.AnalyticsEvents
import com.maoshi.core.analytics.AnalyticsService
import com.maoshi.core.analytics.InMemoryAnalytics
import com.maoshi.core.analytics.NoOpAnalytics
import com.maoshi.core.battle.BattleEngine
import com.maoshi.core.battle.BattleRules
import com.maoshi.core.build.Heroes
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class RunSessionTest {

    private val rng = Random(7)

    @Test
    fun `通关三场战斗后结算并可翻倍`() {
        val session = session()

        repeat(2) {
            fightUntilNotBattle(session)
            assertEquals(RunPhase.REWARD, session.state.phase)
            assertEquals(RunSession.REWARD_CHOICES, session.state.rewardChoices.size)
            session.chooseReward(0)
        }
        fightUntilNotBattle(session)

        assertEquals(RunPhase.SETTLEMENT, session.state.phase)
        assertTrue(session.state.cleared)
        assertEquals(RunSession.FISH_CLEARED, session.fishEarned)

        session.doubleSettlement()

        assertTrue(session.state.doubled)
        assertEquals(RunSession.FISH_CLEARED * 2, session.fishEarned)
    }

    @Test
    fun `战败后可复活一次`() {
        val analytics = InMemoryAnalytics()
        val session = session(analytics = analytics)

        passUntilNotBattle(session)
        assertEquals(RunPhase.REVIVE, session.state.phase)
        assertFalse(session.state.reviveUsed)

        session.revive()

        assertEquals(RunPhase.BATTLE, session.state.phase)
        assertTrue(session.state.reviveUsed)
        assertEquals(BattleRules.PLAYER_MAX_HP / 2, session.state.battle.playerHp)
        assertEquals(1, analytics.count(AnalyticsEvents.REVIVE_COUNT))

        passUntilNotBattle(session)

        assertEquals(RunPhase.SETTLEMENT, session.state.phase)
        assertEquals(RunSession.FISH_DEFEATED, session.fishEarned)
    }

    @Test
    fun `广告加载失败时流程继续`() {
        val session = session(service = FakeAdService(loadResult = LoadResult.Failed("no fill")))

        passUntilNotBattle(session)
        session.revive()

        assertEquals(RunPhase.SETTLEMENT, session.state.phase)

        session.doubleSettlement()

        assertFalse(session.state.doubled)
        assertEquals(RunSession.FISH_DEFEATED, session.fishEarned)
    }

    @Test
    fun `胜利后三选一并可刷新候选`() {
        val analytics = InMemoryAnalytics()
        val session = session(analytics = analytics)

        fightUntilNotBattle(session)
        assertEquals(RunPhase.REWARD, session.state.phase)

        session.refreshRewards()

        assertEquals(1, analytics.count(AnalyticsEvents.REFRESH_COUNT))
        assertEquals(RunSession.REWARD_CHOICES, session.state.rewardChoices.size)

        session.chooseReward(0)

        assertEquals(Heroes.SNOW_CLAW.startingDeck.size + 1, session.state.deck.size)
        assertEquals(1, session.state.stageIndex)
        assertEquals(RunPhase.BATTLE, session.state.phase)
    }

    @Test
    fun `点击翻倍即上报点击事件`() {
        val analytics = InMemoryAnalytics()
        val session = session(analytics = analytics)

        passUntilNotBattle(session)
        session.declineRevive()
        session.doubleSettlement()

        assertEquals(1, analytics.count(AnalyticsEvents.RESULT_DOUBLE_CLICK))
    }

    private fun session(
        service: AdService = FakeAdService(),
        analytics: AnalyticsService = NoOpAnalytics,
    ) = RunSession(
        hero = Heroes.SNOW_CLAW,
        runId = "run-1",
        ads = RewardedAdCoordinator(service, analytics = analytics),
        analytics = analytics,
        rng = rng,
    )

    /** 尽量出牌，打到本场战斗结束 */
    private fun fightUntilNotBattle(session: RunSession) {
        var guard = 0
        while (session.state.phase == RunPhase.BATTLE && guard++ < 500) {
            val battle = session.state.battle
            val playable = battle.hand.indices.firstOrNull { BattleEngine.canPlay(battle, it) }
            if (playable != null) session.playCard(playable) else session.endTurn()
        }
    }

    /** 一张牌都不出，只挨打 */
    private fun passUntilNotBattle(session: RunSession) {
        var guard = 0
        while (session.state.phase == RunPhase.BATTLE && guard++ < 500) {
            session.endTurn()
        }
    }
}
