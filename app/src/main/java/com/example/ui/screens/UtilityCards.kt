package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CryptoPrice
import com.example.data.model.DomainEntry
import com.example.data.model.FootballLeagueResult
import com.example.data.model.GitRepoResult
import com.example.data.model.IpInfoResult
import com.example.data.model.UiState
import com.example.data.model.WeatherResult
import com.example.data.model.WhoisResult
import com.example.data.model.WikiResult
import com.example.data.model.WorldTimeResult
import com.example.domain.HelperCatalog
import com.example.domain.JalaliDate
import com.example.domain.QrAndImageProcessor
import com.example.domain.SafeMathEvaluator
import java.security.SecureRandom
import kotlin.random.Random

@Composable
fun NetworkUtilitiesCards(
    weatherState: UiState<WeatherResult>,
    cryptoState: UiState<List<CryptoPrice>>,
    ipState: UiState<IpInfoResult>,
    gitState: UiState<GitRepoResult>,
    proxyState: UiState<List<String>>,
    v2rayState: UiState<List<String>>,
    domainState: UiState<List<DomainEntry>>,
    whoisState: UiState<WhoisResult>,
    onFetchWeather: (String) -> Unit,
    onFetchCrypto: () -> Unit,
    onFetchIp: (String) -> Unit,
    onFetchGit: (String) -> Unit,
    onFetchProxies: () -> Unit,
    onFetchV2ray: () -> Unit,
    onCheckDomain: (String) -> Unit,
    onFetchWhois: (String) -> Unit,
    onCopyText: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }

    var cityInput by remember { mutableStateOf("Tehran") }
    var ipInput by remember { mutableStateOf("8.8.8.8") }
    var gitInput by remember { mutableStateOf("MhdiTaheri/TelegramSelf") }
    var domainInput by remember { mutableStateOf("example.com") }

    // Weather Card
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Weather (/weather)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = cityInput,
                    onValueChange = { cityInput = it },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("weather_city_input")
                )
                Button(onClick = { onFetchWeather(cityInput) }, modifier = Modifier.testTag("weather_fetch_button")) {
                    Text("Check")
                }
            }
            when (weatherState) {
                UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(20.dp))
                is UiState.Success -> {
                    val w = weatherState.data
                    Text(
                        "${w.city}: ${w.condition} • ${w.temperature} (Feels ${w.feelsLike}) • Humidity ${w.humidity} • Wind ${w.windSpeed}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                is UiState.Error -> Text(weatherState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                UiState.Idle -> Unit
            }
        }
    }

    // Crypto Prices Card
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Crypto Prices (/Scrypto)", style = MaterialTheme.typography.titleMedium)
                FilledTonalButton(onClick = onFetchCrypto, modifier = Modifier.testTag("crypto_fetch_button")) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Fetch")
                }
            }
            when (cryptoState) {
                UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(20.dp))
                is UiState.Success -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    cryptoState.data.forEach { coin ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${coin.name} (${coin.symbol})", style = MaterialTheme.typography.bodyMedium)
                            Text("$${coin.usdPrice}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                is UiState.Error -> Text(cryptoState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                UiState.Idle -> Text("Tap Fetch for live BTC, USDT, TRX, LTC, DOGE USD prices.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    // Proxy & V2Ray Collector
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Proxies & V2Ray (/Sproxy, /Sv2ray)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onFetchProxies, modifier = Modifier.weight(1f).testTag("fetch_proxies_button")) {
                    Text("MTProto Proxies")
                }
                FilledTonalButton(onClick = onFetchV2ray, modifier = Modifier.weight(1f).testTag("fetch_v2ray_button")) {
                    Text("VLESS Configs")
                }
            }
            listOf("MTProto Proxies" to proxyState, "VLESS Configs" to v2rayState).forEach { (title, state) ->
                when (state) {
                    UiState.Loading -> Text("Fetching $title...", style = MaterialTheme.typography.bodySmall)
                    is UiState.Error -> Text("$title: ${state.message}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is UiState.Success -> state.data.forEachIndexed { idx, link ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${idx + 1}. $link", style = MaterialTheme.typography.labelSmall, maxLines = 2, modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    clipboard.setPrimaryClip(ClipData.newPlainText("NIG SELF", link))
                                    onCopyText("Copied item ${idx + 1}")
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy config", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    UiState.Idle -> Unit
                }
            }
        }
    }

    // GitHub Repo Inspector (/Ggit)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("GitHub Repo Inspector (/Ggit)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = gitInput,
                    onValueChange = { gitInput = it },
                    label = { Text("owner/repo or URL") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onFetchGit(gitInput) }) { Text("Inspect") }
            }
            when (gitState) {
                UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(20.dp))
                is UiState.Success -> {
                    val g = gitState.data
                    Text("${g.owner}/${g.repoName} • ⭐ ${g.stars} • ${g.language}", style = MaterialTheme.typography.titleSmall)
                    Text(g.description, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            clipboard.setPrimaryClip(ClipData.newPlainText("Git Clone", "git clone ${g.cloneUrl}"))
                            onCopyText("Clone command copied")
                        }) { Text("Copy Clone") }
                        FilledTonalButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(g.zipDownloadUrl)))
                        }) { Text("Download ZIP") }
                    }
                }
                is UiState.Error -> Text(gitState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                UiState.Idle -> Unit
            }
        }
    }

    // IP & Domain / WHOIS
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("IP & Domain Tools (getip, /chkdomain, /whois)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = ipInput,
                    onValueChange = { ipInput = it },
                    label = { Text("IP Address") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onFetchIp(ipInput) }) { Text("Get IP") }
            }
            when (ipState) {
                UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp))
                is UiState.Success -> {
                    val info = ipState.data
                    Text("${info.ip} • ${info.city}, ${info.region}, ${info.country}\nOrg: ${info.org}", style = MaterialTheme.typography.bodySmall)
                }
                is UiState.Error -> Text(ipState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                UiState.Idle -> Unit
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = { domainInput = it },
                    label = { Text("Domain") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(onClick = { onCheckDomain(domainInput) }) { Text("Check") }
                OutlinedButton(onClick = { onFetchWhois(domainInput) }) { Text("WHOIS") }
            }
            if (domainState is UiState.Success) {
                domainState.data.forEach { d ->
                    Text("${d.domain}: ${d.status}", style = MaterialTheme.typography.bodySmall)
                }
            } else if (domainState is UiState.Error) {
                Text(domainState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (whoisState is UiState.Success) {
                val w = whoisState.data
                Text("WHOIS ${w.domain} • Registrar: ${w.registrar}\nCreated: ${w.creationDate}\nExpires: ${w.expirationDate}", style = MaterialTheme.typography.bodySmall)
            } else if (whoisState is UiState.Error) {
                Text(whoisState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaAndQrUtilitiesCards(
    generatedQrBitmap: Bitmap?,
    decodedQrResult: String?,
    filteredBitmap: Bitmap?,
    onGenerateQr: (String) -> Unit,
    onDecodeQrUri: (Uri) -> Unit,
    onApplyColorFilter: (Uri, String) -> Unit,
    onSpeakEnglish: (String) -> Unit
) {
    val context = LocalContext.current
    var qrInput by remember { mutableStateOf("https://t.me/") }
    var ttsInput by remember { mutableStateOf("Hello from NIG SELF") }
    var selectedFilterColor by remember { mutableStateOf("blue") }
    var pickedFilterUri by remember { mutableStateOf<Uri?>(null) }

    val qrImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onDecodeQrUri(uri)
    }

    val colorImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedFilterUri = uri
            onApplyColorFilter(uri, selectedFilterColor)
        }
    }

    // QR Code Studio (sqr, readqr)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("QR Studio (sqr & readqr)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = qrInput,
                    onValueChange = { qrInput = it },
                    label = { Text("Text or URL") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("qr_text_input")
                )
                Button(onClick = { onGenerateQr(qrInput) }, modifier = Modifier.testTag("qr_generate_button")) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Make")
                }
            }
            if (generatedQrBitmap != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        bitmap = generatedQrBitmap.asImageBitmap(),
                        contentDescription = "Generated QR code",
                        modifier = Modifier.size(120.dp)
                    )
                    OutlinedButton(onClick = {
                        QrAndImageProcessor.shareBitmap(context, generatedQrBitmap, "trself_qr.png", "Share QR Code")
                    }) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share QR")
                    }
                }
            }
            FilledTonalButton(onClick = {
                qrImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Decode QR from Image (readqr)")
            }
            if (!decodedQrResult.isNullOrBlank()) {
                Text("Decoded: $decodedQrResult", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }

    // Color Filter (/setcolor)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Photo Color Filter (/setcolor)", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QrAndImageProcessor.FILTER_COLORS.keys.forEach { colorName ->
                    FilterChip(
                        selected = selectedFilterColor == colorName,
                        onClick = {
                            selectedFilterColor = colorName
                            pickedFilterUri?.let { onApplyColorFilter(it, colorName) }
                        },
                        label = { Text(colorName) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = {
                    colorImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Photo")
                }
                if (filteredBitmap != null) {
                    OutlinedButton(onClick = {
                        QrAndImageProcessor.shareBitmap(context, filteredBitmap, "filtered_$selectedFilterColor.png", "Share Filtered Photo")
                    }) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            }
            if (filteredBitmap != null) {
                Image(
                    bitmap = filteredBitmap.asImageBitmap(),
                    contentDescription = "Color filtered image",
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                )
            }
        }
    }

    // Text-to-Speech (/orcen)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Voice Synthesis (/orcen)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = ttsInput,
                    onValueChange = { ttsInput = it },
                    label = { Text("English text") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onSpeakEnglish(ttsInput) }) {
                    Icon(Icons.Default.RecordVoiceOver, contentDescription = "Speak")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextAndRegionalUtilitiesCards(
    worldTimeState: UiState<WorldTimeResult>,
    wikiState: UiState<WikiResult>,
    footballState: UiState<FootballLeagueResult>,
    gradualText: String,
    onFetchWorldTime: (String) -> Unit,
    onFetchWiki: (String) -> Unit,
    onFetchFootball: () -> Unit,
    onAnimateGmsg: (String) -> Unit,
    onConvertDate: (String) -> String
) {
    val context = LocalContext.current
    var worldCityInput by remember { mutableStateOf("London") }
    var wikiInput by remember { mutableStateOf("تهران") }
    var dateInput by remember { mutableStateOf("2026/12/12") }
    var convertedDate by remember { mutableStateOf("") }
    var calcInput by remember { mutableStateOf("(125 * 4) + 50") }
    var calcResult by remember { mutableStateOf("") }
    var generatedPass by remember { mutableStateOf("") }
    var randRangeOutput by remember { mutableStateOf("") }
    var gmsgInput by remember { mutableStateOf("NIG SELF Online") }

    // World Time & Jalali Date (/time, /tarikh, /Convertdate)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("World Time & Jalali Calendar", style = MaterialTheme.typography.titleMedium)
            val today = remember { JalaliDate.today() }
            Text("Today (/tarikh): ${today.formatReadable()} (${today.formatPersianReadable()})", style = MaterialTheme.typography.bodyMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text("Gregorian (yyyy/mm/dd)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(onClick = { convertedDate = onConvertDate(dateInput) }) { Text("Convert") }
            }
            if (convertedDate.isNotEmpty()) {
                Text(convertedDate, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = worldCityInput,
                    onValueChange = { worldCityInput = it },
                    label = { Text("City (/time)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onFetchWorldTime(worldCityInput) }) { Text("Time") }
            }
            when (worldTimeState) {
                UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp))
                is UiState.Success -> Text("${worldTimeState.data.city}: ${worldTimeState.data.formattedTime} (${worldTimeState.data.timezoneId})", style = MaterialTheme.typography.bodySmall)
                is UiState.Error -> Text(worldTimeState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                UiState.Idle -> Unit
            }
        }
    }

    // Calculator, Password & Gradual Message (/calc, /pass, /randnum, /gmsg)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Quick Math, Password & /gmsg", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = calcInput,
                    onValueChange = { calcInput = it },
                    label = { Text("Expression (/calc)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    calcResult = runCatching {
                        val r = SafeMathEvaluator.evaluate(calcInput)
                        if (r % 1.0 == 0.0) r.toLong().toString() else r.toString()
                    }.getOrElse { "Error: ${it.message}" }
                }) { Text("=") }
            }
            if (calcResult.isNotEmpty()) {
                Text("Result: $calcResult", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = {
                    val alpha = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
                    val sr = SecureRandom()
                    generatedPass = buildString(12) { repeat(12) { append(alpha[sr.nextInt(alpha.length)]) } }
                }) { Text("Generate /pass") }
                OutlinedButton(onClick = {
                    randRangeOutput = "Random (1-100): ${Random.nextInt(1, 101)}"
                }) { Text("/randnum 1-100") }
            }
            if (generatedPass.isNotEmpty()) Text("Password: $generatedPass", style = MaterialTheme.typography.labelMedium)
            if (randRangeOutput.isNotEmpty()) Text(randRangeOutput, style = MaterialTheme.typography.labelMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = gmsgInput,
                    onValueChange = { gmsgInput = it },
                    label = { Text("Gradual message (/gmsg)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(onClick = { onAnimateGmsg(gmsgInput) }) { Text("Play") }
            }
            if (gradualText.isNotEmpty()) {
                Text(gradualText, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }

    // Persian Wikipedia (/wiki) & Bundesliga (/sfootball)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Persian Wikipedia (/wiki) & Bundesliga (/sfootball)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = wikiInput,
                    onValueChange = { wikiInput = it },
                    label = { Text("Query (FA)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onFetchWiki(wikiInput) }) { Text("Wiki") }
            }
            when (wikiState) {
                UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp))
                is UiState.Success -> {
                    Text(wikiState.data.title, style = MaterialTheme.typography.titleSmall)
                    Text(wikiState.data.summary, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                }
                is UiState.Error -> Text(wikiState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                UiState.Idle -> Unit
            }

            FilledTonalButton(onClick = onFetchFootball) { Text("Load Bundesliga Standings (/sfootball)") }
            when (footballState) {
                UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp))
                is UiState.Success -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${footballState.data.leagueName} (${footballState.data.season})", style = MaterialTheme.typography.titleSmall)
                    footballState.data.standings.take(8).forEach { team ->
                        Text("${team.position}. ${team.teamName} — ${team.points} pts", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is UiState.Error -> Text(footballState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                UiState.Idle -> Unit
            }
        }
    }

    // Live Iranian TV Channels (Stv)
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Live TV Channels (Stv)", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HelperCatalog.TV_CHANNELS.forEach { channel ->
                    AssistChip(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(channel.url)))
                        },
                        label = { Text(channel.name) },
                        leadingIcon = {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        }
    }
}
