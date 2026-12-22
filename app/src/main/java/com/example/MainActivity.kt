package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.telegram.TelegramAuthState
import com.example.ui.MainViewModel
import com.example.ui.screens.AccountSettingsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ConsoleScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HelperScreen
import com.example.ui.screens.ProfileStudioScreen
import com.example.ui.screens.UtilitiesScreen
import com.example.ui.theme.TRselfTheme
import kotlinx.serialization.Serializable

@Serializable data object ControlRoute
@Serializable data object ProfileRoute
@Serializable data object UtilitiesRoute
@Serializable data object ConsoleRoute
@Serializable data object AccountRoute
@Serializable data object HelperRoute

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TRselfApplication
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(
                    app = app,
                    repository = app.container.repository,
                    commandProcessor = app.container.commandProcessor,
                    telegramManager = app.container.telegramManager,
                    assistantEngine = app.container.assistantEngine,
                    startTimeMillis = app.container.startTimeMillis
                ) as T
            }
        }

        setContent {
            TRselfTheme(darkTheme = true) {
                val vm: MainViewModel = viewModel(factory = factory)
                NigSelfAppRoot(vm)
            }
        }
    }
}

@Composable
fun NigSelfAppRoot(vm: MainViewModel) {
    val context = LocalContext.current
    val authState by vm.authState.collectAsStateWithLifecycle()
    val connectionStatus by vm.connectionStatus.collectAsStateWithLifecycle()
    val accountInfo by vm.accountInfo.collectAsStateWithLifecycle()
    val authError by vm.authError.collectAsStateWithLifecycle()
    val authBusy by vm.authBusy.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.syncBackgroundService(true)
        } else {
            vm.emitMessage("Notification permission allows background assistant status updates")
            vm.syncBackgroundService(true)
        }
    }

    fun requestAndSyncBackgroundService(enable: Boolean) {
        if (!enable) {
            vm.syncBackgroundService(false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        vm.syncBackgroundService(true)
    }

    LaunchedEffect(
        authState,
        settings.assistantConfig.enabled,
        settings.assistantConfig.keepBackgroundServiceAlive
    ) {
        if (authState == TelegramAuthState.Authenticated &&
            settings.assistantConfig.enabled &&
            settings.assistantConfig.keepBackgroundServiceAlive
        ) {
            vm.syncBackgroundService(true)
        }
    }

    AnimatedContent(
        targetState = authState == TelegramAuthState.Authenticated,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "auth_gate_transition"
    ) { isAuthenticated ->
        if (!isAuthenticated) {
            AuthScreen(
                authState = authState,
                connectionStatus = connectionStatus,
                authError = authError,
                isBusy = authBusy,
                onSubmitPhone = vm::submitPhone,
                onSubmitCode = vm::submitCode,
                onResendCode = vm::resendCode,
                onSubmitPassword = vm::submitPassword,
                onClearError = vm::clearAuthError
            )
        } else {
            AuthenticatedWorkspace(
                vm = vm,
                onRequestBackgroundService = ::requestAndSyncBackgroundService
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    vm: MainViewModel,
    onRequestBackgroundService: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val settings by vm.settings.collectAsStateWithLifecycle()
    val connectionStatus by vm.connectionStatus.collectAsStateWithLifecycle()
    val accountInfo by vm.accountInfo.collectAsStateWithLifecycle()
    val assistantLogs by vm.assistantLogs.collectAsStateWithLifecycle()
    val timers by vm.timers.collectAsStateWithLifecycle()
    val fastReplies by vm.fastReplies.collectAsStateWithLifecycle()
    val silentUsers by vm.silentUsers.collectAsStateWithLifecycle()
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val commandLogs by vm.commandLogs.collectAsStateWithLifecycle()
    val nowMillis by vm.nowMillis.collectAsStateWithLifecycle()
    val heartTick by vm.heartTick.collectAsStateWithLifecycle()
    val timePicPreview by vm.timePicPreview.collectAsStateWithLifecycle()
    val weatherState by vm.weatherState.collectAsStateWithLifecycle()
    val cryptoState by vm.cryptoState.collectAsStateWithLifecycle()
    val ipState by vm.ipState.collectAsStateWithLifecycle()
    val gitState by vm.gitState.collectAsStateWithLifecycle()
    val proxyState by vm.proxyState.collectAsStateWithLifecycle()
    val v2rayState by vm.v2rayState.collectAsStateWithLifecycle()
    val domainState by vm.domainState.collectAsStateWithLifecycle()
    val whoisState by vm.whoisState.collectAsStateWithLifecycle()
    val worldTimeState by vm.worldTimeState.collectAsStateWithLifecycle()
    val wikiState by vm.wikiState.collectAsStateWithLifecycle()
    val footballState by vm.footballState.collectAsStateWithLifecycle()
    val generatedQrBitmap by vm.generatedQrBitmap.collectAsStateWithLifecycle()
    val decodedQrResult by vm.decodedQrResult.collectAsStateWithLifecycle()
    val filteredBitmap by vm.filteredBitmap.collectAsStateWithLifecycle()
    val gradualText by vm.gradualAnimatedText.collectAsStateWithLifecycle()
    val consoleBusy by vm.consoleBusy.collectAsStateWithLifecycle()

    val destinations = remember {
        listOf(
            TopLevelDestination(ControlRoute, "Control", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_control"),
            TopLevelDestination(ProfileRoute, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
            TopLevelDestination(UtilitiesRoute, "Tools", Icons.Filled.Build, Icons.Outlined.Build, "nav_utilities"),
            TopLevelDestination(ConsoleRoute, "Console", Icons.Filled.Terminal, Icons.Outlined.Terminal, "nav_console"),
            TopLevelDestination(AccountRoute, "Account", Icons.Filled.ManageAccounts, Icons.Outlined.ManageAccounts, "nav_account")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val isHelperScreen = currentDest?.hasRoute(HelperRoute::class) == true

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail && !isHelperScreen) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = currentDest?.hasRoute(dest.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && !isHelperScreen) {
                    NavigationRail {
                        destinations.forEach { dest ->
                            val selected = currentDest?.hasRoute(dest.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ControlRoute,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 780.dp)
                    ) {
                        composable<ControlRoute> {
                            DashboardScreen(
                                settings = settings,
                                accountInfo = accountInfo,
                                connectionStatus = connectionStatus,
                                assistantLogs = assistantLogs,
                                timers = timers,
                                fastReplies = fastReplies,
                                silentUsers = silentUsers,
                                adminUsers = adminUsers,
                                nowMillis = nowMillis,
                                startTimeMillis = vm.startTimeMillis,
                                heartTick = heartTick,
                                onSaveAssistantConfig = { cfg ->
                                    vm.saveAssistantConfig(cfg)
                                    if (cfg.enabled && cfg.keepBackgroundServiceAlive) {
                                        onRequestBackgroundService(true)
                                    }
                                },
                                onClearAssistantLogs = vm::clearAssistantLogs,
                                onToggleTimeName = vm::setTimeNameEnabled,
                                onToggleTimePic = vm::setTimePicEnabled,
                                onToggleBio = vm::setBioEnabled,
                                onToggleHeart = vm::setHeartEnabled,
                                onToggleRname = vm::setRnameEnabled,
                                onSelectChatMode = vm::setChatActionMode,
                                onCreateTimer = vm::addTimer,
                                onDeleteTimer = vm::deleteTimer,
                                onCleanTimers = vm::cleanTimers,
                                onAddFastReply = vm::addFastReply,
                                onRemoveFastReply = vm::removeFastReply,
                                onAddSilentUser = vm::addSilentUser,
                                onRemoveSilentUser = vm::removeSilentUser,
                                onSimulateStrike = vm::simulateSilentStrike,
                                onPromoteAdmin = vm::promoteAdmin,
                                onDemoteAdmin = vm::demoteAdmin,
                                onOpenAccountSettings = { navigateTopLevel(AccountRoute) },
                                onOpenHelperManual = { navController.navigate(HelperRoute) },
                                onRunQuickCommand = { cmd ->
                                    vm.runConsoleCommand(cmd)
                                    navigateTopLevel(ConsoleRoute)
                                },
                                onDispatchProfileSummary = vm::sendToSavedMessages
                            )
                        }

                        composable<ProfileRoute> {
                            ProfileStudioScreen(
                                settings = settings,
                                heartTick = heartTick,
                                timePicPreview = timePicPreview,
                                onSelectFontMode = vm::setFontMode,
                                onSaveNameTemplate = vm::setNameTemplate,
                                onSaveBioTemplate = vm::setBioTemplate,
                                onSaveRnameList = vm::setRnameList,
                                onSaveTimePicConfig = vm::saveTimePicConfig,
                                onRenderTimePic = vm::renderTimePic,
                                onSyncProfileNow = vm::syncProfileToTelegramNow,
                                onUploadTimePicNow = vm::uploadCurrentTimePicToTelegram
                            )
                        }

                        composable<UtilitiesRoute> {
                            UtilitiesScreen(
                                weatherState = weatherState,
                                cryptoState = cryptoState,
                                ipState = ipState,
                                gitState = gitState,
                                proxyState = proxyState,
                                v2rayState = v2rayState,
                                domainState = domainState,
                                whoisState = whoisState,
                                worldTimeState = worldTimeState,
                                wikiState = wikiState,
                                footballState = footballState,
                                generatedQrBitmap = generatedQrBitmap,
                                decodedQrResult = decodedQrResult,
                                filteredBitmap = filteredBitmap,
                                gradualText = gradualText,
                                onFetchWeather = vm::fetchWeather,
                                onFetchCrypto = vm::fetchCrypto,
                                onFetchIp = vm::fetchIpInfo,
                                onFetchGit = vm::fetchGitRepo,
                                onFetchProxies = vm::fetchProxies,
                                onFetchV2ray = vm::fetchV2ray,
                                onCheckDomain = vm::checkDomain,
                                onFetchWhois = vm::fetchWhois,
                                onGenerateQr = vm::generateQr,
                                onDecodeQrUri = vm::decodeQrFromUri,
                                onApplyColorFilter = vm::applyColorFilter,
                                onSpeakEnglish = vm::speakEnglish,
                                onFetchWorldTime = vm::fetchWorldTime,
                                onFetchWiki = vm::fetchWiki,
                                onFetchFootball = vm::fetchFootballStandings,
                                onAnimateGmsg = vm::animateGradualMessage,
                                onConvertDate = vm::convertGregorianToJalali,
                                onCopyMessage = vm::emitMessage
                            )
                        }

                        composable<ConsoleRoute> {
                            ConsoleScreen(
                                logs = commandLogs,
                                isBusy = consoleBusy,
                                onRunCommand = vm::runConsoleCommand,
                                onClearLogs = vm::clearConsoleLogs,
                                onDispatchToTelegram = vm::sendToSavedMessages
                            )
                        }

                        composable<AccountRoute> {
                            AccountSettingsScreen(
                                accountInfo = accountInfo,
                                connectionStatus = connectionStatus,
                                settings = settings,
                                onRefreshAccount = vm::refreshAccountInfo,
                                onToggleBackgroundService = { enabled ->
                                    vm.saveAssistantConfig(settings.assistantConfig.copy(keepBackgroundServiceAlive = enabled))
                                    onRequestBackgroundService(enabled)
                                },
                                onSavePreferences = vm::saveAccountAppSettings,
                                onOpenHelperManual = { navController.navigate(HelperRoute) },
                                onLogoutTelegram = vm::logoutTelegram
                            )
                        }

                        composable<HelperRoute> {
                            HelperScreen(
                                onRunSampleCommand = { cmd ->
                                    vm.runConsoleCommand(cmd)
                                    navigateTopLevel(ConsoleRoute)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
