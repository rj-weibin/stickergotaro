package com.stickergo.app.data.model

data class UserPrefs(
    val name: String = "宝贝",
    val avatar: String = "👦",
    val magnets: Int = 0,
    val starTokens: Int = 0,
    val streak: Int = 0,
    val lastCheckInDate: String = "",
    val totalTasksCompleted: Int = 0,
    val homeRuns: Int = 0,
    val unlockedBadges: Set<String> = setOf("badge-courage"),
    val claimedMilestones: Set<String> = emptySet(),
    val lastSyncTimestamp: Long = 0L
)
