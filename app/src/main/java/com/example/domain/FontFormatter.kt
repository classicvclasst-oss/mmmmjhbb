package com.example.domain

import com.example.data.model.FontMode
import com.example.data.model.SelfBotSettings
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.ceil

object FontFormatter {

    val HEART_LIST = listOf(
        "❤️", "💛", "💚", "💙", "💜", "🖤", "🤍", "🧡",
        "💖", "💗", "💓", "💞", "💕", "💘", "💝", "💟", "🩵"
    )

    private val BOLD_DIGITS = listOf("𝟎", "𝟏", "𝟐", "𝟑", "𝟒", "𝟓", "𝟔", "𝟕", "𝟖", "𝟗")
    private val MONO_DIGITS = listOf("０", "１", "２", "３", "４", "５", "６", "７", "８", "９")
    private val MINI_DIGITS = listOf("⁰", "¹", "²", "³", "⁴", "⁵", "⁶", "⁷", "⁸", "⁹")

    private val RANDOM_FONT_PALETTES = listOf(
        listOf("𝟶", "𝟷", "𝟸", "𝟹", "𝟺", "𝟻", "𝟼", "𝟽", "𝟾", "𝟿"),
        listOf("⓪", "①", "②", "③", "④", "⑤", "⑥", "⑦", "⑧", "⑨"),
        listOf("⓿", "❶", "❷", "❸", "❹", "❺", "❻", "❼", "❽", "❾"),
        listOf("0", "𝟙", "ϩ", "Ӡ", "५", "Ϭ", "Ϭ", "7", "𝟠", "९"),
        listOf("⁰", "₁", "²", "₃", "⁴", "₅", "⁶", "₇", "⁸", "₉"),
        listOf("０", "１", "２", "３", "４", "５", "６", "７", "８", "９"),
        listOf("𝟬", "𝟭", "𝟮", "𝟯", "𝟰", "𝟱", "𝟲", "𝟳", "𝟴", "𝟵"),
        listOf("𝟎", "𝟏", "𝟐", "𝟑", "𝟒", "𝟓", "𝟔", "𝟕", "𝟖", "𝟗")
    )

    private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

    fun currentRoundedTime(timezoneId: String = "Asia/Tehran"): String {
        val zone = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.of("Asia/Tehran"))
        val now = ZonedDateTime.now(zone)
        val rounded = now.withSecond(0).withNano(0)
            .plusMinutes(ceil(now.second / 60.0).toLong())
        return rounded.format(TIME_FORMAT)
    }

    fun formatDigits(input: String, mode: FontMode, paletteSeed: Int = 0): String {
        val palette = when (mode) {
            FontMode.DEFAULT -> return input
            FontMode.BOLD -> BOLD_DIGITS
            FontMode.MONO -> MONO_DIGITS
            FontMode.MINI -> MINI_DIGITS
            FontMode.RND -> RANDOM_FONT_PALETTES[paletteSeed.mod(RANDOM_FONT_PALETTES.size)]
        }
        return buildString(input.length * 2) {
            for (ch in input) {
                if (ch in '0'..'9') {
                    append(palette[ch - '0'])
                } else {
                    append(ch)
                }
            }
        }
    }

    fun renderLastName(settings: SelfBotSettings, heartIndex: Int, paletteSeed: Int): String {
        val rawTime = currentRoundedTime(settings.botConfig.timezoneId)
        val styledTime = formatDigits(rawTime, settings.fontMode, paletteSeed)
        val heart = if (settings.heartEnabled) HEART_LIST[heartIndex.mod(HEART_LIST.size)] else ""
        return settings.nameTemplate
            .replace("time", styledTime)
            .replace("heart", heart)
            .trim()
    }

    fun renderBio(settings: SelfBotSettings, heartIndex: Int, paletteSeed: Int): String {
        val rawTime = currentRoundedTime(settings.botConfig.timezoneId)
        val rawDate = JalaliDate.today(settings.botConfig.timezoneId).formatNumeric()
        val styledTime = formatDigits(rawTime, settings.fontMode, paletteSeed)
        val styledDate = formatDigits(rawDate, settings.fontMode, paletteSeed)
        val heart = if (settings.heartEnabled) HEART_LIST[heartIndex.mod(HEART_LIST.size)] else ""
        return settings.bioTemplate
            .replace("time", styledTime)
            .replace("DATE", styledDate)
            .replace("heart", heart)
            .trim()
    }
}
