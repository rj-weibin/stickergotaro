package com.stickergo.app.service

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists recommended task presets to SharedPreferences so they survive app restarts
 * and can be synced across devices.
 */
class BadgeTaskPresetsStore(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "badge_task_presets"
        private const val KEY_JSON = "presets_json"
    }

    fun save(json: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, json)
            .apply()
    }

    fun load(): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null)
    }

    /**
     * Export current presets as JSON string (for sync).
     */
    fun exportToJson(): String {
        val json = JSONObject()
        val badgeArray = JSONArray()
        BadgeTaskPresets.recommendations.forEach { (badgeId, tasks) ->
            val badgeObj = JSONObject()
            badgeObj.put("badgeId", badgeId)
            val taskArray = JSONArray()
            tasks.forEach { rec ->
                val taskObj = JSONObject()
                taskObj.put("title", rec.title)
                taskObj.put("icon", rec.icon)
                taskObj.put("magnetReward", rec.magnetReward)
                taskObj.put("type", rec.type)
                taskObj.put("targetDays", rec.targetDays)
                taskObj.put("bonusReward", rec.bonusReward)
                taskObj.put("dailyLimit", rec.dailyLimit)
                taskObj.put("familyMemberMbti", rec.familyMemberMbti)
                taskArray.put(taskObj)
            }
            badgeObj.put("tasks", taskArray)
            badgeArray.put(badgeObj)
        }
        json.put("version", 1)
        json.put("recommendedTasks", badgeArray)
        return json.toString()
    }

    /**
     * Import presets from JSON string and persist to prefs.
     * Returns number of tasks imported, or -1 on error.
     */
    fun importFromJson(jsonStr: String): Int {
        return try {
            val json = JSONObject(jsonStr.trim())
            val badgeArray = json.optJSONArray("recommendedTasks") ?: return -1
            var count = 0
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
                    count++
                }
                newMap[badgeId] = taskList
            }
            BadgeTaskPresets.replaceRecommendations(newMap)
            save(jsonStr)
            count
        } catch (e: Exception) {
            -1
        }
    }
}
