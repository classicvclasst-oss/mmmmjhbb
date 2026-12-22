package com.example.data.remote

import com.example.data.model.CryptoPrice
import com.example.data.model.DomainEntry
import com.example.data.model.FootballLeagueResult
import com.example.data.model.FootballStanding
import com.example.data.model.GitRepoResult
import com.example.data.model.IpInfoResult
import com.example.data.model.WeatherResult
import com.example.data.model.WhoisResult
import com.example.data.model.WikiResult
import com.example.data.model.WorldTimeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class SelfBotNetworkService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun getString(url: String, headers: Map<String, String> = emptyMap()): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val builder = Request.Builder()
                    .url(url)
                    .header("User-Agent", "TRself-Android/0.3")
                headers.forEach { (k, v) -> builder.header(k, v) }
                client.newCall(builder.build()).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code}: ${body.take(160)}")
                    }
                    body
                }
            }
        }

    suspend fun fetchWeather(city: String): Result<WeatherResult> {
        val clean = city.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Please enter a city name"))
        val encoded = URLEncoder.encode(clean, "UTF-8")
        return getString("https://wttr.in/$encoded?format=j1").mapCatching { body ->
            val root = json.parseToJsonElement(body).jsonObject
            val current = root["current_condition"]?.jsonArray?.firstOrNull()?.jsonObject
                ?: error("No weather data found for $clean")
            val desc = current["weatherDesc"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("value")?.jsonPrimitive?.content ?: "Unknown"
            val tempC = current["temp_C"]?.jsonPrimitive?.content ?: "?"
            val feelsC = current["FeelsLikeC"]?.jsonPrimitive?.content ?: tempC
            val humidity = current["humidity"]?.jsonPrimitive?.content ?: "?"
            val wind = current["windspeedKmph"]?.jsonPrimitive?.content ?: "?"
            WeatherResult(
                city = clean,
                condition = desc,
                temperature = "${tempC}°C",
                feelsLike = "${feelsC}°C",
                humidity = "$humidity%",
                windSpeed = "$wind km/h"
            )
        }
    }

    suspend fun fetchCryptoPrices(): Result<List<CryptoPrice>> {
        val targets = listOf(
            Triple("Bitcoin", "BTC", "bitcoin"),
            Triple("Tether", "USDT", "tether"),
            Triple("TRON", "TRX", "tron"),
            Triple("Litecoin", "LTC", "litecoin"),
            Triple("Dogecoin", "DOGE", "dogecoin")
        )
        val ids = targets.joinToString(",") { it.third }
        val url = "https://api.coingecko.com/api/v3/simple/price?ids=$ids&vs_currencies=usd"
        return getString(url).mapCatching { body ->
            val root = json.parseToJsonElement(body).jsonObject
            targets.map { (name, symbol, id) ->
                val price = root[id]?.jsonObject?.get("usd")?.jsonPrimitive?.doubleOrNull ?: 0.0
                CryptoPrice(name = name, symbol = symbol, id = id, usdPrice = price)
            }
        }
    }

    suspend fun fetchIpInfo(ip: String): Result<IpInfoResult> {
        val clean = ip.trim()
        val url = if (clean.isEmpty()) "https://ipinfo.io/json" else "https://ipinfo.io/$clean/json"
        return getString(url).mapCatching { body ->
            val obj = json.parseToJsonElement(body).jsonObject
            IpInfoResult(
                ip = obj["ip"]?.jsonPrimitive?.content ?: clean,
                city = obj["city"]?.jsonPrimitive?.content.orEmpty(),
                region = obj["region"]?.jsonPrimitive?.content.orEmpty(),
                country = obj["country"]?.jsonPrimitive?.content.orEmpty(),
                org = obj["org"]?.jsonPrimitive?.content.orEmpty(),
                timezone = obj["timezone"]?.jsonPrimitive?.content.orEmpty(),
                loc = obj["loc"]?.jsonPrimitive?.content.orEmpty()
            )
        }
    }

    suspend fun fetchGitHubRepo(input: String): Result<GitRepoResult> {
        val trimmed = input.trim().removeSuffix("/")
        val regex = Regex("""github\.com/([\w.\-]+)/([\w.\-]+)""")
        val match = regex.find(trimmed)
        val (owner, repo) = if (match != null) {
            match.groupValues[1] to match.groupValues[2].removeSuffix(".git")
        } else {
            val parts = trimmed.split("/").filter { it.isNotBlank() }
            if (parts.size >= 2) parts[0] to parts[1]
            else return Result.failure(IllegalArgumentException("Enter a GitHub URL or owner/repo"))
        }

        return getString("https://api.github.com/repos/$owner/$repo").mapCatching { body ->
            val obj = json.parseToJsonElement(body).jsonObject
            val branch = obj["default_branch"]?.jsonPrimitive?.content ?: "main"
            val htmlUrl = obj["html_url"]?.jsonPrimitive?.content ?: "https://github.com/$owner/$repo"
            val ownerObj = obj["owner"]?.jsonObject
            GitRepoResult(
                owner = ownerObj?.get("login")?.jsonPrimitive?.content ?: owner,
                ownerUrl = ownerObj?.get("html_url")?.jsonPrimitive?.content ?: "https://github.com/$owner",
                repoName = obj["name"]?.jsonPrimitive?.content ?: repo,
                description = obj["description"]?.jsonPrimitive?.content ?: "No description",
                stars = obj["stargazers_count"]?.jsonPrimitive?.intOrNull ?: 0,
                forks = obj["forks_count"]?.jsonPrimitive?.intOrNull ?: 0,
                language = obj["language"]?.jsonPrimitive?.content ?: "Unknown",
                defaultBranch = branch,
                cloneUrl = obj["clone_url"]?.jsonPrimitive?.content ?: "$htmlUrl.git",
                zipDownloadUrl = "$htmlUrl/archive/refs/heads/$branch.zip",
                htmlUrl = htmlUrl
            )
        }
    }

    suspend fun fetchMtprotoProxies(count: Int = 5): Result<List<String>> {
        val url = "https://yebekhe.github.io/MTProtoCollector/proxy/mtproto.json"
        return getString(url).mapCatching { body ->
            val array = json.parseToJsonElement(body).jsonArray
            val links = array.mapNotNull { el ->
                (el as? JsonObject)?.get("link")?.jsonPrimitive?.content
            }
            if (links.isEmpty()) error("No proxy links available")
            links.shuffled().take(count)
        }
    }

    suspend fun fetchV2rayConfigs(count: Int = 5): Result<List<String>> {
        val url = "https://raw.githubusercontent.com/yebekhe/TelegramV2rayCollector/main/sub/normal/reality"
        return getString(url).mapCatching { body ->
            val configs = body.lineSequence()
                .map { it.trim() }
                .filter { it.startsWith("vless://") || it.startsWith("vmess://") || it.startsWith("trojan://") }
                .toList()
            if (configs.isEmpty()) error("No V2Ray configs found")
            configs.shuffled().take(count)
        }
    }

    suspend fun fetchPersianWiki(query: String): Result<WikiResult> {
        val clean = query.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Enter a search term"))
        val encoded = URLEncoder.encode(clean.replace(" ", "_"), "UTF-8")
        val url = "https://fa.wikipedia.org/api/rest_v1/page/summary/$encoded"
        return getString(url).mapCatching { body ->
            val obj = json.parseToJsonElement(body).jsonObject
            val title = obj["title"]?.jsonPrimitive?.content ?: clean
            val extract = obj["extract"]?.jsonPrimitive?.content ?: "No summary available"
            val pageUrl = obj["content_urls"]?.jsonObject
                ?.get("desktop")?.jsonObject
                ?.get("page")?.jsonPrimitive?.content
                ?: "https://fa.wikipedia.org/wiki/$encoded"
            WikiResult(title = title, summary = extract, pageUrl = pageUrl)
        }
    }

    suspend fun fetchWorldTime(city: String): Result<WorldTimeResult> {
        val clean = city.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Enter a city name"))
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val geoUrl = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1"
        return getString(geoUrl).mapCatching { geoBody ->
            val results = json.parseToJsonElement(geoBody).jsonArray
            val first = results.firstOrNull()?.jsonObject ?: error("Location '$clean' not found")
            val lat = first["lat"]?.jsonPrimitive?.content ?: error("Missing latitude")
            val lon = first["lon"]?.jsonPrimitive?.content ?: error("Missing longitude")
            val displayName = first["display_name"]?.jsonPrimitive?.content ?: clean

            val tzUrl = "https://timeapi.io/api/Time/current/coordinate?latitude=$lat&longitude=$lon"
            val tzBody = getString(tzUrl).getOrThrow()
            val tzObj = json.parseToJsonElement(tzBody).jsonObject
            val tzName = tzObj["timeZone"]?.jsonPrimitive?.content ?: "UTC"
            val dateTime = tzObj["dateTime"]?.jsonPrimitive?.content?.replace("T", " ")?.take(19)
                ?: "${tzObj["date"]?.jsonPrimitive?.content.orEmpty()} ${tzObj["time"]?.jsonPrimitive?.content.orEmpty()}"
            WorldTimeResult(
                city = clean.replaceFirstChar { it.uppercase() },
                timezoneId = tzName,
                formattedTime = dateTime.trim(),
                displayLocation = displayName
            )
        }
    }

    suspend fun checkDomain(domain: String): Result<List<DomainEntry>> {
        val clean = domain.trim().lowercase()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Enter a domain name"))
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val primary = getString("https://api.ineo-team.ir/domainChecker.php?domain=$encoded")
        if (primary.isSuccess) {
            val parsed = runCatching {
                val obj = json.parseToJsonElement(primary.getOrThrow()).jsonObject
                val result = obj["result"]?.jsonObject ?: error("No result field")
                result.values.mapNotNull { entry ->
                    val entryObj = entry.jsonObject
                    val d = entryObj["domain"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val status = entryObj["status"]?.jsonObject?.get("type")?.jsonPrimitive?.content ?: "unknown"
                    DomainEntry(d, status)
                }
            }
            if (parsed.isSuccess && parsed.getOrThrow().isNotEmpty()) {
                return parsed
            }
        }
        // Fallback via RDAP
        return withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("https://rdap.org/domain/$encoded")
                    .header("User-Agent", "TRself-Android/0.3")
                    .build()
                client.newCall(req).execute().use { resp ->
                    when (resp.code) {
                        200 -> listOf(DomainEntry(clean, "Registered / Taken"))
                        404 -> listOf(DomainEntry(clean, "Likely Available"))
                        else -> listOf(DomainEntry(clean, "HTTP ${resp.code}"))
                    }
                }
            }
        }
    }

    suspend fun fetchWhoisRdap(domain: String): Result<WhoisResult> {
        val clean = domain.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore("/")
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Enter a domain name"))
        return getString("https://rdap.org/domain/$clean").mapCatching { body ->
            val obj = json.parseToJsonElement(body).jsonObject
            val statusList = (obj["status"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.content } ?: emptyList()
            val nameservers = (obj["nameservers"] as? JsonArray)?.mapNotNull {
                it.jsonObject["ldhName"]?.jsonPrimitive?.content
            } ?: emptyList()
            val events = (obj["events"] as? JsonArray)?.map { it.jsonObject } ?: emptyList()
            val created = events.firstOrNull { it["eventAction"]?.jsonPrimitive?.content == "registration" }
                ?.get("eventDate")?.jsonPrimitive?.content ?: "N/A"
            val expires = events.firstOrNull { it["eventAction"]?.jsonPrimitive?.content == "expiration" }
                ?.get("eventDate")?.jsonPrimitive?.content ?: "N/A"
            val registrar = (obj["entities"] as? JsonArray)?.firstOrNull()?.jsonObject
                ?.get("vcardArray")?.jsonArray?.getOrNull(1)?.jsonArray
                ?.firstOrNull { it.jsonArray.firstOrNull()?.jsonPrimitive?.content == "fn" }
                ?.jsonArray?.lastOrNull()?.jsonPrimitive?.content ?: "See RDAP"

            WhoisResult(
                domain = obj["ldhName"]?.jsonPrimitive?.content ?: clean,
                registrar = registrar,
                status = statusList.joinToString(", ").ifBlank { "Active" },
                creationDate = created,
                expirationDate = expires,
                nameServers = nameservers
            )
        }
    }

    suspend fun fetchBundesligaStandings(apiToken: String): Result<FootballLeagueResult> {
        if (apiToken.isBlank()) {
            return Result.failure(
                IllegalStateException("Add a free football-data.org API token in Bot Config to fetch live Bundesliga standings.")
            )
        }
        return getString(
            url = "https://api.football-data.org/v4/competitions/BL1/standings",
            headers = mapOf("X-Auth-Token" to apiToken.trim())
        ).mapCatching { body ->
            val obj = json.parseToJsonElement(body).jsonObject
            val leagueName = obj["competition"]?.jsonObject?.get("name")?.jsonPrimitive?.content ?: "Bundesliga"
            val seasonObj = obj["season"]?.jsonObject
            val startYear = seasonObj?.get("startDate")?.jsonPrimitive?.content?.substringBefore("-") ?: ""
            val endYear = seasonObj?.get("endDate")?.jsonPrimitive?.content?.substringBefore("-") ?: ""
            val table = obj["standings"]?.jsonArray?.firstOrNull()?.jsonObject?.get("table")?.jsonArray
                ?: error("No standings table")
            val standings = table.map { row ->
                val r = row.jsonObject
                FootballStanding(
                    position = r["position"]?.jsonPrimitive?.intOrNull ?: 0,
                    teamName = r["team"]?.jsonObject?.get("name")?.jsonPrimitive?.content ?: "Unknown",
                    playedGames = r["playedGames"]?.jsonPrimitive?.intOrNull ?: 0,
                    points = r["points"]?.jsonPrimitive?.intOrNull ?: 0,
                    wins = r["won"]?.jsonPrimitive?.intOrNull ?: 0,
                    draws = r["draw"]?.jsonPrimitive?.intOrNull ?: 0,
                    losses = r["lost"]?.jsonPrimitive?.intOrNull ?: 0
                )
            }
            FootballLeagueResult(leagueName, "$startYear - $endYear", standings)
        }
    }

    suspend fun verifyTelegramBot(botToken: String): Result<String> {
        val token = botToken.trim()
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Bot token is empty"))
        return getString("https://api.telegram.org/bot$token/getMe").mapCatching { body ->
            val obj = json.parseToJsonElement(body).jsonObject
            val ok = obj["ok"]?.jsonPrimitive?.content == "true"
            if (!ok) error("Invalid Telegram bot token")
            val result = obj["result"]?.jsonObject
            val username = result?.get("username")?.jsonPrimitive?.content ?: "bot"
            val firstName = result?.get("first_name")?.jsonPrimitive?.content ?: "Helper Bot"
            "$firstName (@$username)"
        }
    }

    suspend fun sendTelegramMessage(botToken: String, chatId: String, text: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val token = botToken.trim()
                val targetChat = chatId.trim()
                require(token.isNotEmpty() && targetChat.isNotEmpty()) {
                    "Configure Bot Token & Admin User ID in Bot Settings first."
                }
                val payload = JSONObject().apply {
                    put("chat_id", targetChat)
                    put("text", text)
                }.toString()
                val req = Request.Builder()
                    .url("https://api.telegram.org/bot$token/sendMessage")
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Telegram API HTTP ${resp.code}: ${resp.body?.string()?.take(140)}")
                    }
                }
            }
        }
}
