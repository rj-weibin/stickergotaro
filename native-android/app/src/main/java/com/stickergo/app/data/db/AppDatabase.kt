package com.stickergo.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.stickergo.app.data.model.*

@Database(
    entities = [TaskEntity::class, RewardEntity::class, WishEntity::class, RecordEntity::class, LogEntity::class, FamilyMemberEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun rewardDao(): RewardDao
    abstract fun wishDao(): WishDao
    abstract fun recordDao(): RecordDao
    abstract fun logDao(): LogDao
    abstract fun familyMemberDao(): FamilyMemberDao
}
