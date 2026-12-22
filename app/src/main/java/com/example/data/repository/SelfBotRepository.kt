package com.example.data.repository

import com.example.data.local.AdminUserDao
import com.example.data.local.AdminUserEntity
import com.example.data.local.AssistantLogDao
import com.example.data.local.AssistantLogEntity
import com.example.data.local.CommandLogDao
import com.example.data.local.CommandLogEntity
import com.example.data.local.FastReplyDao
import com.example.data.local.FastReplyEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SilentUserDao
import com.example.data.local.SilentUserEntity
import com.example.data.local.TimerDao
import com.example.data.local.TimerEntity
import com.example.data.model.AssistantConfig
import com.example.data.model.BotConfig
import com.example.data.model.ChatActionMode
import com.example.data.model.FontMode
import com.example.data.model.SelfBotSettings
import com.example.data.model.TimePicConfig
import com.example.data.remote.SelfBotNetworkService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class SelfBotRepository(
    private val settingsStore: SettingsDataStore,
    private val timerDao: TimerDao,
    private val fastReplyDao: FastReplyDao,
    private val silentUserDao: SilentUserDao,
    private val adminUserDao: AdminUserDao,
    private val commandLogDao: CommandLogDao,
    private val assistantLogDao: AssistantLogDao,
    val network: SelfBotNetworkService
) {
    val settingsFlow: Flow<SelfBotSettings> = settingsStore.settingsFlow
    val timersFlow: Flow<List<TimerEntity>> = timerDao.observeAll()
    val fastRepliesFlow: Flow<List<FastReplyEntity>> = fastReplyDao.observeAll()
    val silentUsersFlow: Flow<List<SilentUserEntity>> = silentUserDao.observeAll()
    val adminUsersFlow: Flow<List<AdminUserEntity>> = adminUserDao.observeAll()
    val commandLogsFlow: Flow<List<CommandLogEntity>> = commandLogDao.observeRecent()
    val assistantLogsFlow: Flow<List<AssistantLogEntity>> = assistantLogDao.observeRecent()

    suspend fun currentSettings(): SelfBotSettings = settingsStore.settingsFlow.first()

    suspend fun setTimeNameEnabled(enabled: Boolean) = settingsStore.setTimeNameEnabled(enabled)
    suspend fun setTimePicEnabled(enabled: Boolean) = settingsStore.setTimePicEnabled(enabled)
    suspend fun setBioEnabled(enabled: Boolean) = settingsStore.setBioEnabled(enabled)
    suspend fun setHeartEnabled(enabled: Boolean) = settingsStore.setHeartEnabled(enabled)
    suspend fun setRnameEnabled(enabled: Boolean) = settingsStore.setRnameEnabled(enabled)
    suspend fun setNameTemplate(template: String) = settingsStore.setNameTemplate(template)
    suspend fun setBioTemplate(template: String) = settingsStore.setBioTemplate(template)
    suspend fun setFontMode(mode: FontMode) = settingsStore.setFontMode(mode)
    suspend fun setRnameList(names: List<String>) = settingsStore.setRnameList(names)
    suspend fun setTimePicConfig(config: TimePicConfig) = settingsStore.setTimePicConfig(config)
    suspend fun setChatActionMode(mode: ChatActionMode) = settingsStore.setChatActionMode(mode)
    suspend fun setBotConfig(config: BotConfig) = settingsStore.setBotConfig(config)
    suspend fun setAssistantConfig(config: AssistantConfig) = settingsStore.setAssistantConfig(config)
    suspend fun clearBotSession() = settingsStore.clearBotSession()

    suspend fun createTimer(name: String) {
        timerDao.upsert(TimerEntity(name = name.trim(), createdAtMillis = System.currentTimeMillis()))
    }

    suspend fun deleteTimer(name: String): Boolean = timerDao.deleteByName(name.trim()) > 0
    suspend fun cleanTimers() = timerDao.clearAll()
    suspend fun getTimersOnce(): List<TimerEntity> = timerDao.getAllOnce()

    suspend fun addFastReply(keyword: String, reply: String) {
        fastReplyDao.upsert(FastReplyEntity(keyword = keyword.trim().lowercase(), replyText = reply.trim()))
    }

    suspend fun removeFastReply(keyword: String): Boolean =
        fastReplyDao.deleteByKeyword(keyword.trim().lowercase()) > 0

    suspend fun getFastRepliesOnce(): List<FastReplyEntity> = fastReplyDao.getAllOnce()
    suspend fun findFastReply(keyword: String): FastReplyEntity? =
        fastReplyDao.findByKeyword(keyword.trim().lowercase())

    suspend fun getSilentUsersOnce(): List<SilentUserEntity> = silentUsersFlow.first()

    suspend fun addSilentUser(userIdOrName: String, scope: String) {
        silentUserDao.upsert(SilentUserEntity(userIdOrName = userIdOrName.trim(), scope = scope))
    }

    suspend fun removeSilentUser(userIdOrName: String, scope: String): Boolean =
        silentUserDao.delete(userIdOrName.trim(), scope) > 0

    suspend fun recordSilentStrike(userIdOrName: String, currentStrikes: Int): SilentUserEntity {
        val next = currentStrikes + 1
        val updated = SilentUserEntity(
            userIdOrName = userIdOrName,
            scope = "PRIVATE",
            messageStrikeCount = next,
            blocked = next >= 10
        )
        silentUserDao.upsert(updated)
        return updated
    }

    suspend fun promoteAdmin(userIdOrName: String) {
        adminUserDao.upsert(AdminUserEntity(userIdOrName = userIdOrName.trim()))
    }

    suspend fun demoteAdmin(userIdOrName: String): Boolean =
        adminUserDao.delete(userIdOrName.trim()) > 0

    suspend fun logCommand(command: String, output: String, isError: Boolean) {
        commandLogDao.insert(CommandLogEntity(command = command, output = output, isError = isError))
    }

    suspend fun clearCommandLogs() = commandLogDao.clearAll()

    suspend fun logAssistantAction(
        chatId: Long,
        senderName: String,
        incomingText: String,
        actionTaken: String
    ) {
        assistantLogDao.insert(
            AssistantLogEntity(
                chatId = chatId,
                senderName = senderName,
                incomingText = incomingText.take(160),
                actionTaken = actionTaken
            )
        )
    }

    suspend fun clearAssistantLogs() = assistantLogDao.clearAll()
}
