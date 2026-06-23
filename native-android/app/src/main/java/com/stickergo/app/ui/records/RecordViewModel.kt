package com.stickergo.app.ui.records

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stickergo.app.data.UserPrefsStore
import com.stickergo.app.data.db.LogDao
import com.stickergo.app.data.db.RecordDao
import com.stickergo.app.data.model.LogEntity
import com.stickergo.app.data.model.RecordEntity
import com.stickergo.app.service.BadgeEngine
import com.stickergo.app.service.HapticService
import com.stickergo.app.service.ImageService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class RecordUiState(
    val records: List<RecordEntity> = emptyList(),
    val selectedCategory: String? = null,
    val showAddDialog: Boolean = false,
    val editingRecord: RecordEntity? = null,
    val showDeleteConfirm: RecordEntity? = null
)

@HiltViewModel
class RecordViewModel @Inject constructor(
    private val recordDao: RecordDao,
    private val logDao: LogDao,
    private val userPrefsStore: UserPrefsStore,
    private val imageService: ImageService,
    private val badgeEngine: BadgeEngine,
    private val hapticService: HapticService
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordUiState())
    val uiState: StateFlow<RecordUiState> = _uiState.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            combine(recordDao.getAll(), _selectedCategory) { records, category ->
                if (category != null) records.filter { it.category == category }
                else records
            }.collect { filtered ->
                _uiState.update { it.copy(records = filtered) }
            }
        }
    }

    fun setCategory(category: String?) {
        _selectedCategory.value = category
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun addRecord(text: String, category: String, tags: List<String>, photoUri: Uri?, customDate: Long? = null) {
        viewModelScope.launch {
            val photoPath = photoUri?.let { imageService.processAndSave(it) }
            val record = RecordEntity(
                id = UUID.randomUUID().toString(),
                text = text,
                photoPath = photoPath,
                category = category,
                tags = tags.joinToString(","),
                createdAt = customDate ?: System.currentTimeMillis(),
                magnetAwarded = 2
            )
            recordDao.upsert(record)
            userPrefsStore.addMagnets(2)
            hapticService.light()
            logDao.insert(LogEntity(id = UUID.randomUUID().toString(), type = "earn", amount = 2, description = "添加成长记录"))
            badgeEngine.checkAndUnlock()
        }
    }

    fun importRecord(text: String, category: String, tags: List<String>, createdAt: Long, magnetAwarded: Int) {
        viewModelScope.launch {
            val record = RecordEntity(
                id = UUID.randomUUID().toString(),
                text = text,
                category = category,
                tags = tags.joinToString(","),
                createdAt = createdAt,
                magnetAwarded = magnetAwarded
            )
            recordDao.upsert(record)
        }
    }

    fun updateRecord(record: RecordEntity, text: String, category: String, tags: List<String>, newPhotoUri: Uri?, customDate: Long? = null) {
        viewModelScope.launch {
            val photoPath = if (newPhotoUri != null) {
                record.photoPath?.let { imageService.deletePhoto(it) }
                imageService.processAndSave(newPhotoUri)
            } else record.photoPath

            val updated = record.copy(
                text = text,
                category = category,
                tags = tags.joinToString(","),
                photoPath = photoPath,
                createdAt = customDate ?: record.createdAt
            )
            recordDao.upsert(updated)
            hapticService.light()
            _uiState.update { it.copy(editingRecord = null) }
        }
    }

    fun confirmDelete(record: RecordEntity) {
        _uiState.update { it.copy(showDeleteConfirm = record) }
    }

    fun deleteRecord() {
        val record = _uiState.value.showDeleteConfirm ?: return
        viewModelScope.launch {
            record.photoPath?.let { imageService.deletePhoto(it) }
            recordDao.delete(record)
            hapticService.light()
            _uiState.update { it.copy(showDeleteConfirm = null) }
        }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(showDeleteConfirm = null) }
    }

    fun startEdit(record: RecordEntity) {
        _uiState.update { it.copy(editingRecord = record) }
    }

    fun cancelEdit() {
        _uiState.update { it.copy(editingRecord = null) }
    }

    fun toggleAddDialog(show: Boolean) {
        _uiState.update { it.copy(showAddDialog = show) }
    }

    companion object {
        val CATEGORIES = listOf(
            "growth" to "🌱 成长",
            "emotion" to "💖 情感",
            "family" to "👨‍👩‍👧 家人",
            "travel" to "✈️ 旅行",
            "achievement" to "🏅 成就",
            "moment" to "📸 瞬间",
            "wish" to "⭐ 心愿"
        )
        val SUGGESTED_TAGS = listOf("分享", "帮助", "勇敢", "坚持", "阅读", "运动", "创造", "旅行", "家人", "第一次")
    }
}
