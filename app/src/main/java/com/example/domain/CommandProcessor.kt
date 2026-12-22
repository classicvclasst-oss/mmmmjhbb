package com.example.domain

import com.example.data.model.ChatActionMode
import com.example.data.model.FontMode
import com.example.data.repository.SelfBotRepository
import java.security.SecureRandom
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.random.Random

data class CommandExecutionResult(
    val output: String,
    val isError: Boolean = false,
    val qrPayload: String? = null,
    val speakText: String? = null,
    val gradualMessage: String? = null,
    val isCommandMatch: Boolean = true
)

class CommandProcessor(
    private val repository: SelfBotRepository,
    private val appStartTimeMillis: Long
) {
    private val secureRandom = SecureRandom()
    private val passwordAlphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

    suspend fun execute(rawInput: String): CommandExecutionResult {
        val input = rawInput.trim()
        if (input.isEmpty()) {
            return CommandExecutionResult("Enter a command (e.g. /check, /tarikh, /Scrypto, /help 1).", isError = true)
        }

        val lower = input.lowercase()

        // Settings toggles (exact patterns from main.py)
        when (lower) {
            "timename on" -> {
                repository.setTimeNameEnabled(true)
                return CommandExecutionResult("❈ Time Name Activated!")
            }
            "timename off" -> {
                repository.setTimeNameEnabled(false)
                return CommandExecutionResult("❈ Time Name DeActivated!")
            }
            "timepic on" -> {
                repository.setTimePicEnabled(true)
                return CommandExecutionResult("❈ Time Pic Activated!")
            }
            "timepic off" -> {
                repository.setTimePicEnabled(false)
                return CommandExecutionResult("❈ Time Pic DeActivated!")
            }
            "bio on" -> {
                repository.setBioEnabled(true)
                return CommandExecutionResult("❈ Bio Activated!")
            }
            "bio off" -> {
                repository.setBioEnabled(false)
                return CommandExecutionResult("❈ Bio DeActivated!")
            }
            "heart on" -> {
                repository.setHeartEnabled(true)
                return CommandExecutionResult("❈ Heart Activated!")
            }
            "heart off" -> {
                repository.setHeartEnabled(false)
                return CommandExecutionResult("❈ Heart DeActivated!")
            }
            "rname on" -> {
                repository.setRnameEnabled(true)
                return CommandExecutionResult("❈ Rname Activated!")
            }
            "rname off" -> {
                repository.setRnameEnabled(false)
                return CommandExecutionResult("❈ Rname DeActivated!")
            }
            "default on" -> {
                repository.setFontMode(FontMode.DEFAULT)
                return CommandExecutionResult("❈ Default Mode Activated!")
            }
            "bold on" -> {
                repository.setFontMode(FontMode.BOLD)
                return CommandExecutionResult("❈ Bold Mode Activated!")
            }
            "mono on" -> {
                repository.setFontMode(FontMode.MONO)
                return CommandExecutionResult("❈ Mono Mode Activated!")
            }
            "mini on" -> {
                repository.setFontMode(FontMode.MINI)
                return CommandExecutionResult("❈ Mini Mode Activated!")
            }
            "rnd on" -> {
                repository.setFontMode(FontMode.RND)
                return CommandExecutionResult("❈ Random Font Mode Activated!")
            }
            "typing on" -> {
                repository.setChatActionMode(ChatActionMode.TYPING)
                return CommandExecutionResult("❈ Start typing mode now.")
            }
            "typing off", "sticker off", "gaming off" -> {
                repository.setChatActionMode(ChatActionMode.NONE)
                return CommandExecutionResult("❈ Chat presence mode stopped.")
            }
            "sticker on" -> {
                repository.setChatActionMode(ChatActionMode.STICKER)
                return CommandExecutionResult("❈ Start sticker mode now.")
            }
            "gaming on" -> {
                repository.setChatActionMode(ChatActionMode.GAME)
                return CommandExecutionResult("❈ Start game mode now.")
            }
            "see rname" -> {
                val list = repository.currentSettings().rnameList
                return CommandExecutionResult(
                    if (list.isEmpty()) "❈ Rnames: (empty)" else "❈ Rnames:\n${list.joinToString(", ")}"
                )
            }
            "see bio" -> {
                val bio = repository.currentSettings().bioTemplate
                return CommandExecutionResult("❈ Your Bio:\n$bio")
            }
            "see lname" -> {
                val lname = repository.currentSettings().nameTemplate
                return CommandExecutionResult("❈ Your Last Name:\n$lname")
            }
        }

        // System status commands
        if (lower == "/check") {
            val elapsedSec = (System.currentTimeMillis() - appStartTimeMillis) / 1000
            val days = elapsedSec / 86400
            val hours = (elapsedSec % 86400) / 3600
            val mins = (elapsedSec % 3600) / 60
            val secs = elapsedSec % 60
            return CommandExecutionResult(
                "Bot is online :)\nUptime is: $days days $hours hours $mins minutes $secs seconds"
            )
        }

        if (lower == "/ping") {
            val t0 = System.nanoTime()
            val dtMs = (System.nanoTime() - t0) / 1_000_000.0
            return CommandExecutionResult("❈ Pong! Response time: ${"%.2f".format(dtMs)} ms")
        }

        if (lower == "/mem") {
            val rt = Runtime.getRuntime()
            val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
            val maxMb = rt.maxMemory() / (1024 * 1024)
            return CommandExecutionResult("❈ MEMORY USAGE: $usedMb MB / $maxMb MB")
        }

        if (lower == "/tarikh") {
            val jalali = JalaliCalendarHelper.today(repository.currentSettings().botConfig.timezoneId)
            return CommandExecutionResult("❈ Today is: ${jalali.formatReadable()}\nNumeric: ${jalali.formatNumeric()}\nشمسی: ${jalali.formatPersianReadable()}")
        }

        if (lower.startsWith("/convertdate")) {
            val arg = input.substringAfter(" ", "").trim()
            if (arg.isEmpty()) {
                return CommandExecutionResult("❈ Usage: /Convertdate yyyy/mm/dd", isError = true)
            }
            return runCatching {
                val parsed = LocalDate.parse(arg, DateTimeFormatter.ofPattern("yyyy/M/d"))
                val jalali = JalaliDate.fromGregorian(parsed)
                CommandExecutionResult("❈ Converted date: ${jalali.formatNumeric()} (${jalali.formatPersianReadable()})")
            }.getOrElse {
                CommandExecutionResult("❈ Invalid date format. Use yyyy/mm/dd", isError = true)
            }
        }

        if (lower.startsWith("/addbio ")) {
            val bio = input.substringAfter(" ").trim()
            repository.setBioTemplate(bio)
            return CommandExecutionResult("❈ Your bio template has been updated to: $bio")
        }

        if (lower.startsWith("/addlname ")) {
            val lname = input.substringAfter(" ").trim()
            repository.setNameTemplate(lname)
            return CommandExecutionResult("❈ Your lname template has been updated to: $lname")
        }

        if (lower.startsWith("/addrname ")) {
            val items = input.substringAfter(" ").split(",").map { it.trim() }.filter { it.isNotEmpty() }
            return if (items.size >= 3) {
                repository.setRnameList(items)
                CommandExecutionResult("❈ Your rname list has been updated to: ${items.joinToString(", ")}")
            } else {
                CommandExecutionResult("❈ Please provide at least 3 comma-separated names.", isError = true)
            }
        }

        if (lower == "/delrname") {
            repository.setRnameList(emptyList())
            return CommandExecutionResult("❈ The list of names has been cleared.")
        }

        if (lower == "/pass") {
            val pass = buildString(12) {
                repeat(12) { append(passwordAlphabet[secureRandom.nextInt(passwordAlphabet.length)]) }
            }
            return CommandExecutionResult("❈ Random Password: $pass")
        }

        if (lower.startsWith("/randnum")) {
            val arg = input.substringAfter(" ", "").trim()
            val parts = arg.split("-")
            if (parts.size == 2) {
                val a = parts[0].trim().toIntOrNull()
                val b = parts[1].trim().toIntOrNull()
                if (a != null && b != null) {
                    val min = minOf(a, b)
                    val max = maxOf(a, b)
                    val num = Random.nextInt(min, max + 1)
                    return CommandExecutionResult("❈ Random number ($min–$max): $num")
                }
            }
            return CommandExecutionResult("❈ Usage: /randnum 1-100", isError = true)
        }

        if (lower.startsWith("/calc")) {
            val expr = input.substringAfter(" ", "").trim()
            return runCatching {
                val res = SafeMathEvaluator.evaluate(expr)
                val formatted = if (res % 1.0 == 0.0) res.toLong().toString() else res.toString()
                CommandExecutionResult("$expr = $formatted")
            }.getOrElse {
                CommandExecutionResult("❈ Sorry, I couldn't evaluate the expression: ${it.message}", isError = true)
            }
        }

        if (lower.startsWith("/sreplace")) {
            val body = input.substringAfter(" ", "").trim()
            val splitPipe = body.split("|", limit = 2)
            val keys = splitPipe[0].split(",")
            if (keys.size == 2 && splitPipe.size == 2) {
                val k1 = keys[0].trim()
                val k2 = keys[1].trim()
                val replaced = splitPipe[1].trim().replace(k1, k2)
                return CommandExecutionResult(replaced)
            }
            return CommandExecutionResult("❈ Usage: /sreplace old,new | text to replace", isError = true)
        }

        if (lower.startsWith("/gmsg ")) {
            val msg = input.substringAfter(" ").trim()
            return CommandExecutionResult("Animating message: $msg 💚", gradualMessage = msg)
        }

        if (lower.startsWith("/orcen ")) {
            val text = input.substringAfter(" ").trim()
            return CommandExecutionResult("❈ Speaking voice message: \"$text\"", speakText = text)
        }

        // Timers
        if (lower.startsWith("newtimer ")) {
            val name = input.substringAfter(" ").trim()
            if (name.isEmpty()) return CommandExecutionResult("❈ Provide a timer name.", isError = true)
            repository.createTimer(name)
            return CommandExecutionResult("❈ Timer '$name' created.")
        }

        if (lower.startsWith("deltimer ")) {
            val name = input.substringAfter(" ").trim()
            val deleted = repository.deleteTimer(name)
            return CommandExecutionResult(
                if (deleted) "❈ Timer '$name' deleted." else "❈ Timer '$name' not found.",
                isError = !deleted
            )
        }

        if (lower == "timers") {
            val timers = repository.getTimersOnce()
            if (timers.isEmpty()) return CommandExecutionResult("❈ No timers found.")
            val now = System.currentTimeMillis()
            val lines = timers.mapIndexed { idx, timer ->
                val sec = ((now - timer.createdAtMillis) / 1000).coerceAtLeast(0)
                val d = sec / 86400
                val h = (sec % 86400) / 3600
                val m = (sec % 3600) / 60
                val s = sec % 60
                "${idx + 1} - ${timer.name}: $d days, $h hours, $m minutes, $s seconds"
            }
            return CommandExecutionResult("List of saved Timers:\n" + lines.joinToString("\n"))
        }

        if (lower == "clean timers") {
            repository.cleanTimers()
            return CommandExecutionResult("❈ Timers cleaned.")
        }

        // Fast Replies
        if (lower.startsWith("/freplay")) {
            val body = input.substringAfter(" ", "").trim()
            if (body.lowercase().startsWith("add")) {
                val arg = body.drop(3).trim()
                val parts = arg.split(",", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank()) {
                    repository.addFastReply(parts[0], parts[1])
                    return CommandExecutionResult("❈ Fast reply added: ${parts[0].trim()} -> ${parts[1].trim()}")
                }
                return CommandExecutionResult("❈ Format: /Freplay add [keyword],[reply]", isError = true)
            } else if (body.lowercase().startsWith("remove")) {
                val keyword = body.drop(6).trim()
                val removed = repository.removeFastReply(keyword)
                return CommandExecutionResult(
                    if (removed) "❈ Fast reply removed: $keyword" else "❈ No fast reply found for '$keyword'",
                    isError = !removed
                )
            }
            return CommandExecutionResult("❈ Format: /Freplay add [key],[reply] or /Freplay remove [key]", isError = true)
        }

        if (lower == "/lreplay") {
            val list = repository.getFastRepliesOnce()
            if (list.isEmpty()) return CommandExecutionResult("❈ No fast replies available.")
            return CommandExecutionResult(
                "❈ Fast Replies:\n" + list.joinToString("\n") { "- ${it.keyword}: ${it.replyText}" }
            )
        }

        // Moderation Lists
        if (lower.startsWith("/silent ")) {
            val user = input.substringAfter(" ").trim()
            repository.addSilentUser(user, "PRIVATE")
            return CommandExecutionResult("❈ User '$user' added to private silent mode.")
        }
        if (lower.startsWith("/unsilent ")) {
            val user = input.substringAfter(" ").trim()
            val ok = repository.removeSilentUser(user, "PRIVATE")
            return CommandExecutionResult(if (ok) "❈ User '$user' removed from silent mode." else "❈ User not in silent list.", isError = !ok)
        }
        if (lower.startsWith("/gsilent ")) {
            val user = input.substringAfter(" ").trim()
            repository.addSilentUser(user, "GROUP")
            return CommandExecutionResult("❈ User '$user' added to group silent list.")
        }
        if (lower.startsWith("/gunsilent ")) {
            val user = input.substringAfter(" ").trim()
            val ok = repository.removeSilentUser(user, "GROUP")
            return CommandExecutionResult(if (ok) "❈ User '$user' unsilenced in group." else "❈ User not in group silent list.", isError = !ok)
        }
        if (lower.startsWith("/promote ")) {
            val user = input.substringAfter(" ").trim()
            repository.promoteAdmin(user)
            return CommandExecutionResult("❈ User '$user' promoted to helper admin.")
        }
        if (lower.startsWith("/demote ")) {
            val user = input.substringAfter(" ").trim()
            val ok = repository.demoteAdmin(user)
            return CommandExecutionResult(if (ok) "❈ User '$user' demoted from admin." else "❈ User is not an admin.", isError = !ok)
        }

        // QR Code
        if (lower.startsWith("sqr ") || lower.startsWith("به qr ")) {
            val payload = input.replace(Regex("^(?i)(sqr|به qr)\\s*"), "").trim()
            return if (payload.isNotEmpty()) {
                CommandExecutionResult("❈ QR code created for: $payload", qrPayload = payload)
            } else {
                CommandExecutionResult("❈ Provide text after sqr", isError = true)
            }
        }

        // Live TV
        if (lower == "stv") {
            val lines = HelperCatalog.TV_CHANNELS.joinToString("\n") { "• ${it.name}: ${it.url}" }
            return CommandExecutionResult("Live Iranian TV Channels:\n\n$lines")
        }

        // Help pages
        if (lower == "/help" || lower.startsWith("/help ")) {
            val pageNum = input.substringAfter(" ", "1").trim().toIntOrNull()?.coerceIn(1, 4) ?: 1
            val page = HelperCatalog.HELPER_PAGES.first { it.pageNumber == pageNum }
            val text = buildString {
                appendLine("Help Page ${page.romanNumeral} — ${page.title}:")
                page.commands.forEach { doc ->
                    appendLine("• ${doc.syntax} — ${doc.descriptionEn}")
                }
            }
            return CommandExecutionResult(text.trim())
        }

        // Logout
        if (lower == "/logout") {
            repository.clearBotSession()
            return CommandExecutionResult("❈ Bot session credentials cleared.")
        }

        // Network Utilities
        if (lower.startsWith("/weather")) {
            val city = input.substringAfter(" ", "").trim()
            return repository.network.fetchWeather(city).fold(
                onSuccess = {
                    CommandExecutionResult("❈ Current weather in ${it.city}:\nCondition: ${it.condition}\nTemperature: ${it.temperature} (Feels like ${it.feelsLike})\nHumidity: ${it.humidity}\nWind: ${it.windSpeed}")
                },
                onFailure = { CommandExecutionResult("❈ Weather error: ${it.message}", isError = true) }
            )
        }

        if (lower == "/scrypto") {
            return repository.network.fetchCryptoPrices().fold(
                onSuccess = { list ->
                    val body = list.joinToString("\n") { "${it.name} (${it.symbol}): $${it.usdPrice}" }
                    CommandExecutionResult("Cryptocurrency Prices:\n$body")
                },
                onFailure = { CommandExecutionResult("❈ Crypto fetch error: ${it.message}", isError = true) }
            )
        }

        if (lower.startsWith("getip")) {
            val ip = input.substringAfter(" ", "").trim()
            return repository.network.fetchIpInfo(ip).fold(
                onSuccess = {
                    CommandExecutionResult("IP: ${it.ip}\nCity: ${it.city}\nRegion: ${it.region}\nCountry: ${it.country}\nOrg: ${it.org}\nTimezone: ${it.timezone}")
                },
                onFailure = { CommandExecutionResult("❈ IP lookup error: ${it.message}", isError = true) }
            )
        }

        if (lower.startsWith("/ggit")) {
            val arg = input.substringAfter(" ", "").trim()
            return repository.network.fetchGitHubRepo(arg).fold(
                onSuccess = {
                    CommandExecutionResult("User: ${it.owner}\nRepo: ${it.repoName}\nStars: ${it.stars} ⭐ | Forks: ${it.forks}\nLanguage: ${it.language}\nClone: git clone ${it.cloneUrl}\nZip: ${it.zipDownloadUrl}\nDescription: ${it.description}")
                },
                onFailure = { CommandExecutionResult("❈ GitHub error: ${it.message}", isError = true) }
            )
        }

        if (lower == "/sproxy") {
            return repository.network.fetchMtprotoProxies().fold(
                onSuccess = { links ->
                    val text = links.mapIndexed { i, link -> "❈ Random Proxy ${i + 1}:\n$link" }.joinToString("\n\n")
                    CommandExecutionResult(text)
                },
                onFailure = { CommandExecutionResult("❈ Proxy error: ${it.message}", isError = true) }
            )
        }

        if (lower == "/sv2ray") {
            return repository.network.fetchV2rayConfigs().fold(
                onSuccess = { configs ->
                    val text = configs.mapIndexed { i, c -> "❈ Random VLESS ${i + 1}:\n$c" }.joinToString("\n\n")
                    CommandExecutionResult(text)
                },
                onFailure = { CommandExecutionResult("❈ V2Ray error: ${it.message}", isError = true) }
            )
        }

        if (lower.startsWith("/wiki")) {
            val query = input.substringAfter(" ", "").trim()
            return repository.network.fetchPersianWiki(query).fold(
                onSuccess = { CommandExecutionResult("Title: ${it.title}\n\n${it.summary}\n\n${it.pageUrl}") },
                onFailure = { CommandExecutionResult("❈ Wikipedia error: ${it.message}", isError = true) }
            )
        }

        if (lower.startsWith("/time ")) {
            val city = input.substringAfter(" ").trim()
            return repository.network.fetchWorldTime(city).fold(
                onSuccess = { CommandExecutionResult("❈ ${it.city} (${it.timezoneId}): ${it.formattedTime}") },
                onFailure = { CommandExecutionResult("❈ World time error: ${it.message}", isError = true) }
            )
        }

        if (lower.startsWith("/chkdomain")) {
            val domain = input.substringAfter(" ", "").trim()
            return repository.network.checkDomain(domain).fold(
                onSuccess = { list ->
                    val lines = list.joinToString("\n") { "${it.domain}: ${it.status}" }
                    CommandExecutionResult("Domain Status:\n$lines")
                },
                onFailure = { CommandExecutionResult("❈ Domain check error: ${it.message}", isError = true) }
            )
        }

        if (lower.startsWith("/whois")) {
            val domain = input.substringAfter(" ", "").trim()
            return repository.network.fetchWhoisRdap(domain).fold(
                onSuccess = {
                    CommandExecutionResult("Domain: ${it.domain}\nRegistrar: ${it.registrar}\nStatus: ${it.status}\nCreated: ${it.creationDate}\nExpires: ${it.expirationDate}\nName Servers:\n${it.nameServers.joinToString("\n") { ns -> "- $ns" }}")
                },
                onFailure = { CommandExecutionResult("❈ WHOIS error: ${it.message}", isError = true) }
            )
        }

        if (lower == "/sfootball") {
            val token = repository.currentSettings().botConfig.footballApiToken
            return repository.network.fetchBundesligaStandings(token).fold(
                onSuccess = { league ->
                    val lines = league.standings.take(10).joinToString("\n") {
                        "${it.position}. ${it.teamName} — ${it.points} pts (${it.wins}W ${it.draws}D ${it.losses}L)"
                    }
                    CommandExecutionResult("${league.leagueName} (${league.season})\n\n$lines")
                },
                onFailure = { CommandExecutionResult("❈ ${it.message}", isError = true) }
            )
        }

        // Check if input matches a configured Fast Reply keyword
        val fastReply = repository.findFastReply(input)
        if (fastReply != null) {
            return CommandExecutionResult(
                "Auto-Reply Match (${fastReply.keyword}):\n${fastReply.replyText}",
                isCommandMatch = false
            )
        }

        return CommandExecutionResult(
            "Unknown command '$input'. Type /help 1 to view available commands.",
            isError = true,
            isCommandMatch = false
        )
    }

    private object JalaliCalendarHelper {
        fun today(tz: String): JalaliDate = JalaliDate.today(tz)
    }
}
