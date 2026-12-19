package com.maoshi.core.ad

sealed interface LoadResult {
    data object Ready : LoadResult
    data class Failed(val reason: String) : LoadResult
}

sealed interface ShowResult {
    /** 看完，可发奖 */
    data object Completed : ShowResult

    /** 中途关闭，不发奖 */
    data object Skipped : ShowResult

    data class Failed(val reason: String) : ShowResult
}
