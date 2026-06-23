package com.stickergo.app.ui.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stickergo.app.data.db.FamilyMemberDao
import com.stickergo.app.data.model.FamilyMemberEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject

data class FamilyUiState(
    val members: List<FamilyMemberEntity> = emptyList(),
    val showAddDialog: Boolean = false,
    val editingMember: FamilyMemberEntity? = null,
    val showDeleteConfirm: FamilyMemberEntity? = null,
    val showImportDialog: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class FamilyViewModel @Inject constructor(
    private val familyMemberDao: FamilyMemberDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(FamilyUiState())
    val uiState: StateFlow<FamilyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            familyMemberDao.getAll().collect { members ->
                _uiState.update { it.copy(members = members) }
            }
        }
    }

    fun showAddDialog() { _uiState.update { it.copy(showAddDialog = true) } }
    fun dismissAddDialog() { _uiState.update { it.copy(showAddDialog = false) } }
    fun startEdit(member: FamilyMemberEntity) { _uiState.update { it.copy(editingMember = member) } }
    fun dismissEdit() { _uiState.update { it.copy(editingMember = null) } }
    fun confirmDelete(member: FamilyMemberEntity) { _uiState.update { it.copy(showDeleteConfirm = member) } }
    fun dismissDelete() { _uiState.update { it.copy(showDeleteConfirm = null) } }
    fun showImportDialog() { _uiState.update { it.copy(showImportDialog = true) } }
    fun dismissImportDialog() { _uiState.update { it.copy(showImportDialog = false) } }
    fun dismissMessage() { _uiState.update { it.copy(message = null) } }

    /**
     * Export all family members as JSON string for clipboard copy.
     * Version 2 format with rich profile data.
     */
    fun exportMembers(): String {
        val json = JSONObject()
        val arr = JSONArray()
        _uiState.value.members.forEach { m ->
            val obj = JSONObject()
            obj.put("name", m.name)
            obj.put("mbtiType", m.mbtiType)
            obj.put("description", m.description)
            obj.put("icon", m.icon)
            // v2 fields
            obj.put("traits", JSONArray(m.traits.split(",").filter { it.isNotBlank() }))
            obj.put("interests", JSONArray(m.interests.split(",").filter { it.isNotBlank() }))
            obj.put("familyRole", m.familyRole)
            obj.put("parentingTips", m.parentingTips)
            arr.put(obj)
        }
        json.put("version", 2)
        json.put("familyMembers", arr)
        return json.toString(2)
    }

    /**
     * Import family members from JSON string (v1 or v2).
     */
    fun importMembers(jsonStr: String) {
        viewModelScope.launch {
            try {
                val json = JSONObject(jsonStr.trim())
                val arr = json.optJSONArray("familyMembers") ?: throw IllegalArgumentException("Missing familyMembers")
                var count = 0
                var sortOrder = (_uiState.value.members.maxOfOrNull { it.sortOrder } ?: 0) + 1
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)

                    // Parse traits: can be JSONArray or comma-separated string
                    val traits = obj.optJSONArray("traits")?.let { arr2 ->
                        (0 until arr2.length()).joinToString(",") { arr2.getString(it) }
                    } ?: obj.optString("traits", "")

                    val interests = obj.optJSONArray("interests")?.let { arr2 ->
                        (0 until arr2.length()).joinToString(",") { arr2.getString(it) }
                    } ?: obj.optString("interests", "")

                    familyMemberDao.upsert(FamilyMemberEntity(
                        id = "family-${UUID.randomUUID().toString().take(8)}",
                        name = obj.getString("name"),
                        mbtiType = obj.optString("mbtiType", "ENFP"),
                        description = obj.optString("description", ""),
                        icon = obj.optString("icon", "👤"),
                        sortOrder = sortOrder++,
                        traits = traits,
                        interests = interests,
                        familyRole = obj.optString("familyRole", ""),
                        parentingTips = obj.optString("parentingTips", "")
                    ))
                    count++
                }
                _uiState.update { it.copy(showImportDialog = false, message = "✅ 导入成功！$count 位家人") }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "❌ 导入失败: ${e.message}") }
            }
        }
    }

    fun addMember(name: String, mbtiType: String, description: String, icon: String,
                  traits: String = "", interests: String = "", familyRole: String = "", parentingTips: String = "") {
        viewModelScope.launch {
            val sortOrder = (_uiState.value.members.maxOfOrNull { it.sortOrder } ?: 0) + 1
            familyMemberDao.upsert(
                FamilyMemberEntity(
                    id = "family-${UUID.randomUUID().toString().take(8)}",
                    name = name,
                    mbtiType = mbtiType,
                    description = description,
                    icon = icon,
                    sortOrder = sortOrder,
                    traits = traits,
                    interests = interests,
                    familyRole = familyRole,
                    parentingTips = parentingTips
                )
            )
            dismissAddDialog()
        }
    }

    fun updateMember(member: FamilyMemberEntity, name: String, mbtiType: String, description: String, icon: String,
                     traits: String = "", interests: String = "", familyRole: String = "", parentingTips: String = "") {
        viewModelScope.launch {
            familyMemberDao.upsert(
                member.copy(
                    name = name, mbtiType = mbtiType, description = description, icon = icon,
                    traits = traits, interests = interests, familyRole = familyRole, parentingTips = parentingTips
                )
            )
            dismissEdit()
        }
    }

    fun deleteMember() {
        val member = _uiState.value.showDeleteConfirm ?: return
        viewModelScope.launch {
            familyMemberDao.delete(member)
            dismissDelete()
        }
    }
}
