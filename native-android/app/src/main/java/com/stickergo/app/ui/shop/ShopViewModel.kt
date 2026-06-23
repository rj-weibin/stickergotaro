package com.stickergo.app.ui.shop

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stickergo.app.data.DefaultData
import com.stickergo.app.data.UserPrefsStore
import com.stickergo.app.data.db.LogDao
import com.stickergo.app.data.db.RecordDao
import com.stickergo.app.data.db.RewardDao
import com.stickergo.app.data.db.WishDao
import com.stickergo.app.data.model.*
import com.stickergo.app.service.BadgeEngine
import com.stickergo.app.service.HapticService
import com.stickergo.app.service.ImageService
import com.stickergo.app.service.SoundService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import kotlin.random.Random

data class ShopUiState(
    val rewards: List<RewardEntity> = emptyList(),
    val wishes: List<WishEntity> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val showMathGate: Boolean = false,
    val mathQuestion: String = "",
    val mathAnswer: Int = 0,
    val pendingAction: (() -> Unit)? = null,
    val tab: Int = 0, // 0=wishes, 1=rewards
    val showRewardAnim: Boolean = false,
    val rewardAnimLabel: String = ""
)

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val rewardDao: RewardDao,
    private val wishDao: WishDao,
    private val logDao: LogDao,
    private val recordDao: RecordDao,
    private val userPrefsStore: UserPrefsStore,
    private val badgeEngine: BadgeEngine,
    private val hapticService: HapticService,
    private val imageService: ImageService,
    private val soundService: SoundService
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShopUiState())
    val uiState: StateFlow<ShopUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { ensureDefaultRewards() }
        viewModelScope.launch {
            rewardDao.getAll().collect { rewards ->
                _uiState.update { it.copy(rewards = rewards) }
            }
        }
        viewModelScope.launch {
            wishDao.getAll().collect { wishes ->
                _uiState.update { it.copy(wishes = wishes) }
            }
        }
        viewModelScope.launch {
            userPrefsStore.userPrefs.collect { prefs ->
                _uiState.update { it.copy(prefs = prefs) }
            }
        }
    }

    fun setTab(index: Int) { _uiState.update { it.copy(tab = index) } }

    fun redeemReward(reward: RewardEntity) {
        showMathGate {
            viewModelScope.launch {
                val success = if (reward.currencyType == "star") {
                    userPrefsStore.spendStarTokens(reward.cost)
                } else {
                    userPrefsStore.spendMagnets(reward.cost)
                }
                if (success) {
                    hapticService.medium()
                    soundService.playSpend()
                    _uiState.update { it.copy(showRewardAnim = true, rewardAnimLabel = "兑换成功！") }
                    val symbol = if (reward.currencyType == "star") "⭐" else "🧲"
                    logDao.insert(LogEntity(id = UUID.randomUUID().toString(), type = "spend", amount = reward.cost, description = "兑换: ${reward.title} (-${reward.cost}$symbol)"))
                }
            }
        }
    }

    fun redeemWish(wish: WishEntity) {
        showMathGate {
            viewModelScope.launch {
                val success = if (wish.currencyType == "star") {
                    userPrefsStore.spendStarTokens(wish.costAmount)
                } else {
                    userPrefsStore.spendMagnets(wish.costAmount)
                }
                if (success) {
                    wishDao.markRedeemed(wish.id, System.currentTimeMillis())
                    hapticService.heavy()
                    soundService.playFanfare()
                    _uiState.update { it.copy(showRewardAnim = true, rewardAnimLabel = "心愿达成！") }
                    // Auto-create timeline record
                    recordDao.upsert(
                        RecordEntity(
                            id = UUID.randomUUID().toString(),
                            text = "\uD83C\uDF89 实现心愿：${wish.title}",
                            category = "wish",                            photoPath = wish.photoPath,                            createdAt = System.currentTimeMillis()
                        )
                    )
                    logDao.insert(LogEntity(id = UUID.randomUUID().toString(), type = "wish", amount = wish.costAmount, description = "心愿达成: ${wish.title}"))
                    badgeEngine.checkAndUnlock()
                }
            }
        }
    }

    fun addWish(title: String, description: String, cost: Int, currencyType: String, photoUri: Uri?) {
        viewModelScope.launch {
            val photoPath = photoUri?.let { imageService.processAndSave(it) }
            wishDao.upsert(
                WishEntity(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    description = description,
                    photoPath = photoPath,
                    costAmount = cost,
                    currencyType = currencyType,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateWish(wish: WishEntity, title: String, description: String, cost: Int, currencyType: String, photoUri: Uri?, keepOldPhoto: Boolean = false) {
        viewModelScope.launch {
            val newPath = if (photoUri != null) imageService.processAndSave(photoUri) else if (keepOldPhoto) wish.photoPath else null
            wishDao.upsert(
                wish.copy(
                    title = title,
                    description = description,
                    costAmount = cost,
                    currencyType = currencyType,
                    photoPath = newPath
                )
            )
        }
    }

    fun deleteWish(wish: WishEntity) {
        viewModelScope.launch { wishDao.delete(wish) }
    }

    fun verifyMathAnswer(answer: Int) {
        if (answer == _uiState.value.mathAnswer) {
            _uiState.value.pendingAction?.invoke()
            _uiState.update { it.copy(showMathGate = false, pendingAction = null) }
        }
    }

    fun dismissMathGate() {
        _uiState.update { it.copy(showMathGate = false, pendingAction = null) }
    }

    fun dismissRewardAnim() {
        _uiState.update { it.copy(showRewardAnim = false) }
    }

    private fun showMathGate(action: () -> Unit) {
        // Addition/subtraction within 10, result also within 10
        val isAdd = Random.nextBoolean()
        val a: Int
        val b: Int
        val op: String
        if (isAdd) {
            a = Random.nextInt(1, 9)
            b = Random.nextInt(1, 10 - a)
            op = "+"
        } else {
            a = Random.nextInt(2, 10)
            b = Random.nextInt(1, a)
            op = "-"
        }
        _uiState.update {
            it.copy(
                showMathGate = true,
                mathQuestion = "$a $op $b = ?",
                mathAnswer = if (isAdd) a + b else a - b,
                pendingAction = action
            )
        }
    }

    private suspend fun ensureDefaultRewards() {
        val existing = rewardDao.getAll().first()
        if (existing.isEmpty()) {
            rewardDao.upsertAll(DefaultData.defaultRewards)
        }
    }
}
