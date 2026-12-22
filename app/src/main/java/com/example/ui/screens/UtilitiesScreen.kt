package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

private enum class UtilityCategory(val label: String) {
    ALL("All Tools"),
    NETWORK("Network & APIs"),
    MEDIA("QR, Photo & TTS"),
    TEXT("Text, Time & TV")
}

@Composable
fun UtilitiesScreen(
    weatherState: UiState<WeatherResult>,
    cryptoState: UiState<List<CryptoPrice>>,
    ipState: UiState<IpInfoResult>,
    gitState: UiState<GitRepoResult>,
    proxyState: UiState<List<String>>,
    v2rayState: UiState<List<String>>,
    domainState: UiState<List<DomainEntry>>,
    whoisState: UiState<WhoisResult>,
    worldTimeState: UiState<WorldTimeResult>,
    wikiState: UiState<WikiResult>,
    footballState: UiState<FootballLeagueResult>,
    generatedQrBitmap: Bitmap?,
    decodedQrResult: String?,
    filteredBitmap: Bitmap?,
    gradualText: String,
    onFetchWeather: (String) -> Unit,
    onFetchCrypto: () -> Unit,
    onFetchIp: (String) -> Unit,
    onFetchGit: (String) -> Unit,
    onFetchProxies: () -> Unit,
    onFetchV2ray: () -> Unit,
    onCheckDomain: (String) -> Unit,
    onFetchWhois: (String) -> Unit,
    onGenerateQr: (String) -> Unit,
    onDecodeQrUri: (Uri) -> Unit,
    onApplyColorFilter: (Uri, String) -> Unit,
    onSpeakEnglish: (String) -> Unit,
    onFetchWorldTime: (String) -> Unit,
    onFetchWiki: (String) -> Unit,
    onFetchFootball: () -> Unit,
    onAnimateGmsg: (String) -> Unit,
    onConvertDate: (String) -> String,
    onCopyMessage: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(UtilityCategory.ALL) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(UtilityCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label) },
                    modifier = Modifier.testTag("utility_cat_${cat.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (selectedCategory == UtilityCategory.ALL || selectedCategory == UtilityCategory.NETWORK) {
                item {
                    NetworkUtilitiesCards(
                        weatherState = weatherState,
                        cryptoState = cryptoState,
                        ipState = ipState,
                        gitState = gitState,
                        proxyState = proxyState,
                        v2rayState = v2rayState,
                        domainState = domainState,
                        whoisState = whoisState,
                        onFetchWeather = onFetchWeather,
                        onFetchCrypto = onFetchCrypto,
                        onFetchIp = onFetchIp,
                        onFetchGit = onFetchGit,
                        onFetchProxies = onFetchProxies,
                        onFetchV2ray = onFetchV2ray,
                        onCheckDomain = onCheckDomain,
                        onFetchWhois = onFetchWhois,
                        onCopyText = onCopyMessage
                    )
                }
            }
            if (selectedCategory == UtilityCategory.ALL || selectedCategory == UtilityCategory.MEDIA) {
                item {
                    MediaAndQrUtilitiesCards(
                        generatedQrBitmap = generatedQrBitmap,
                        decodedQrResult = decodedQrResult,
                        filteredBitmap = filteredBitmap,
                        onGenerateQr = onGenerateQr,
                        onDecodeQrUri = onDecodeQrUri,
                        onApplyColorFilter = onApplyColorFilter,
                        onSpeakEnglish = onSpeakEnglish
                    )
                }
            }
            if (selectedCategory == UtilityCategory.ALL || selectedCategory == UtilityCategory.TEXT) {
                item {
                    TextAndRegionalUtilitiesCards(
                        worldTimeState = worldTimeState,
                        wikiState = wikiState,
                        footballState = footballState,
                        gradualText = gradualText,
                        onFetchWorldTime = onFetchWorldTime,
                        onFetchWiki = onFetchWiki,
                        onFetchFootball = onFetchFootball,
                        onAnimateGmsg = onAnimateGmsg,
                        onConvertDate = onConvertDate
                    )
                }
            }
            item {
                Text(
                    text = "All network tools query live endpoints directly from your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
    }
}
