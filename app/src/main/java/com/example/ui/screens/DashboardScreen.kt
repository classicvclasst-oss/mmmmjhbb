package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpCenter
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AdminUserEntity
import com.example.data.local.AssistantLogEntity
import com.example.data.local.FastReplyEntity
import com.example.data.local.SilentUserEntity
import com.example.data.local.TimerEntity
import com.example.data.model.AssistantConfig
import com.example.data.model.ChatActionMode
import com.example.data.model.SelfBotSettings
import com.example.domain.FontFormatter
import com.example.domain.JalaliDate
import com.example.telegram.TelegramAccountInfo
import com.example.telegram.TelegramConnectionStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    settings: SelfBotSettings,
    accountInfo: TelegramAccountInfo?,
    connectionStatus: TelegramConnectionStatus,
    assistantLogs: List<AssistantLogEntity>,
    timers: List<TimerEntity>,
    fastReplies: List<FastReplyEntity>,
    silentUsers: List<SilentUserEntity>,
    adminUsers: List<AdminUserEntity>,
    nowMillis: Long,
    startTimeMillis: Long,
    heartTick: Int,
    onSaveAssistantConfig: (AssistantConfig) -> Unit,
    onClearAssistantLogs: () -> Unit,
    onToggleTimeName: (Boolean) -> Unit,
    onToggleTimePic: (Boolean) -> Unit,
    onToggleBio: (Boolean) -> Unit,
    onToggleHeart: (Boolean) -> Unit,
    onToggleRname: (Boolean) -> Unit,
    onSelectChatMode: (ChatActionMode) -> Unit,
    onCreateTimer: (String) -> Unit,
    onDeleteTimer: (String) -> Unit,
    onCleanTimers: () -> Unit,
    onAddFastReply: (String, String) -> Unit,
    onRemoveFastReply: (String) -> Unit,
    onAddSilentUser: (String, String) -> Unit,
    onRemoveSilentUser: (String, String) -> Unit,
    onSimulateStrike: (SilentUserEntity) -> Unit,
    onPromoteAdmin: (String) -> Unit,
    onDemoteAdmin: (String) -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenHelperManual: () -> Unit,
    onRunQuickCommand: (String) -> Unit,
    onDispatchProfileSummary: (String) -> Unit
) {
    val assistant = settings.assistantConfig

    var timerNameInput by remember { mutableStateOf("") }
    var replyKeywordInput by remember { mutableStateOf("") }
    var replyTextInput by remember { mutableStateOf("") }
    var silentUserInput by remember { mutableStateOf("") }
    var adminUserInput by remember { mutableStateOf("") }

    val elapsedSec = ((nowMillis - startTimeMillis) / 1000).coerceAtLeast(0)
    val uptimeText = remember(elapsedSec) {
        val d = elapsedSec / 86400
        val h = (elapsedSec % 86400) / 3600
        val m = (elapsedSec % 3600) / 60
        val s = elapsedSec % 60
        "${d}d ${h}h ${m}m ${s}s"
    }

    val memText = remember(elapsedSec / 3) {
        val rt = Runtime.getRuntime()
        val used = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        "$used MB"
    }

    val liveNamePreview = remember(settings, heartTick) {
        FontFormatter.renderLastName(settings, heartTick, heartTick)
    }
    val jalaliToday = remember(settings.botConfig.timezoneId, elapsedSec / 60) {
        JalaliDate.today(settings.botConfig.timezoneId).formatReadable()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner Card with real TDLib connection status
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_selfbot_banner),
                        contentDescription = "NIG SELF control panel header banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xA6050507),
                                        Color(0xEB050507)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val statusColor = when (connectionStatus) {
                                    TelegramConnectionStatus.READY -> MaterialTheme.colorScheme.primary
                                    TelegramConnectionStatus.CONNECTING,
                                    TelegramConnectionStatus.UPDATING -> MaterialTheme.colorScheme.secondary
                                    TelegramConnectionStatus.WAITING_NETWORK -> MaterialTheme.colorScheme.tertiary
                                    TelegramConnectionStatus.OFFLINE -> MaterialTheme.colorScheme.error
                                }
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Text(
                                    text = "NIG SELF • ${connectionStatus.label.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenAccountSettings,
                                modifier = Modifier.testTag("open_account_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Account & Settings",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Account")
                            }
                        }

                        Text(
                            text = accountInfo?.fullName ?: "Personal Assistant",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        val handleText = if (!accountInfo?.username.isNullOrBlank()) {
                            "@${accountInfo?.username} • "
                        } else {
                            ""
                        }
                        Text(
                            text = "$handleText$jalaliToday • Clock: $liveNamePreview",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatusMetricPill(
                                icon = Icons.Default.Timer,
                                label = "Uptime",
                                value = uptimeText,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            StatusMetricPill(
                                icon = Icons.Default.Memory,
                                label = "Memory",
                                value = memText,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AssistChip(
                                onClick = { onRunQuickCommand("/ping") },
                                label = { Text("/ping") },
                                leadingIcon = {
                                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("quick_ping_chip")
                            )
                            AssistChip(
                                onClick = {
                                    onDispatchProfileSummary(
                                        "NIG SELF Status\nConnection: ${connectionStatus.label}\nAssistant: ${if (assistant.enabled) assistant.mode.label else "Paused"}\nUptime: $uptimeText"
                                    )
                                },
                                label = { Text("Saved Messages") },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("dispatch_tg_status_chip")
                            )
                            AssistChip(
                                onClick = onOpenHelperManual,
                                label = { Text("/help") },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.HelpCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("quick_help_chip")
                            )
                        }
                    }
                }
            }
        }

        // Smart Personal Telegram Secretary Card
        item {
            PersonalAssistantCard(
                assistant = assistant,
                assistantLogs = assistantLogs,
                onSaveAssistantConfig = onSaveAssistantConfig,
                onClearAssistantLogs = onClearAssistantLogs
            )
        }

        // Core Self-Bot Profile Automation Modules
        item {
            ElevatedCard(
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Profile Automation Modules",
                        style = MaterialTheme.typography.titleLarge
                    )
                    ToggleSettingRow(
                        icon = Icons.Default.AccessTime,
                        title = "Time Name",
                        subtitle = "Append live formatted clock to Telegram Last Name",
                        checked = settings.timeNameEnabled,
                        onCheckedChange = onToggleTimeName,
                        testTag = "switch_time_name"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ToggleSettingRow(
                        icon = Icons.Default.PhotoCamera,
                        title = "Time Pic",
                        subtitle = "Sync clock overlay avatar to Telegram (Freshman.ttf)",
                        checked = settings.timePicEnabled,
                        onCheckedChange = onToggleTimePic,
                        testTag = "switch_time_pic"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ToggleSettingRow(
                        icon = Icons.Default.AutoAwesome,
                        title = "Dynamic Bio",
                        subtitle = "Substitute time, DATE (Jalali), and heart in Telegram bio",
                        checked = settings.bioEnabled,
                        onCheckedChange = onToggleBio,
                        testTag = "switch_bio"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ToggleSettingRow(
                        icon = Icons.Default.Favorite,
                        title = "Heart Variable",
                        subtitle = "Cycle heart emojis in templates",
                        checked = settings.heartEnabled,
                        onCheckedChange = onToggleHeart,
                        testTag = "switch_heart"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ToggleSettingRow(
                        icon = Icons.Default.Shuffle,
                        title = "Random First Name",
                        subtitle = "Rotate first name from saved list (${settings.rnameList.size} names)",
                        checked = settings.rnameEnabled,
                        onCheckedChange = onToggleRname,
                        testTag = "switch_rname"
                    )
                }
            }
        }

        // Chat Presence Mode (typing / sticker / gaming)
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Chat Presence Mode", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Mirrors typing on, sticker on, and gaming on actions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChatActionMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.chatActionMode == mode,
                                onClick = { onSelectChatMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("presence_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Timers Manager
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Timers", style = MaterialTheme.typography.titleLarge)
                        if (timers.isNotEmpty()) {
                            TextButton(onClick = onCleanTimers) { Text("Clean All") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = timerNameInput,
                            onValueChange = { timerNameInput = it },
                            label = { Text("Timer name (newtimer)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("timer_name_input")
                        )
                        Button(
                            onClick = {
                                if (timerNameInput.isNotBlank()) {
                                    onCreateTimer(timerNameInput)
                                    timerNameInput = ""
                                }
                            },
                            modifier = Modifier.testTag("add_timer_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add timer")
                        }
                    }
                    if (timers.isEmpty()) {
                        Text(
                            text = "No timers running. Add one above or run 'newtimer <name>' in Console.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        timers.forEach { timer ->
                            val sec = ((nowMillis - timer.createdAtMillis) / 1000).coerceAtLeast(0)
                            val d = sec / 86400
                            val h = (sec % 86400) / 3600
                            val m = (sec % 3600) / 60
                            val s = sec % 60
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(timer.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${d}d ${h}h ${m}m ${s}s",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteTimer(timer.name) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete timer ${timer.name}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fast Replies (/Freplay)
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Fast Auto-Replies (/Freplay)", style = MaterialTheme.typography.titleLarge)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = replyKeywordInput,
                            onValueChange = { replyKeywordInput = it },
                            label = { Text("Keyword") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("fast_reply_keyword_input")
                        )
                        OutlinedTextField(
                            value = replyTextInput,
                            onValueChange = { replyTextInput = it },
                            label = { Text("Reply") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f).testTag("fast_reply_text_input")
                        )
                    }
                    Button(
                        onClick = {
                            if (replyKeywordInput.isNotBlank() && replyTextInput.isNotBlank()) {
                                onAddFastReply(replyKeywordInput, replyTextInput)
                                replyKeywordInput = ""
                                replyTextInput = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.End).testTag("add_fast_reply_button")
                    ) {
                        Text("Add Fast Reply")
                    }
                    if (fastReplies.isEmpty()) {
                        Text(
                            "No auto-replies configured yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        fastReplies.forEach { item ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.keyword, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        Text(item.replyText, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    IconButton(onClick = { onRemoveFastReply(item.keyword) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove fast reply ${item.keyword}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Silent Lists & Helper Admins (/silent, /GSilent, /promote)
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text("Moderation Lists", style = MaterialTheme.typography.titleLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = silentUserInput,
                            onValueChange = { silentUserInput = it },
                            label = { Text("User ID or name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("silent_user_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                if (silentUserInput.isNotBlank()) {
                                    onAddSilentUser(silentUserInput, "PRIVATE")
                                    silentUserInput = ""
                                }
                            }
                        ) { Text("PV") }
                        OutlinedButton(
                            onClick = {
                                if (silentUserInput.isNotBlank()) {
                                    onAddSilentUser(silentUserInput, "GROUP")
                                    silentUserInput = ""
                                }
                            }
                        ) { Text("GP") }
                    }
                    silentUsers.forEach { user ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${user.userIdOrName} (${user.scope})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    val status = if (user.scope == "PRIVATE") {
                                        if (user.blocked) "Auto-blocked (10/10 strikes)" else "Strikes: ${user.messageStrikeCount}/10"
                                    } else {
                                        "Group messages auto-deleted"
                                    }
                                    Text(
                                        status,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (user.blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (user.scope == "PRIVATE" && !user.blocked) {
                                    TextButton(onClick = { onSimulateStrike(user) }) {
                                        Text("+Strike")
                                    }
                                }
                                IconButton(onClick = { onRemoveSilentUser(user.userIdOrName, user.scope) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Unsilent ${user.userIdOrName}")
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Helper Group Admins (/promote)", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = adminUserInput,
                            onValueChange = { adminUserInput = it },
                            label = { Text("Admin ID or @username") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (adminUserInput.isNotBlank()) {
                                onPromoteAdmin(adminUserInput)
                                adminUserInput = ""
                            }
                        }) { Text("Promote") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        adminUsers.forEach { admin ->
                            AssistChip(
                                onClick = { onDemoteAdmin(admin.userIdOrName) },
                                label = { Text("${admin.userIdOrName} ✕") },
                                leadingIcon = {
                                    Icon(Icons.Default.Face, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusMetricPill(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0x9914161D),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accentColor, modifier = Modifier.size(18.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
