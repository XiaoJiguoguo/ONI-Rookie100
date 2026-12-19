package com.maoshi.app

import android.content.Context
import com.maoshi.app.storage.SharedPrefsKeyValueStore
import com.maoshi.core.ad.FakeAdService
import com.maoshi.core.ad.FrequencyCap
import com.maoshi.core.ad.RewardLedger
import com.maoshi.core.ad.RewardedAdCoordinator
import com.maoshi.core.analytics.DailyActivity
import com.maoshi.core.analytics.InMemoryAnalytics
import com.maoshi.core.build.Hero
import com.maoshi.core.meta.MetaProgress
import com.maoshi.core.run.RunSession
import java.util.UUID
import kotlin.random.Random

/** 装配：存储、埋点、广告、局外进度 */
class GameServices(context: Context) {

    private val store = SharedPrefsKeyValueStore(context)

    val analytics = InMemoryAnalytics()
    val meta = MetaProgress(store)

    private val daily = DailyActivity(store, analytics)

    private val ads = RewardedAdCoordinator(
        service = FakeAdService(),
        ledger = RewardLedger(store),
        frequencyCap = FrequencyCap(store = store),
        analytics = analytics,
    )

    init {
        daily.onAppStart()
    }

    fun newRun(hero: Hero): RunSession = RunSession(
        hero = hero,
        runId = UUID.randomUUID().toString(),
        ads = ads,
        analytics = analytics,
        rng = Random.Default,
    )

    /** 结算并返回局外：发放小鱼干、记录当日局数 */
    fun finishRun(session: RunSession) {
        meta.addFish(session.fishEarned)
        daily.onRunFinished()
    }
}
