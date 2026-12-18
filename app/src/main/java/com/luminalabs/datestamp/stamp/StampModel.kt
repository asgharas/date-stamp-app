package com.luminalabs.datestamp.stamp

/**
 * Everything the user can choose about a stamp. Pure Kotlin (no Android types) so the
 * same values drive the live preview, the saved copy, and the unit tests.
 */

/** Which typeface family a look draws with. */
enum class Face {
    /** DSEG7: the seven-segment LCD/LED digits of 1980s–90s film date backs. */
    SEGMENT7,

    /** DSEG14: fourteen-segment cells that can spell month names ("DEC 18 '98"). */
    SEGMENT14,

    /** IBM Plex Mono: a photo-lab print-back / typewriter feel. */
    MONO,

    /** Instrument Serif italic: a quiet, modern caption. */
    SERIF,
}

/** How the stamp lights up on the photo. */
enum class Glow {
    /** Light emitted onto film: soft halo + bright core, blended with SCREEN. */
    LED,

    /** Same LED, overexposed: wide halation like a cheap disposable camera. */
    BLOOM,

    /** Printed ink: no glow, a faint shadow so it reads on bright areas. */
    INK,
}

/**
 * The looks, in carousel order. Five are free; three are part of the one-time Pro unlock.
 * Colours are ARGB. [frame] looks draw a white print border and put the date on it.
 */
enum class StampLook(
    val id: String,
    val face: Face,
    val glow: Glow,
    val color: Long,
    val pro: Boolean,
    val frame: Boolean = false,
) {
    CLASSIC("classic", Face.SEGMENT7, Glow.LED, 0xFFFF8A2B, pro = false),
    RED("red", Face.SEGMENT7, Glow.LED, 0xFFFF4A33, pro = false),
    AMBER("amber", Face.SEGMENT7, Glow.LED, 0xFFFFC53D, pro = false),
    ALPHA("alpha", Face.SEGMENT14, Glow.LED, 0xFFFF9442, pro = false),
    TYPED("typed", Face.MONO, Glow.INK, 0xFFF6EFE3, pro = false),
    BLOOM("bloom", Face.SEGMENT7, Glow.BLOOM, 0xFFFF7A1C, pro = true),
    SERIF("serif", Face.SERIF, Glow.INK, 0xFFFFFFFF, pro = true),
    PRINT("print", Face.MONO, Glow.INK, 0xFF2A2420, pro = true, frame = true),
    ;

    /** The serif look follows the phone's language for its long date; order doesn't apply. */
    val usesOrder: Boolean get() = face != Face.SERIF

    companion object {
        fun fromId(id: String?): StampLook = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

/** Order of day, month and year. Film cameras sold in each region used one of these. */
enum class StampOrder(val id: String) {
    /** '98 12 18: Japanese date backs, the classic look. */
    YMD("ymd"),

    /** 12 18 '98: US models. */
    MDY("mdy"),

    /** 18 12 '98: European models. */
    DMY("dmy"),
    ;

    companion object {
        fun fromId(id: String?): StampOrder = entries.firstOrNull { it.id == id } ?: YMD
    }
}

enum class StampCorner(val id: String, val isTop: Boolean, val isStart: Boolean) {
    TOP_LEFT("tl", isTop = true, isStart = true),
    TOP_RIGHT("tr", isTop = true, isStart = false),
    BOTTOM_LEFT("bl", isTop = false, isStart = true),
    BOTTOM_RIGHT("br", isTop = false, isStart = false),
    ;

    companion object {
        /** Bottom right is where almost every film date back printed. */
        fun fromId(id: String?): StampCorner = entries.firstOrNull { it.id == id } ?: BOTTOM_RIGHT
    }
}

/**
 * Text height as a share of the photo's short side. Medium matches a real 35 mm date
 * back (digits about 1.2 mm tall on a 24 mm frame, so about 5 %).
 */
enum class StampSize(val id: String, val fraction: Float) {
    SMALL("s", 0.034f),
    MEDIUM("m", 0.048f),
    LARGE("l", 0.066f),
    ;

    companion object {
        fun fromId(id: String?): StampSize = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

data class StampSettings(
    val look: StampLook = StampLook.CLASSIC,
    val order: StampOrder = StampOrder.YMD,
    val corner: StampCorner = StampCorner.BOTTOM_RIGHT,
    val size: StampSize = StampSize.MEDIUM,
    val showTime: Boolean = false,
    /** Copy GPS tags into the stamped copy. On by default: the copy keeps the original's data. */
    val keepLocation: Boolean = true,
)
