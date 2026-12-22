package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FontMode
import com.example.data.model.SelfBotSettings
import com.example.data.model.TimePicConfig
import com.example.domain.FontFormatter
import com.example.domain.QrAndImageProcessor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileStudioScreen(
    settings: SelfBotSettings,
    heartTick: Int,
    timePicPreview: Bitmap?,
    onSelectFontMode: (FontMode) -> Unit,
    onSaveNameTemplate: (String) -> Unit,
    onSaveBioTemplate: (String) -> Unit,
    onSaveRnameList: (String) -> Unit,
    onSaveTimePicConfig: (TimePicConfig, Boolean) -> Unit,
    onRenderTimePic: (TimePicConfig, Boolean) -> Unit,
    onSyncProfileNow: () -> Unit,
    onUploadTimePicNow: () -> Unit
) {
    val context = LocalContext.current
    var lnameDraft by remember(settings.nameTemplate) { mutableStateOf(settings.nameTemplate) }
    var bioDraft by remember(settings.bioTemplate) { mutableStateOf(settings.bioTemplate) }
    var rnameDraft by remember(settings.rnameList) { mutableStateOf(settings.rnameList.joinToString(", ")) }

    var cordX by remember(settings.timePicConfig.cordX) { mutableFloatStateOf(settings.timePicConfig.cordX.toFloat()) }
    var cordY by remember(settings.timePicConfig.cordY) { mutableFloatStateOf(settings.timePicConfig.cordY.toFloat()) }
    var fontSize by remember(settings.timePicConfig.size) { mutableFloatStateOf(settings.timePicConfig.size.toFloat()) }
    var colorText by remember(settings.timePicConfig.color) { mutableStateOf(settings.timePicConfig.color) }
    var customUri by remember(settings.timePicConfig.customImageUri) { mutableStateOf(settings.timePicConfig.customImageUri) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            customUri = uri.toString()
            val updated = TimePicConfig(cordX.toInt(), cordY.toInt(), fontSize.toInt(), colorText, customUri)
            onSaveTimePicConfig(updated, false)
        }
    }

    LaunchedEffect(settings.timePicConfig) {
        if (timePicPreview == null) {
            onRenderTimePic(settings.timePicConfig, false)
        }
    }

    val rawTime = FontFormatter.currentRoundedTime(settings.botConfig.timezoneId)
    val liveLastName = FontFormatter.renderLastName(settings, heartTick, heartTick)
    val liveBio = FontFormatter.renderBio(settings, heartTick, heartTick)
    val liveFirstName = if (settings.rnameEnabled && settings.rnameList.isNotEmpty()) {
        settings.rnameList[(heartTick / 4) % settings.rnameList.size]
    } else {
        "NIG SELF"
    }

    val presetColors = listOf("white", "cyan", "yellow", "black", "red", "green", "pink", "orange")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Live Telegram Profile Preview Card
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (timePicPreview != null) {
                        Image(
                            bitmap = timePicPreview.asImageBitmap(),
                            contentDescription = "Live TimePic avatar preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_default_profile),
                            contentDescription = "Default profile picture",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (settings.timeNameEnabled) "$liveFirstName $liveLastName" else liveFirstName,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (settings.bioEnabled) liveBio else "Dynamic Bio is off",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Font: ${settings.fontMode.displayName} • TZ: ${settings.botConfig.timezoneId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FilledTonalButton(
                            onClick = onSyncProfileNow,
                            modifier = Modifier.testTag("sync_profile_telegram_button")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync to Telegram")
                        }
                    }
                }
            }
        }

        // Font Mode Live Selector (mirrors helper.py time_page_panel)
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Clock & Date Font Style", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Live preview for current time ($rawTime):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FontMode.entries.forEach { mode ->
                            val previewSample = FontFormatter.formatDigits(rawTime, mode, heartTick)
                            FilterChip(
                                selected = settings.fontMode == mode,
                                onClick = { onSelectFontMode(mode) },
                                label = { Text("${mode.displayName}: $previewSample") },
                                modifier = Modifier.testTag("font_chip_${mode.storageKey.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Last Name & Bio Templates (/addlname, /addbio)
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Name & Bio Templates", style = MaterialTheme.typography.titleLarge)

                    OutlinedTextField(
                        value = lnameDraft,
                        onValueChange = { lnameDraft = it },
                        label = { Text("Last Name template (/addlname)") },
                        supportingText = { Text("Tokens: time, heart") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("lname_template_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = { lnameDraft = "$lnameDraft time".trim() }, label = { Text("+ time") })
                        AssistChip(onClick = { lnameDraft = "$lnameDraft heart".trim() }, label = { Text("+ heart") })
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { onSaveNameTemplate(lnameDraft) },
                            modifier = Modifier.testTag("save_lname_button")
                        ) { Text("Save Name") }
                    }

                    OutlinedTextField(
                        value = bioDraft,
                        onValueChange = { bioDraft = it },
                        label = { Text("Bio template (/addbio)") },
                        supportingText = { Text("Tokens: time, DATE (Jalali), heart") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("bio_template_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = { bioDraft = "$bioDraft time".trim() }, label = { Text("+ time") })
                        AssistChip(onClick = { bioDraft = "$bioDraft DATE".trim() }, label = { Text("+ DATE") })
                        AssistChip(onClick = { bioDraft = "$bioDraft heart".trim() }, label = { Text("+ heart") })
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { onSaveBioTemplate(bioDraft) },
                            modifier = Modifier.testTag("save_bio_button")
                        ) { Text("Save Bio") }
                    }
                }
            }
        }

        // Random First Name List (/addrname, /delrname)
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Random First Names (/addrname)", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = rnameDraft,
                        onValueChange = { rnameDraft = it },
                        label = { Text("Comma-separated names (min 3)") },
                        placeholder = { Text("Ali, Reza, Mehdi") },
                        modifier = Modifier.fillMaxWidth().testTag("rname_list_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = {
                            rnameDraft = ""
                            onSaveRnameList("")
                        }) { Text("Clear (/delrname)") }
                        Button(
                            onClick = { onSaveRnameList(rnameDraft) },
                            modifier = Modifier.testTag("save_rname_button")
                        ) { Text("Save Names") }
                    }
                }
            }
        }

        // TimePic Canvas Studio (tpic set, tpic prv, Freshman.ttf)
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
                        Column {
                            Text("TimePic Studio (tpic)", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Uses Freshman.ttf overlay on profile photo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (timePicPreview != null) {
                            OutlinedButton(onClick = {
                                QrAndImageProcessor.shareBitmap(context, timePicPreview, "trself_timepic.png", "Share TimePic")
                            }) {
                                Icon(Icons.Default.Share, contentDescription = "Share TimePic", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share")
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (timePicPreview != null) {
                            Image(
                                bitmap = timePicPreview.asImageBitmap(),
                                contentDescription = "Rendered TimePic canvas",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f).testTag("pick_timepic_photo_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                customUri = null
                                val cfg = TimePicConfig(cordX.toInt(), cordY.toInt(), fontSize.toInt(), colorText, null)
                                onSaveTimePicConfig(cfg, false)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Default Pic")
                        }
                    }

                    Text("X Position: ${cordX.toInt()}", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = cordX,
                        onValueChange = { cordX = it },
                        valueRange = 0f..900f
                    )
                    Text("Y Position: ${cordY.toInt()}", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = cordY,
                        onValueChange = { cordY = it },
                        valueRange = 20f..900f
                    )
                    Text("Font Size: ${fontSize.toInt()} px", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        valueRange = 18f..180f
                    )

                    Text("Overlay Color", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presetColors.forEach { colorName ->
                            FilterChip(
                                selected = colorText.equals(colorName, ignoreCase = true),
                                onClick = { colorText = colorName },
                                label = { Text(colorName) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val cfg = TimePicConfig(cordX.toInt(), cordY.toInt(), fontSize.toInt(), colorText, customUri)
                                onRenderTimePic(cfg, true)
                            },
                            modifier = Modifier.weight(1f).testTag("tpic_prv_button")
                        ) { Text("tpic prv (TEST)") }

                        Button(
                            onClick = {
                                val cfg = TimePicConfig(cordX.toInt(), cordY.toInt(), fontSize.toInt(), colorText, customUri)
                                onSaveTimePicConfig(cfg, false)
                            },
                            modifier = Modifier.weight(1f).testTag("tpic_set_button")
                        ) { Text("Save (tpic set)") }
                    }

                    FilledTonalButton(
                        onClick = onUploadTimePicNow,
                        modifier = Modifier.fillMaxWidth().testTag("upload_timepic_telegram_button")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Apply TimePic to Telegram Profile Now")
                    }
                }
            }
        }
    }
}
