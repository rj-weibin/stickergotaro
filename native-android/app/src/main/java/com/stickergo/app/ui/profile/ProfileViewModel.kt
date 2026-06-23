package com.stickergo.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stickergo.app.data.UserPrefsStore
import com.stickergo.app.data.db.FamilyMemberDao
import com.stickergo.app.data.db.LogDao
import com.stickergo.app.data.db.RewardDao
import com.stickergo.app.data.db.TaskDao
import com.stickergo.app.data.model.FamilyMemberEntity
import com.stickergo.app.data.model.LogEntity
import com.stickergo.app.data.model.RewardEntity
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.data.model.UserPrefs
import com.stickergo.app.service.BadgeDefinition
import com.stickergo.app.service.BadgeEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class AdminMode { NONE, TASKS, REWARDS, STARS }
enum class ReportMode { NONE, WEEKLY, MONTHLY }

data class ProfileUiState(
    val prefs: UserPrefs = UserPrefs(),
    val logs: List<LogEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val rewards: List<RewardEntity> = emptyList(),
    val familyMembers: List<FamilyMemberEntity> = emptyList(),
    val adminMode: AdminMode = AdminMode.NONE,
    val reportMode: ReportMode = ReportMode.NONE,
    val showMathGate: Boolean = false,
    val mathQuestion: String = "",
    val mathAnswer: Int = 0,
    val pendingAdminMode: AdminMode = AdminMode.NONE,
    val weeklyMagnetsEarned: Int = 0,
    val milestoneProgress: Float = 0f,
    val canClaimMilestone: Boolean = false,
    val remoteSyncStatus: com.stickergo.app.service.SyncStatus? = null,
    val showSyncConflictDialog: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userPrefsStore: UserPrefsStore,
    private val logDao: LogDao,
    private val taskDao: TaskDao,
    private val rewardDao: RewardDao,
    private val familyMemberDao: FamilyMemberDao,
    private val badgeEngine: BadgeEngine,
    private val syncService: com.stickergo.app.service.SyncService
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            userPrefsStore.userPrefs.collect { prefs ->
                _uiState.update { it.copy(prefs = prefs) }
            }
        }
        viewModelScope.launch {
            logDao.getRecent().collect { logs ->
                val earned = logs.filter { it.type == "earn" }.sumOf { it.amount }
                val progress = (earned % 20) / 20f
                val canClaim = earned >= 20 && !_uiState.value.prefs.claimedMilestones.contains(currentMilestoneId())
                _uiState.update { it.copy(logs = logs, weeklyMagnetsEarned = earned, milestoneProgress = progress, canClaimMilestone = canClaim) }
            }
        }
        viewModelScope.launch {
            taskDao.getAll().collect { tasks ->
                _uiState.update { it.copy(tasks = tasks) }
            }
        }
        viewModelScope.launch {
            rewardDao.getAll().collect { rewards ->
                _uiState.update { it.copy(rewards = rewards) }
            }
        }
        viewModelScope.launch {
            familyMemberDao.getAll().collect { members ->
                _uiState.update { it.copy(familyMembers = members) }
            }
        }
        checkRemoteStatus()
    }

    val badgeDefinitions: List<BadgeDefinition> get() = badgeEngine.definitions

    fun checkRemoteStatus() {
        viewModelScope.launch {
            val status = syncService.checkStatus()
            _uiState.update { it.copy(remoteSyncStatus = status) }
        }
    }

    fun requestAdminAccess(mode: AdminMode) {
        // Addition/subtraction within 10
        val isAdd = kotlin.random.Random.nextBoolean()
        val a: Int
        val b: Int
        val op: String
        if (isAdd) {
            a = kotlin.random.Random.nextInt(1, 9)
            b = kotlin.random.Random.nextInt(1, 10 - a)
            op = "+"
        } else {
            a = kotlin.random.Random.nextInt(2, 10)
            b = kotlin.random.Random.nextInt(1, a)
            op = "-"
        }
        _uiState.update {
            it.copy(
                showMathGate = true,
                mathQuestion = "$a $op $b = ?",
                mathAnswer = if (isAdd) a + b else a - b,
                pendingAdminMode = mode
            )
        }
    }

    fun verifyMathAnswer(answer: Int) {
        if (answer == _uiState.value.mathAnswer) {
            _uiState.update { it.copy(showMathGate = false, adminMode = it.pendingAdminMode) }
        }
    }

    fun dismissMathGate() {
        _uiState.update { it.copy(showMathGate = false) }
    }

    fun closeAdmin() {
        _uiState.update { it.copy(adminMode = AdminMode.NONE) }
    }

    fun openReport(mode: ReportMode) {
        _uiState.update { it.copy(reportMode = mode) }
    }

    fun closeReport() {
        _uiState.update { it.copy(reportMode = ReportMode.NONE) }
    }

    // Task CRUD
    fun addTask(title: String, icon: String, reward: Int, type: String, dailyLimit: Int, targetDays: Int, bonusReward: Int, badgeTag: String = "", familyMemberId: String = "") {
        viewModelScope.launch {
            taskDao.upsert(
                TaskEntity(
                    id = "task-${UUID.randomUUID().toString().take(8)}",
                    type = type,
                    title = title,
                    icon = icon,
                    magnetReward = reward,
                    dailyLimit = dailyLimit,
                    targetDays = targetDays,
                    bonusReward = bonusReward,
                    badgeTag = badgeTag,
                    familyMemberId = familyMemberId
                )
            )
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch { taskDao.delete(task) }
    }

    fun toggleTaskActive(task: TaskEntity) {
        viewModelScope.launch {
            taskDao.upsert(task.copy(isActive = !task.isActive))
        }
    }

    // Reward CRUD
    fun addReward(title: String, icon: String, cost: Int, description: String, currencyType: String) {
        viewModelScope.launch {
            rewardDao.upsert(
                RewardEntity(
                    id = "reward-${UUID.randomUUID().toString().take(8)}",
                    title = title,
                    icon = icon,
                    cost = cost,
                    description = description,
                    currencyType = currencyType,
                    sortOrder = (_uiState.value.rewards.maxOfOrNull { it.sortOrder } ?: 0) + 1
                )
            )
        }
    }

    fun deleteReward(reward: RewardEntity) {
        viewModelScope.launch { rewardDao.delete(reward) }
    }

    // Star tokens management
    fun adminAddMagnets(amount: Int) {
        viewModelScope.launch { userPrefsStore.addMagnets(amount) }
    }

    fun adminAddStarTokens(amount: Int) {
        viewModelScope.launch { userPrefsStore.addStarTokens(amount) }
    }

    fun claimWeeklyMilestone() {
        viewModelScope.launch {
            val id = currentMilestoneId()
            userPrefsStore.addStarTokens(1)
            userPrefsStore.claimMilestone(id)
            _uiState.update { it.copy(canClaimMilestone = false) }
        }
    }

    fun updateProfile(name: String, avatar: String) {
        viewModelScope.launch { userPrefsStore.updateProfile(name, avatar) }
    }

    private fun currentMilestoneId(): String {
        val cal = java.util.Calendar.getInstance()
        val week = cal.get(java.util.Calendar.WEEK_OF_YEAR)
        val year = cal.get(java.util.Calendar.YEAR)
        return "milestone-$year-w$week"
    }

    suspend fun syncBackup(): String {
        val result = syncService.syncAll()
        checkRemoteStatus()
        return if (result.success) {
            "✅ 导出成功！数据${result.recordsSynced}条，照片${result.photosSynced}张"
        } else {
            "❌ ${result.message}"
        }
    }

    suspend fun pullBackup(): String {
        val result = syncService.pullAll()
        checkRemoteStatus()
        return if (result.success) {
            "✅ 导入成功！已更新${result.recordsSynced}条记录"
        } else {
            "❌ ${result.message}"
        }
    }

    fun handleSyncClick() {
        val localTs = _uiState.value.prefs.lastSyncTimestamp
        val remoteTs = _uiState.value.remoteSyncStatus?.remoteTimestamp ?: 0L

        if (remoteTs > localTs) {
            // Cloud has newer
            _uiState.update { it.copy(showSyncConflictDialog = true) }
        } else {
            // Local is newer or equal, so we just push (export)
            viewModelScope.launch {
                syncBackup() // Though we can't easily return result to UI, the state update works
            }
        }
    }

    /**
     * Re-check remote status, then decide:
     * - Cloud newer → show conflict dialog, return "conflict"
     * - Can't connect → return error message
     * - Local newer → push, return result
     */
    suspend fun syncBackupWithCheck(): String {
        val status = syncService.checkStatus()
        _uiState.update { it.copy(remoteSyncStatus = status) }

        if (!status.success) {
            return "❌ 无法连接到服务器: ${status.message}"
        }

        val localTs = _uiState.value.prefs.lastSyncTimestamp
        val remoteTs = status.remoteTimestamp

        if (remoteTs > localTs && remoteTs > 0) {
            // Cloud has newer data — show conflict dialog
            _uiState.update { it.copy(showSyncConflictDialog = true) }
            return "conflict"
        }

        // Local is newer or equal — push
        return syncBackup()
    }

    fun dismissSyncConflict() {
        _uiState.update { it.copy(showSyncConflictDialog = false) }
    }
}
