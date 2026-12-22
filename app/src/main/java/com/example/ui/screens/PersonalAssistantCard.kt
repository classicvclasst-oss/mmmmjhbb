package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AssistantLogEntity
import com.example.data.model.AssistantConfig
import com.example.data.model.AssistantMode
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalAssistantCard(
    assistant: AssistantConfig,
    assistantLogs: List<AssistantLogEntity>,
    onSaveAssistantConfig: (AssistantConfig) -> Unit,
    onClearAssistantLogs: () -> Unit
) {
    var secretaryDraft by remember(assistant.secretaryMessage) { mutableStateOf(assistant.secretaryMessage) }
    var delayDraft by remember(assistant.naturalTypingDelayMs) {
        mutableFloatStateOf(assistant.naturalTypingDelayMs.toFloat())
    }

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = "Personal Assistant",
                    tint = if (assistant.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Personal Secretary", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (assistant.enabled) {
                            "${assistant.mode.label} • Human typing & anti-spam cooldown active"
                        } else {
                            "Enable to automatically handle incoming chats"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = assistant.enabled,
                    onCheckedChange = { enabled ->
                        onSaveAssistantConfig(assistant.copy(enabled = enabled))
                    },
                    modifier = Modifier.testTag("switch_assistant_enabled")
                )
            }

            Text("Availability Mode", style = MaterialTheme.typography.labelLarge, color = Color.White)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistantMode.entries.forEach { mode ->
                    FilterChip(
                        selected = assistant.mode == mode,
                        onClick = {
                            onSaveAssistantConfig(
                                assistant.copy(
                                    enabled = mode != AssistantMode.OFF,
                                    mode = mode
                                )
                            )
                        },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("assistant_mode_${mode.name.lowercase()}")
                    )
                }
            }
            Text(
                text = assistant.mode.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = secretaryDraft,
                onValueChange = { secretaryDraft = it },
                label = { Text("Custom Secretary Auto-Reply") },
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("secretary_message_input")
            )
            Button(
                onClick = {
                    onSaveAssistantConfig(assistant.copy(secretaryMessage = secretaryDraft.trim()))
                },
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("save_secretary_message_button")
            ) {
                Text("Save Auto-Reply")
            }

            Text(
                text = "Natural Typing Delay: ${delayDraft.toInt()} ms",
                style = MaterialTheme.typography.labelMedium
            )
            Slider(
                value = delayDraft,
                onValueChange = { delayDraft = it },
                onValueChangeFinished = {
                    onSaveAssistantConfig(assistant.copy(naturalTypingDelayMs = delayDraft.toLong()))
                },
                valueRange = 0f..4000f
            )

            Text("Anti-Duplicate Reply Cooldown", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(60 to "1 min", 300 to "5 min", 900 to "15 min", 1800 to "30 min").forEach { (sec, label) ->
                    FilterChip(
                        selected = assistant.cooldownSeconds == sec,
                        onClick = { onSaveAssistantConfig(assistant.copy(cooldownSeconds = sec)) },
                        label = { Text(label) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            AssistantToggleItem(
                title = "Private Chats Only",
                subtitle = "Ignore group chats to avoid unwanted noise",
                checked = assistant.privateChatsOnly,
                onCheckedChange = { onSaveAssistantConfig(assistant.copy(privateChatsOnly = it)) },
                testTag = "switch_assistant_pv_only"
            )
            AssistantToggleItem(
                title = "Keyword Fast-Replies",
                subtitle = "Match /Freplay keywords before sending secretary message",
                checked = assistant.autoReplyKeywordsEnabled,
                onCheckedChange = { onSaveAssistantConfig(assistant.copy(autoReplyKeywordsEnabled = it)) },
                testTag = "switch_assistant_keywords"
            )
            AssistantToggleItem(
                title = "Telegram Chat Commands",
                subtitle = "Execute /check, /weather, /calc, timename on directly in Telegram",
                checked = assistant.selfCommandsInTelegramEnabled,
                onCheckedChange = { onSaveAssistantConfig(assistant.copy(selfCommandsInTelegramEnabled = it)) },
                testTag = "switch_assistant_self_cmds"
            )

            if (assistantLogs.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Assistant Activity", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = onClearAssistantLogs) { Text("Clear") }
                }
                assistantLogs.take(5).forEach { log ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${log.senderName} • ${log.actionTaken}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = log.incomingText,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantToggleItem(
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
