package com.stickergo.app.di

import android.content.Context
import androidx.room.Room
import com.stickergo.app.data.UserPrefsStore
import com.stickergo.app.data.db.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "stickergo.db")
            .addMigrations(
                // v1 → v2: add badgeTag, familyMemberId to tasks; create family_members table
                object : androidx.room.migration.Migration(1, 2) {
                    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE tasks ADD COLUMN badgeTag TEXT NOT NULL DEFAULT ''")
                        db.execSQL("ALTER TABLE tasks ADD COLUMN familyMemberId TEXT NOT NULL DEFAULT ''")
                        db.execSQL("CREATE TABLE IF NOT EXISTS family_members (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, mbtiType TEXT NOT NULL, description TEXT NOT NULL, icon TEXT NOT NULL, isActive INTEGER NOT NULL DEFAULT 1, sortOrder INTEGER NOT NULL DEFAULT 0)")
                    }
                },
                // v2 → v3: add rich profile columns to family_members
                object : androidx.room.migration.Migration(2, 3) {
                    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE family_members ADD COLUMN traits TEXT NOT NULL DEFAULT ''")
                        db.execSQL("ALTER TABLE family_members ADD COLUMN interests TEXT NOT NULL DEFAULT ''")
                        db.execSQL("ALTER TABLE family_members ADD COLUMN familyRole TEXT NOT NULL DEFAULT ''")
                        db.execSQL("ALTER TABLE family_members ADD COLUMN parentingTips TEXT NOT NULL DEFAULT ''")
                    }
                }
            )
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideTaskDao(db: AppDatabase): TaskDao = db.taskDao()
    @Provides fun provideRewardDao(db: AppDatabase): RewardDao = db.rewardDao()
    @Provides fun provideWishDao(db: AppDatabase): WishDao = db.wishDao()
    @Provides fun provideRecordDao(db: AppDatabase): RecordDao = db.recordDao()
    @Provides fun provideLogDao(db: AppDatabase): LogDao = db.logDao()
    @Provides fun provideFamilyMemberDao(db: AppDatabase): FamilyMemberDao = db.familyMemberDao()

    @Provides
    @Singleton
    fun provideUserPrefsStore(@ApplicationContext context: Context): UserPrefsStore =
        UserPrefsStore(context)

    @Provides
    @Singleton
    fun provideBadgeTaskPresetsStore(@ApplicationContext context: Context): com.stickergo.app.service.BadgeTaskPresetsStore =
        com.stickergo.app.service.BadgeTaskPresetsStore(context)
}
