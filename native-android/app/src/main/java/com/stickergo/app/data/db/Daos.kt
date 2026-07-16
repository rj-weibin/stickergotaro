package com.stickergo.app.data.db

import androidx.room.*
import com.stickergo.app.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY type, id")
    fun getAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE type = 'daily' AND isActive = 1")
    fun getActiveDailyTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE type = 'monthly'")
    fun getMonthlyTasks(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("UPDATE tasks SET completed = 0, completedCount = 0 WHERE type = 'daily'")
    suspend fun resetDailyTasks()

    @Query("UPDATE tasks SET completed = :completed, completedCount = :count, lastCompletedDate = :date WHERE id = :id")
    suspend fun markCompleted(id: String, completed: Boolean, count: Int, date: String)

    @Query("UPDATE tasks SET monthlyProgress = :progress, history = :history WHERE id = :id")
    suspend fun updateMonthlyProgress(id: String, progress: Int, history: String)
}

@Dao
interface RewardDao {
    @Query("SELECT * FROM rewards ORDER BY sortOrder, cost")
    fun getAll(): Flow<List<RewardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reward: RewardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rewards: List<RewardEntity>)

    @Delete
    suspend fun delete(reward: RewardEntity)
}

@Dao
interface WishDao {
    @Query("SELECT * FROM wishes ORDER BY createdAt DESC")
    fun getAll(): Flow<List<WishEntity>>

    @Query("SELECT * FROM wishes WHERE status = 'active' ORDER BY createdAt DESC")
    fun getActive(): Flow<List<WishEntity>>

    @Query("SELECT * FROM wishes WHERE status = 'redeemed' ORDER BY redeemedAt DESC")
    fun getRedeemed(): Flow<List<WishEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(wish: WishEntity)

    @Delete
    suspend fun delete(wish: WishEntity)

    @Query("UPDATE wishes SET status = 'redeemed', redeemedAt = :time WHERE id = :id")
    suspend fun markRedeemed(id: String, time: Long = System.currentTimeMillis())

    @Query("UPDATE wishes SET photoPath = :path WHERE id = :id")
    suspend fun updatePhoto(id: String, path: String?)
}

@Dao
interface RecordDao {
    @Query("SELECT * FROM records ORDER BY createdAt DESC")
    fun getAll(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE category = :category ORDER BY createdAt DESC")
    fun getByCategory(category: String): Flow<List<RecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: RecordEntity)

    @Delete
    suspend fun delete(record: RecordEntity)

    @Query("UPDATE records SET photoPath = :path WHERE id = :id")
    suspend fun updatePhoto(id: String, path: String?)

    @Query("SELECT COUNT(*) FROM records")
    suspend fun getCount(): Int

    @Query("DELETE FROM records WHERE text = :text AND id != :keepId")
    suspend fun deleteByTextExcept(text: String, keepId: String)
}

@Dao
interface LogDao {
    @Query("SELECT * FROM logs ORDER BY timestamp DESC LIMIT 200")
    fun getRecent(): Flow<List<LogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: LogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: LogEntity)

    @Delete
    suspend fun delete(log: LogEntity)
}

@Dao
interface FamilyMemberDao {
    @Query("SELECT * FROM family_members ORDER BY sortOrder, name")
    fun getAll(): Flow<List<FamilyMemberEntity>>

    @Query("SELECT * FROM family_members WHERE isActive = 1 ORDER BY sortOrder, name")
    fun getActive(): Flow<List<FamilyMemberEntity>>

    @Query("SELECT * FROM family_members WHERE id = :id")
    suspend fun getById(id: String): FamilyMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(member: FamilyMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(members: List<FamilyMemberEntity>)

    @Delete
    suspend fun delete(member: FamilyMemberEntity)

    @Query("DELETE FROM family_members")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM family_members")
    suspend fun getCount(): Int
}
