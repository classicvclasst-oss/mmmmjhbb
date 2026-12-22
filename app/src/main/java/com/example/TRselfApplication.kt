package com.example

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.SelfBotNetworkService
import com.example.data.repository.SelfBotRepository
import com.example.domain.CommandProcessor
import com.example.domain.PersonalAssistantEngine
import com.example.telegram.TelegramManager

class AppContainer(application: Application) {
    val startTimeMillis: Long = System.currentTimeMillis()
    private val database = AppDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    private val networkService = SelfBotNetworkService()

    val repository = SelfBotRepository(
        settingsStore = settingsStore,
        timerDao = database.timerDao(),
        fastReplyDao = database.fastReplyDao(),
        silentUserDao = database.silentUserDao(),
        adminUserDao = database.adminUserDao(),
        commandLogDao = database.commandLogDao(),
        assistantLogDao = database.assistantLogDao(),
        network = networkService
    )

    val commandProcessor = CommandProcessor(
        repository = repository,
        appStartTimeMillis = startTimeMillis
    )

    val telegramManager = TelegramManager(application)

    val assistantEngine = PersonalAssistantEngine(
        context = application,
        telegramManager = telegramManager,
        repository = repository,
        commandProcessor = commandProcessor
    )
}

class TRselfApplication : Application() {
    lateinit var container: AppContainer
        private set

    private var startedActivityCount = 0

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.telegramManager.startIfNeeded()
        container.assistantEngine.start()

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                startedActivityCount++
                container.assistantEngine.setAppInForeground(startedActivityCount > 0)
            }

            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                container.assistantEngine.setAppInForeground(startedActivityCount > 0)
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
