package com.stickergo.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.stickergo.app.data.model.UserPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

@Singleton
class UserPrefsStore @Inject constructor(private val context: Context) {

    private object Keys {
        val NAME = stringPreferencesKey("name")
        val AVATAR = stringPreferencesKey("avatar")
        val MAGNETS = intPreferencesKey("magnets")
        val STAR_TOKENS = intPreferencesKey("star_tokens")
        val STREAK = intPreferencesKey("streak")
        val LAST_CHECK_IN = stringPreferencesKey("last_check_in")
        val TOTAL_COMPLETED = intPreferencesKey("total_completed")
        val HOME_RUNS = intPreferencesKey("home_runs")
        val UNLOCKED_BADGES = stringSetPreferencesKey("unlocked_badges")
        val CLAIMED_MILESTONES = stringSetPreferencesKey("claimed_milestones")
        val LAST_SYNC_TS = longPreferencesKey("last_sync_timestamp")
    }

    val userPrefs: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            name = prefs[Keys.NAME] ?: "宝贝",
            avatar = prefs[Keys.AVATAR] ?: "👦",
            magnets = prefs[Keys.MAGNETS] ?: 0,
            starTokens = prefs[Keys.STAR_TOKENS] ?: 0,
            streak = prefs[Keys.STREAK] ?: 0,
            lastCheckInDate = prefs[Keys.LAST_CHECK_IN] ?: "",
            totalTasksCompleted = prefs[Keys.TOTAL_COMPLETED] ?: 0,
            homeRuns = prefs[Keys.HOME_RUNS] ?: 0,
            unlockedBadges = prefs[Keys.UNLOCKED_BADGES] ?: setOf("badge-courage"),
            claimedMilestones = prefs[Keys.CLAIMED_MILESTONES] ?: emptySet(),
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TS] ?: 0L
        )
    }

    suspend fun addMagnets(amount: Int) {
        context.dataStore.edit { it[Keys.MAGNETS] = (it[Keys.MAGNETS] ?: 0) + amount }
    }

    suspend fun spendMagnets(amount: Int): Boolean {
        var success = false
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.MAGNETS] ?: 0
            if (current >= amount) {
                prefs[Keys.MAGNETS] = current - amount
                success = true
            }
        }
        return success
    }

    suspend fun addStarTokens(amount: Int) {
        context.dataStore.edit { it[Keys.STAR_TOKENS] = (it[Keys.STAR_TOKENS] ?: 0) + amount }
    }

    suspend fun spendStarTokens(amount: Int): Boolean {
        var success = false
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.STAR_TOKENS] ?: 0
            if (current >= amount) {
                prefs[Keys.STAR_TOKENS] = current - amount
                success = true
            }
        }
        return success
    }

    suspend fun updateStreak(streak: Int, date: String) {
        context.dataStore.edit {
            it[Keys.STREAK] = streak
            it[Keys.LAST_CHECK_IN] = date
        }
    }

    suspend fun incrementCompleted() {
        context.dataStore.edit { it[Keys.TOTAL_COMPLETED] = (it[Keys.TOTAL_COMPLETED] ?: 0) + 1 }
    }

    suspend fun incrementHomeRuns() {
        context.dataStore.edit { it[Keys.HOME_RUNS] = (it[Keys.HOME_RUNS] ?: 0) + 1 }
    }

    suspend fun unlockBadge(badgeId: String) {
        context.dataStore.edit {
            val current = it[Keys.UNLOCKED_BADGES] ?: emptySet()
            it[Keys.UNLOCKED_BADGES] = current + badgeId
        }
    }

    suspend fun claimMilestone(milestoneId: String) {
        context.dataStore.edit {
            val current = it[Keys.CLAIMED_MILESTONES] ?: emptySet()
            it[Keys.CLAIMED_MILESTONES] = current + milestoneId
        }
    }

    suspend fun updateProfile(name: String, avatar: String) {
        context.dataStore.edit {
            it[Keys.NAME] = name
            it[Keys.AVATAR] = avatar
        }
    }

    suspend fun restorePrefs(prefs: com.stickergo.app.data.model.UserPrefs) {
        context.dataStore.edit {
            it[Keys.NAME] = prefs.name
            it[Keys.AVATAR] = prefs.avatar
            it[Keys.MAGNETS] = prefs.magnets
            it[Keys.STAR_TOKENS] = prefs.starTokens
            it[Keys.STREAK] = prefs.streak
            it[Keys.LAST_CHECK_IN] = prefs.lastCheckInDate
            it[Keys.TOTAL_COMPLETED] = prefs.totalTasksCompleted
            it[Keys.HOME_RUNS] = prefs.homeRuns
            it[Keys.UNLOCKED_BADGES] = prefs.unlockedBadges
            it[Keys.CLAIMED_MILESTONES] = prefs.claimedMilestones
            it[Keys.LAST_SYNC_TS] = prefs.lastSyncTimestamp
        }
    }

    suspend fun updateLastSyncTimestamp(ts: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_TS] = ts }
    }
}
