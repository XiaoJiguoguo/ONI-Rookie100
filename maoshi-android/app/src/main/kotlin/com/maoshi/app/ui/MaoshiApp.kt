package com.maoshi.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.maoshi.app.GameServices
import com.maoshi.core.ad.RewardOutcome
import com.maoshi.core.battle.BattleEngine
import com.maoshi.core.battle.BattleState
import com.maoshi.core.battle.EnemyIntent
import com.maoshi.core.combo.ComboRegistry
import com.maoshi.core.build.Hero
import com.maoshi.core.build.Heroes
import com.maoshi.core.meta.MetaProgress
import com.maoshi.core.model.CardDef
import com.maoshi.core.model.Effect
import com.maoshi.core.model.Tag
import com.maoshi.core.run.RunPhase
import com.maoshi.core.run.RunSession
import com.maoshi.core.run.RunState

@Composable
fun MaoshiApp(services: GameServices) {
    var session by remember { mutableStateOf<RunSession?>(null) }
    var runState by remember { mutableStateOf<RunState?>(null) }
    var fish by remember { mutableIntStateOf(services.meta.fish) }
    var message by remember { mutableStateOf("") }

    val state = runState
    val run = session
    if (state == null || run == null) {
        MetaScreen(
            fish = fish,
            meta = services.meta,
            message = message,
            onUnlock = { hero ->
                services.meta.unlock(hero)
                fish = services.meta.fish
            },
            onStart = { hero ->
                val started = services.newRun(hero)
                session = started
                runState = started.state
                message = ""
            },
        )
        return
    }

    fun sync() {
        runState = run.state
    }

    when (state.phase) {
        RunPhase.BATTLE -> BattleScreen(
            state = state,
            onPlay = { index ->
                run.playCard(index)
                sync()
            },
            onEndTurn = {
                run.endTurn()
                sync()
            },
        )

        RunPhase.REWARD -> RewardScreen(
            state = state,
            message = message,
            onChoose = { index ->
                run.chooseReward(index)
                sync()
            },
            onRefresh = {
                run.refreshRewards { outcome ->
                    message = describe(outcome)
                    sync()
                }
            },
        )

        RunPhase.REVIVE -> ReviveScreen(
            state = state,
            message = message,
            onRevive = {
                run.revive { outcome ->
                    message = describe(outcome)
                    sync()
                }
            },
            onDecline = {
                run.declineRevive()
                sync()
            },
        )

        RunPhase.SETTLEMENT -> SettlementScreen(
            state = state,
            fish = run.fishEarned,
            message = message,
            onDouble = {
                run.doubleSettlement { outcome ->
                    message = describe(outcome)
                    sync()
                }
            },
            onExit = {
                services.finishRun(run)
                fish = services.meta.fish
                session = null
                runState = null
                message = ""
            },
        )
    }
}

@Composable
private fun MetaScreen(
    fish: Int,
    meta: MetaProgress,
    message: String,
    onUnlock: (Hero) -> Unit,
    onStart: (Hero) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("猫势", style = MaterialTheme.typography.headlineSmall)
        Text("小鱼干：$fish")
        if (message.isNotEmpty()) Text(message)

        Heroes.all.forEach { hero ->
            val unlocked = meta.isUnlocked(hero)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Swatch(if (unlocked) Color(0xFF4B3FE3) else Color(0xFF9E9E9E), 40)
                Column(modifier = Modifier.weight(1f)) {
                    Text("${hero.name} · ${hero.title}")
                    Text(
                        "连招：${hero.combo.sequence.joinToString("→") { it.label }} → ${hero.combo.derivedCard.name}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (unlocked) {
                    Button(onClick = { onStart(hero) }) { Text("出战") }
                } else {
                    Button(
                        onClick = { onUnlock(hero) },
                        enabled = fish >= hero.unlockPrice,
                    ) { Text("解锁 ${hero.unlockPrice}") }
                }
            }
        }
    }
}

@Composable
private fun BattleScreen(
    state: RunState,
    onPlay: (Int) -> Unit,
    onEndTurn: () -> Unit,
) {
    val battle = state.battle
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("第 ${state.stageIndex + 1} / ${RunSession.STAGES.size} 场 · ${state.hero.name}")

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Swatch(Color(0xFFB3261E), 56)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("${battle.enemy.def.name}　护甲 ${battle.enemy.armor}")
                Bar(battle.enemy.hp, battle.enemy.def.maxHp, Color(0xFFB3261E))
                Text(
                    "生命 ${battle.enemy.hp} / ${battle.enemy.def.maxHp}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "意图：${intentText(battle.enemy.intent)}　下回合：${intentText(battle.enemy.nextIntent)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("你　护甲 ${battle.playerArmor}　反伤 ${battle.thorns}")
            Bar(battle.playerHp, battle.config.playerMaxHp, Color(0xFF2E7D32))
            Text(
                "生命 ${battle.playerHp} / ${battle.config.playerMaxHp}",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("内力", style = MaterialTheme.typography.bodySmall)
                ManaDots(battle.mana, battle.config.maxMana)
            }
        }

        Text(
            "连招窗口：${battle.comboSequence.joinToString("→") { it.label }.ifEmpty { "空" }}　" +
                "本回合已出 ${battle.cardsPlayedThisTurn} 张",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            "牌库 ${battle.drawPile.size}　弃牌 ${battle.discardPile.size}　消耗 ${battle.exhausted.size}",
            style = MaterialTheme.typography.bodySmall,
        )

        Text("战报")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF2F2F5))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            battle.log.takeLast(LOG_LINES).forEach { line ->
                Text(line, style = MaterialTheme.typography.bodySmall)
            }
        }

        Text("手牌（点击出牌）")
        battle.hand.forEachIndexed { index, card ->
            val playable = BattleEngine.canPlay(battle, index)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (playable) Color(0xFFE8E6FF) else Color(0xFFF0F0F0))
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Swatch(tagColor(card), 32)
                Column(modifier = Modifier.weight(1f)) {
                    Text(card.name)
                    Text(cardText(card), style = MaterialTheme.typography.bodySmall)
                    comboHint(battle, card)?.let { hint ->
                        Text(hint, style = MaterialTheme.typography.bodySmall, color = Color(0xFF4B3FE3))
                    }
                }
                Button(onClick = { onPlay(index) }, enabled = playable) {
                    Text("出牌 ${BattleEngine.cost(battle, index)}")
                }
            }
        }

        Button(onClick = onEndTurn) { Text("结束回合") }
    }
}

@Composable
private fun RewardScreen(
    state: RunState,
    message: String,
    onChoose: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("胜利！三选一加入牌组", style = MaterialTheme.typography.headlineSmall)
        if (message.isNotEmpty()) Text(message)

        state.rewardChoices.forEachIndexed { index, card ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Swatch(tagColor(card), 32)
                Column(modifier = Modifier.weight(1f)) {
                    Text(card.name)
                    Text(cardText(card), style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = { onChoose(index) }) { Text("选这张") }
            }
        }

        Button(onClick = onRefresh) { Text("看广告刷新候选") }
    }
}

@Composable
private fun ReviveScreen(
    state: RunState,
    message: String,
    onRevive: () -> Unit,
    onDecline: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("战败", style = MaterialTheme.typography.headlineSmall)
        Text("被 ${state.battle.enemy.def.name} 打败了。每局可看广告复活一次，恢复一半生命。")
        if (message.isNotEmpty()) Text(message)
        Button(onClick = onRevive) { Text("看广告复活") }
        Button(onClick = onDecline) { Text("放弃，直接结算") }
    }
}

@Composable
private fun SettlementScreen(
    state: RunState,
    fish: Int,
    message: String,
    onDouble: () -> Unit,
    onExit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (state.cleared) "通关！" else "战败",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text("本局小鱼干：$fish")
        if (message.isNotEmpty()) Text(message)
        Button(onClick = onDouble, enabled = !state.doubled) {
            Text(if (state.doubled) "已翻倍" else "看广告翻倍")
        }
        Button(onClick = onExit) { Text("返回局外") }
    }
}

@Composable
private fun Bar(value: Int, max: Int, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(Color(0xFFE0E0E0)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = if (max <= 0) 0f else (value.toFloat() / max).coerceIn(0f, 1f))
                .height(8.dp)
                .background(color),
        )
    }
}

@Composable
private fun ManaDots(mana: Int, max: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(max) { index ->
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(if (index < mana) Color(0xFF4B3FE3) else Color(0xFFE0E0E0)),
            )
        }
    }
}

@Composable
private fun Swatch(color: Color, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(color),
    )
}

private const val LOG_LINES = 8

/** 这张牌打出去能否凑成连招 */
private fun comboHint(battle: BattleState, card: CardDef): String? {
    val tag = card.tag ?: return null
    val window = (battle.comboSequence + tag).takeLast(3)
    val recipe = ComboRegistry.recipes.firstOrNull { it.sequence == window } ?: return null
    return "可触发「${recipe.derivedCard.name}」"
}

private fun tagColor(card: CardDef): Color = when (card.tag) {
    Tag.CLAW -> Color(0xFFE65100)
    Tag.TAIL -> Color(0xFF2E7D32)
    Tag.EYE -> Color(0xFF6A1B9A)
    null -> Color(0xFF00838F)
}

private fun intentText(intent: EnemyIntent): String = when (intent) {
    is EnemyIntent.Attack -> "攻击 ${intent.damage}"
    is EnemyIntent.Fortify -> "加固 ${intent.armor}"
    EnemyIntent.Charge -> "蓄力（下回合重击）"
}

private fun cardText(card: CardDef): String {
    val parts = card.effects.map { effect ->
        when (effect) {
            is Effect.Damage -> "伤害 ${effect.amount}"
            is Effect.MultiDamage -> "${effect.hits}×${effect.amount} 伤害"
            is Effect.Armor -> "护甲 ${effect.amount}"
            is Effect.Thorns -> "反伤 ${effect.amount}"
            is Effect.Draw -> "抽 ${effect.count}"
            is Effect.SelfDamage -> "自损 ${effect.amount}"
            Effect.DrainMana -> "内力归零"
            is Effect.Gamble -> "${(effect.successChance * 100).toInt()}% 成功"
        }
    }
    val tag = card.tag?.label ?: "猫招"
    return "$tag · ${parts.joinToString("，")}"
}

private fun describe(outcome: RewardOutcome): String = when (outcome) {
    RewardOutcome.Rewarded -> "广告完成，奖励已发放"
    RewardOutcome.Duplicate -> "该奖励已发放过"
    RewardOutcome.Skipped -> "广告中途关闭，未发放奖励"
    is RewardOutcome.CapReached -> "今日该点位已达上限（${outcome.dailyLimit} 次）"
    is RewardOutcome.Unavailable -> "广告不可用：${outcome.reason}"
}
