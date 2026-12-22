package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AssistantConfig
import com.example.data.model.AssistantMode
import com.example.data.model.BotConfig
import com.example.data.model.ChatActionMode
import com.example.data.model.FontMode
import com.example.data.model.SelfBotSettings
import com.example.data.model.TimePicConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nigself_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val TIME_NAME_ENABLED = booleanPreferencesKey("time_name_enabled")
        val TIME_PIC_ENABLED = booleanPreferencesKey("time_pic_enabled")
        val BIO_ENABLED = booleanPreferencesKey("bio_enabled")
        val HEART_ENABLED = booleanPreferencesKey("heart_enabled")
        val RNAME_ENABLED = booleanPreferencesKey("rname_enabled")
        val NAME_TEMPLATE = stringPreferencesKey("name_template")
        val BIO_TEMPLATE = stringPreferencesKey("bio_template")
        val FONT_MODE = stringPreferencesKey("font_mode")
        val CREATOR_TAG = stringPreferencesKey("creator_tag")
        val RNAME_LIST = stringPreferencesKey("rname_list")
        val TPIC_CORD_X = intPreferencesKey("tpic_cord_x")
        val TPIC_CORD_Y = intPreferencesKey("tpic_cord_y")
        val TPIC_SIZE = intPreferencesKey("tpic_size")
        val TPIC_COLOR = stringPreferencesKey("tpic_color")
        val TPIC_IMAGE_URI = stringPreferencesKey("tpic_image_uri")
        val CHAT_ACTION_MODE = stringPreferencesKey("chat_action_mode")

        val ADMIN_USER_ID = stringPreferencesKey("bot_admin_user_id")
        val API_ID = stringPreferencesKey("bot_api_id")
        val API_HASH = stringPreferencesKey("bot_api_hash")
        val HELPER_USERNAME = stringPreferencesKey("bot_helper_username")
        val BOT_TOKEN = stringPreferencesKey("bot_token")
        val FOOTBALL_API_TOKEN = stringPreferencesKey("football_api_token")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")

        // Personal Assistant Keys
        val ASSISTANT_ENABLED = booleanPreferencesKey("assistant_enabled")
        val ASSISTANT_MODE = stringPreferencesKey("assistant_mode")
        val SECRETARY_MESSAGE = stringPreferencesKey("secretary_message")
        val NATURAL_TYPING_DELAY_MS = longPreferencesKey("natural_typing_delay_ms")
        val COOLDOWN_SECONDS = intPreferencesKey("cooldown_seconds")
        val PRIVATE_CHATS_ONLY = booleanPreferencesKey("private_chats_only")
        val AUTO_REPLY_KEYWORDS_ENABLED = booleanPreferencesKey("auto_reply_keywords_enabled")
        val SELF_COMMANDS_IN_TG_ENABLED = booleanPreferencesKey("self_commands_in_tg_enabled")
        val KEEP_BACKGROUND_SERVICE_ALIVE = booleanPreferencesKey("keep_background_service_alive")
    }

    val settingsFlow: Flow<SelfBotSettings> = context.dataStore.data.map { prefs ->
        val rawRnames = prefs[Keys.RNAME_LIST].orEmpty()
        val rnames = if (rawRnames.isBlank()) {
            emptyList()
        } else {
            rawRnames.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
        val defaultAssistant = AssistantConfig()
        SelfBotSettings(
            timeNameEnabled = prefs[Keys.TIME_NAME_ENABLED] ?: false,
            timePicEnabled = prefs[Keys.TIME_PIC_ENABLED] ?: false,
            bioEnabled = prefs[Keys.BIO_ENABLED] ?: false,
            heartEnabled = prefs[Keys.HEART_ENABLED] ?: false,
            rnameEnabled = prefs[Keys.RNAME_ENABLED] ?: false,
            nameTemplate = prefs[Keys.NAME_TEMPLATE] ?: "time",
            bioTemplate = prefs[Keys.BIO_TEMPLATE] ?: "time",
            fontMode = FontMode.fromKey(prefs[Keys.FONT_MODE] ?: "Default"),
            creatorTag = prefs[Keys.CREATOR_TAG] ?: "@DevSeyed",
            rnameList = rnames,
            timePicConfig = TimePicConfig(
                cordX = prefs[Keys.TPIC_CORD_X] ?: 80,
                cordY = prefs[Keys.TPIC_CORD_Y] ?: 230,
                size = prefs[Keys.TPIC_SIZE] ?: 50,
                color = prefs[Keys.TPIC_COLOR] ?: "white",
                customImageUri = prefs[Keys.TPIC_IMAGE_URI]?.takeIf { it.isNotBlank() }
            ),
            chatActionMode = runCatching {
                ChatActionMode.valueOf(prefs[Keys.CHAT_ACTION_MODE] ?: ChatActionMode.NONE.name)
            }.getOrDefault(ChatActionMode.NONE),
            botConfig = BotConfig(
                adminUserId = prefs[Keys.ADMIN_USER_ID].orEmpty(),
                apiId = prefs[Keys.API_ID].orEmpty(),
                apiHash = prefs[Keys.API_HASH].orEmpty(),
                helperUsername = prefs[Keys.HELPER_USERNAME].orEmpty(),
                botToken = prefs[Keys.BOT_TOKEN].orEmpty(),
                footballApiToken = prefs[Keys.FOOTBALL_API_TOKEN].orEmpty(),
                timezoneId = prefs[Keys.TIMEZONE_ID] ?: "Asia/Tehran"
            ),
            assistantConfig = AssistantConfig(
                enabled = prefs[Keys.ASSISTANT_ENABLED] ?: defaultAssistant.enabled,
                mode = runCatching {
                    AssistantMode.valueOf(prefs[Keys.ASSISTANT_MODE] ?: defaultAssistant.mode.name)
                }.getOrDefault(defaultAssistant.mode),
                secretaryMessage = prefs[Keys.SECRETARY_MESSAGE] ?: defaultAssistant.secretaryMessage,
                naturalTypingDelayMs = prefs[Keys.NATURAL_TYPING_DELAY_MS] ?: defaultAssistant.naturalTypingDelayMs,
                cooldownSeconds = prefs[Keys.COOLDOWN_SECONDS] ?: defaultAssistant.cooldownSeconds,
                privateChatsOnly = prefs[Keys.PRIVATE_CHATS_ONLY] ?: defaultAssistant.privateChatsOnly,
                autoReplyKeywordsEnabled = prefs[Keys.AUTO_REPLY_KEYWORDS_ENABLED] ?: defaultAssistant.autoReplyKeywordsEnabled,
                selfCommandsInTelegramEnabled = prefs[Keys.SELF_COMMANDS_IN_TG_ENABLED] ?: defaultAssistant.selfCommandsInTelegramEnabled,
                keepBackgroundServiceAlive = prefs[Keys.KEEP_BACKGROUND_SERVICE_ALIVE] ?: defaultAssistant.keepBackgroundServiceAlive
            )
        )
    }

    suspend fun setTimeNameEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TIME_NAME_ENABLED] = enabled }
    }

    suspend fun setTimePicEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TIME_PIC_ENABLED] = enabled }
    }

    suspend fun setBioEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIO_ENABLED] = enabled }
    }

    suspend fun setHeartEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HEART_ENABLED] = enabled }
    }

    suspend fun setRnameEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RNAME_ENABLED] = enabled }
    }

    suspend fun setNameTemplate(template: String) {
        context.dataStore.edit { it[Keys.NAME_TEMPLATE] = template }
    }

    suspend fun setBioTemplate(template: String) {
        context.dataStore.edit { it[Keys.BIO_TEMPLATE] = template }
    }

    suspend fun setFontMode(mode: FontMode) {
        context.dataStore.edit { it[Keys.FONT_MODE] = mode.storageKey }
    }

    suspend fun setRnameList(names: List<String>) {
        context.dataStore.edit { it[Keys.RNAME_LIST] = names.joinToString(",") }
    }

    suspend fun setTimePicConfig(config: TimePicConfig) {
        context.dataStore.edit {
            it[Keys.TPIC_CORD_X] = config.cordX
            it[Keys.TPIC_CORD_Y] = config.cordY
            it[Keys.TPIC_SIZE] = config.size
            it[Keys.TPIC_COLOR] = config.color
            it[Keys.TPIC_IMAGE_URI] = config.customImageUri.orEmpty()
        }
    }

    suspend fun setChatActionMode(mode: ChatActionMode) {
        context.dataStore.edit { it[Keys.CHAT_ACTION_MODE] = mode.name }
    }

    suspend fun setBotConfig(config: BotConfig) {
        context.dataStore.edit {
            it[Keys.ADMIN_USER_ID] = config.adminUserId
            it[Keys.API_ID] = config.apiId
            it[Keys.API_HASH] = config.apiHash
            it[Keys.HELPER_USERNAME] = config.helperUsername
            it[Keys.BOT_TOKEN] = config.botToken
            it[Keys.FOOTBALL_API_TOKEN] = config.footballApiToken
            it[Keys.TIMEZONE_ID] = config.timezoneId.ifBlank { "Asia/Tehran" }
        }
    }

    suspend fun setAssistantConfig(config: AssistantConfig) {
        context.dataStore.edit {
            it[Keys.ASSISTANT_ENABLED] = config.enabled
            it[Keys.ASSISTANT_MODE] = config.mode.name
            it[Keys.SECRETARY_MESSAGE] = config.secretaryMessage
            it[Keys.NATURAL_TYPING_DELAY_MS] = config.naturalTypingDelayMs
            it[Keys.COOLDOWN_SECONDS] = config.cooldownSeconds
            it[Keys.PRIVATE_CHATS_ONLY] = config.privateChatsOnly
            it[Keys.AUTO_REPLY_KEYWORDS_ENABLED] = config.autoReplyKeywordsEnabled
            it[Keys.SELF_COMMANDS_IN_TG_ENABLED] = config.selfCommandsInTelegramEnabled
            it[Keys.KEEP_BACKGROUND_SERVICE_ALIVE] = config.keepBackgroundServiceAlive
        }
    }

    suspend fun clearBotSession() {
        context.dataStore.edit {
            it.remove(Keys.BOT_TOKEN)
            it.remove(Keys.API_ID)
            it.remove(Keys.API_HASH)
            it.remove(Keys.ADMIN_USER_ID)
            it.remove(Keys.HELPER_USERNAME)
        }
    }
}
