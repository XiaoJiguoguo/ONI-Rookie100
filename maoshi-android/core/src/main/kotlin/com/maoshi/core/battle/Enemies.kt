package com.maoshi.core.battle

object Enemies {

    val GRUNT = EnemyDef(
        id = "grunt",
        name = "喽啰",
        maxHp = 30,
        moves = listOf(
            EnemyIntent.Attack(8),
            EnemyIntent.Fortify(6),
            EnemyIntent.Charge,
            EnemyIntent.Attack(12),
        ),
    )

    val ELITE = EnemyDef(
        id = "elite",
        name = "精英",
        maxHp = 50,
        moves = listOf(
            EnemyIntent.Attack(12),
            EnemyIntent.Charge,
            EnemyIntent.Attack(18),
            EnemyIntent.Fortify(10),
        ),
    )

    val BOSS = EnemyDef(
        id = "boss",
        name = "首领",
        maxHp = 80,
        moves = listOf(
            EnemyIntent.Attack(15),
            EnemyIntent.Fortify(12),
            EnemyIntent.Charge,
            EnemyIntent.Attack(24),
        ),
    )
}
