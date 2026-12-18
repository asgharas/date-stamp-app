package com.luminalabs.datestamp.ui.style

import androidx.annotation.StringRes
import com.luminalabs.datestamp.R
import com.luminalabs.datestamp.stamp.DateStyle
import com.luminalabs.datestamp.stamp.FontGroup
import com.luminalabs.datestamp.stamp.StampEffect
import com.luminalabs.datestamp.stamp.StampFont
import com.luminalabs.datestamp.stamp.StampFrame
import com.luminalabs.datestamp.stamp.StampLook
import com.luminalabs.datestamp.stamp.StampOrder
import com.luminalabs.datestamp.stamp.StampPosition
import com.luminalabs.datestamp.stamp.TimeMode

/** Names for every stamp part, for labels and TalkBack. One place, so screens agree. */

@StringRes
internal fun lookName(look: StampLook): Int = when (look) {
    StampLook.CLASSIC -> R.string.look_classic
    StampLook.RED -> R.string.look_red
    StampLook.AMBER -> R.string.look_amber
    StampLook.ROUND -> R.string.look_round
    StampLook.ALPHA -> R.string.look_alpha
    StampLook.DIGICAM -> R.string.look_digicam
    StampLook.TYPED -> R.string.look_typed
    StampLook.HAND -> R.string.look_hand
    StampLook.SERIF -> R.string.look_serif
    StampLook.BLOOM -> R.string.look_bloom
    StampLook.NEGATIVE -> R.string.look_negative
    StampLook.PRINT -> R.string.look_print
    StampLook.INSTANT -> R.string.look_instant
    StampLook.GREEN -> R.string.look_green
    StampLook.DIGITAL -> R.string.look_digital
    StampLook.PIXEL -> R.string.look_pixel
    StampLook.POSTER -> R.string.look_poster
    StampLook.WORN -> R.string.look_worn
    StampLook.SCRIPT -> R.string.look_script
}

@StringRes
internal fun fontName(font: StampFont): Int = when (font) {
    StampFont.LCD -> R.string.font_lcd
    StampFont.LCD_ROUND -> R.string.font_lcd_round
    StampFont.LCD_UPRIGHT -> R.string.font_lcd_upright
    StampFont.ALPHA -> R.string.font_alpha
    StampFont.DIGICAM -> R.string.font_digicam
    StampFont.DOTS -> R.string.font_dots
    StampFont.PIXEL -> R.string.font_pixel
    StampFont.DIGITAL -> R.string.font_digital
    StampFont.LAB -> R.string.font_lab
    StampFont.TYPEWRITER -> R.string.font_typewriter
    StampFont.WORN -> R.string.font_worn
    StampFont.SPACE -> R.string.font_space
    StampFont.CAPTION -> R.string.font_caption
    StampFont.POSTER -> R.string.font_poster
    StampFont.HAND -> R.string.font_hand
    StampFont.MARKER -> R.string.font_marker
    StampFont.SCRIPT -> R.string.font_script
}

@StringRes
internal fun fontGroupName(group: FontGroup): Int = when (group) {
    FontGroup.CAMERA -> R.string.font_group_camera
    FontGroup.DIGITAL -> R.string.font_group_digital
    FontGroup.TYPE -> R.string.font_group_type
    FontGroup.CAPTION -> R.string.font_group_caption
    FontGroup.HAND -> R.string.font_group_hand
}

@StringRes
internal fun colorName(id: String): Int = when (id) {
    "orange" -> R.string.color_orange
    "red" -> R.string.color_red
    "amber" -> R.string.color_amber
    "yellow" -> R.string.color_yellow
    "cream" -> R.string.color_cream
    "white" -> R.string.color_white
    "black" -> R.string.color_black
    "green" -> R.string.color_green
    "cyan" -> R.string.color_cyan
    "blue" -> R.string.color_blue
    "pink" -> R.string.color_pink
    "violet" -> R.string.color_violet
    "brick" -> R.string.color_brick
    "ink" -> R.string.color_ink
    "grey" -> R.string.color_grey
    else -> R.string.color_custom
}

@StringRes
internal fun effectName(effect: StampEffect): Int = when (effect) {
    StampEffect.GLOW -> R.string.effect_glow
    StampEffect.BLOOM -> R.string.effect_bloom
    StampEffect.SOFT -> R.string.effect_soft
    StampEffect.SHADOW -> R.string.effect_shadow
    StampEffect.FLAT -> R.string.effect_flat
    StampEffect.OUTLINE -> R.string.effect_outline
    StampEffect.LABEL -> R.string.effect_label
}

@StringRes
internal fun styleName(style: DateStyle): Int = when (style) {
    DateStyle.CAMERA -> R.string.date_style_camera
    DateStyle.SHORT_DOTS -> R.string.date_style_short_dots
    DateStyle.DOTS -> R.string.date_style_dots
    DateStyle.DASHES -> R.string.date_style_dashes
    DateStyle.SLASHES -> R.string.date_style_slashes
    DateStyle.MONTH -> R.string.date_style_month
    DateStyle.WORDS -> R.string.date_style_words
    DateStyle.WEEKDAY -> R.string.date_style_weekday
}

@StringRes
internal fun orderLabel(order: StampOrder): Int = when (order) {
    StampOrder.YMD -> R.string.order_ymd
    StampOrder.MDY -> R.string.order_mdy
    StampOrder.DMY -> R.string.order_dmy
}

@StringRes
internal fun orderDescription(order: StampOrder): Int = when (order) {
    StampOrder.YMD -> R.string.cd_order_ymd
    StampOrder.MDY -> R.string.cd_order_mdy
    StampOrder.DMY -> R.string.cd_order_dmy
}

@StringRes
internal fun timeName(time: TimeMode): Int = when (time) {
    TimeMode.OFF -> R.string.time_off
    TimeMode.WITH_DATE -> R.string.time_with_date
    TimeMode.ONLY -> R.string.time_only
}

@StringRes
internal fun positionName(position: StampPosition): Int = when (position) {
    StampPosition.TOP_LEFT -> R.string.position_tl
    StampPosition.TOP_CENTER -> R.string.position_tc
    StampPosition.TOP_RIGHT -> R.string.position_tr
    StampPosition.MIDDLE_LEFT -> R.string.position_ml
    StampPosition.CENTER -> R.string.position_c
    StampPosition.MIDDLE_RIGHT -> R.string.position_mr
    StampPosition.BOTTOM_LEFT -> R.string.position_bl
    StampPosition.BOTTOM_CENTER -> R.string.position_bc
    StampPosition.BOTTOM_RIGHT -> R.string.position_br
}

@StringRes
internal fun frameName(frame: StampFrame): Int = when (frame) {
    StampFrame.NONE -> R.string.frame_none
    StampFrame.PRINT -> R.string.frame_print
    StampFrame.INSTANT -> R.string.frame_instant
    StampFrame.NEGATIVE -> R.string.frame_negative
}
