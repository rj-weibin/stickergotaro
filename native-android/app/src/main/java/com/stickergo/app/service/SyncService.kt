package com.stickergo.app.service

import android.content.Context
import com.stickergo.app.data.db.FamilyMemberDao
import com.stickergo.app.data.db.LogDao
import com.stickergo.app.data.db.RecordDao
import com.stickergo.app.data.db.TaskDao
import com.stickergo.app.data.db.WishDao
import com.stickergo.app.data.model.FamilyMemberEntity
import com.stickergo.app.data.model.LogEntity
import com.stickergo.app.data.model.RecordEntity
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.data.model.WishEntity
import com.stickergo.app.data.model.UserPrefs
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.FormBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class SyncStatus(
    val success: Boolean,
    val message: String,
    val remoteTimestamp: Long = 0L,
    val recordsCount: Int = 0,
    val photosCount: Int = 0
)

data class SyncResult(
    val success: Boolean,
    val message: String,
    val recordsSynced: Int = 0,
    val photosSynced: Int = 0
)

@Singleton
class SyncService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val recordDao: RecordDao,
    private val wishDao: WishDao,
    private val taskDao: TaskDao,
    private val logDao: LogDao,
    private val familyMemberDao: FamilyMemberDao,
    private val userPrefsStore: com.stickergo.app.data.UserPrefsStore,
    private val imageService: com.stickergo.app.service.ImageService,
    private val presetsStore: com.stickergo.app.service.BadgeTaskPresetsStore
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    // Default to local network. User can configure this.
    var serverUrl: String = "http://192.168.0.154:8765"

    suspend fun checkStatus(): SyncStatus = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$serverUrl/api/sync/status")
                .get()
                .build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext SyncStatus(false, "连接失败")
            }
            val body = response.body?.string() ?: ""
            val jsonRoot = JSONObject(body)
            if (jsonRoot.optString("status") == "ok") {
                val ts = jsonRoot.optLong("last_backup_time", 0L)
                val rec = jsonRoot.optInt("records_count", 0)
                val pho = jsonRoot.optInt("photos_count", 0)
                SyncStatus(true, "连接成功", ts, rec, pho)
            } else {
                SyncStatus(false, "服务器状态异常")
            }
        } catch (e: Exception) {
            SyncStatus(false, "连接失败: ${e.message}")
        }
    }

    suspend fun checkConnection(): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$serverUrl/api/sync/status")
                .get()
                .build()
            val response = client.newCall(request).execute()
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun syncAll(): SyncResult = withContext(Dispatchers.IO) {
        try {
            // Gather all data
            val records = recordDao.getAll().first()
            val wishes = wishDao.getAll().first()
            val tasks = taskDao.getAll().first()
            val logs = logDao.getRecent().first()
            val prefs = userPrefsStore.userPrefs.first()

            // Build JSON payload
            val payload = JSONObject().apply {
                put("records", JSONArray().apply {
                    records.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("text", r.text)
                            put("photoPath", r.photoPath ?: "")
                            put("category", r.category)
                            put("tags", r.tags)
                            put("createdAt", r.createdAt)
                            put("magnetAwarded", r.magnetAwarded)
                        })
                    }
                })
                put("wishes", JSONArray().apply {
                    wishes.forEach { w ->
                        put(JSONObject().apply {
                            put("id", w.id)
                            put("title", w.title)
                            put("description", w.description)
                            put("photoPath", w.photoPath ?: "")
                            put("costAmount", w.costAmount)
                            put("currencyType", w.currencyType)
                            put("status", w.status)
                            put("createdAt", w.createdAt)
                            put("redeemedAt", w.redeemedAt ?: 0L)
                        })
                    }
                })
                put("tasks", JSONArray().apply {
                    tasks.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("type", t.type)
                            put("title", t.title)
                            put("icon", t.icon)
                            put("magnetReward", t.magnetReward)
                            put("completed", t.completed)
                            put("completedCount", t.completedCount)
                            put("isActive", t.isActive)
                            put("monthlyProgress", t.monthlyProgress)
                            put("targetDays", t.targetDays)
                            put("bonusReward", t.bonusReward)
                            put("history", t.history)
                            put("lastCompletedDate", t.lastCompletedDate)
                            put("dailyLimit", t.dailyLimit)
                            put("badgeTag", t.badgeTag)
                            put("familyMemberId", t.familyMemberId)
                        })
                    }
                })
                put("logs", JSONArray().apply {
                    logs.forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("type", l.type)
                            put("amount", l.amount)
                            put("description", l.description)
                            put("timestamp", l.timestamp)
                            put("emotion", l.emotion ?: "")
                        })
                    }
                })
                // Family members
                val members = familyMemberDao.getAll().first()
                put("familyMembers", JSONArray().apply {
                    members.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("name", m.name)
                            put("mbtiType", m.mbtiType)
                            put("description", m.description)
                            put("icon", m.icon)
                            put("isActive", m.isActive)
                            put("sortOrder", m.sortOrder)
                            put("traits", m.traits)
                            put("interests", m.interests)
                            put("familyRole", m.familyRole)
                            put("parentingTips", m.parentingTips)
                        })
                    }
                })
                put("userPrefs", JSONObject().apply {
                    put("name", prefs.name)
                    put("avatar", prefs.avatar)
                    put("magnets", prefs.magnets)
                    put("starTokens", prefs.starTokens)
                    put("streak", prefs.streak)
                    put("lastCheckInDate", prefs.lastCheckInDate)
                    put("totalTasksCompleted", prefs.totalTasksCompleted)
                    put("homeRuns", prefs.homeRuns)
                    put("unlockedBadges", JSONArray(prefs.unlockedBadges.toList()))
                    put("claimedMilestones", JSONArray(prefs.claimedMilestones.toList()))
                })
                // Recommended task presets
                put("recommendedTasksJson", presetsStore.exportToJson())
                put("syncTimestamp", System.currentTimeMillis())
                put("version", 2) // v2 includes recommended tasks
            }

            // Send data
            val formBody = FormBody.Builder()
                .add("payload", payload.toString())
                .build()

            val request = Request.Builder()
                .url("$serverUrl/api/sync/data")
                .post(formBody)
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext SyncResult(false, "服务器返回错误: ${response.code}")
            }

            // Sync photos
            var photoCount = 0
            val allPhotoPaths = (records.mapNotNull { it.photoPath } + wishes.mapNotNull { it.photoPath })
            for (photoPath in allPhotoPaths) {
                val file = File(photoPath)
                if (file.exists()) {
                    val uploaded = uploadPhoto(file)
                    if (uploaded) photoCount++
                }
            }

            userPrefsStore.updateLastSyncTimestamp(System.currentTimeMillis())

            SyncResult(
                success = true,
                message = "上传同步成功",
                recordsSynced = records.size + wishes.size + tasks.size,
                photosSynced = photoCount
            )
        } catch (e: Exception) {
            SyncResult(false, "上传同步失败: ${e.message ?: "未知错误"}")
        }
    }

    suspend fun pullAll(): SyncResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$serverUrl/api/sync/backup")
                .get()
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext SyncResult(false, "服务器返回错误: ${response.code}")
            }

            val body = response.body?.string() ?: return@withContext SyncResult(false, "空响应")
            val jsonRoot = JSONObject(body)
            if (jsonRoot.getString("status") != "ok") {
                return@withContext SyncResult(false, "云端暂无备份数据")
            }

            val data = jsonRoot.getJSONObject("data")

            // Clean existing family members to prevent duplicates on force-restore
            familyMemberDao.deleteAll()

            // 1. Restore Records
            val recordsJson = data.optJSONArray("records")
            if (recordsJson != null) {
                for (i in 0 until recordsJson.length()) {
                    val obj = recordsJson.getJSONObject(i)
                    val oldPath = obj.optString("photoPath")
                    val newPath = if (oldPath.isNotEmpty()) {
                        val filename = File(oldPath).name
                        val localFile = imageService.getPhotoFile(filename)
                        if (!localFile.exists()) {
                            downloadPhoto(filename, localFile)
                        }
                        localFile.absolutePath
                    } else null

                    recordDao.upsert(RecordEntity(
                        id = obj.getString("id"),
                        text = obj.getString("text"),
                        photoPath = newPath,
                        category = obj.optString("category", "moment"),
                        tags = obj.optString("tags", ""),
                        createdAt = obj.getLong("createdAt"),
                        magnetAwarded = obj.optInt("magnetAwarded", 0)
                    ))
                }
            }

            // 2. Restore Wishes
            val wishesJson = data.optJSONArray("wishes")
            if (wishesJson != null) {
                for (i in 0 until wishesJson.length()) {
                    val obj = wishesJson.getJSONObject(i)
                    val oldPath = obj.optString("photoPath")
                    val newPath = if (oldPath.isNotEmpty()) {
                        val filename = File(oldPath).name
                        val localFile = imageService.getPhotoFile(filename)
                        if (!localFile.exists()) {
                            downloadPhoto(filename, localFile)
                        }
                        localFile.absolutePath
                    } else null

                    wishDao.upsert(WishEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        photoPath = newPath,
                        costAmount = obj.getInt("costAmount"),
                        currencyType = obj.optString("currencyType", "magnet"),
                        status = obj.optString("status", "active"),
                        createdAt = obj.getLong("createdAt"),
                        redeemedAt = obj.optLong("redeemedAt").takeIf { it != 0L }
                    ))
                }
            }

            // 3. Restore Tasks
            val tasksJson = data.optJSONArray("tasks")
            if (tasksJson != null) {
                for (i in 0 until tasksJson.length()) {
                    val obj = tasksJson.getJSONObject(i)
                    taskDao.upsert(TaskEntity(
                        id = obj.getString("id"),
                        type = obj.optString("type", "daily"),
                        title = obj.getString("title"),
                        icon = obj.getString("icon"),
                        magnetReward = obj.optInt("magnetReward", 1),
                        completed = obj.optBoolean("completed", false),
                        lastCompletedDate = obj.optString("lastCompletedDate", ""),
                        dailyLimit = obj.optInt("dailyLimit", 1),
                        completedCount = obj.optInt("completedCount", 0),
                        isActive = obj.optBoolean("isActive", true),
                        monthlyProgress = obj.optInt("monthlyProgress", 0),
                        targetDays = obj.optInt("targetDays", 20),
                        bonusReward = obj.optInt("bonusReward", 10),
                        history = obj.optString("history", ""),
                        badgeTag = obj.optString("badgeTag", ""),
                        familyMemberId = obj.optString("familyMemberId", "")
                    ))
                }
            }

            // 3.5. Restore Family Members
            val membersJson = data.optJSONArray("familyMembers")
            if (membersJson != null) {
                for (i in 0 until membersJson.length()) {
                    val obj = membersJson.getJSONObject(i)
                    familyMemberDao.upsert(FamilyMemberEntity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        mbtiType = obj.optString("mbtiType", ""),
                        description = obj.optString("description", ""),
                        icon = obj.optString("icon", "👤"),
                        isActive = obj.optBoolean("isActive", true),
                        sortOrder = obj.optInt("sortOrder", 0),
                        traits = obj.optString("traits", ""),
                        interests = obj.optString("interests", ""),
                        familyRole = obj.optString("familyRole", ""),
                        parentingTips = obj.optString("parentingTips", "")
                    ))
                }
            }

            // 4. Restore Logs
            val logsJson = data.optJSONArray("logs")
            if (logsJson != null) {
                for (i in 0 until logsJson.length()) {
                    val obj = logsJson.getJSONObject(i)
                    logDao.upsert(LogEntity(
                        id = obj.getString("id"),
                        type = obj.getString("type"),
                        amount = obj.getInt("amount"),
                        description = obj.getString("description"),
                        timestamp = obj.getLong("timestamp"),
                        emotion = obj.optString("emotion").takeIf { it.isNotEmpty() }
                    ))
                }
            }

            // 4.5 Restore Recommended Task Presets
            val recTasksJson = data.optJSONObject("recommendedTasksJson")
            if (recTasksJson != null) {
                presetsStore.importFromJson(recTasksJson.toString())
            } else {
                val recTasksStr = data.optString("recommendedTasksJson", "")
                if (recTasksStr.isNotBlank()) {
                    presetsStore.importFromJson(recTasksStr)
                }
            }

            // 5. Restore UserPrefs
            val prefsJson = data.optJSONObject("userPrefs")
            if (prefsJson != null) {
                val badges = mutableSetOf<String>()
                val badgesJson = prefsJson.optJSONArray("unlockedBadges")
                if (badgesJson != null) {
                    for (i in 0 until badgesJson.length()) badges.add(badgesJson.getString(i))
                }
                
                val milestones = mutableSetOf<String>()
                val milestonesJson = prefsJson.optJSONArray("claimedMilestones")
                if (milestonesJson != null) {
                    for (i in 0 until milestonesJson.length()) milestones.add(milestonesJson.getString(i))
                }

                userPrefsStore.restorePrefs(UserPrefs(
                    name = prefsJson.optString("name", "宝贝"),
                    avatar = prefsJson.optString("avatar", "👦"),
                    magnets = prefsJson.optInt("magnets", 0),
                    starTokens = prefsJson.optInt("starTokens", 0),
                    streak = prefsJson.optInt("streak", 0),
                    lastCheckInDate = prefsJson.optString("lastCheckInDate", ""),
                    totalTasksCompleted = prefsJson.optInt("totalTasksCompleted", 0),
                    homeRuns = prefsJson.optInt("homeRuns", 0),
                    unlockedBadges = badges,
                    claimedMilestones = milestones,
                    lastSyncTimestamp = System.currentTimeMillis()
                ))
            } else {
                userPrefsStore.updateLastSyncTimestamp(System.currentTimeMillis())
            }

            // Safety: if family members ended up empty after restore, re-seed defaults
            if (familyMemberDao.getCount() == 0) {
                familyMemberDao.upsertAll(com.stickergo.app.data.DefaultData.defaultFamilyMembers)
            }

            SyncResult(true, "拉取云端记录并同步照片成功", (recordsJson?.length() ?: 0) + (wishesJson?.length() ?: 0))
        } catch (e: Exception) {
            SyncResult(false, "拉取云端记录失败: ${e.message ?: "未知错误"}")
        }
    }

    private suspend fun downloadPhoto(filename: String, localFile: File) {
        try {
            val request = Request.Builder()
                .url("$serverUrl/photos/$filename")
                .get()
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                response.body?.byteStream()?.use { input ->
                    localFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
        } catch (e: Exception) {
            // Log and ignore
        }
    }

    private fun uploadPhoto(file: File): Boolean {
        return try {
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("filename", file.name)
                .addFormDataPart("file", file.name, file.asRequestBody("image/*".toMediaType()))
                .build()

            val request = Request.Builder()
                .url("$serverUrl/api/sync/photo")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }
}
