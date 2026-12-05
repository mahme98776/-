package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Shared date, Arabic-digit normalization, and profile/settings input sanitization helpers
 * used consistently across local offline persistence, Firestore sync, prayer times, and charts.
 */
object ProgressDateHelper {

    val validFontFamilies: Set<String> = setOf("amiri_quran", "amiri", "scheherazade", "cairo")

    fun todayIsoDate(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            this.timeZone = timeZone
        }
        return sdf.format(Date(nowMillis))
    }

    /**
     * Computes whole calendar days between two yyyy-MM-dd strings using UTC noon
     * so daylight-saving transitions never cause off-by-one day errors.
     */
    fun daysBetweenIsoDates(fromIso: String, toIso: String): Long {
        val from = parseIsoDateUtcNoonMillis(fromIso) ?: return 0L
        val to = parseIsoDateUtcNoonMillis(toIso) ?: return 0L
        return (to - from) / 86_400_000L
    }

    private fun parseIsoDateUtcNoonMillis(iso: String): Long? {
        val trimmed = iso.trim()
        if (trimmed.length != 10) return null
        return try {
            val utc = TimeZone.getTimeZone("UTC")
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = utc
            }
            val parsed = sdf.parse(trimmed) ?: return null
            val cal = Calendar.getInstance(utc).apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Returns the trailing 7 Arabic single-letter weekday labels ordered oldest -> today (index 6 = today),
     * matching ReadingProgress.weeklyPages indices 0..6.
     */
    fun trailingWeekDayLabelsArabic(now: Calendar = Calendar.getInstance()): List<String> {
        val result = ArrayList<String>(7)
        for (offset in -6..0) {
            val cal = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val label = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SATURDAY -> "س"
                Calendar.SUNDAY -> "ح"
                Calendar.MONDAY -> "ن"
                Calendar.TUESDAY -> "ث"
                Calendar.WEDNESDAY -> "ر"
                Calendar.THURSDAY -> "خ"
                Calendar.FRIDAY -> "ج"
                else -> "•"
            }
            result.add(label)
        }
        return result
    }

    /**
     * Normalizes Eastern Arabic-Indic (٠-٩) and Persian (۰-۹) digits plus Arabic separators
     * to standard ASCII characters so numeric inputs parse reliably in Arabic locales.
     */
    fun normalizeDigitsToAscii(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                '٫' -> sb.append('.')
                '−', '–' -> sb.append('-')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun sanitizeThemeId(raw: String?): String {
        val t = raw?.trim()?.lowercase(Locale.US)
        return if (t == "night" || t == "dark") "night" else "light"
    }

    fun sanitizeFontFamilyId(raw: String?): String {
        val f = raw?.trim()?.lowercase(Locale.US)
        return if (f != null && f in validFontFamilies) f else "amiri_quran"
    }

    fun sanitizeDisplayName(raw: String?): String =
        raw?.trim()?.ifBlank { "القارئ" }?.take(100) ?: "القارئ"

    fun sanitizeKidsPin(raw: String?): String {
        val digits = normalizeDigitsToAscii(raw.orEmpty()).filter { it.isDigit() }
        return if (digits.length in 4..8) digits else "1234"
    }

    fun sanitizeHexColor(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val normalized = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        val hexBody = normalized.removePrefix("#")
        if (hexBody.length != 6 && hexBody.length != 8) return ""
        return if (hexBody.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            "#${hexBody.uppercase(Locale.US)}"
        } else {
            ""
        }
    }
}
