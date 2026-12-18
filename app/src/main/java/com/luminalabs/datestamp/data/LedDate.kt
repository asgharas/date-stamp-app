package com.luminalabs.datestamp.data

import java.time.LocalDateTime
import java.util.Locale

/**
 * Text for the seven-segment stamp font (DSEG7). In that font "!" is a blank cell as wide
 * as a digit and " " is a narrow gap, so "'21  3 12" lines up like a film date back.
 */
object LedDate {
    private const val BLANK = '!'

    /** Classic date-back order: '21  3 12 (two-digit year, month, day; single digits blank-padded). */
    fun classic(date: LocalDateTime): String =
        String.format(Locale.ROOT, "%02d", date.year % 100) + " " + pad(date.monthValue) + " " + pad(date.dayOfMonth)

    /** All segments lit: the faint "88 88 88" a real LCD shows behind its digits. */
    fun ghostOf(text: String): String = buildString(text.length) {
        for (c in text) append(if (c.isDigit() || c == BLANK || c == '-') '8' else c)
    }

    /** What an unknown date shows: dashes in every cell. */
    const val UNKNOWN = "-- -- --"

    private fun pad(value: Int): String = if (value < 10) "$BLANK$value" else value.toString()
}
