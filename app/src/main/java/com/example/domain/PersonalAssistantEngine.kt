package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import com.example.data.model.AssistantMode
import com.example.data.model.ChatActionMode
import com.example.data.model.SelfBotSettings
import com.example.data.repository.SelfBotRepository
import com.example.telegram.IncomingTelegramMessage
import com.example.telegram.TelegramAuthState
import com.example.telegram.TelegramManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class PersonalAssistantEngine(
    private val context: Context,
    private val telegramManager: TelegramManager,
    private val repository: SelfBotRepository,
    private val commandProcessor: CommandProcessor
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _appInForeground = MutableStateFlow(true)
    val appInForeground: StateFlow<Boolean> = _appInForeground.asStateFlow()

    private val processedMessageIds = object : LinkedHashSet<String>(600) {}
    private val chatCooldownMap = ConcurrentHashMap<Long, Long>()

    private var started = false
    private var heartIndex = 0
    private var rnameIndex = 0
    private var lastSyncedFullName: String? = null
    private var lastSyncedBio: String? = null
    private var lastSyncedPicMinute: String? = null

    fun setAppInForeground(inForeground: Boolean) {
        _appInForeground.value = inForeground
    }

    @Synchronized
    fun start() {
        if (started) return
        started = true

        // 1. Real-time incoming & outgoing Telegram message stream
        scope.launch {
            telegramManager.incomingMessages.collect { msg ->
                if (telegramManager.authState.value != TelegramAuthState.Authenticated) return@collect
                if (!markProcessed(msg.chatId, msg.messageId)) return@collect
                handleMessage(msg)
            }
        }

        // 2. Live Profile Synchronization Loop (TimeName, Random Name, Dynamic Bio, TimePic)
        scope.launch {
            while (isActive) {
                if (telegramManager.authState.value == TelegramAuthState.Authenticated) {
                    runCatching { syncProfileIfEnabled(repository.currentSettings()) }
                }
                delay(60_000L)
            }
        }
    }

    private fun markProcessed(chatId: Long, messageId: Long): Boolean {
        val key = "$chatId:$messageId"
        synchronized(processedMessageIds) {
            if (processedMessageIds.contains(key)) return false
            if (processedMessageIds.size >= 600) {
                val first = processedMessageIds.firstOrNull()
                if (first != null) processedMessageIds.remove(first)
            }
            processedMessageIds.add(key)
            return true
        }
    }

    private suspend fun handleMessage(msg: IncomingTelegramMessage) {
        val settings = repository.currentSettings()
        val assistant = settings.assistantConfig
        val myId = telegramManager.accountInfo.value?.id ?: 0L

        // A. Outgoing self-commands typed by the user in any Telegram chat
        if (msg.isOutgoing) {
            if (!assistant.selfCommandsInTelegramEnabled) return
            val trimmed = msg.text.trim()
            if (trimmed.isEmpty()) return

            val res = commandProcessor.execute(trimmed)
            if (!res.isCommandMatch) return

            repository.logCommand(trimmed, res.output, res.isError)
            if (res.gradualMessage != null) {
                animateGradualTelegramEdit(msg.chatId, msg.messageId, res.gradualMessage)
            } else {
                telegramManager.editMessageText(msg.chatId, msg.messageId, res.output)
            }
            repository.logAssistantAction(
                chatId = msg.chatId,
                senderName = "Self Command",
                incomingText = trimmed,
                actionTaken = if (res.isError) "Error reply edited" else "Executed & edited"
            )
            return
        }

        // Ignore service messages or messages from own account
        if (msg.senderUserId == 0L || (myId != 0L && (msg.senderUserId == myId || msg.chatId == myId))) {
            return
        }

        // B. Silent User Moderation (/silent PV, /GSilent GP)
        val silentUsers = repository.getSilentUsersOnce()
        val expectedScope = if (msg.isPrivateChat) "PRIVATE" else "GROUP"
        val silentMatch = silentUsers.firstOrNull { user ->
            user.scope == expectedScope && (
                user.userIdOrName.equals(msg.senderUserId.toString(), ignoreCase = true) ||
                    user.userIdOrName.equals(msg.senderName, ignoreCase = true)
                )
        }
        if (silentMatch != null) {
            telegramManager.deleteMessage(msg.chatId, msg.messageId)
            if (msg.isPrivateChat) {
                val updated = repository.recordSilentStrike(silentMatch.userIdOrName, silentMatch.messageStrikeCount)
                if (updated.blocked) {
                    telegramManager.blockUser(msg.senderUserId)
                    repository.logAssistantAction(
                        chatId = msg.chatId,
                        senderName = msg.senderName,
                        incomingText = msg.text,
                        actionTaken = "Deleted & blocked (10/10 silent strikes)"
                    )
                } else {
                    repository.logAssistantAction(
                        chatId = msg.chatId,
                        senderName = msg.senderName,
                        incomingText = msg.text,
                        actionTaken = "Silenced (${updated.messageStrikeCount}/10 strikes)"
                    )
                }
            } else {
                repository.logAssistantAction(
                    chatId = msg.chatId,
                    senderName = msg.senderName,
                    incomingText = msg.text,
                    actionTaken = "Deleted group message (/GSilent)"
                )
            }
            return
        }

        // C. Personal Assistant (Smart Secretary + Fast Replies)
        if (!assistant.enabled || assistant.mode == AssistantMode.OFF) return
        if (assistant.mode == AssistantMode.AWAY_ONLY && _appInForeground.value) return
        if (assistant.privateChatsOnly && !msg.isPrivateChat) return

        // Keyword fast-replies (/Freplay)
        if (assistant.autoReplyKeywordsEnabled) {
            val fastReplies = repository.getFastRepliesOnce()
            val normalizedText = msg.text.trim().lowercase()
            val matchedReply = fastReplies.firstOrNull { entry ->
                normalizedText == entry.keyword.lowercase() ||
                    normalizedText.contains(entry.keyword.lowercase())
            }
            if (matchedReply != null) {
                sendHumanLikeReply(
                    chatId = msg.chatId,
                    replyToMessageId = msg.messageId,
                    text = matchedReply.replyText,
                    typingDelayMs = assistant.naturalTypingDelayMs
                )
                chatCooldownMap[msg.chatId] = System.currentTimeMillis()
                repository.logAssistantAction(
                    chatId = msg.chatId,
                    senderName = msg.senderName,
                    incomingText = msg.text,
                    actionTaken = "Keyword reply (${matchedReply.keyword})"
                )
                return
            }
        }

        // Smart Secretary auto-reply with anti-duplicate cooldown per chat
        val secretaryReply = assistant.secretaryMessage.trim()
        if (secretaryReply.isEmpty()) return

        val now = System.currentTimeMillis()
        val cooldownMillis = assistant.cooldownSeconds.coerceAtLeast(15) * 1000L
        val lastSent = chatCooldownMap[msg.chatId] ?: 0L
        if (now - lastSent < cooldownMillis) {
            return
        }

        sendHumanLikeReply(
            chatId = msg.chatId,
            replyToMessageId = msg.messageId,
            text = secretaryReply,
            typingDelayMs = assistant.naturalTypingDelayMs
        )
        chatCooldownMap[msg.chatId] = System.currentTimeMillis()
        repository.logAssistantAction(
            chatId = msg.chatId,
            senderName = msg.senderName,
            incomingText = msg.text,
            actionTaken = "Secretary auto-replied"
        )
    }

    private suspend fun sendHumanLikeReply(
        chatId: Long,
        replyToMessageId: Long,
        text: String,
        typingDelayMs: Long
    ) {
        val delayMs = typingDelayMs.coerceIn(0L, 4500L)
        if (delayMs > 0L) {
            telegramManager.sendChatAction(chatId, ChatActionMode.TYPING)
            delay(delayMs)
            telegramManager.sendChatAction(chatId, ChatActionMode.NONE)
        }
        telegramManager.sendMessage(chatId, text, replyToMessageId = replyToMessageId)
    }

    private suspend fun animateGradualTelegramEdit(chatId: Long, messageId: Long, text: String) {
        val step = (text.length / 8).coerceAtLeast(1)
        var i = step
        while (i < text.length) {
            telegramManager.editMessageText(chatId, messageId, text.take(i))
            delay(300L)
            i += step
        }
        telegramManager.editMessageText(chatId, messageId, "$text 💚")
    }

    suspend fun syncProfileNow(settings: SelfBotSettings): Result<String> {
        return syncProfileIfEnabled(settings, force = true)
    }

    private suspend fun syncProfileIfEnabled(settings: SelfBotSettings, force: Boolean = false): Result<String> {
        heartIndex++
        var updatedAnything = false

        // Name sync (TimeName / Random First Name)
        if (settings.timeNameEnabled || (settings.rnameEnabled && settings.rnameList.isNotEmpty())) {
            val current = telegramManager.accountInfo.value
            val nextFirst = if (settings.rnameEnabled && settings.rnameList.isNotEmpty()) {
                val chosen = settings.rnameList[rnameIndex.mod(settings.rnameList.size)]
                rnameIndex++
                chosen
            } else {
                current?.firstName ?: "NIG SELF"
            }
            val nextLast = if (settings.timeNameEnabled) {
                FontFormatter.renderLastName(settings, heartIndex, heartIndex)
            } else {
                current?.lastName.orEmpty()
            }
            val combined = "$nextFirst|$nextLast"
            if (force || combined != lastSyncedFullName) {
                telegramManager.updateProfileName(nextFirst, nextLast).onSuccess {
                    lastSyncedFullName = combined
                    updatedAnything = true
                }
            }
        }

        // Dynamic Bio sync
        if (settings.bioEnabled) {
            val nextBio = FontFormatter.renderBio(settings, heartIndex, heartIndex).take(70)
            if (force || nextBio != lastSyncedBio) {
                telegramManager.updateProfileBio(nextBio).onSuccess {
                    lastSyncedBio = nextBio
                    updatedAnything = true
                }
            }
        }

        // TimePic avatar sync
        if (settings.timePicEnabled) {
            val minuteKey = FontFormatter.currentRoundedTime(settings.botConfig.timezoneId)
            if (force || minuteKey != lastSyncedPicMinute) {
                val bmp = QrAndImageProcessor.renderTimePicBitmap(context, settings.timePicConfig, minuteKey)
                val file = File(context.cacheDir, "timepic_sync.png")
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                telegramManager.updateProfilePhoto(file.absolutePath).onSuccess {
                    lastSyncedPicMinute = minuteKey
                    updatedAnything = true
                }
            }
        }

        return Result.success(if (updatedAnything) "Profile synced to Telegram" else "Profile already up to date")
    }
}
