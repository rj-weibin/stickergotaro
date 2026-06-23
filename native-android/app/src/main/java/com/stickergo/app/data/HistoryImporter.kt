package com.stickergo.app.data

import com.stickergo.app.data.db.RecordDao
import com.stickergo.app.data.model.RecordEntity
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryImporter @Inject constructor(
    private val recordDao: RecordDao,
    private val userPrefsStore: UserPrefsStore
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    data class HistoryEntry(val date: String, val text: String, val magnets: Int, val tags: List<String> = emptyList())

    private val historicalData = listOf(
        HistoryEntry("2026-05-02", "小满帮妈妈收拾东西", 1, listOf("帮助")),
        HistoryEntry("2026-03-25", "小满今天早上主动起床", 1, listOf("坚持")),
        HistoryEntry("2026-03-10", "小满，我祝福你像风一样自由，我们做的一切，是想帮助你找到你自己", 5),
        HistoryEntry("2026-03-08", "小满给妈妈分享了美味的奇趣蛋，妈妈特别开心，妈妈想要奖励小满1个磁贴", 1, listOf("分享")),
        HistoryEntry("2026-03-08", "小满昨天晚上睡觉前自己看完了很多很多的书，然后就自己主动睡觉了，没有需要大人去催他", 1, listOf("阅读", "坚持")),
        HistoryEntry("2026-02-22", "小满今天承诺，不玩手机，不看电视，不玩游戏，如果耍赖就打屁股打到哭，所以奖励一个磁贴", 1, listOf("坚持")),
        HistoryEntry("2026-02-20", "小满刚刚又完成了一项探险任务，他把水瓶子放到了一个红色的大手上面，充满了危险，但是还是完成了任务", 1, listOf("勇敢")),
        HistoryEntry("2026-02-20", "小满又探险了新的路线，奖励一个磁贴", 1, listOf("勇敢")),
        HistoryEntry("2026-02-20", "小满去探险了，绕了一大圈子，又跑到了家里，奖励一个磁贴", 1, listOf("勇敢")),
        HistoryEntry("2026-02-19", "小满按照约定走到了终点，奖励她一个磁贴", 1, listOf("坚持")),
        HistoryEntry("2026-02-19", "小满第二次探险没有摔跟头，非常棒，奖励两个磁贴", 2, listOf("勇敢")),
        HistoryEntry("2026-02-19", "小满探险成功，但是摔了一跤，奖励1个磁贴", 1, listOf("勇敢")),
        HistoryEntry("2026-02-18", "小满出去探险成功，奖励一个磁贴", 1, listOf("勇敢")),
        HistoryEntry("2026-02-18", "小满头被车门撞了，勇敢的很，没有哭", 1, listOf("勇敢")),
        HistoryEntry("2026-02-18", "小满帮妈妈打水了，奖励一个磁贴", 1, listOf("帮助")),
        HistoryEntry("2026-02-17", "小满主动给我分享零食，所以奖励一个磁贴", 1, listOf("分享")),
        HistoryEntry("2026-02-17", "小满看完小猫小狗主动交还手机奖励一个", 1, listOf("坚持")),
        HistoryEntry("2026-02-16", "小满看手机主动的停了来", 1, listOf("坚持")),
        HistoryEntry("2026-02-15", "魏小满吃零食的时候，主动停下来，奖励一个磁贴", 1, listOf("坚持")),
        HistoryEntry("2026-02-13", "今天小满跟妈妈一起去高铁站接爸爸了，小满还一眼就找到爸爸在哪里了，所以奖励一个磁贴", 1, listOf("家人")),
        HistoryEntry("2026-02-11", "主动帮妈妈扫地", 2, listOf("帮助"))
    )

    suspend fun importIfNeeded() {
        // Always upsert with deterministic IDs — this is safe to call repeatedly
        // and serves as the dedup gate.
        val existing = recordDao.getAll().first()
        val alreadyImported = existing.any { it.text.contains("小满帮妈妈收拾东西") && it.createdAt < 1777852800000L }

        var totalMagnets = 0
        historicalData.forEachIndexed { index, entry ->
            val timestamp = dateFormat.parse(entry.date)?.time ?: return@forEachIndexed
            // Add a small offset per entry on same day to maintain order
            val adjustedTime = timestamp + (index * 60000L)
            // Use deterministic ID based on content so same records
            // across devices share the same ID — prevents duplication on sync.
            val contentKey = "stickergo-history:${entry.text}:${entry.date}"
            val recordId = UUID.nameUUIDFromBytes(contentKey.toByteArray()).toString()

            // Preserve photoPath from any existing duplicate (old random-UUID record)
            val existingDup = existing.find { it.text == entry.text && it.id != recordId && it.createdAt < 1777852800000L }
            val preservedPhoto = existingDup?.photoPath

            val record = RecordEntity(
                id = recordId,
                text = entry.text,
                photoPath = preservedPhoto,
                category = "growth",
                tags = entry.tags.joinToString(","),
                createdAt = adjustedTime,
                magnetAwarded = entry.magnets
            )
            recordDao.upsert(record)
            // Remove any old random-UUID duplicates of the same text (keep the deterministic one)
            recordDao.deleteByTextExcept(entry.text, recordId)
            if (!alreadyImported) {
                totalMagnets += entry.magnets
            }
        }
        if (!alreadyImported) {
            // Award the magnets only on first import
            userPrefsStore.addMagnets(totalMagnets)
        }
    }
}
