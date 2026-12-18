package com.luminalabs.datestamp.stamp

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/**
 * The exact characters a stamp prints for a date.
 *
 * Segment fonts (DSEG7/DSEG14): "!" is a blank cell as wide as a digit, so a single-digit
 * month, day or hour is blank-padded the way real date backs did (" 3", not "03"). DSEG has
 * no apostrophe, so the renderer draws the year tick itself wherever [TICK] appears; other
 * fonts print the apostrophe as is.
 */
object StampText {

    const val TICK = '\''
    const val BLANK = '!'

    private val MONTHS = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")

    fun of(settings: StampSettings, date: LocalDateTime, hasTime: Boolean, locale: Locale = Locale.getDefault()): String =
        of(settings.font, settings.style, settings.order, settings.time, settings.hour12, date, hasTime, locale)

    fun of(
        font: StampFont,
        style: DateStyle,
        order: StampOrder,
        time: TimeMode,
        hour12: Boolean,
        date: LocalDateTime,
        hasTime: Boolean = true,
        locale: Locale = Locale.getDefault(),
    ): String {
        val s = style.fallbackFor(font)
        val text = when {
            time == TimeMode.ONLY && hasTime -> time(font, hour12, date, locale)
            time == TimeMode.WITH_DATE && hasTime -> {
                val separator = if (s.usesOrder) "  " else ", "
                date(font, s, order, date, locale) + separator + time(font, hour12, date, locale)
            }
            else -> date(font, s, order, date, locale)
        }
        return if (font.capsOnly) text.uppercase(locale) else text
    }

    private fun date(font: StampFont, style: DateStyle, order: StampOrder, d: LocalDateTime, locale: Locale): String {
        val seg = font.segment
        return when (style) {
            DateStyle.CAMERA -> ordered(order, TICK + two(d.year % 100), pad(d.monthValue, seg), pad(d.dayOfMonth, seg), " ")
            DateStyle.SHORT_DOTS -> ordered(order, two(d.year % 100), cell(d.monthValue, seg), cell(d.dayOfMonth, seg), ".")
            DateStyle.DOTS -> ordered(order, year4(d), two(d.monthValue), two(d.dayOfMonth), ".")
            DateStyle.DASHES -> ordered(order, year4(d), two(d.monthValue), two(d.dayOfMonth), "-")
            DateStyle.SLASHES -> ordered(order, year4(d), two(d.monthValue), two(d.dayOfMonth), "/")
            DateStyle.MONTH -> ordered(order, TICK + two(d.year % 100), month(font, d, locale), pad(d.dayOfMonth, seg), " ")
            DateStyle.WORDS -> DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(d)
            DateStyle.WEEKDAY -> DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(d)
        }
    }

    private fun ordered(order: StampOrder, y: String, m: String, d: String, sep: String) = when (order) {
        StampOrder.YMD -> "$y$sep$m$sep$d"
        StampOrder.MDY -> "$m$sep$d$sep$y"
        StampOrder.DMY -> "$d$sep$m$sep$y"
    }

    /** Short month in capitals. Segment cells can only spell English; other fonts use the phone's language. */
    private fun month(font: StampFont, d: LocalDateTime, locale: Locale): String =
        if (font.segment) {
            MONTHS[d.monthValue - 1]
        } else {
            d.month.getDisplayName(TextStyle.SHORT, locale).trimEnd('.').uppercase(locale)
        }

    private fun time(font: StampFont, hour12: Boolean, d: LocalDateTime, locale: Locale): String {
        val twelve = hour12 && font.letters
        return when {
            font.segment && twelve -> {
                val h = (d.hour + 11) % 12 + 1
                pad(h, true) + ":" + two(d.minute) + if (d.hour < 12) " AM" else " PM"
            }
            font.segment -> two(d.hour) + ":" + two(d.minute)
            twelve -> DateTimeFormatter.ofPattern("h:mm a", locale).format(d)
            else -> DateTimeFormatter.ofPattern("HH:mm", locale).format(d)
        }
    }

    private fun year4(d: LocalDateTime) = d.year.toString().padStart(4, '0')

    private fun two(v: Int) = String.format(Locale.ROOT, "%02d", v)

    /** Camera style: segment cells pad with a blank cell; other fonts drop the leading zero. */
    private fun pad(v: Int, segment: Boolean) = when {
        v >= 10 -> v.toString()
        segment -> "$BLANK$v"
        else -> v.toString()
    }

    /** Short dots: segment cells pad with a blank cell (" 7"), other fonts with a zero ("07"). */
    private fun cell(v: Int, segment: Boolean) = if (segment && v < 10) "$BLANK$v" else two(v)

    /** Sample date for tiles: a summer afternoon in 1998, the peak of the date-back era. */
    val SAMPLE: LocalDateTime = LocalDateTime.of(1998, 7, 24, 16, 20)
}
