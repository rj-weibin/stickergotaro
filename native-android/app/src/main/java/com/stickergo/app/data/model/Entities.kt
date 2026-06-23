package com.stickergo.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val type: String = "daily", // "daily" | "monthly"
    val title: String,
    val icon: String,
    val magnetReward: Int = 1,
    val completed: Boolean = false,
    val lastCompletedDate: String = "",
    val dailyLimit: Int = 1,
    val completedCount: Int = 0,
    val isActive: Boolean = true,
    // Monthly
    val monthlyProgress: Int = 0,
    val targetDays: Int = 20,
    val bonusReward: Int = 10,
    val history: String = "", // comma-separated dates
    // Badge & Family association
    val badgeTag: String = "",        // 关联的勋章ID，如 "badge-courage"
    val familyMemberId: String = ""   // 关联的家人角色ID，空=不限
)

@Entity(tableName = "rewards")
data class RewardEntity(
    @PrimaryKey val id: String,
    val title: String,
    val icon: String,
    val cost: Int,
    val description: String,
    val category: String = "mini", // mini|small|bonus|dream|experience
    val type: String = "goods", // goods|experience
    val currencyType: String = "magnet", // magnet|starToken
    val dailyLimit: Int = 1,
    val redeemedCount: Int = 0,
    val sortOrder: Int = 0
)

@Entity(tableName = "wishes")
data class WishEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val photoPath: String? = null,
    val costAmount: Int,
    val currencyType: String = "magnet", // magnet|starToken
    val status: String = "active", // active|redeemed
    val createdAt: Long = System.currentTimeMillis(),
    val redeemedAt: Long? = null
)

@Entity(tableName = "records")
data class RecordEntity(
    @PrimaryKey val id: String,
    val text: String,
    val photoPath: String? = null,
    val category: String = "moment", // growth|emotion|family|travel|achievement|moment|wish
    val tags: String = "", // comma-separated
    val createdAt: Long = System.currentTimeMillis(),
    val magnetAwarded: Int = 0
)

@Entity(tableName = "logs")
data class LogEntity(
    @PrimaryKey val id: String,
    val type: String, // earn|spend|bonus|mood|penalty|magnet-moment
    val amount: Int,
    val description: String,
    val timestamp: Long = System.currentTimeMillis(),
    val emotion: String? = null // happy|normal|sad
)

@Entity(tableName = "family_members")
data class FamilyMemberEntity(
    @PrimaryKey val id: String,
    val name: String,           // 称呼：爷爷、奶奶、爸爸、妈妈、小满
    val mbtiType: String,       // MBTI类型：ISTP、INFP、INTJ、ISFJ、ENFP
    val description: String,    // 人物描述
    val icon: String,           // emoji头像
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    // Rich profile (v2)
    val traits: String = "",         // 特质，逗号分隔
    val interests: String = "",      // 兴趣，逗号分隔
    val familyRole: String = "",     // 家庭角色
    val parentingTips: String = ""   // 育儿建议
)
