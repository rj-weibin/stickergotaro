package com.stickergo.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stickergo.app.data.DefaultData
import com.stickergo.app.data.UserPrefsStore
import com.stickergo.app.data.db.FamilyMemberDao
import com.stickergo.app.data.db.LogDao
import com.stickergo.app.data.db.TaskDao
import com.stickergo.app.data.model.FamilyMemberEntity
import com.stickergo.app.data.model.LogEntity
import com.stickergo.app.data.model.TaskEntity
import com.stickergo.app.data.model.UserPrefs
import com.stickergo.app.service.BadgeEngine
import com.stickergo.app.service.BadgeDefinition
import com.stickergo.app.service.HapticService
import com.stickergo.app.service.SoundService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

data class HomeUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val monthlyTasks: List<TaskEntity> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val familyMembers: List<FamilyMemberEntity> = emptyList(),
    val badgeDefinitions: List<BadgeDefinition> = emptyList(),
    val isHomeRun: Boolean = false,
    val showHomeRunAnimation: Boolean = false,
    val showMoodDialog: Boolean = false,
    val showTapBurst: Boolean = false,
    // 首页重构：人物归集 + 扭蛋
    val selectedTab: Int = 0,                 // 0=人物任务, 1=扭蛋
    val showGacha: Boolean = false,
    val gachaResultTask: TaskEntity? = null,
    val gachaSpinning: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val taskDao: TaskDao,
    private val logDao: LogDao,
    private val userPrefsStore: UserPrefsStore,
    private val badgeEngine: BadgeEngine,
    private val hapticService: HapticService,
    private val soundService: SoundService,
    private val familyMemberDao: FamilyMemberDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    init {
        viewModelScope.launch { ensureDefaultTasks() }
        viewModelScope.launch { resetDailyIfNeeded() }

        // Observe tasks
        viewModelScope.launch {
            taskDao.getAll().collect { tasks ->
                val daily = tasks.filter { it.type == "daily" && it.isActive }
                val monthly = tasks.filter { it.type == "monthly" }
                val isHomeRun = daily.isNotEmpty() && daily.all { it.completedCount >= it.dailyLimit }
                _uiState.update { it.copy(tasks = daily, monthlyTasks = monthly, isHomeRun = isHomeRun) }
            }
        }

        // Observe prefs
        viewModelScope.launch {
            userPrefsStore.userPrefs.collect { prefs ->
                _uiState.update { it.copy(prefs = prefs) }
            }
        }
        viewModelScope.launch {
            familyMemberDao.getAll().collect { members ->
                _uiState.update { it.copy(familyMembers = members) }
            }
        }
        _uiState.update { it.copy(badgeDefinitions = badgeEngine.definitions) }
    }

    fun completeTask(task: TaskEntity) {
        if (task.completedCount >= task.dailyLimit) return
        viewModelScope.launch {
            taskDao.markCompleted(task.id, true, task.completedCount + 1, today)
            userPrefsStore.addMagnets(task.magnetReward)
            userPrefsStore.incrementCompleted()
            hapticService.medium()
            soundService.playEarn()
            _uiState.update { it.copy(showTapBurst = true) }

            // Log
            logDao.insert(LogEntity(id = UUID.randomUUID().toString(), type = "earn", amount = task.magnetReward, description = "完成: ${task.title}"))

            // Star token logic: 10 daily tasks = 1 star? (handled by Home run below usually)
            
            // Check streak
            updateStreak()

            // Monthly progress
            if (task.type == "monthly") {
                val newHistory = if (task.history.isBlank()) today else "${task.history},$today"
                taskDao.updateMonthlyProgress(task.id, task.monthlyProgress + 1, newHistory)
                if (task.monthlyProgress + 1 >= task.targetDays) {
                    userPrefsStore.addMagnets(task.bonusReward)
                    logDao.insert(LogEntity(id = UUID.randomUUID().toString(), type = "earn", amount = task.bonusReward, description = "月度挑战完成: ${task.title}"))
                }
            }

            // Home run check
            val tasks = taskDao.getActiveDailyTasks().first()
            if (tasks.isNotEmpty() && tasks.all { it.completedCount >= it.dailyLimit }) {
                userPrefsStore.incrementHomeRuns()
                _uiState.update { it.copy(showHomeRunAnimation = true) }
                logDao.insert(LogEntity(id = UUID.randomUUID().toString(), type = "homerun", amount = 0, description = "全垒打！"))
                hapticService.success()
                soundService.playFanfare()
            }

            // Badge check
            badgeEngine.checkAndUnlock()
        }
    }

    fun undoTask(task: TaskEntity) {
        if (task.completedCount <= 0) return
        viewModelScope.launch {
            val isComplete = (task.completedCount - 1) >= task.dailyLimit
            taskDao.markCompleted(task.id, isComplete, task.completedCount - 1, today)
            userPrefsStore.spendMagnets(task.magnetReward) // Undo reward
            hapticService.light()
        }
    }

    fun dismissHomeRunAnimation() {
        _uiState.update { it.copy(showHomeRunAnimation = false) }
    }

    fun dismissTapBurst() {
        _uiState.update { it.copy(showTapBurst = false) }
    }

    fun setTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun startGacha() {
        _uiState.update { it.copy(showGacha = true, gachaSpinning = true, gachaResultTask = null) }
    }

    fun finishGacha(task: TaskEntity?) {
        _uiState.update { it.copy(gachaSpinning = false, gachaResultTask = task) }
    }

    fun dismissGacha() {
        _uiState.update { it.copy(showGacha = false, gachaResultTask = null, gachaSpinning = false) }
    }

    fun claimGachaTask(task: TaskEntity) {
        viewModelScope.launch {
            taskDao.upsert(task.copy(isActive = true))
            dismissGacha()
        }
    }

    fun getRandomTask(): TaskEntity? {
        val allTasks = _uiState.value.tasks + _uiState.value.monthlyTasks
        val incompleteTasks = allTasks.filter {
            if (it.type == "daily") it.completedCount < it.dailyLimit
            else it.monthlyProgress < it.targetDays
        }
        if (incompleteTasks.isEmpty()) return null
        return incompleteTasks.random()
    }

    fun toggleMoodDialog(show: Boolean) {
        _uiState.update { it.copy(showMoodDialog = show) }
    }

    fun convertMood(moodLabel: String) {
        viewModelScope.launch {
            userPrefsStore.addMagnets(2)
            logDao.insert(LogEntity(id = UUID.randomUUID().toString(), type = "earn", amount = 2, description = "心情转换: 处理了 ${moodLabel} 情绪"))
            soundService.playEarn()
            hapticService.success()
        }
    }

    private suspend fun updateStreak() {
        val prefs = userPrefsStore.userPrefs.first()
        val yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val newStreak = when {
            prefs.lastCheckInDate == today -> prefs.streak // already checked in
            prefs.lastCheckInDate == yesterday -> prefs.streak + 1
            else -> 1
        }
        userPrefsStore.updateStreak(newStreak, today)
    }

    private suspend fun ensureDefaultTasks() {
        val existing = taskDao.getAll().first()
        if (existing.isEmpty()) {
            taskDao.upsertAll(DefaultData.defaultTasks)
        }
    }

    private suspend fun resetDailyIfNeeded() {
        val tasks = taskDao.getAll().first()
        val needsReset = tasks.any { it.type == "daily" && it.lastCompletedDate != today && it.completedCount > 0 }
        if (needsReset) {
            taskDao.resetDailyTasks()
        }
    }
}
