package com.example.domain

import java.util.Calendar
import java.util.Locale

/**
 * Pure Gregorian <-> Jalali (Solar Hijri / Shamsi) date, time, and calendar-grid utility.
 */
object JalaliCalendar {

    private val persianMonths = arrayOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val persianWeekdayShortNames = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    data class JalaliDate(val year: Int, val month: Int, val day: Int) {
        fun toIsoLikeString(): String =
            String.format(Locale.US, "%04d/%02d/%02d", year, month, day)

        fun toShortMonthDay(): String =
            String.format(Locale.US, "%02d/%02d", month, day)

        fun toDisplayString(usePersianDigits: Boolean): String {
            val raw = toIsoLikeString()
            return if (usePersianDigits) PricingEngine.toPersianDigits(raw) else raw
        }

        fun toVerbosePersian(usePersianDigits: Boolean): String {
            val monthName = persianMonths.getOrElse(month - 1) { "" }
            val raw = "$day $monthName $year"
            return if (usePersianDigits) PricingEngine.toPersianDigits(raw) else raw
        }
    }

    fun monthName(month: Int): String = persianMonths.getOrElse(month - 1) { "" }

    fun isJalaliLeapYear(jy: Int): Boolean {
        // Exact check using Gregorian round-trip for Esfand 30
        val (gy, gm, gd) = jalaliToGregorian(jy, 12, 30)
        val roundTrip = gregorianToJalali(gy, gm, gd)
        return roundTrip.year == jy && roundTrip.month == 12 && roundTrip.day == 30
    }

    fun daysInJalaliMonth(jy: Int, jm: Int): Int {
        return when {
            jm in 1..6 -> 31
            jm in 7..11 -> 30
            jm == 12 -> if (isJalaliLeapYear(jy)) 30 else 29
            else -> 30
        }
    }

    /**
     * Returns Persian week index for the 1st day of (jy, jm):
     * 0 = Saturday (ش), 1 = Sunday (ی), 2 = Monday (د), 3 = Tuesday (س),
     * 4 = Wednesday (چ), 5 = Thursday (پ), 6 = Friday (ج).
     */
    fun firstDayOfWeekPersian(jy: Int, jm: Int): Int {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, 1)
        val cal = Calendar.getInstance().apply {
            set(gy, gm - 1, gd, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun addMonths(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val total = (year * 12 + (month - 1)) + delta
        val newYear = total / 12
        val newMonth = (total % 12) + 1
        return newYear to newMonth
    }

    fun today(): JalaliDate = fromCalendar(Calendar.getInstance())

    fun daysAgo(days: Int): JalaliDate {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return fromCalendar(cal)
    }

    fun currentTimeHHmm(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    fun formatTimeForDisplay(timeStr: String, usePersianDigits: Boolean): String {
        val clean = PricingEngine.normalizeDigits(timeStr).trim()
        val display = clean.ifBlank { "00:00" }
        return if (usePersianDigits) PricingEngine.toPersianDigits(display) else display
    }

    fun lastNDaysIso(count: Int): List<String> {
        val safeCount = count.coerceIn(1, 366)
        return (safeCount - 1 downTo 0).map { offset ->
            daysAgo(offset).toIsoLikeString()
        }
    }

    fun fromCalendar(calendar: Calendar): JalaliDate {
        return gregorianToJalali(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jy2 = jy + 1595
        var days = -355668 + (365 * jy2) + ((jy2 / 33) * 8) + (((jy2 % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun parseIso(dateKey: String): JalaliDate? {
        val normalized = normalizeDateString(dateKey)
        val parts = normalized.split('/')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return JalaliDate(y, m, d)
    }

    fun shiftDays(dateKey: String, deltaDays: Int): String {
        val parsed = parseIso(dateKey) ?: today()
        val (gy, gm, gd) = jalaliToGregorian(parsed.year, parsed.month, parsed.day)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return fromCalendar(cal).toIsoLikeString()
    }

    /**
     * Exact signed day difference (endIso - startIso).
     * Positive if endIso is after startIso, 0 if same day, negative if endIso is before startIso.
     */
    fun daysBetween(startIso: String, endIso: String): Int {
        val s = parseIso(startIso) ?: return 0
        val e = parseIso(endIso) ?: return 0
        val (sgy, sgm, sgd) = jalaliToGregorian(s.year, s.month, s.day)
        val (egy, egm, egd) = jalaliToGregorian(e.year, e.month, e.day)
        val utc = java.util.TimeZone.getTimeZone("UTC")
        val startCal = Calendar.getInstance(utc).apply {
            clear()
            set(sgy, sgm - 1, sgd, 12, 0, 0)
        }
        val endCal = Calendar.getInstance(utc).apply {
            clear()
            set(egy, egm - 1, egd, 12, 0, 0)
        }
        val diffMillis = endCal.timeInMillis - startCal.timeInMillis
        return kotlin.math.round(diffMillis / 86_400_000.0).toInt()
    }

    fun dateRangeDaysIso(startIso: String, endIso: String, maxDays: Int = 60): List<String> {
        val sNorm = normalizeDateString(startIso)
        val eNorm = normalizeDateString(endIso)
        val (first, last) = if (sNorm <= eNorm) sNorm to eNorm else eNorm to sNorm
        val startParsed = parseIso(first) ?: return listOf(today().toIsoLikeString())
        val endParsed = parseIso(last) ?: return listOf(first)
        val (sgy, sgm, sgd) = jalaliToGregorian(startParsed.year, startParsed.month, startParsed.day)
        val (egy, egm, egd) = jalaliToGregorian(endParsed.year, endParsed.month, endParsed.day)
        val cal = Calendar.getInstance().apply {
            set(sgy, sgm - 1, sgd, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            set(egy, egm - 1, egd, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val result = ArrayList<String>()
        var guard = 0
        while (!cal.after(endCal) && guard < maxDays) {
            result.add(fromCalendar(cal).toIsoLikeString())
            cal.add(Calendar.DAY_OF_YEAR, 1)
            guard++
        }
        return if (result.isEmpty()) listOf(first) else result
    }

    fun normalizeDateString(raw: String): String {
        val ascii = PricingEngine.normalizeDigits(raw)
            .replace('-', '/')
            .trim()
        val parts = ascii.split('/').filter { it.isNotBlank() }
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
                return String.format(Locale.US, "%04d/%02d/%02d", y, m, d)
            }
        }
        return ascii.ifBlank { today().toIsoLikeString() }
    }

    fun formatDateForDisplay(dateKey: String, usePersianDigits: Boolean): String {
        val normalized = normalizeDateString(dateKey)
        return if (usePersianDigits) PricingEngine.toPersianDigits(normalized) else normalized
    }

    fun formatShortMonthDay(dateKey: String, usePersianDigits: Boolean): String {
        val parsed = parseIso(dateKey)
        val raw = parsed?.toShortMonthDay() ?: dateKey.takeLast(5)
        return if (usePersianDigits) PricingEngine.toPersianDigits(raw) else raw
    }
}
