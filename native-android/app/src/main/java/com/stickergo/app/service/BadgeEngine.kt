package com.stickergo.app.service

import com.stickergo.app.data.UserPrefsStore
import com.stickergo.app.data.db.RecordDao
import com.stickergo.app.data.db.TaskDao
import com.stickergo.app.data.db.WishDao
import com.stickergo.app.data.model.UserPrefs
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

data class BadgeDefinition(
    val id: String,
    val title: String,
    val icon: String,
    val color: Long,
    val philosophy: String,
    val condition: String,
    val page: String = "" // "传说之页" | "勇气之页" | "智慧之页" | "见证之页"
)

@Singleton
class BadgeEngine @Inject constructor(
    private val userPrefsStore: UserPrefsStore,
    private val taskDao: TaskDao,
    private val wishDao: WishDao,
    private val recordDao: RecordDao
) {
    val definitions = listOf(
        BadgeDefinition("badge-courage", "勇敢小狮子", "🦁", 0xFFFF6B00, "突破与超人哲学", "尝试以前不敢做的事", "勇气之页"),
        BadgeDefinition("badge-autonomy", "独立小船长", "⚓", 0xFF06B6D4, "自我主体性", "独立完成重要事情", "勇气之页"),
        BadgeDefinition("badge-justice", "公正小天平", "⚖️", 0xFF10B981, "正义与公平", "与他人公平分享", "勇气之页"),
        BadgeDefinition("badge-wisdom", "求知猫头鹰", "🦉", 0xFF4F46E5, "智慧与理性探索", "问了一个很棒的问题", "智慧之页"),
        BadgeDefinition("badge-vitality", "活力小太阳", "☀️", 0xFFF43F5E, "酒神精神", "沉浸在兴趣中", "智慧之页"),
        BadgeDefinition("badge-streak", "恒心小战士", "🔥", 0xFFF59E0B, "坚持的力量", "连续完成每日挑战7天", "智慧之页"),
        BadgeDefinition("badge-monthly", "月度小冠军", "🏆", 0xFFCA8A04, "长期主义", "达成月度打卡目标", "智慧之页"),
        BadgeDefinition("badge-dreamer", "梦想实现者", "⭐", 0xFF7C3AED, "心愿成真", "首次兑换心愿卡", "传说之页"),
        BadgeDefinition("badge-homerun", "全垒打之星", "💎", 0xFF8B5CF6, "完美主义", "完成3次全垒打", "传说之页"),
        BadgeDefinition("badge-recorder", "记录大师", "📝", 0xFF0EA5E9, "成长见证", "积累10条成长记录", "见证之页")
    )

    suspend fun checkAndUnlock(): List<String> {
        val prefs = userPrefsStore.userPrefs.first()
        val unlocked = prefs.unlockedBadges.toMutableSet()
        val newlyUnlocked = mutableListOf<String>()

        fun tryUnlock(id: String) {
            if (id !in unlocked) { unlocked.add(id); newlyUnlocked.add(id) }
        }

        // Streak >= 7
        if (prefs.streak >= 7) tryUnlock("badge-streak")
        // Monthly target
        val tasks = taskDao.getAll().first()
        if (tasks.any { it.type == "monthly" && it.monthlyProgress >= it.targetDays }) {
            tryUnlock("badge-monthly")
        }
        // First wish redeemed
        val wishes = wishDao.getAll().first()
        if (wishes.any { it.status == "redeemed" }) tryUnlock("badge-dreamer")
        // 10 records
        if (recordDao.getCount() >= 10) tryUnlock("badge-recorder")
        // 3 home runs
        if (prefs.homeRuns >= 3) tryUnlock("badge-homerun")

        // Save
        newlyUnlocked.forEach { userPrefsStore.unlockBadge(it) }
        return newlyUnlocked
    }

    fun getProgress(badgeId: String, prefs: UserPrefs, recordCount: Int): Float {
        return when (badgeId) {
            "badge-streak" -> minOf(1f, prefs.streak / 7f)
            "badge-recorder" -> minOf(1f, recordCount / 10f)
            "badge-homerun" -> minOf(1f, prefs.homeRuns / 3f)
            "badge-dreamer" -> if (prefs.unlockedBadges.contains(badgeId)) 1f else 0f
            else -> if (prefs.unlockedBadges.contains(badgeId)) 1f else 0f
        }
    }
}
