package com.example.telegram

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.data.model.ChatActionMode
import com.example.security.SecureKeyManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.Locale

class TelegramManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var client: Client? = null
    private var lastSubmittedPhone: String = ""
    private var appStartEpochSec: Long = System.currentTimeMillis() / 1000L

    private val _authState = MutableStateFlow<TelegramAuthState>(TelegramAuthState.Initializing)
    val authState: StateFlow<TelegramAuthState> = _authState.asStateFlow()

    private val _connectionStatus = MutableStateFlow(TelegramConnectionStatus.OFFLINE)
    val connectionStatus: StateFlow<TelegramConnectionStatus> = _connectionStatus.asStateFlow()

    private val _accountInfo = MutableStateFlow<TelegramAccountInfo?>(null)
    val accountInfo: StateFlow<TelegramAccountInfo?> = _accountInfo.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<IncomingTelegramMessage>(extraBufferCapacity = 64)
    val incomingMessages: SharedFlow<IncomingTelegramMessage> = _incomingMessages.asSharedFlow()

    private fun readApiCredentials(): Pair<Int, String>? {
        val rawId = BuildConfig.TELEGRAM_API_ID.trim()
        val rawHash = BuildConfig.TELEGRAM_API_HASH.trim()
        val apiId = rawId.toIntOrNull()
        if (apiId == null || apiId <= 0 || rawHash.isBlank() || rawHash == "TELEGRAM_API_HASH_DEFAULT_VALUE") {
            return null
        }
        return apiId to rawHash
    }

    @Synchronized
    fun startIfNeeded() {
        if (client != null) return
        val creds = readApiCredentials()
        if (creds == null) {
            _authState.value = TelegramAuthState.MissingApiCredentials(
                "TELEGRAM_API_ID and TELEGRAM_API_HASH are not configured. Set your credentials from my.telegram.org in the AI Studio Secrets panel and rebuild."
            )
            _connectionStatus.value = TelegramConnectionStatus.OFFLINE
            return
        }

        appStartEpochSec = System.currentTimeMillis() / 1000L
        runCatching {
            Client.setLogMessageHandler(0) { _, _ -> }
        }
        _connectionStatus.value = TelegramConnectionStatus.CONNECTING
        client = Client.create(
            { update -> handleUpdate(update, creds.first, creds.second) },
            null,
            null
        )
    }

    private fun handleUpdate(obj: TdApi.Object, apiId: Int, apiHash: String) {
        when (obj.constructor) {
            TdApi.UpdateAuthorizationState.CONSTRUCTOR -> {
                val state = (obj as TdApi.UpdateAuthorizationState).authorizationState
                handleAuthorizationState(state, apiId, apiHash)
            }
            TdApi.UpdateConnectionState.CONSTRUCTOR -> {
                val state = (obj as TdApi.UpdateConnectionState).state
                _connectionStatus.value = when (state.constructor) {
                    TdApi.ConnectionStateReady.CONSTRUCTOR -> TelegramConnectionStatus.READY
                    TdApi.ConnectionStateConnecting.CONSTRUCTOR -> TelegramConnectionStatus.CONNECTING
                    TdApi.ConnectionStateUpdating.CONSTRUCTOR -> TelegramConnectionStatus.UPDATING
                    TdApi.ConnectionStateWaitingForNetwork.CONSTRUCTOR -> TelegramConnectionStatus.WAITING_NETWORK
                    else -> TelegramConnectionStatus.CONNECTING
                }
            }
            TdApi.UpdateNewMessage.CONSTRUCTOR -> {
                val msg = (obj as TdApi.UpdateNewMessage).message
                if (msg.date.toLong() >= appStartEpochSec - 5) {
                    processIncomingMessage(msg)
                }
            }
        }
    }

    private fun handleAuthorizationState(state: TdApi.AuthorizationState, apiId: Int, apiHash: String) {
        when (state.constructor) {
            TdApi.AuthorizationStateWaitTdlibParameters.CONSTRUCTOR -> {
                _authState.value = TelegramAuthState.Initializing
                val dbDir = File(context.filesDir, "tdlib/db").apply { mkdirs() }.absolutePath
                val filesDir = File(context.filesDir, "tdlib/files").apply { mkdirs() }.absolutePath
                val dbKey = SecureKeyManager.getOrCreateTdlibDatabaseKey(context)

                val params = TdApi.SetTdlibParameters(
                    false,
                    dbDir,
                    filesDir,
                    dbKey,
                    true,
                    true,
                    true,
                    false,
                    apiId,
                    apiHash,
                    Locale.getDefault().language.ifBlank { "en" },
                    "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                    "Android ${Build.VERSION.RELEASE}",
                    BuildConfig.VERSION_NAME
                )
                client?.send(params) { res ->
                    if (res is TdApi.Error) {
                        _authError.value = res.message
                    }
                }
            }
            TdApi.AuthorizationStateWaitPhoneNumber.CONSTRUCTOR -> {
                _authBusy.value = false
                _authState.value = TelegramAuthState.WaitPhoneNumber
            }
            TdApi.AuthorizationStateWaitCode.CONSTRUCTOR -> {
                _authBusy.value = false
                val waitCode = state as TdApi.AuthorizationStateWaitCode
                val info = waitCode.codeInfo
                val (method, length) = describeCodeType(info?.type)
                _authState.value = TelegramAuthState.WaitCode(
                    phoneNumber = info?.phoneNumber?.ifBlank { lastSubmittedPhone } ?: lastSubmittedPhone,
                    deliveryMethod = method,
                    codeLength = length,
                    timeoutSeconds = info?.timeout ?: 0
                )
            }
            TdApi.AuthorizationStateWaitPassword.CONSTRUCTOR -> {
                _authBusy.value = false
                val waitPass = state as TdApi.AuthorizationStateWaitPassword
                _authState.value = TelegramAuthState.WaitPassword(
                    passwordHint = waitPass.passwordHint.orEmpty(),
                    hasRecoveryEmail = waitPass.hasRecoveryEmailAddress
                )
            }
            TdApi.AuthorizationStateReady.CONSTRUCTOR -> {
                _authBusy.value = false
                _authError.value = null
                _authState.value = TelegramAuthState.Authenticated
                scope.launch { refreshAccountInfo() }
            }
            TdApi.AuthorizationStateLoggingOut.CONSTRUCTOR -> {
                _authBusy.value = true
                _authState.value = TelegramAuthState.LoggingOut
            }
            TdApi.AuthorizationStateClosed.CONSTRUCTOR -> {
                _authBusy.value = false
                _accountInfo.value = null
                _connectionStatus.value = TelegramConnectionStatus.OFFLINE
                client = null
                _authState.value = TelegramAuthState.Closed
                // Automatically recreate client so login screen re-appears after logout
                startIfNeeded()
            }
        }
    }

    private fun describeCodeType(type: TdApi.AuthenticationCodeType?): Pair<String, Int> {
        return when (type) {
            is TdApi.AuthenticationCodeTypeTelegramMessage -> "Telegram App" to type.length
            is TdApi.AuthenticationCodeTypeSms -> "SMS" to type.length
            is TdApi.AuthenticationCodeTypeCall -> "Phone Call" to type.length
            is TdApi.AuthenticationCodeTypeFragment -> "Fragment" to type.length
            else -> "Telegram" to 5
        }
    }

    private fun processIncomingMessage(msg: TdApi.Message) {
        val text = (msg.content as? TdApi.MessageText)?.text?.text ?: return
        val senderId = (msg.senderId as? TdApi.MessageSenderUser)?.userId ?: 0L

        scope.launch {
            val chat = sendSuspend<TdApi.Chat>(TdApi.GetChat(msg.chatId)).getOrNull()
            val isPrivate = chat?.type is TdApi.ChatTypePrivate
            val senderName = chat?.title ?: if (senderId != 0L) "User $senderId" else "Chat ${msg.chatId}"

            _incomingMessages.emit(
                IncomingTelegramMessage(
                    chatId = msg.chatId,
                    messageId = msg.id,
                    senderUserId = senderId,
                    senderName = senderName,
                    text = text,
                    isOutgoing = msg.isOutgoing,
                    isPrivateChat = isPrivate,
                    dateEpochSec = msg.date
                )
            )
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun submitPhoneNumber(phone: String) {
        val cleaned = phone.trim()
        if (cleaned.isEmpty()) {
            _authError.value = "Enter your Telegram phone number including country code (e.g. +1...)."
            return
        }
        lastSubmittedPhone = cleaned
        _authError.value = null
        _authBusy.value = true
        val settings = TdApi.PhoneNumberAuthenticationSettings(
            false, false, false, false, false, null, null
        )
        client?.send(TdApi.SetAuthenticationPhoneNumber(cleaned, settings)) { res ->
            _authBusy.value = false
            if (res is TdApi.Error) {
                _authError.value = res.message
            }
        }
    }

    fun submitVerificationCode(code: String) {
        val cleaned = code.trim()
        if (cleaned.isEmpty()) {
            _authError.value = "Enter the verification code sent by Telegram."
            return
        }
        _authError.value = null
        _authBusy.value = true
        client?.send(TdApi.CheckAuthenticationCode(cleaned)) { res ->
            _authBusy.value = false
            if (res is TdApi.Error) {
                _authError.value = res.message
            }
        }
    }

    fun resendCode() {
        _authError.value = null
        _authBusy.value = true
        client?.send(TdApi.ResendAuthenticationCode()) { res ->
            _authBusy.value = false
            if (res is TdApi.Error) {
                _authError.value = res.message
            }
        }
    }

    fun submitPassword(password: String) {
        if (password.isEmpty()) {
            _authError.value = "Enter your two-step verification password."
            return
        }
        _authError.value = null
        _authBusy.value = true
        client?.send(TdApi.CheckAuthenticationPassword(password)) { res ->
            _authBusy.value = false
            if (res is TdApi.Error) {
                _authError.value = res.message
            }
        }
    }

    fun logout() {
        _authError.value = null
        _authBusy.value = true
        client?.send(TdApi.LogOut()) { res ->
            if (res is TdApi.Error) {
                _authBusy.value = false
                _authError.value = res.message
            }
        }
    }

    suspend fun refreshAccountInfo(): Result<TelegramAccountInfo> {
        val userRes = sendSuspend<TdApi.User>(TdApi.GetMe())
        return userRes.mapCatching { user ->
            val fullInfo = sendSuspend<TdApi.UserFullInfo>(TdApi.GetUserFullInfo(user.id)).getOrNull()
            val username = user.usernames?.editableUsername
                ?: user.usernames?.activeUsernames?.firstOrNull().orEmpty()
            val info = TelegramAccountInfo(
                id = user.id,
                firstName = user.firstName.orEmpty(),
                lastName = user.lastName.orEmpty(),
                username = username,
                phoneNumber = user.phoneNumber.orEmpty(),
                bio = fullInfo?.bio?.text.orEmpty(),
                isPremium = user.isPremium
            )
            _accountInfo.value = info
            info
        }
    }

    suspend fun setOnlineStatus(online: Boolean) {
        sendSuspend<TdApi.Ok>(TdApi.SetOption("online", TdApi.OptionValueBoolean(online)))
    }

    suspend fun updateProfileName(firstName: String?, lastName: String?): Result<Unit> {
        val current = _accountInfo.value ?: refreshAccountInfo().getOrNull()
        val fName = firstName ?: current?.firstName.orEmpty()
        val lName = lastName ?: current?.lastName.orEmpty()
        return sendSuspend<TdApi.Ok>(TdApi.SetName(fName, lName)).map {
            refreshAccountInfo()
        }
    }

    suspend fun updateProfileBio(bio: String): Result<Unit> {
        return sendSuspend<TdApi.Ok>(TdApi.SetBio(bio)).map {
            refreshAccountInfo()
        }
    }

    suspend fun updateProfilePhoto(localFilePath: String): Result<Unit> {
        val photo = TdApi.InputChatPhotoStatic(TdApi.InputFileLocal(localFilePath))
        return sendSuspend<TdApi.Ok>(TdApi.SetProfilePhoto(photo, false)).map { }
    }

    suspend fun sendMessage(chatId: Long, text: String, replyToMessageId: Long = 0L): Result<TdApi.Message> {
        val formatted = TdApi.FormattedText(text, null)
        val content = TdApi.InputMessageText(formatted, null, true)
        val replyTo = if (replyToMessageId != 0L) {
            TdApi.InputMessageReplyToMessage(replyToMessageId, null, 0, "")
        } else {
            null
        }
        return sendSuspend(TdApi.SendMessage(chatId, null, replyTo, null, null, content))
    }

    suspend fun editMessageText(chatId: Long, messageId: Long, text: String): Result<TdApi.Message> {
        val content = TdApi.InputMessageText(TdApi.FormattedText(text, null), null, true)
        return sendSuspend(TdApi.EditMessageText(chatId, messageId, null, content))
    }

    suspend fun deleteMessage(chatId: Long, messageId: Long): Result<Unit> {
        return sendSuspend<TdApi.Ok>(TdApi.DeleteMessages(chatId, longArrayOf(messageId), true)).map { }
    }

    suspend fun blockUser(userId: Long): Result<Unit> {
        return sendSuspend<TdApi.Ok>(
            TdApi.SetMessageSenderBlockList(TdApi.MessageSenderUser(userId), TdApi.BlockListMain())
        ).map { }
    }

    suspend fun sendChatAction(chatId: Long, mode: ChatActionMode) {
        val action: TdApi.ChatAction = when (mode) {
            ChatActionMode.TYPING -> TdApi.ChatActionTyping()
            ChatActionMode.STICKER -> TdApi.ChatActionChoosingSticker()
            ChatActionMode.GAME -> TdApi.ChatActionStartPlayingGame()
            ChatActionMode.NONE -> TdApi.ChatActionCancel()
        }
        sendSuspend<TdApi.Ok>(TdApi.SendChatAction(chatId, null, "", action))
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : TdApi.Object> sendSuspend(function: TdApi.Function<T>): Result<T> {
        val activeClient = client ?: return Result.failure(IllegalStateException("Telegram client not initialized"))
        val deferred = CompletableDeferred<Result<T>>()
        activeClient.send(function) { res ->
            if (res is TdApi.Error) {
                deferred.complete(Result.failure(IllegalStateException("${res.code}: ${res.message}")))
            } else {
                runCatching { res as T }.fold(
                    onSuccess = { deferred.complete(Result.success(it)) },
                    onFailure = { deferred.complete(Result.failure(it)) }
                )
            }
        }
        return deferred.await()
    }
}
