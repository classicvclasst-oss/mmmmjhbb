package com.example.data.model

import kotlinx.serialization.Serializable

enum class FontMode(val storageKey: String, val displayName: String) {
    DEFAULT("Default", "Default"),
    BOLD("Bold", "Bold"),
    MONO("Mono", "Mono"),
    MINI("Mini", "Mini"),
    RND("rnd", "Random");

    companion object {
        fun fromKey(key: String): FontMode =
            entries.firstOrNull { it.storageKey.equals(key.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

enum class ChatActionMode(val label: String) {
    NONE("Off"),
    TYPING("Typing"),
    STICKER("Sticker"),
    GAME("Gaming")
}

@Serializable
data class TimePicConfig(
    val cordX: Int = 80,
    val cordY: Int = 230,
    val size: Int = 50,
    val color: String = "white",
    val customImageUri: String? = null
)

@Serializable
data class BotConfig(
    val adminUserId: String = "",
    val apiId: String = "",
    val apiHash: String = "",
    val helperUsername: String = "",
    val botToken: String = "",
    val footballApiToken: String = "",
    val timezoneId: String = "Asia/Tehran"
)

enum class AssistantMode(val label: String, val subtitle: String) {
    OFF("Paused", "Assistant will not auto-reply"),
    AWAY_ONLY("When Away", "Auto-replies when app is in background or you are offline"),
    ALWAYS_ON("Always Active", "Handles incoming private chats continuously")
}

data class AssistantConfig(
    val enabled: Boolean = false,
    val mode: AssistantMode = AssistantMode.ALWAYS_ON,
    val secretaryMessage: String = "Hi! I'm currently unavailable. I've received your message and will get back to you as soon as possible.",
    val naturalTypingDelayMs: Long = 1400L,
    val cooldownSeconds: Int = 300,
    val privateChatsOnly: Boolean = true,
    val autoReplyKeywordsEnabled: Boolean = true,
    val selfCommandsInTelegramEnabled: Boolean = true,
    val keepBackgroundServiceAlive: Boolean = true
)

data class SelfBotSettings(
    val timeNameEnabled: Boolean = false,
    val timePicEnabled: Boolean = false,
    val bioEnabled: Boolean = false,
    val heartEnabled: Boolean = false,
    val rnameEnabled: Boolean = false,
    val nameTemplate: String = "time",
    val bioTemplate: String = "time",
    val fontMode: FontMode = FontMode.DEFAULT,
    val creatorTag: String = "@DevSeyed",
    val rnameList: List<String> = emptyList(),
    val timePicConfig: TimePicConfig = TimePicConfig(),
    val chatActionMode: ChatActionMode = ChatActionMode.NONE,
    val botConfig: BotConfig = BotConfig(),
    val assistantConfig: AssistantConfig = AssistantConfig()
)

data class WeatherResult(
    val city: String,
    val condition: String,
    val temperature: String,
    val feelsLike: String,
    val humidity: String,
    val windSpeed: String
)

data class CryptoPrice(
    val name: String,
    val symbol: String,
    val id: String,
    val usdPrice: Double
)

data class IpInfoResult(
    val ip: String,
    val city: String,
    val region: String,
    val country: String,
    val org: String,
    val timezone: String,
    val loc: String
)

data class GitRepoResult(
    val owner: String,
    val ownerUrl: String,
    val repoName: String,
    val description: String,
    val stars: Int,
    val forks: Int,
    val language: String,
    val defaultBranch: String,
    val cloneUrl: String,
    val zipDownloadUrl: String,
    val htmlUrl: String
)

data class FootballStanding(
    val position: Int,
    val teamName: String,
    val playedGames: Int,
    val points: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int
)

data class FootballLeagueResult(
    val leagueName: String,
    val season: String,
    val standings: List<FootballStanding>
)

data class DomainEntry(
    val domain: String,
    val status: String
)

data class WhoisResult(
    val domain: String,
    val registrar: String,
    val status: String,
    val creationDate: String,
    val expirationDate: String,
    val nameServers: List<String>
)

data class WorldTimeResult(
    val city: String,
    val timezoneId: String,
    val formattedTime: String,
    val displayLocation: String
)

data class WikiResult(
    val title: String,
    val summary: String,
    val pageUrl: String
)

data class TvChannel(
    val name: String,
    val url: String
)

data class CommandDoc(
    val command: String,
    val syntax: String,
    val descriptionFa: String,
    val descriptionEn: String,
    val sampleCommand: String
)

data class HelperPage(
    val pageNumber: Int,
    val romanNumeral: String,
    val title: String,
    val commands: List<CommandDoc>
)

data class ConsoleEntry(
    val id: Long = System.nanoTime(),
    val command: String,
    val output: String,
    val isError: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
