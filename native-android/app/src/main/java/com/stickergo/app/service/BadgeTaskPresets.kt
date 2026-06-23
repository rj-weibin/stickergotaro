package com.stickergo.app.service

/**
 * 每枚勋章对应的推荐任务模板。
 * 点击未解锁勋章 → 展示推荐任务 → 一键添加到首页。
 */
data class RecommendedTask(
    val title: String,
    val icon: String,
    val magnetReward: Int,
    val type: String = "daily",       // "daily" | "monthly"
    val targetDays: Int = 20,         // monthly only
    val bonusReward: Int = 10,        // monthly only
    val dailyLimit: Int = 1,
    val familyMemberMbti: String = "" // 推荐的家人MBTI
)

object BadgeTaskPresets {

    // Mutable so it can be replaced via import
    private var _recommendations: Map<String, List<RecommendedTask>> = mapOf(
        "badge-courage" to listOf(
            RecommendedTask("尝试一种新食物", "🍎", 3, familyMemberMbti = "ENFP"),
            RecommendedTask("和爷爷一起拆一件旧家电", "🔧", 4, familyMemberMbti = "ISTP"),
            RecommendedTask("在人前大声讲一个故事", "🎤", 4, familyMemberMbti = "INFP"),
            RecommendedTask("主动和陌生人打招呼", "👋", 2, familyMemberMbti = "ENFP")
        ),
        "badge-wisdom" to listOf(
            RecommendedTask("和爸爸下一盘棋", "♟️", 5, familyMemberMbti = "INTJ"),
            RecommendedTask("问3个为什么并找到答案", "❓", 3, familyMemberMbti = "INTJ"),
            RecommendedTask("和奶奶一起编一个故事", "📖", 4, familyMemberMbti = "INFP"),
            RecommendedTask("研究一个东西怎么运作", "🔬", 4, familyMemberMbti = "ISTP")
        ),
        "badge-autonomy" to listOf(
            RecommendedTask("自己穿衣服", "👕", 2, familyMemberMbti = "ISFJ"),
            RecommendedTask("和爷爷一起做个木工小凳", "🪵", 5, familyMemberMbti = "ISTP"),
            RecommendedTask("自己规划周末一天", "📅", 5, familyMemberMbti = "INTJ"),
            RecommendedTask("独自完成一份手工", "✂️", 4, familyMemberMbti = "INFP")
        ),
        "badge-justice" to listOf(
            RecommendedTask("帮妈妈分配零食", "🍪", 2, familyMemberMbti = "ISFJ"),
            RecommendedTask("分享玩具给朋友", "🧸", 3, familyMemberMbti = "ENFP"),
            RecommendedTask("当一次小裁判", "⚖️", 3, familyMemberMbti = "INTJ"),
            RecommendedTask("公平地排队等候", "🚶", 2, familyMemberMbti = "ISFJ")
        ),
        "badge-vitality" to listOf(
            RecommendedTask("和妈妈一起烤饼干", "🍪", 3, familyMemberMbti = "ISFJ"),
            RecommendedTask("跟音乐跳舞", "💃", 3, familyMemberMbti = "ENFP"),
            RecommendedTask("和奶奶画画", "🎨", 3, familyMemberMbti = "INFP"),
            RecommendedTask("户外跑20分钟", "🏃", 3, familyMemberMbti = "ENFP")
        ),
        "badge-streak" to listOf(
            RecommendedTask("每天坚持刷牙", "🪥", 2, familyMemberMbti = "ISFJ", type = "monthly", targetDays = 21, bonusReward = 15),
            RecommendedTask("连续7天早睡", "🌙", 3, familyMemberMbti = "ISFJ", type = "monthly", targetDays = 7, bonusReward = 10),
            RecommendedTask("每日打卡", "✅", 1, type = "monthly", targetDays = 30, bonusReward = 20)
        ),
        "badge-monthly" to listOf(
            RecommendedTask("和爸爸每周下一盘棋", "♟️", 3, familyMemberMbti = "INTJ", type = "monthly", targetDays = 8, bonusReward = 20),
            RecommendedTask("和爷爷每周做一次手工", "🪵", 3, familyMemberMbti = "ISTP", type = "monthly", targetDays = 8, bonusReward = 20),
            RecommendedTask("和妈妈每周烤一次点心", "🧁", 3, familyMemberMbti = "ISFJ", type = "monthly", targetDays = 8, bonusReward = 15)
        ),
        "badge-dreamer" to listOf(
            RecommendedTask("设定一个心愿", "💭", 2, familyMemberMbti = "ENFP"),
            RecommendedTask("存够许愿星", "⭐", 1, type = "monthly", targetDays = 14, bonusReward = 1),
            RecommendedTask("完成心愿兑换", "🎁", 5, familyMemberMbti = "ENFP")
        ),
        "badge-recorder" to listOf(
            RecommendedTask("和奶奶一起画一幅画", "🎨", 3, familyMemberMbti = "INFP"),
            RecommendedTask("写一句话日记", "📝", 2, familyMemberMbti = "INFP"),
            RecommendedTask("拍下今天的发现", "📷", 2, familyMemberMbti = "ENFP")
        ),
        "badge-homerun" to listOf(
            RecommendedTask("完成全部5项日常任务", "💎", 5),
            RecommendedTask("坚持一整天不哭闹", "💪", 3, familyMemberMbti = "ISFJ", type = "monthly", targetDays = 7, bonusReward = 10)
        )
    )

    val recommendations: Map<String, List<RecommendedTask>> get() = _recommendations

    fun getRecommendations(badgeId: String): List<RecommendedTask> {
        return _recommendations[badgeId] ?: emptyList()
    }

    fun replaceRecommendations(newMap: Map<String, List<RecommendedTask>>) {
        _recommendations = newMap
    }
}
