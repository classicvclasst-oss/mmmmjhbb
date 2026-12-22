package com.example.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val dayOfWeek: DayOfWeek
) {
    fun formatNumeric(): String = "%04d/%02d/%02d".format(year, month, day)

    fun formatReadable(): String {
        val monthName = JALALI_MONTHS.getOrElse(month - 1) { "" }
        val dayName = WEEKDAY_NAMES[dayOfWeek] ?: ""
        return "$dayName $day $monthName $year"
    }

    fun formatPersianReadable(): String {
        val monthName = JALALI_MONTHS_FA.getOrElse(month - 1) { "" }
        val dayName = WEEKDAY_NAMES_FA[dayOfWeek] ?: ""
        return "$dayName $day $monthName $year"
    }

    companion object {
        private val JALALI_MONTHS = listOf(
            "Farvardin", "Ordibehesht", "Khordad",
            "Tir", "Mordad", "Shahrivar",
            "Mehr", "Aban", "Azar",
            "Dey", "Bahman", "Esfand"
        )

        private val JALALI_MONTHS_FA = listOf(
            "فروردین", "اردیبهشت", "خرداد",
            "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر",
            "دی", "بهمن", "اسفند"
        )

        private val WEEKDAY_NAMES = mapOf(
            DayOfWeek.SATURDAY to "Saturday",
            DayOfWeek.SUNDAY to "Sunday",
            DayOfWeek.MONDAY to "Monday",
            DayOfWeek.TUESDAY to "Tuesday",
            DayOfWeek.WEDNESDAY to "Wednesday",
            DayOfWeek.THURSDAY to "Thursday",
            DayOfWeek.FRIDAY to "Friday"
        )

        private val WEEKDAY_NAMES_FA = mapOf(
            DayOfWeek.SATURDAY to "شنبه",
            DayOfWeek.SUNDAY to "یکشنبه",
            DayOfWeek.MONDAY to "دوشنبه",
            DayOfWeek.TUESDAY to "سه‌شنبه",
            DayOfWeek.WEDNESDAY to "چهارشنبه",
            DayOfWeek.THURSDAY to "پنج‌شنبه",
            DayOfWeek.FRIDAY to "جمعه"
        )

        fun today(timezoneId: String = "Asia/Tehran"): JalaliDate {
            val zone = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.of("Asia/Tehran"))
            val now = ZonedDateTime.now(zone).toLocalDate()
            return fromGregorian(now)
        }

        fun fromGregorian(date: LocalDate): JalaliDate {
            val gy = date.year
            val gm = date.monthValue
            val gd = date.dayOfMonth

            val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
            var gy2 = if (gm > 2) gy + 1 else gy
            var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
            var jy = -1595 + (33 * (days / 12053))
            days %= 12053
            jy += 4 * (days / 1461)
            days %= 1461
            if (days > 365) {
                jy += (days - 1) / 365
                days = (days - 1) % 365
            }
            val jm = if (days < 186) 1 + (days / 31) else 7 + ((days - 186) / 30)
            val jd = 1 + if (days < 186) (days % 31) else ((days - 186) % 30)

            return JalaliDate(jy, jm, jd, date.dayOfWeek)
        }
    }
}
