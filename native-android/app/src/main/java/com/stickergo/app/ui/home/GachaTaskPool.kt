package com.stickergo.app.ui.home

import com.stickergo.app.data.model.TaskEntity
import java.util.UUID

/**
 * 随机扭蛋机任务池 — 适合 ENFP 的快闪挑战
 * 特点：短平快，不需要特定场景条件，随时随地可完成
 */
object GachaTaskPool {

    private val pool = listOf(
        GachaTask(icon = "🧘", title = "深呼吸冥想1分钟", reward = 1),
        GachaTask(icon = "🫁", title = "深吸气慢呼气5次", reward = 1),
        GachaTask(icon = "💃", title = "跟着音乐跳30秒", reward = 2),
        GachaTask(icon = "🎭", title = "模仿3种动物的叫声", reward = 2),
        GachaTask(icon = "📝", title = "写下今天最开心的1件事", reward = 1),
        GachaTask(icon = "🤸", title = "做5个开合跳", reward = 2),
        GachaTask(icon = "🎨", title = "用彩笔涂鸦一张小画", reward = 3),
        GachaTask(icon = "🎤", title = "大声唱一首歌的副歌", reward = 2),
        GachaTask(icon = "🤗", title = "给家人一个大大的拥抱", reward = 1),
        GachaTask(icon = "🙏", title = "说出3件感恩的事", reward = 1),
        GachaTask(icon = "🧩", title = "闭眼猜身边3种声音", reward = 2),
        GachaTask(icon = "🫶", title = "对自己说一句夸奖的话", reward = 1),
        GachaTask(icon = "🕺", title = "摆一个最搞笑的pose", reward = 2),
        GachaTask(icon = "📖", title = "快速朗读一首童谣", reward = 2),
        GachaTask(icon = "👀", title = "观察窗外30秒并说出所见", reward = 2),
        GachaTask(icon = "🤲", title = "双手合十安静10秒", reward = 1),
        GachaTask(icon = "🧠", title = "快速说出5个以'小'开头的词", reward = 2),
        GachaTask(icon = "👣", title = "光脚在房间里走一圈", reward = 2),
        GachaTask(icon = "🎯", title = "用纸团投掷进垃圾桶3次", reward = 3),
        GachaTask(icon = "🌈", title = "说出看到的所有颜色", reward = 1),
        GachaTask(icon = "🦋", title = "假装自己是蝴蝶飞10秒", reward = 2),
        GachaTask(icon = "👅", title = "用舌头碰鼻尖3次", reward = 2),
        GachaTask(icon = "🎪", title = "快速讲一个冷笑话", reward = 2),
        GachaTask(icon = "✋", title = "左手画圆右手画方", reward = 3),
        GachaTask(icon = "😤", title = "鼓起腮帮子憋气10秒", reward = 1),
        GachaTask(icon = "🫧", title = "假装吹一个巨大泡泡", reward = 1),
        GachaTask(icon = "👏", title = "拍手打节奏20秒", reward = 2),
        GachaTask(icon = "🤪", title = "做3个鬼脸逗笑别人", reward = 2),
        GachaTask(icon = "🌻", title = "想象自己是向日葵慢慢转向太阳", reward = 1),
        GachaTask(icon = "🦒", title = "伸长脖子看能不能高一点", reward = 1),
    )

    /** 随机抽取一个任务 */
    fun draw(): GachaTask = pool.random()

    /** 将 GachaTask 转换为 TaskEntity 加入首页 */
    fun toTaskEntity(task: GachaTask): TaskEntity = TaskEntity(
        id = "gacha-${UUID.randomUUID().toString().take(8)}",
        type = "daily",
        title = task.title,
        icon = task.icon,
        magnetReward = task.reward,
        dailyLimit = 1
    )
}

data class GachaTask(
    val icon: String,
    val title: String,
    val reward: Int
)
