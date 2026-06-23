package com.stickergo.app.data

import com.stickergo.app.data.model.FamilyMemberEntity
import com.stickergo.app.data.model.RewardEntity
import com.stickergo.app.data.model.TaskEntity

object DefaultData {

    val defaultTasks = listOf(
        TaskEntity(id = "task-morning", type = "daily", title = "早起打卡", icon = "🌅", magnetReward = 3, dailyLimit = 1),
        TaskEntity(id = "task-reading", type = "daily", title = "阅读30分钟", icon = "📚", magnetReward = 5, dailyLimit = 1),
        TaskEntity(id = "task-exercise", type = "daily", title = "运动", icon = "🏃", magnetReward = 4, dailyLimit = 1),
        TaskEntity(id = "task-tidy", type = "daily", title = "整理房间", icon = "🧹", magnetReward = 3, dailyLimit = 1),
        TaskEntity(id = "task-homework", type = "daily", title = "完成作业", icon = "✏️", magnetReward = 5, dailyLimit = 1),
        TaskEntity(id = "task-kindness", type = "daily", title = "做一件好事", icon = "💝", magnetReward = 3, dailyLimit = 1),
        TaskEntity(id = "task-creative", type = "daily", title = "创意时间", icon = "🎨", magnetReward = 4, dailyLimit = 1),
        TaskEntity(
            id = "task-monthly-reading",
            type = "monthly",
            title = "月度阅读挑战",
            icon = "📖",
            magnetReward = 3,
            targetDays = 20,
            bonusReward = 20
        ),
        TaskEntity(
            id = "task-monthly-exercise",
            type = "monthly",
            title = "月度运动挑战",
            icon = "⚽",
            magnetReward = 3,
            targetDays = 15,
            bonusReward = 15
        )
    )

    val defaultRewards = listOf(
        RewardEntity(id = "reward-game", title = "游戏时间", icon = "🎮", cost = 10, description = "30分钟游戏时间", category = "activity", type = "single", currencyType = "magnet", sortOrder = 0),
        RewardEntity(id = "reward-snack", title = "选择零食", icon = "🍪", cost = 8, description = "选一样喜欢的零食", category = "food", type = "single", currencyType = "magnet", sortOrder = 1),
        RewardEntity(id = "reward-movie", title = "看电影", icon = "🎬", cost = 15, description = "看一部喜欢的电影", category = "activity", type = "single", currencyType = "magnet", sortOrder = 2),
        RewardEntity(id = "reward-outing", title = "户外探险", icon = "🌳", cost = 20, description = "选择一次户外活动", category = "activity", type = "single", currencyType = "magnet", sortOrder = 3),
        RewardEntity(id = "reward-toy", title = "小玩具", icon = "🧸", cost = 3, description = "兑换一个小玩具", category = "item", type = "single", currencyType = "star", sortOrder = 4),
        RewardEntity(id = "reward-book", title = "新书", icon = "📕", cost = 2, description = "选一本想看的书", category = "item", type = "single", currencyType = "star", sortOrder = 5)
    )

    val defaultFamilyMembers = listOf(
        FamilyMemberEntity(
            id = "family-xiaoman",
            name = "小满",
            mbtiType = "ENFP",
            description = "活泼好动、充满想象力的竞选者，喜欢探索新鲜事物，是天生的创意小能手",
            icon = "🧒",
            sortOrder = 0,
            traits = "好奇心爆棚,情绪来得快去得也快,拒绝重复无聊的事",
            interests = "拆家电看里面,编荒诞故事,把沙发当城堡",
            familyRole = "气氛组组长，负责让家里永远安静不下来",
            parentingTips = "别试图用规则压制他，给他选择题而不是判断题"
        ),
        FamilyMemberEntity(
            id = "family-grandpa",
            name = "爷爷",
            mbtiType = "ISTP",
            description = "不善言辞，但拥有非常宝贵的动手能力，擅长组装、修理和制作",
            icon = "👴",
            sortOrder = 1,
            traits = "话少活好,工具箱比衣柜重要,故障排查直觉准",
            interests = "修三十年前的收音机,做木工小凳子,研究自行车结构",
            familyRole = "家庭技术支援，小满拆坏的东西都能默默修好",
            parentingTips = "别逼他表达情感，陪他一起动手就是最好的交流"
        ),
        FamilyMemberEntity(
            id = "family-grandma",
            name = "奶奶",
            mbtiType = "INFP",
            description = "温柔感性，富有想象力，擅长讲故事、画画和角色扮演",
            icon = "👵",
            sortOrder = 2,
            traits = "共情力MAX,记得所有人小时候的事,容易为小事感动",
            interests = "画水彩风景,给布娃娃做衣服,讲自己编的童话",
            familyRole = "情感锚点，家里谁受委屈都找她抱",
            parentingTips = "她的故事时间比任何早教课都管用"
        ),
        FamilyMemberEntity(
            id = "family-dad",
            name = "爸爸",
            mbtiType = "INTJ",
            description = "战略思维强，理性规划，擅长下棋、制定计划和策略游戏",
            icon = "👨",
            sortOrder = 3,
            traits = "长期主义信徒,讨厌低效沟通,下棋不让着孩子",
            interests = "研究投资逻辑,围棋/象棋,优化家庭出行路线",
            familyRole = "家庭CTO，负责战略规划和风险预警",
            parentingTips = "偶尔输给小满一次，比讲一百遍道理有用"
        ),
        FamilyMemberEntity(
            id = "family-mom",
            name = "妈妈",
            mbtiType = "ISFJ",
            description = "细心体贴，责任感强，擅长整理收纳、照顾植物和做点心",
            icon = "👩",
            sortOrder = 4,
            traits = "细节控,记得全家人的忌口,焦虑时喜欢打扫",
            interests = "烘焙低糖点心,整理衣柜,养多肉植物",
            familyRole = "家庭运营总监，让INTJ爸爸的战略能落地执行",
            parentingTips = "提醒她别把所有人的情绪都扛自己身上"
        )
    )
}
