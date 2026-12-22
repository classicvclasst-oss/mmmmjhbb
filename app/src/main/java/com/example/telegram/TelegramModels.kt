package com.example.telegram

sealed interface TelegramAuthState {
    data object Initializing : TelegramAuthState
    data class MissingApiCredentials(val reason: String) : TelegramAuthState
    data object WaitPhoneNumber : TelegramAuthState
    data class WaitCode(
        val phoneNumber: String,
        val deliveryMethod: String,
        val codeLength: Int,
        val timeoutSeconds: Int
    ) : TelegramAuthState
    data class WaitPassword(
        val passwordHint: String,
        val hasRecoveryEmail: Boolean
    ) : TelegramAuthState
    data object Authenticated : TelegramAuthState
    data object LoggingOut : TelegramAuthState
    data object Closed : TelegramAuthState
}

enum class TelegramConnectionStatus(val label: String) {
    CONNECTING("Connecting"),
    WAITING_NETWORK("Waiting for network"),
    UPDATING("Syncing"),
    READY("Connected"),
    OFFLINE("Offline")
}

data class TelegramAccountInfo(
    val id: Long = 0L,
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val phoneNumber: String = "",
    val bio: String = "",
    val isPremium: Boolean = false
) {
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Telegram User" }
}

data class IncomingTelegramMessage(
    val chatId: Long,
    val messageId: Long,
    val senderUserId: Long,
    val senderName: String,
    val text: String,
    val isOutgoing: Boolean,
    val isPrivateChat: Boolean,
    val dateEpochSec: Int
)
