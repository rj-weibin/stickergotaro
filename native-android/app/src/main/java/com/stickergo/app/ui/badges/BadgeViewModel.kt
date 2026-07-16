package com.stickergo.app.ui.badges

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stickergo.app.data.UserPrefsStore
import com.stickergo.app.data.db.FamilyMemberDao
import com.stickergo.app.data.db.RecordDao
import com.stickergo.app.data.db.TaskDao
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.data.model.UserPrefs
import com.stickergo.app.service.BadgeDefinition
import com.stickergo.app.service.BadgeEngine
import com.stickergo.app.service.BadgeTaskPresets
import com.stickergo.app.service.BadgeTaskPresetsStore
import com.stickergo.app.service.RecommendedTask
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject

data class BadgeUiItem(
    val definition: BadgeDefinition,
    val unlocked: Boolean,
    val progress: Float
)

data class BadgePage(
    val title: String,
    val emoji: String,
    val badges: List<BadgeUiItem>,
    val unlockedCount: Int,
    val totalCount: Int
)

data class BadgeUiState(
    val badges: List<BadgeUiItem> = emptyList(),
    val pages: List<BadgePage> = emptyList(),
    val selectedBadge: BadgeUiItem? = null,
    val recommendedTasks: List<RecommendedTask> = emptyList(),
    val familyMembers: List<com.stickergo.app.data.model.FamilyMemberEntity> = emptyList(),
    val addedTaskMessage: String? = null,
    val totalUnlocked: Int = 0,
    val totalBadges: Int = 0,
    val newlyUnlockedIds: Set<String> = emptySet()
)

@HiltViewModel
class BadgeViewModel @Inject constructor(
    private val badgeEngine: BadgeEngine,
    private val userPrefsStore: UserPrefsStore,
    private val recordDao: RecordDao,
    private val taskDao: TaskDao,
    private val familyMemberDao: FamilyMemberDao,
    private val presetsStore: BadgeTaskPresetsStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(BadgeUiState())
    val uiState: StateFlow<BadgeUiState> = _uiState.asStateFlow()

    // Track which badges are newly unlocked this session
    private var previousUnlockedIds: Set<String> = emptySet()
    private var initialized = false

    init {
        // Load persisted presets on startup
        presetsStore.load()?.let { json ->
            try {
                val jsonObj = org.json.JSONObject(json)
                val badgeArray = jsonObj.optJSONArray("recommendedTasks")
                if (badgeArray != null) {
                    val newMap = mutableMapOf<String, List<RecommendedTask>>()
                    for (i in 0 until badgeArray.length()) {
                        val badgeObj = badgeArray.getJSONObject(i)
                        val badgeId = badgeObj.getString("badgeId")
                        val taskArray = badgeObj.getJSONArray("tasks")
                        val taskList = mutableListOf<RecommendedTask>()
                        for (j in 0 until taskArray.length()) {
                            val taskObj = taskArray.getJSONObject(j)
                            taskList.add(RecommendedTask(
                                title = taskObj.getString("title"),
                                icon = taskObj.optString("icon", "⭐"),
                                magnetReward = taskObj.optInt("magnetReward", 3),
                                type = taskObj.optString("type", "daily"),
                                targetDays = taskObj.optInt("targetDays", 20),
                                bonusReward = taskObj.optInt("bonusReward", 10),
                                dailyLimit = taskObj.optInt("dailyLimit", 1),
                                familyMemberMbti = taskObj.optString("familyMemberMbti", "")
                            ))
                        }
                        newMap[badgeId] = taskList
                    }
                    BadgeTaskPresets.replaceRecommendations(newMap)
                }
            } catch (_: Exception) {}
        }
        viewModelScope.launch {
            userPrefsStore.userPrefs.collect { prefs ->
                val count = recordDao.getCount()
                val items = badgeEngine.definitions.map { def ->
                    BadgeUiItem(
                        definition = def,
                        unlocked = def.id in prefs.unlockedBadges,
                        progress = badgeEngine.getProgress(def.id, prefs, count)
                    )
                }

                // Detect newly unlocked badges (only on first load)
                val currentUnlocked = prefs.unlockedBadges.toSet()
                val newlyUnlocked = if (!initialized) {
                    currentUnlocked - previousUnlockedIds
                } else {
                    currentUnlocked - previousUnlockedIds
                }
                previousUnlockedIds = currentUnlocked

                // Build pages
                val pageOrder = listOf("传说之页" to "⚡", "勇气之页" to "🛡️", "智慧之页" to "📚", "见证之页" to "📜")
                val pages = pageOrder.mapNotNull { (title, emoji) ->
                    val pageBadges = items.filter { it.definition.page == title }
                    if (pageBadges.isEmpty()) null else BadgePage(
                        title = title, emoji = emoji,
                        badges = pageBadges,
                        unlockedCount = pageBadges.count { it.unlocked },
                        totalCount = pageBadges.size
                    )
                }

                // Remove newly unlocked IDs after a delay
                _uiState.update {
                    it.copy(
                        badges = items,
                        pages = pages,
                        totalUnlocked = items.count { it.unlocked },
                        totalBadges = items.size,
                        newlyUnlockedIds = if (!initialized) newlyUnlocked else emptySet()
                    )
                }

                // Clear newly unlocked after first render
                if (!initialized) {
                    initialized = true
                    kotlinx.coroutines.delay(3500)
                    _uiState.update { it.copy(newlyUnlockedIds = emptySet()) }
                }
            }
        }
        viewModelScope.launch {
            familyMemberDao.getAll().collect { members ->
                _uiState.update { it.copy(familyMembers = members) }
            }
        }
    }

    fun selectBadge(badge: BadgeUiItem?) {
        if (badge == null) {
            _uiState.update { it.copy(selectedBadge = null, recommendedTasks = emptyList(), addedTaskMessage = null) }
            return
        }
        val allRecs = BadgeTaskPresets.getRecommendations(badge.definition.id)
        // Filter: only show recommendations whose familyMemberMbti exists in family members (or is empty)
        val availableMbtiTypes = _uiState.value.familyMembers.map { it.mbtiType }.toSet()
        val filteredRecs = allRecs.filter { rec ->
            rec.familyMemberMbti.isEmpty() || rec.familyMemberMbti in availableMbtiTypes
        }
        _uiState.update { it.copy(selectedBadge = badge, recommendedTasks = filteredRecs, addedTaskMessage = null) }
    }

    fun addRecommendedTask(rec: RecommendedTask, badgeId: String) {
        viewModelScope.launch {
            // 查找匹配的家人
            val members = familyMemberDao.getAll().first()
            val familyMember = members.find { it.mbtiType == rec.familyMemberMbti }

            taskDao.upsert(
                TaskEntity(
                    id = "task-${UUID.randomUUID().toString().take(8)}",
                    type = rec.type,
                    title = rec.title,
                    icon = rec.icon,
                    magnetReward = rec.magnetReward,
                    dailyLimit = rec.dailyLimit,
                    targetDays = rec.targetDays,
                    bonusReward = rec.bonusReward,
                    badgeTag = badgeId,
                    familyMemberId = familyMember?.id ?: ""
                )
            )
            _uiState.update { it.copy(addedTaskMessage = "✅ 已添加「${rec.title}」到首页") }
        }
    }

    /**
     * Export all recommended tasks as JSON string for clipboard.
     */
    fun exportRecommendedTasks(): String {
        return presetsStore.exportToJson()
    }

    fun importRecommendedTasks(jsonStr: String): Int {
        val count = presetsStore.importFromJson(jsonStr)
        if (count >= 0) {
            selectBadge(_uiState.value.selectedBadge)
        }
        return count
    }

    fun dismissMessage() {
        _uiState.update { it.copy(addedTaskMessage = null) }
    }
}
