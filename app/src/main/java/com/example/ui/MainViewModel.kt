package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AdminUserEntity
import com.example.data.local.AssistantLogEntity
import com.example.data.local.CommandLogEntity
import com.example.data.local.FastReplyEntity
import com.example.data.local.SilentUserEntity
import com.example.data.local.TimerEntity
import com.example.data.model.AssistantConfig
import com.example.data.model.BotConfig
import com.example.data.model.ChatActionMode
import com.example.data.model.CryptoPrice
import com.example.data.model.DomainEntry
import com.example.data.model.FontMode
import com.example.data.model.FootballLeagueResult
import com.example.data.model.GitRepoResult
import com.example.data.model.IpInfoResult
import com.example.data.model.SelfBotSettings
import com.example.data.model.TimePicConfig
import com.example.data.model.UiState
import com.example.data.model.WeatherResult
import com.example.data.model.WhoisResult
import com.example.data.model.WikiResult
import com.example.data.model.WorldTimeResult
import com.example.data.repository.SelfBotRepository
import com.example.domain.CommandProcessor
import com.example.domain.FontFormatter
import com.example.domain.JalaliDate
import com.example.domain.PersonalAssistantEngine
import com.example.domain.QrAndImageProcessor
import com.example.service.TelegramAssistantService
import com.example.telegram.TelegramAccountInfo
import com.example.telegram.TelegramAuthState
import com.example.telegram.TelegramConnectionStatus
import com.example.telegram.TelegramManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainViewModel(
    private val app: Application,
    private val repository: SelfBotRepository,
    private val commandProcessor: CommandProcessor,
    private val telegramManager: TelegramManager,
    private val assistantEngine: PersonalAssistantEngine,
    val startTimeMillis: Long
) : AndroidViewModel(app), TextToSpeech.OnInitListener {

    // Real TDLib Auth & Connection State
    val authState: StateFlow<TelegramAuthState> = telegramManager.authState
    val connectionStatus: StateFlow<TelegramConnectionStatus> = telegramManager.connectionStatus
    val accountInfo: StateFlow<TelegramAccountInfo?> = telegramManager.accountInfo
    val authError: StateFlow<String?> = telegramManager.authError
    val authBusy: StateFlow<Boolean> = telegramManager.authBusy

    val settings: StateFlow<SelfBotSettings> = repository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SelfBotSettings()
    )

    val timers: StateFlow<List<TimerEntity>> = repository.timersFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val fastReplies: StateFlow<List<FastReplyEntity>> = repository.fastRepliesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val silentUsers: StateFlow<List<SilentUserEntity>> = repository.silentUsersFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val adminUsers: StateFlow<List<AdminUserEntity>> = repository.adminUsersFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val commandLogs: StateFlow<List<CommandLogEntity>> = repository.commandLogsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val assistantLogs: StateFlow<List<AssistantLogEntity>> = repository.assistantLogsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _heartTick = MutableStateFlow(0)
    val heartTick: StateFlow<Int> = _heartTick.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    // Profile TimePic preview
    private val _timePicPreview = MutableStateFlow<Bitmap?>(null)
    val timePicPreview: StateFlow<Bitmap?> = _timePicPreview.asStateFlow()

    // Utility states
    private val _weatherState = MutableStateFlow<UiState<WeatherResult>>(UiState.Idle)
    val weatherState: StateFlow<UiState<WeatherResult>> = _weatherState.asStateFlow()

    private val _cryptoState = MutableStateFlow<UiState<List<CryptoPrice>>>(UiState.Idle)
    val cryptoState: StateFlow<UiState<List<CryptoPrice>>> = _cryptoState.asStateFlow()

    private val _ipState = MutableStateFlow<UiState<IpInfoResult>>(UiState.Idle)
    val ipState: StateFlow<UiState<IpInfoResult>> = _ipState.asStateFlow()

    private val _gitState = MutableStateFlow<UiState<GitRepoResult>>(UiState.Idle)
    val gitState: StateFlow<UiState<GitRepoResult>> = _gitState.asStateFlow()

    private val _proxyState = MutableStateFlow<UiState<List<String>>>(UiState.Idle)
    val proxyState: StateFlow<UiState<List<String>>> = _proxyState.asStateFlow()

    private val _v2rayState = MutableStateFlow<UiState<List<String>>>(UiState.Idle)
    val v2rayState: StateFlow<UiState<List<String>>> = _v2rayState.asStateFlow()

    private val _wikiState = MutableStateFlow<UiState<WikiResult>>(UiState.Idle)
    val wikiState: StateFlow<UiState<WikiResult>> = _wikiState.asStateFlow()

    private val _worldTimeState = MutableStateFlow<UiState<WorldTimeResult>>(UiState.Idle)
    val worldTimeState: StateFlow<UiState<WorldTimeResult>> = _worldTimeState.asStateFlow()

    private val _domainState = MutableStateFlow<UiState<List<DomainEntry>>>(UiState.Idle)
    val domainState: StateFlow<UiState<List<DomainEntry>>> = _domainState.asStateFlow()

    private val _whoisState = MutableStateFlow<UiState<WhoisResult>>(UiState.Idle)
    val whoisState: StateFlow<UiState<WhoisResult>> = _whoisState.asStateFlow()

    private val _footballState = MutableStateFlow<UiState<FootballLeagueResult>>(UiState.Idle)
    val footballState: StateFlow<UiState<FootballLeagueResult>> = _footballState.asStateFlow()

    // QR + Color Filter + Console states
    private val _generatedQrBitmap = MutableStateFlow<Bitmap?>(null)
    val generatedQrBitmap: StateFlow<Bitmap?> = _generatedQrBitmap.asStateFlow()

    private val _decodedQrResult = MutableStateFlow<String?>(null)
    val decodedQrResult: StateFlow<String?> = _decodedQrResult.asStateFlow()

    private val _filteredBitmap = MutableStateFlow<Bitmap?>(null)
    val filteredBitmap: StateFlow<Bitmap?> = _filteredBitmap.asStateFlow()

    private val _gradualAnimatedText = MutableStateFlow("")
    val gradualAnimatedText: StateFlow<String> = _gradualAnimatedText.asStateFlow()

    private val _consoleBusy = MutableStateFlow(false)
    val consoleBusy: StateFlow<Boolean> = _consoleBusy.asStateFlow()

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(app, this)
        viewModelScope.launch {
            while (isActive) {
                _nowMillis.value = System.currentTimeMillis()
                _heartTick.value = _heartTick.value + 1
                delay(1000L)
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            ttsReady = true
        }
    }

    override fun onCleared() {
        tts?.shutdown()
        super.onCleared()
    }

    fun emitMessage(msg: String) {
        viewModelScope.launch { _snackbarEvents.emit(msg) }
    }

    // Telegram TDLib Auth Actions
    fun submitPhone(phone: String) = telegramManager.submitPhoneNumber(phone)
    fun submitCode(code: String) = telegramManager.submitVerificationCode(code)
    fun resendCode() = telegramManager.resendCode()
    fun submitPassword(password: String) = telegramManager.submitPassword(password)
    fun clearAuthError() = telegramManager.clearAuthError()

    fun refreshAccountInfo() {
        viewModelScope.launch {
            telegramManager.refreshAccountInfo().onFailure {
                emitMessage(it.message ?: "Unable to refresh profile")
            }
        }
    }

    fun logoutTelegram() {
        TelegramAssistantService.stop(app)
        telegramManager.logout()
    }

    // Background Assistant Service
    fun syncBackgroundService(enabled: Boolean) {
        if (enabled && authState.value == TelegramAuthState.Authenticated) {
            runCatching { TelegramAssistantService.start(app) }
        } else {
            runCatching { TelegramAssistantService.stop(app) }
        }
    }

    // Personal Assistant Config
    fun saveAssistantConfig(config: AssistantConfig) {
        viewModelScope.launch {
            repository.setAssistantConfig(config)
            if (config.keepBackgroundServiceAlive && config.enabled) {
                syncBackgroundService(true)
            } else if (!config.keepBackgroundServiceAlive) {
                syncBackgroundService(false)
            }
        }
    }

    fun clearAssistantLogs() = viewModelScope.launch {
        repository.clearAssistantLogs()
        emitMessage("Assistant activity logs cleared")
    }

    // Settings toggles
    fun setTimeNameEnabled(enabled: Boolean) = viewModelScope.launch { repository.setTimeNameEnabled(enabled) }
    fun setTimePicEnabled(enabled: Boolean) = viewModelScope.launch { repository.setTimePicEnabled(enabled) }
    fun setBioEnabled(enabled: Boolean) = viewModelScope.launch { repository.setBioEnabled(enabled) }
    fun setHeartEnabled(enabled: Boolean) = viewModelScope.launch { repository.setHeartEnabled(enabled) }
    fun setRnameEnabled(enabled: Boolean) = viewModelScope.launch { repository.setRnameEnabled(enabled) }
    fun setFontMode(mode: FontMode) = viewModelScope.launch { repository.setFontMode(mode) }
    fun setChatActionMode(mode: ChatActionMode) = viewModelScope.launch { repository.setChatActionMode(mode) }

    fun setNameTemplate(template: String) = viewModelScope.launch {
        repository.setNameTemplate(template)
        emitMessage("Last name template saved")
    }

    fun setBioTemplate(template: String) = viewModelScope.launch {
        repository.setBioTemplate(template)
        emitMessage("Bio template saved")
    }

    fun setRnameList(rawCommaSeparated: String) = viewModelScope.launch {
        val items = rawCommaSeparated.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (items.size < 3 && items.isNotEmpty()) {
            emitMessage("Please enter at least 3 comma-separated names")
            return@launch
        }
        repository.setRnameList(items)
        emitMessage(if (items.isEmpty()) "Random names cleared" else "Saved ${items.size} random names")
    }

    fun saveTimePicConfig(config: TimePicConfig, previewTest: Boolean = false) {
        viewModelScope.launch {
            repository.setTimePicConfig(config)
            renderTimePic(config, previewTest)
        }
    }

    fun renderTimePic(config: TimePicConfig, previewTest: Boolean = false) {
        viewModelScope.launch {
            val text = if (previewTest) "TEST" else FontFormatter.currentRoundedTime(settings.value.botConfig.timezoneId)
            val bitmap = withContext(Dispatchers.Default) {
                QrAndImageProcessor.renderTimePicBitmap(app, config, text)
            }
            _timePicPreview.value = bitmap
        }
    }

    fun syncProfileToTelegramNow() {
        viewModelScope.launch {
            assistantEngine.syncProfileNow(settings.value).fold(
                onSuccess = { emitMessage(it) },
                onFailure = { emitMessage(it.message ?: "Profile sync failed") }
            )
        }
    }

    fun uploadCurrentTimePicToTelegram() {
        viewModelScope.launch {
            val cfg = settings.value.timePicConfig
            val text = FontFormatter.currentRoundedTime(settings.value.botConfig.timezoneId)
            val file = withContext(Dispatchers.IO) {
                val bmp = QrAndImageProcessor.renderTimePicBitmap(app, cfg, text)
                val outFile = File(app.cacheDir, "timepic_manual.png")
                FileOutputStream(outFile).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                outFile
            }
            telegramManager.updateProfilePhoto(file.absolutePath).fold(
                onSuccess = { emitMessage("Telegram profile photo updated") },
                onFailure = { emitMessage(it.message ?: "Photo upload failed") }
            )
        }
    }

    fun saveAccountAppSettings(timezoneId: String, footballToken: String) {
        viewModelScope.launch {
            val current = settings.value.botConfig
            repository.setBotConfig(
                current.copy(
                    timezoneId = timezoneId.ifBlank { "Asia/Tehran" },
                    footballApiToken = footballToken.trim()
                )
            )
            emitMessage("Preferences saved")
        }
    }

    fun sendToSavedMessages(text: String) {
        viewModelScope.launch {
            val myId = accountInfo.value?.id
            if (myId == null || myId == 0L) {
                emitMessage("Telegram account not ready")
                return@launch
            }
            telegramManager.sendMessage(myId, text).fold(
                onSuccess = { emitMessage("Sent to Telegram Saved Messages") },
                onFailure = { emitMessage(it.message ?: "Failed to send") }
            )
        }
    }

    // Timers & Moderation & Fast Replies
    fun addTimer(name: String) = viewModelScope.launch {
        if (name.isBlank()) return@launch
        repository.createTimer(name)
        emitMessage("Timer '$name' started")
    }

    fun deleteTimer(name: String) = viewModelScope.launch { repository.deleteTimer(name) }
    fun cleanTimers() = viewModelScope.launch { repository.cleanTimers() }

    fun addFastReply(keyword: String, reply: String) = viewModelScope.launch {
        if (keyword.isBlank() || reply.isBlank()) return@launch
        repository.addFastReply(keyword, reply)
        emitMessage("Auto-reply added for '$keyword'")
    }

    fun removeFastReply(keyword: String) = viewModelScope.launch { repository.removeFastReply(keyword) }

    fun addSilentUser(user: String, scope: String) = viewModelScope.launch {
        if (user.isBlank()) return@launch
        repository.addSilentUser(user, scope)
    }

    fun removeSilentUser(user: String, scope: String) = viewModelScope.launch { repository.removeSilentUser(user, scope) }

    fun simulateSilentStrike(user: SilentUserEntity) = viewModelScope.launch {
        val updated = repository.recordSilentStrike(user.userIdOrName, user.messageStrikeCount)
        if (updated.blocked) {
            user.userIdOrName.toLongOrNull()?.let { telegramManager.blockUser(it) }
            emitMessage("User ${updated.userIdOrName} auto-blocked after 10 silent strikes!")
        }
    }

    fun promoteAdmin(user: String) = viewModelScope.launch {
        if (user.isBlank()) return@launch
        repository.promoteAdmin(user)
    }

    fun demoteAdmin(user: String) = viewModelScope.launch { repository.demoteAdmin(user) }

    // Utilities
    fun fetchWeather(city: String) = viewModelScope.launch {
        _weatherState.value = UiState.Loading
        repository.network.fetchWeather(city).fold(
            onSuccess = { _weatherState.value = UiState.Success(it) },
            onFailure = { _weatherState.value = UiState.Error(it.message ?: "Weather error") }
        )
    }

    fun fetchCrypto() = viewModelScope.launch {
        _cryptoState.value = UiState.Loading
        repository.network.fetchCryptoPrices().fold(
            onSuccess = { _cryptoState.value = UiState.Success(it) },
            onFailure = { _cryptoState.value = UiState.Error(it.message ?: "Crypto error") }
        )
    }

    fun fetchIpInfo(ip: String) = viewModelScope.launch {
        _ipState.value = UiState.Loading
        repository.network.fetchIpInfo(ip).fold(
            onSuccess = { _ipState.value = UiState.Success(it) },
            onFailure = { _ipState.value = UiState.Error(it.message ?: "IP lookup failed") }
        )
    }

    fun fetchGitRepo(input: String) = viewModelScope.launch {
        _gitState.value = UiState.Loading
        repository.network.fetchGitHubRepo(input).fold(
            onSuccess = { _gitState.value = UiState.Success(it) },
            onFailure = { _gitState.value = UiState.Error(it.message ?: "GitHub error") }
        )
    }

    fun fetchProxies() = viewModelScope.launch {
        _proxyState.value = UiState.Loading
        repository.network.fetchMtprotoProxies().fold(
            onSuccess = { _proxyState.value = UiState.Success(it) },
            onFailure = { _proxyState.value = UiState.Error(it.message ?: "Proxy error") }
        )
    }

    fun fetchV2ray() = viewModelScope.launch {
        _v2rayState.value = UiState.Loading
        repository.network.fetchV2rayConfigs().fold(
            onSuccess = { _v2rayState.value = UiState.Success(it) },
            onFailure = { _v2rayState.value = UiState.Error(it.message ?: "V2Ray error") }
        )
    }

    fun fetchWiki(query: String) = viewModelScope.launch {
        _wikiState.value = UiState.Loading
        repository.network.fetchPersianWiki(query).fold(
            onSuccess = { _wikiState.value = UiState.Success(it) },
            onFailure = { _wikiState.value = UiState.Error(it.message ?: "Wikipedia error") }
        )
    }

    fun fetchWorldTime(city: String) = viewModelScope.launch {
        _worldTimeState.value = UiState.Loading
        repository.network.fetchWorldTime(city).fold(
            onSuccess = { _worldTimeState.value = UiState.Success(it) },
            onFailure = { _worldTimeState.value = UiState.Error(it.message ?: "World time error") }
        )
    }

    fun checkDomain(domain: String) = viewModelScope.launch {
        _domainState.value = UiState.Loading
        repository.network.checkDomain(domain).fold(
            onSuccess = { _domainState.value = UiState.Success(it) },
            onFailure = { _domainState.value = UiState.Error(it.message ?: "Domain check failed") }
        )
    }

    fun fetchWhois(domain: String) = viewModelScope.launch {
        _whoisState.value = UiState.Loading
        repository.network.fetchWhoisRdap(domain).fold(
            onSuccess = { _whoisState.value = UiState.Success(it) },
            onFailure = { _whoisState.value = UiState.Error(it.message ?: "WHOIS failed") }
        )
    }

    fun fetchFootballStandings() = viewModelScope.launch {
        _footballState.value = UiState.Loading
        repository.network.fetchBundesligaStandings(settings.value.botConfig.footballApiToken).fold(
            onSuccess = { _footballState.value = UiState.Success(it) },
            onFailure = { _footballState.value = UiState.Error(it.message ?: "Standings failed") }
        )
    }

    fun generateQr(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.Default) { QrAndImageProcessor.generateQrBitmap(text.trim()) }
            _generatedQrBitmap.value = bmp
        }
    }

    fun decodeQrFromUri(uri: Uri) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) { QrAndImageProcessor.decodeQrFromUri(app, uri) }
            _decodedQrResult.value = decoded ?: "No QR code detected in selected image."
        }
    }

    fun applyColorFilter(uri: Uri, colorName: String) {
        viewModelScope.launch {
            val filtered = withContext(Dispatchers.IO) {
                val src = QrAndImageProcessor.loadBitmapFromUri(app, uri) ?: return@withContext null
                QrAndImageProcessor.applyColorFilter(src, colorName)
            }
            _filteredBitmap.value = filtered
            if (filtered == null) emitMessage("Could not load selected image")
        }
    }

    fun speakEnglish(text: String) {
        if (text.isBlank()) return
        if (ttsReady) {
            tts?.speak(text.trim(), TextToSpeech.QUEUE_FLUSH, null, "nigself_tts")
        } else {
            emitMessage("Text-to-Speech engine initializing...")
        }
    }

    fun animateGradualMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _gradualAnimatedText.value = ""
            for (i in 1..text.length) {
                _gradualAnimatedText.value = text.take(i)
                delay(180L)
            }
            _gradualAnimatedText.value = "$text 💚"
        }
    }

    fun convertGregorianToJalali(dateInput: String): String {
        return runCatching {
            val parsed = LocalDate.parse(dateInput.trim(), DateTimeFormatter.ofPattern("yyyy/M/d"))
            val j = JalaliDate.fromGregorian(parsed)
            "${j.formatNumeric()} • ${j.formatPersianReadable()}"
        }.getOrElse { "Invalid date format. Use yyyy/mm/dd (e.g. 2026/12/12)" }
    }

    fun runConsoleCommand(commandText: String) {
        val trimmed = commandText.trim()
        if (trimmed.isEmpty() || _consoleBusy.value) return
        viewModelScope.launch {
            _consoleBusy.value = true
            val res = commandProcessor.execute(trimmed)
            repository.logCommand(trimmed, res.output, res.isError)
            res.qrPayload?.let { generateQr(it) }
            res.speakText?.let { speakEnglish(it) }
            res.gradualMessage?.let { animateGradualMessage(it) }
            if (trimmed.equals("/logout", ignoreCase = true)) {
                logoutTelegram()
            }
            _consoleBusy.value = false
        }
    }

    fun clearConsoleLogs() = viewModelScope.launch { repository.clearCommandLogs() }
}
