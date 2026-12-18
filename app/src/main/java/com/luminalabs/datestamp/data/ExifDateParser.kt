package com.luminalabs.datestamp.data

import java.time.DateTimeException
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * Parses EXIF date strings. The standard form is "YYYY:MM:DD HH:MM:SS", but real files
 * also carry "YYYY-MM-DD", a "T" separator, missing seconds, trailing NULs, and
 * all-zero or blank placeholders meaning "unknown". Anything that is not a real
 * calendar date returns null instead of a wrong date.
 */
object ExifDateParser {

    private val DATE_TIME = Regex(
        """^\s*(\d{4})[:\-/.](\d{1,2})[:\-/.](\d{1,2})(?:[ T]+(\d{1,2}):(\d{1,2})(?::(\d{1,2}))?)?""",
    )
    private val OFFSET = Regex("""^\s*([+-])(\d{2}):?(\d{2})\s*$""")
    private val DIGITS = Regex("""^\s*(\d+)""")

    /** Years outside this range come from broken clocks or corrupt data, not real photos. */
    private const val MIN_YEAR = 1826 // first surviving photograph
    private const val MAX_YEAR = 2200

    fun parseDateTime(raw: String?, subSec: String? = null): LocalDateTime? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trimEnd('\u0000', ' ')
        val m = DATE_TIME.find(cleaned) ?: return null
        val g = m.groupValues
        val year = g[1].toInt()
        val month = g[2].toInt()
        val day = g[3].toInt()
        if (year == 0 || month == 0 || day == 0) return null
        if (year !in MIN_YEAR..MAX_YEAR) return null
        val hour = g[4].toIntOrNull() ?: 0
        val minute = g[5].toIntOrNull() ?: 0
        val second = g[6].toIntOrNull() ?: 0
        return try {
            LocalDateTime.of(year, month, day, hour, minute, second, parseNanos(subSec))
        } catch (_: DateTimeException) {
            null
        }
    }

    /** EXIF SubSecTime* holds the digits after the decimal point: "5" = 0.5 s, "123" = 0.123 s. */
    fun parseNanos(subSec: String?): Int {
        val digits = subSec?.let { DIGITS.find(it)?.groupValues?.get(1) } ?: return 0
        if (digits.isEmpty()) return 0
        val nine = (digits + "000000000").take(9)
        return nine.toInt()
    }

    /** EXIF OffsetTime* is "+05:00" / "-03:30". Blank or malformed returns null. */
    fun parseOffset(raw: String?): ZoneOffset? {
        if (raw.isNullOrBlank()) return null
        val m = OFFSET.find(raw.trimEnd('\u0000')) ?: return null
        val sign = if (m.groupValues[1] == "-") -1 else 1
        val hours = m.groupValues[2].toInt()
        val minutes = m.groupValues[3].toInt()
        return try {
            ZoneOffset.ofHoursMinutes(sign * hours, sign * minutes)
        } catch (_: DateTimeException) {
            null
        }
    }
}
