package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey val name: String,
    val createdAtMillis: Long
)

@Entity(tableName = "fast_replies")
data class FastReplyEntity(
    @PrimaryKey val keyword: String,
    val replyText: String
)

@Entity(tableName = "silent_users")
data class SilentUserEntity(
    @PrimaryKey val userIdOrName: String,
    val scope: String, // "PRIVATE" (/silent) or "GROUP" (/GSilent)
    val messageStrikeCount: Int = 0,
    val blocked: Boolean = false,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "group_admins")
data class AdminUserEntity(
    @PrimaryKey val userIdOrName: String,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "command_logs")
data class CommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val command: String,
    val output: String,
    val isError: Boolean,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "assistant_logs")
data class AssistantLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val senderName: String,
    val incomingText: String,
    val actionTaken: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
