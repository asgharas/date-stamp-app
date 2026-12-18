package com.luminalabs.datestamp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.R

/**
 * A compact digital camera from about 2004: a brushed aluminium body, a glossy black
 * screen bezel, a backlit mono LCD for numbers, Silkscreen text on the screen like a
 * camera's on-screen display, a blue status LED and the orange date-back LED.
 *
 * Every colour has one job. Aluminium is the body and the secondary controls; the gloss
 * black is the one main action on each screen; blue marks what is selected; orange is
 * the date itself and the "working" light. Status colours (estimate, problem) appear
 * only next to the photo they describe.
 */
object Palette {
    // Brushed aluminium body, top to bottom.
    val AluHi = Color(0xFFECEEF1)
    val AluMid = Color(0xFFD4D8DD)
    val AluLo = Color(0xFFBFC4CA)
    val AluEdge = Color(0xFF9AA0A7)
    val AluShadow = Color(0xFF7D838A)

    // Raised aluminium keys.
    val KeyHi = Color(0xFFF6F7F9)
    val KeyLo = Color(0xFFD6DADF)

    // Recessed tracks cut into the body.
    val TrackHi = Color(0xFFB4B9BF)
    val TrackLo = Color(0xFFCDD1D6)

    // Engraved text on the body.
    val Engrave = Color(0xFF3B4046)
    val EngraveMid = Color(0xFF5E646B)
    val EngraveLow = Color(0xFF80868D)

    // Glossy screen bezel and the screen itself.
    val BezelHi = Color(0xFF3A3D42)
    val BezelMid = Color(0xFF121315)
    val BezelLo = Color(0xFF050506)
    val BezelRim = Color(0xFF1B1C1F)
    val Screen = Color(0xFF0B0C0E)

    // The gloss main button.
    val GlossTop = Color(0xFF3B3E44)
    val GlossTopLo = Color(0xFF16171A)
    val GlossBottom = Color(0xFF000000)
    val GlossBottomLo = Color(0xFF1D1F23)
    val RimLight = Color(0xFFE8EAED)
    val RimDark = Color(0xFF8A9098)

    // On-screen display text (on the black screen).
    val Osd = Color(0xFFFFFFFF)
    val OsdMid = Color(0xFFB8BEC6)
    val OsdLow = Color(0xFF7E858E)

    // Backlit mono LCD for numbers.
    val LcdHi = Color(0xFFCFE9E6)
    val LcdLo = Color(0xFFA6CFC9)
    val LcdInk = Color(0xFF16332F)
    val LcdGhost = Color(0x1A16332F)

    // Lights.
    val BlueLed = Color(0xFF5FB4FF)
    val SelectHi = Color(0xFF3D86F0)
    val SelectLo = Color(0xFF1F5FC9)
    val Led = Color(0xFFFF8A2B)
    val LedDim = Color(0xFF5A3214)

    // Pro chip.
    val ProHi = Color(0xFFF4E3B5)
    val ProLo = Color(0xFFC9A55C)
    val ProInk = Color(0xFF3E2C08)

    // Status, only next to the photo it describes.
    val Estimate = Color(0xFF8A5A0E)
    val EstimateLed = Color(0xFFFFC66B)
    val Problem = Color(0xFFB3361F)
    val ProblemLed = Color(0xFFFF8C7A)
}

/** DSEG7: the seven-segment digits of a film camera's date back. */
val LedFontFamily = FontFamily(Font(R.font.dseg7_classic_bold_italic, FontWeight.Bold))

/** DSEG14: segment letters, for dates that spell the month. */
val AlphaLedFontFamily = FontFamily(Font(R.font.dseg14_classic_bold_italic, FontWeight.Bold))

/** Upright segments for the backlit LCD windows (counters, prices, knob values). */
val LcdFontFamily = FontFamily(Font(R.font.dseg7_classic_bold, FontWeight.Bold))

/** Wide engraved caps: the model name on the body, labels next to controls. */
val BodyCapsFamily = FontFamily(Font(R.font.ui_michroma_regular, FontWeight.Normal))

/** Semi-condensed sans for all reading text: clear at small sizes, a little technical. */
val UiFamily = FontFamily(
    Font(R.font.ui_saira_medium, FontWeight.Medium),
    Font(R.font.ui_saira_medium, FontWeight.Normal),
    Font(R.font.ui_saira_semibold, FontWeight.SemiBold),
    Font(R.font.ui_saira_bold, FontWeight.Bold),
)

/** Pixel font for text on the screen, like a camera's on-screen display. */
val OsdFamily = FontFamily(Font(R.font.stamp_silkscreen, FontWeight.Normal))

/** Engraved label next to a control ("SIZE", "CORNER"). */
val EngravedLabel = TextStyle(
    fontFamily = BodyCapsFamily,
    fontSize = 10.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.14.em,
    color = Palette.EngraveMid,
)

/** On-screen display text. */
val OsdText = TextStyle(
    fontFamily = OsdFamily,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.04.em,
)

private val colors = lightColorScheme(
    primary = Palette.SelectLo,
    onPrimary = Color.White,
    primaryContainer = Palette.AluHi,
    onPrimaryContainer = Palette.Engrave,
    secondary = Palette.Led,
    onSecondary = Palette.BezelLo,
    tertiary = Palette.Estimate,
    onTertiary = Color.White,
    background = Palette.AluMid,
    onBackground = Palette.Engrave,
    surface = Palette.AluHi,
    onSurface = Palette.Engrave,
    surfaceVariant = Palette.AluMid,
    onSurfaceVariant = Palette.EngraveMid,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Palette.AluHi,
    surfaceContainer = Palette.AluMid,
    surfaceContainerHigh = Palette.AluMid,
    surfaceContainerHighest = Palette.AluLo,
    inverseSurface = Palette.BezelMid,
    inverseOnSurface = Palette.Osd,
    inversePrimary = Palette.BlueLed,
    outline = Palette.AluEdge,
    outlineVariant = Palette.AluLo,
    error = Palette.Problem,
    onError = Color.White,
    scrim = Color(0x99000000),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

private val base = Typography()

private val typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = UiFamily, fontWeight = FontWeight.Bold),
    displayMedium = base.displayMedium.copy(fontFamily = UiFamily, fontWeight = FontWeight.Bold),
    displaySmall = base.displaySmall.copy(fontFamily = UiFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 38.sp),
    headlineLarge = base.headlineLarge.copy(fontFamily = UiFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp),
    headlineMedium = base.headlineMedium.copy(fontFamily = UiFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp),
    headlineSmall = base.headlineSmall.copy(fontFamily = UiFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 26.sp),
    titleLarge = base.titleLarge.copy(fontFamily = UiFamily, fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontFamily = UiFamily, fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontFamily = UiFamily, fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(fontFamily = UiFamily, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = base.bodyMedium.copy(fontFamily = UiFamily, fontSize = 14.5.sp, lineHeight = 20.sp),
    bodySmall = base.bodySmall.copy(fontFamily = UiFamily, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = base.labelLarge.copy(fontFamily = UiFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.02.em),
    labelMedium = base.labelMedium.copy(fontFamily = UiFamily, fontWeight = FontWeight.SemiBold),
    labelSmall = EngravedLabel,
)

@Composable
fun DateStampTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, shapes = shapes, typography = typography, content = content)
}
