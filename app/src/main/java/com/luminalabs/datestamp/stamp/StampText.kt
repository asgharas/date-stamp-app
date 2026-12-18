package com.luminalabs.datestamp.stamp

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * The exact characters a look prints for a date.
 *
 * Segment faces (DSEG7/DSEG14): "!" is a blank cell as wide as a digit, so a single-digit
 * month or day is blank-padded the way real date backs did (" 3", not "03"). DSEG has no
 * apostrophe; the renderer draws the year tick itself wherever [TICK] appears.
 */
object StampText {

    const val TICK = '\''
    const val BLANK = '!'

    private val MONTHS = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")

    fun of(
        look: StampLook,
        order: StampOrder,
        showTime: Boolean,
        date: LocalDateTime,
        locale: Locale = Locale.getDefault(),
    ): String = when (look.face) {
        Face.SEGMENT7 -> segment7(order, showTime, date)
        Face.SEGMENT14 -> segment14(order, showTime, date)
        Face.MONO -> mono(order, showTime, date)
        Face.SERIF -> serif(showTime, date, locale)
    }

    private fun segment7(order: StampOrder, showTime: Boolean, d: LocalDateTime): String {
        val y = TICK + two(d.year % 100)
        val m = pad(d.monthValue)
        val day = pad(d.dayOfMonth)
        val date = when (order) {
            StampOrder.YMD -> "$y $m $day"
            StampOrder.MDY -> "$m $day $y"
            StampOrder.DMY -> "$day $m $y"
        }
        return if (showTime) "$date  ${two(d.hour)}:${two(d.minute)}" else date
    }

    private fun segment14(order: StampOrder, showTime: Boolean, d: LocalDateTime): String {
        val y = TICK + two(d.year % 100)
        val m = MONTHS[d.monthValue - 1]
        val day = pad(d.dayOfMonth)
        val date = when (order) {
            StampOrder.YMD -> "$y $m $day"
            StampOrder.MDY -> "$m $day $y"
            StampOrder.DMY -> "$day $m $y"
        }
        return if (showTime) "$date  ${two(d.hour)}:${two(d.minute)}" else date
    }

    private fun mono(order: StampOrder, showTime: Boolean, d: LocalDateTime): String {
        val y = d.year.toString().padStart(4, '0')
        val m = two(d.monthValue)
        val day = two(d.dayOfMonth)
        val date = when (order) {
            StampOrder.YMD -> "$y.$m.$day"
            StampOrder.MDY -> "$m.$day.$y"
            StampOrder.DMY -> "$day.$m.$y"
        }
        return if (showTime) "$date  ${two(d.hour)}:${two(d.minute)}" else date
    }

    private fun serif(showTime: Boolean, d: LocalDateTime, locale: Locale): String {
        val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(d)
        if (!showTime) return date
        val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(d)
        return "$date, $time"
    }

    private fun two(v: Int) = String.format(Locale.ROOT, "%02d", v)

    private fun pad(v: Int) = if (v < 10) "$BLANK$v" else v.toString()

    /** Sample date for look tiles: a summer afternoon in 1998, the peak of the date-back era. */
    val SAMPLE: LocalDateTime = LocalDateTime.of(1998, 7, 24, 16, 20)
}
