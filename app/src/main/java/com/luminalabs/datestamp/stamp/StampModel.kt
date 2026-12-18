package com.luminalabs.datestamp.stamp

/**
 * Everything the user can choose about a stamp. Pure Kotlin (no Android types) so the
 * same values drive the live preview, the saved copy, and the unit tests.
 *
 * A stamp is a set of independent parts: font, colour, effect, date format, time, place,
 * size, margin, opacity and frame. A [StampLook] is a named preset of the parts that make
 * a recognisable style; the user starts from a look and can change any part after.
 */

/** Groups for the font picker, in the order they show. */
enum class FontGroup { CAMERA, DIGITAL, TYPE, CAPTION, HAND }

/** How a font draws digits. Segment fonts are LCD cells: fixed width, a blank cell, no apostrophe. */
enum class Segments {
    NONE,

    /** DSEG7: digits, a few letters, '-', ':' and '.'; no '/' and no month names. */
    SEVEN,

    /** DSEG14: digits, capital letters, '/' and '.'. */
    FOURTEEN,
}

/**
 * The fonts. All have open licences (SIL OFL 1.1 or Apache 2.0) and are bundled and subset
 * to Latin, so stamping works offline. [letters] is false when the font can't spell month
 * names or AM/PM. [tracking] is letter spacing in em. [weight] picks the instance of a
 * variable font.
 */
enum class StampFont(
    val id: String,
    val group: FontGroup,
    val pro: Boolean,
    val segments: Segments = Segments.NONE,
    val letters: Boolean = true,
    val capsOnly: Boolean = false,
    val tracking: Float = 0.02f,
    val weight: Int = 400,
) {
    /** DSEG7 Classic, bold italic: the 1990s compact-camera date back. */
    LCD("lcd", FontGroup.CAMERA, pro = false, segments = Segments.SEVEN, letters = false),

    /** DSEG7 Modern: rounder segments, like a 2000s APS camera. */
    LCD_ROUND("lcd_round", FontGroup.CAMERA, pro = false, segments = Segments.SEVEN, letters = false),

    /** DSEG7 Classic upright: a clock radio or camcorder counter. */
    LCD_UPRIGHT("lcd_upright", FontGroup.CAMERA, pro = true, segments = Segments.SEVEN, letters = false),

    /** DSEG14: fourteen-segment cells that spell month names ("JUL 24 '98"). */
    ALPHA("alpha", FontGroup.CAMERA, pro = false, segments = Segments.FOURTEEN, capsOnly = true),

    /** VT323: the pixel date of a 2000s point-and-shoot digicam. */
    DIGICAM("digicam", FontGroup.DIGITAL, pro = false, tracking = 0.04f),

    /** DotGothic16: a dot-matrix display. */
    DOTS("dots", FontGroup.DIGITAL, pro = true, tracking = 0.04f),

    /** Silkscreen: crisp tiny pixels, like a camcorder overlay. */
    PIXEL("pixel", FontGroup.DIGITAL, pro = true, tracking = 0.04f),

    /** Orbitron bold: a squared-off digital readout. */
    DIGITAL("digital", FontGroup.DIGITAL, pro = true, tracking = 0.06f, weight = 700),

    /** IBM Plex Mono: the photo-lab print back. */
    LAB("lab", FontGroup.TYPE, pro = false, tracking = 0.06f),

    /** Courier Prime bold: a typewriter. */
    TYPEWRITER("typewriter", FontGroup.TYPE, pro = false),

    /** Special Elite: a worn typewriter with ink bleed. */
    WORN("worn", FontGroup.TYPE, pro = true),

    /** Space Mono bold: a clean modern mono. */
    SPACE("space", FontGroup.TYPE, pro = true, tracking = 0.04f),

    /** Instrument Serif italic: a quiet, modern caption. */
    CAPTION("caption", FontGroup.CAPTION, pro = false, tracking = 0f),

    /** Bebas Neue: tall poster capitals. */
    POSTER("poster", FontGroup.CAPTION, pro = true, capsOnly = true, tracking = 0.08f),

    /** Caveat: everyday handwriting, like a date written on the back of a print. */
    HAND("hand", FontGroup.HAND, pro = false, tracking = 0f, weight = 600),

    /** Permanent Marker: a felt pen on an instant photo. */
    MARKER("marker", FontGroup.HAND, pro = true, tracking = 0.01f),

    /** Homemade Apple: flowing script. */
    SCRIPT("script", FontGroup.HAND, pro = true, tracking = 0f),
    ;

    val segment: Boolean get() = segments != Segments.NONE

    companion object {
        fun fromId(id: String?): StampFont? = entries.firstOrNull { it.id == id }
    }
}

/** How the stamp sits on the photo. */
enum class StampEffect(val id: String, val pro: Boolean) {
    /** Light from a date back burned into film: soft halo and a hot core, blended with SCREEN. */
    GLOW("glow", pro = false),

    /** The same light, overexposed: wide halation like a cheap disposable camera. */
    BLOOM("bloom", pro = true),

    /** A slightly out-of-focus date, like a print that was scanned. Works with dark colours too. */
    SOFT("soft", pro = false),

    /** Flat colour with a faint shadow so it reads on any background. */
    SHADOW("shadow", pro = false),

    /** Flat colour, nothing else. */
    FLAT("flat", pro = false),

    /** Flat colour inside a thin contrasting line. */
    OUTLINE("outline", pro = true),

    /** The date on a small plate, like a label-maker strip. */
    LABEL("label", pro = true),
    ;

    /** Effects that are light, not ink. They can't show on a white paper border. */
    val isLight: Boolean get() = this == GLOW || this == BLOOM || this == SOFT

    companion object {
        fun fromId(id: String?): StampEffect? = entries.firstOrNull { it.id == id }
    }
}

/**
 * How the date is written. Numbers follow [StampOrder]; [WORDS] and [WEEKDAY] follow
 * the phone's language. Some fonts can't draw some formats; [fallbackFor] picks the
 * nearest one they can.
 */
enum class DateStyle(val id: String, val usesOrder: Boolean = true) {
    /** '98 7 24: the classic date back. */
    CAMERA("camera"),

    /** 98.07.24 */
    SHORT_DOTS("short_dots"),

    /** 1998.07.24 */
    DOTS("dots"),

    /** 1998-07-24 */
    DASHES("dashes"),

    /** 1998/07/24 */
    SLASHES("slashes"),

    /** JUL 24 '98 */
    MONTH("month"),

    /** July 24, 1998 (in the phone's language) */
    WORDS("words", usesOrder = false),

    /** Friday, July 24, 1998 (in the phone's language) */
    WEEKDAY("weekday", usesOrder = false),
    ;

    fun supportedBy(font: StampFont): Boolean = when (font.segments) {
        Segments.NONE -> true
        Segments.SEVEN -> this == CAMERA || this == SHORT_DOTS || this == DOTS || this == DASHES
        Segments.FOURTEEN -> this != WORDS && this != WEEKDAY
    }

    /** This style if [font] can draw it, otherwise the closest one it can. */
    fun fallbackFor(font: StampFont): DateStyle = when {
        supportedBy(font) -> this
        this == SLASHES -> DASHES
        font.segments == Segments.FOURTEEN -> MONTH
        else -> CAMERA
    }

    companion object {
        fun fromId(id: String?): DateStyle? = entries.firstOrNull { it.id == id }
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

/** Whether the stamp shows the time. Real date backs had a date mode and a time mode. */
enum class TimeMode(val id: String) {
    OFF("off"),
    WITH_DATE("with_date"),

    /** Time only. A photo with no known time (a date typed by hand) shows its date instead. */
    ONLY("only"),
    ;

    companion object {
        fun fromId(id: String?): TimeMode? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Nine places on the photo. [h] and [v] are -1 (start or top), 0 (centre), 1 (end or bottom).
 * The four corner ids match the earlier version, so saved choices carry over.
 */
enum class StampPosition(val id: String, val h: Int, val v: Int) {
    TOP_LEFT("tl", -1, -1),
    TOP_CENTER("tc", 0, -1),
    TOP_RIGHT("tr", 1, -1),
    MIDDLE_LEFT("ml", -1, 0),
    CENTER("c", 0, 0),
    MIDDLE_RIGHT("mr", 1, 0),
    BOTTOM_LEFT("bl", -1, 1),
    BOTTOM_CENTER("bc", 0, 1),
    BOTTOM_RIGHT("br", 1, 1),
    ;

    companion object {
        /** Bottom right is where almost every film date back printed. */
        fun fromId(id: String?): StampPosition = entries.firstOrNull { it.id == id } ?: BOTTOM_RIGHT
    }
}

/** A border drawn around the photo. All frames are Pro. [paper] frames put the date in the foot. */
enum class StampFrame(val id: String, val pro: Boolean, val paper: Boolean) {
    NONE("none", pro = false, paper = false),

    /** A lab print: white border, wider at the foot, the date in the foot. */
    PRINT("print", pro = true, paper = true),

    /** An instant photo: thick border and a deep foot for the date. */
    INSTANT("instant", pro = true, paper = true),

    /** A 35 mm negative on a light table: black film, sprocket holes, frame numbers on the edge. */
    NEGATIVE("negative", pro = true, paper = false),
    ;

    companion object {
        fun fromId(id: String?): StampFrame? = entries.firstOrNull { it.id == id }
    }
}

/** A named colour. The id names a string resource for labels and TalkBack. */
data class Swatch(val id: String, val color: Long)

object StampColors {
    const val ORANGE = 0xFFFF8A2BL
    const val RED = 0xFFFF4A33L
    const val AMBER = 0xFFFFC53DL
    const val YELLOW = 0xFFFFE14DL
    const val CREAM = 0xFFF6EFE3L
    const val WHITE = 0xFFFFFFFFL
    const val BLACK = 0xFF1C1814L

    const val GREEN = 0xFF7CFF6BL
    const val CYAN = 0xFF5CE1E6L
    const val BLUE = 0xFF4D8DFFL
    const val PINK = 0xFFFF6FB5L
    const val VIOLET = 0xFFB48CFFL
    const val BRICK = 0xFFC0362CL
    const val INK = 0xFF2A2420L
    const val GREY = 0xFF9A9A9AL

    /** Free: the date-back colours and the plain inks. */
    val FREE = listOf(
        Swatch("orange", ORANGE),
        Swatch("red", RED),
        Swatch("amber", AMBER),
        Swatch("yellow", YELLOW),
        Swatch("cream", CREAM),
        Swatch("white", WHITE),
        Swatch("black", BLACK),
    )

    /** Pro: more colours, plus any custom colour. */
    val PRO = listOf(
        Swatch("green", GREEN),
        Swatch("cyan", CYAN),
        Swatch("blue", BLUE),
        Swatch("pink", PINK),
        Swatch("violet", VIOLET),
        Swatch("brick", BRICK),
        Swatch("ink", INK),
        Swatch("grey", GREY),
    )

    fun isFree(color: Long): Boolean = FREE.any { it.color == color }

    fun swatchOf(color: Long): Swatch? = (FREE + PRO).firstOrNull { it.color == color }

    /**
     * A light version of [color] for a dark background: a near-neutral colour turns
     * cream, any other keeps its hue and pales step by step until its luminance
     * reaches [minLuminance].
     */
    fun readableOnDark(color: Long, minLuminance: Double): Long {
        if (luminance(color) >= minLuminance) return color
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val saturation = if (max == 0f) 0f else (max - minOf(r, g, b)) / max
        if (saturation < NEUTRAL_SATURATION) return CREAM
        val hue = hueShadeOf(color).first
        var shade = 0.5f
        while (shade < 1f) {
            val candidate = custom(hue, shade)
            if (luminance(candidate) >= minLuminance) return candidate
            shade += 0.05f
        }
        return custom(hue, 1f)
    }

    /** Below this saturation a colour reads as grey, black or brown ink. */
    private const val NEUTRAL_SATURATION = 0.35f

    /** Relative luminance (WCAG), 0 for black to 1 for white. */
    fun luminance(color: Long): Double {
        fun channel(shift: Int): Double {
            val c = ((color shr shift) and 0xFF).toDouble() / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    /**
     * A custom colour from two sliders. [hue] is 0..360. [shade] is 0..1: below 0.5 the
     * colour darkens toward a deep tone, at 0.5 it is fully saturated, above 0.5 it pales
     * toward white. Every point is a usable stamp colour (never pure black or pure white).
     */
    fun custom(hue: Float, shade: Float): Long {
        val h = ((hue % 360f) + 360f) % 360f
        val t = shade.coerceIn(0f, 1f)
        val s: Float
        val v: Float
        if (t <= 0.5f) {
            s = 1f
            v = 0.25f + 1.5f * t
        } else {
            s = 1f - (t - 0.5f) * 2f * 0.9f
            v = 1f
        }
        return hsv(h, s, v)
    }

    /** The slider positions that give [color], so the custom picker opens where the colour is. */
    fun hueShadeOf(color: Long): Pair<Float, Float> {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val d = max - min
        val hue = when {
            d == 0f -> 0f
            max == r -> 60f * (((g - b) / d) % 6f)
            max == g -> 60f * (((b - r) / d) + 2f)
            else -> 60f * (((r - g) / d) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = if (max == 0f) 0f else d / max
        val shade = if (s >= 0.999f) {
            ((max - 0.25f) / 1.5f).coerceIn(0f, 0.5f)
        } else {
            (0.5f + (1f - s) / 1.8f).coerceIn(0.5f, 1f)
        }
        return hue to shade
    }

    private fun hsv(h: Float, s: Float, v: Float): Long {
        val c = v * s
        val x = c * (1 - kotlin.math.abs((h / 60f) % 2f - 1))
        val m = v - c
        val (r, g, b) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun byte(f: Float) = (((f + m) * 255f) + 0.5f).toInt().coerceIn(0, 255).toLong()
        return (0xFFL shl 24) or (byte(r) shl 16) or (byte(g) shl 8) or byte(b)
    }
}

/**
 * Named presets, in carousel order: free first, then Pro. A look sets font, colour, effect,
 * date format and frame; order, time, place, size, margin and opacity stay as the user set
 * them. A look is Pro when any of its parts is.
 */
enum class StampLook(
    val id: String,
    val font: StampFont,
    val color: Long,
    val effect: StampEffect,
    val style: DateStyle,
    val frame: StampFrame = StampFrame.NONE,
) {
    CLASSIC("classic", StampFont.LCD, StampColors.ORANGE, StampEffect.GLOW, DateStyle.CAMERA),
    RED("red", StampFont.LCD, StampColors.RED, StampEffect.GLOW, DateStyle.CAMERA),
    AMBER("amber", StampFont.LCD, StampColors.AMBER, StampEffect.GLOW, DateStyle.CAMERA),
    ROUND("round", StampFont.LCD_ROUND, StampColors.YELLOW, StampEffect.GLOW, DateStyle.SHORT_DOTS),
    ALPHA("alpha", StampFont.ALPHA, StampColors.ORANGE, StampEffect.GLOW, DateStyle.MONTH),
    DIGICAM("digicam", StampFont.DIGICAM, StampColors.AMBER, StampEffect.SOFT, DateStyle.SLASHES),
    TYPED("typed", StampFont.LAB, StampColors.CREAM, StampEffect.SHADOW, DateStyle.DOTS),
    HAND("hand", StampFont.HAND, StampColors.WHITE, StampEffect.SHADOW, DateStyle.WORDS),
    SERIF("serif", StampFont.CAPTION, StampColors.WHITE, StampEffect.SHADOW, DateStyle.WORDS),

    BLOOM("bloom", StampFont.LCD, StampColors.ORANGE, StampEffect.BLOOM, DateStyle.CAMERA),
    NEGATIVE("negative", StampFont.LCD, StampColors.ORANGE, StampEffect.GLOW, DateStyle.CAMERA, StampFrame.NEGATIVE),
    PRINT("print", StampFont.LAB, StampColors.INK, StampEffect.FLAT, DateStyle.DOTS, StampFrame.PRINT),
    INSTANT("instant", StampFont.MARKER, StampColors.BLACK, StampEffect.FLAT, DateStyle.WORDS, StampFrame.INSTANT),
    GREEN("green", StampFont.DOTS, StampColors.GREEN, StampEffect.GLOW, DateStyle.DASHES),
    DIGITAL("digital", StampFont.DIGITAL, StampColors.CYAN, StampEffect.BLOOM, DateStyle.DASHES),
    PIXEL("pixel", StampFont.PIXEL, StampColors.WHITE, StampEffect.OUTLINE, DateStyle.SLASHES),
    POSTER("poster", StampFont.POSTER, StampColors.WHITE, StampEffect.LABEL, DateStyle.MONTH),
    WORN("worn", StampFont.WORN, StampColors.BLACK, StampEffect.LABEL, DateStyle.DOTS),
    SCRIPT("script", StampFont.SCRIPT, StampColors.WHITE, StampEffect.SHADOW, DateStyle.WORDS),
    ;

    val pro: Boolean get() = font.pro || effect.pro || frame.pro || !StampColors.isFree(color)

    /** The look's parts on default settings, for sample tiles. */
    val settings: StampSettings get() = StampSettings().withLook(this)

    companion object {
        fun fromId(id: String?): StampLook? = entries.firstOrNull { it.id == id }
    }
}

data class StampSettings(
    val font: StampFont = StampFont.LCD,
    val color: Long = StampColors.ORANGE,
    val effect: StampEffect = StampEffect.GLOW,
    val style: DateStyle = DateStyle.CAMERA,
    val order: StampOrder = StampOrder.YMD,
    val time: TimeMode = TimeMode.OFF,
    /** 12-hour clock. Fonts that can't spell AM/PM keep 24 hours. */
    val hour12: Boolean = false,
    val position: StampPosition = StampPosition.BOTTOM_RIGHT,
    /** Digit height as a share of the photo's short side. */
    val size: Float = DEFAULT_SIZE,
    /** Gap from the photo's edge as a share of the short side. */
    val margin: Float = DEFAULT_MARGIN,
    val opacity: Float = 1f,
    val frame: StampFrame = StampFrame.NONE,
    /** Copy GPS tags into the stamped copy. On by default: the copy keeps the original's data. */
    val keepLocation: Boolean = true,
) {
    /** True when any part needs the Pro unlock. */
    val needsPro: Boolean
        get() = font.pro || effect.pro || frame.pro || !StampColors.isFree(color)

    /** The preset these parts match, or null for a custom mix. */
    val look: StampLook?
        get() = StampLook.entries.firstOrNull {
            it.font == font && it.color == color && it.effect == effect && it.style == style && it.frame == frame
        }

    fun withLook(look: StampLook): StampSettings =
        copy(font = look.font, color = look.color, effect = look.effect, style = look.style, frame = look.frame)

    /** Fixes parts that don't fit together, after any change. */
    fun normalized(): StampSettings = copy(
        style = style.fallbackFor(font),
        size = size.coerceIn(MIN_SIZE, MAX_SIZE),
        margin = margin.coerceIn(MIN_MARGIN, MAX_MARGIN),
        opacity = opacity.coerceIn(MIN_OPACITY, 1f),
    )

    /**
     * What is actually drawn. On a paper border light can't show (screen blend on white
     * stays white) and a pale colour vanishes, so the date prints in ink there. The user's
     * own choice is kept, so it comes back when the frame is taken off.
     */
    fun drawn(): StampSettings {
        if (!frame.paper) return this
        val inkEffect = if (effect.isLight || effect == StampEffect.SHADOW) StampEffect.FLAT else effect
        val inkColor =
            if (inkEffect != StampEffect.LABEL && StampColors.luminance(color) > PAPER_MAX_LUMINANCE) StampColors.INK else color
        return copy(effect = inkEffect, color = inkColor)
    }

    /**
     * The nearest free version of these settings: each Pro part swaps for the free part
     * closest to it, and everything free stays. Lets someone who tried Pro parts stamp
     * now without starting over.
     */
    fun withoutPro(): StampSettings {
        val freeFont = if (!font.pro) font else when (font.group) {
            FontGroup.CAMERA -> StampFont.LCD
            FontGroup.DIGITAL -> StampFont.DIGICAM
            FontGroup.TYPE -> StampFont.TYPEWRITER
            FontGroup.CAPTION -> StampFont.CAPTION
            FontGroup.HAND -> StampFont.HAND
        }
        val freeColor = when {
            StampColors.isFree(color) -> color
            StampColors.luminance(color) < 0.12 -> StampColors.BLACK
            StampColors.luminance(color) > 0.7 -> StampColors.WHITE
            else -> StampColors.FREE.minByOrNull { hueDistance(it.color, color) }!!.color
        }
        val freeEffect = when (effect) {
            StampEffect.BLOOM -> StampEffect.GLOW
            StampEffect.OUTLINE, StampEffect.LABEL -> StampEffect.SHADOW
            else -> effect
        }
        val freeFrame = if (frame.pro) StampFrame.NONE else frame
        // A paper frame printed the date in dark ink on its white border. Without the
        // border that ink lands on the photo, where it vanishes on dark scenes, so it
        // turns into a light date with a shadow, like the free looks.
        val leftPaper = frame.paper && !freeFrame.paper
        val readableColor =
            if (leftPaper && StampColors.luminance(freeColor) < PAPER_INK_LUMINANCE) StampColors.WHITE else freeColor
        val readableEffect = if (leftPaper && freeEffect == StampEffect.FLAT) StampEffect.SHADOW else freeEffect
        return copy(font = freeFont, color = readableColor, effect = readableEffect, frame = freeFrame).normalized()
    }

    /** True when the frame changes how the date looks, so the screen can say why. */
    val inkOnPaper: Boolean get() = frame.paper && drawn() != this

    /**
     * The date as the app shows it on its own dark screens (camera cards, font keys, the
     * unlock sheet). Those screens show the digits only, so the frame comes off. A dark
     * colour (paper ink, black, deep custom tones) would vanish there, so it shows light:
     * a neutral ink turns cream, a dark colour keeps its hue and pales until it reads.
     * A label effect brings its own light plate, so it stays as it is.
     */
    fun onScreen(): StampSettings {
        val bare = copy(frame = StampFrame.NONE)
        if (effect == StampEffect.LABEL || StampColors.luminance(color) >= SCREEN_MIN_LUMINANCE) return bare
        return bare.copy(color = StampColors.readableOnDark(color, SCREEN_MIN_LUMINANCE))
    }

    companion object {
        /** Medium matches a real 35 mm date back: digits ~1.2 mm tall on a 24 mm frame. */
        const val DEFAULT_SIZE = 0.048f
        const val MIN_SIZE = 0.025f
        const val MAX_SIZE = 0.09f

        /** Real date backs sat about 4–5 % in from the edge. */
        const val DEFAULT_MARGIN = 0.045f
        const val MIN_MARGIN = 0.01f
        const val MAX_MARGIN = 0.10f

        const val MIN_OPACITY = 0.3f

        /** Colours lighter than this print in ink on a paper border. */
        const val PAPER_MAX_LUMINANCE = 0.45

        /** Colours darker than this were ink on paper; off the paper they turn white. */
        const val PAPER_INK_LUMINANCE = 0.4

        /**
         * Colours darker than this show light on the app's dark screens. About 3.5:1
         * against the screen, the large-text level; red LED (0.26) stays red.
         */
        const val SCREEN_MIN_LUMINANCE = 0.2

        /** Distance between two colours on the hue wheel and in lightness, for swaps. */
        private fun hueDistance(a: Long, b: Long): Float {
            val (ha, sa) = StampColors.hueShadeOf(a)
            val (hb, sb) = StampColors.hueShadeOf(b)
            val dh = kotlin.math.abs(ha - hb).let { if (it > 180f) 360f - it else it } / 180f
            return dh + kotlin.math.abs(sa - sb)
        }
    }
}
