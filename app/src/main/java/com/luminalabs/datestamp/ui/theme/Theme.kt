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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.luminalabs.datestamp.R

/**
 * The light table. Photos are judged on a warm lightbox, laid out as a contact sheet:
 * cream paper ground, black film-base strips with sprocket holes, orange edge print,
 * and the date stamp's own LED orange as the one hot colour. Type is set like a photo
 * lab's paperwork: a serif for headlines, a monospace for labels and counts.
 *
 * The stamping screen flips to a darkroom (film black), the only dark surface.
 */
object Palette {
    // Paper
    val Paper = Color(0xFFF3EDE3)       // window ground (lightbox through paper)
    val PaperDeep = Color(0xFFE9E1D4)   // trays, cards, sheets
    val PaperEdge = Color(0xFFDCD2C2)   // hairlines and dividers on paper
    val PrintWhite = Color(0xFFFBF8F2)  // white print borders

    // Ink
    val Ink = Color(0xFF1E1A16)
    val InkMid = Color(0xFF5E554C)
    val InkLow = Color(0xFF8C8377)

    // Film and darkroom
    val Film = Color(0xFF17120F)        // film base strip, camera back
    val FilmRaised = Color(0xFF2A221D)  // controls on the camera back
    val FilmLine = Color(0xFF3A302A)
    val Sprocket = Color(0xFFF8F3EA)    // holes show the lightbox through the film
    val EdgePrint = Color(0xFFF0902F)   // the orange frame numbers printed on film edges
    val Lcd = Color(0xFF0D0C0A)         // LCD window glass
    val OnFilm = Color(0xFFF4EDE3)
    val OnFilmMid = Color(0xFFB3A79C)
    val OnFilmLow = Color(0xFF7D7268)

    /** The LED: sodium orange of classic date backs. Stamps and the frame counter only. */
    val Led = Color(0xFFFF8A2B)

    // Meaning (on paper)
    val Estimate = Color(0xFFA86A12)    // amber ink: estimated date
    val EstimateLed = Color(0xFFFFC66B) // the same, as an LED on a photo
    val Problem = Color(0xFFB8402B)     // no date / can't open
    val ProblemLed = Color(0xFFFF8C7A)
}

val LedFontFamily = FontFamily(Font(R.font.dseg7_classic_bold_italic))
val AlphaLedFontFamily = FontFamily(Font(R.font.dseg14_classic_bold_italic))

val SerifFamily = FontFamily(
    Font(R.font.instrument_serif_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic),
)

val MonoFamily = FontFamily(
    Font(R.font.plex_mono_regular, FontWeight.Normal),
    Font(R.font.plex_mono_medium, FontWeight.Medium),
    Font(R.font.plex_mono_semibold, FontWeight.SemiBold),
)

/** Lab-paperwork label: monospace caps with open tracking ("36 FRAMES · 2 ESTIMATED"). */
val LabelMono = TextStyle(
    fontFamily = MonoFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.08.em,
)

private val colors = lightColorScheme(
    primary = Palette.Ink,
    onPrimary = Palette.Paper,
    primaryContainer = Palette.PaperDeep,
    onPrimaryContainer = Palette.Ink,
    secondary = Palette.EdgePrint,
    onSecondary = Palette.Ink,
    secondaryContainer = Color(0xFFF6D9BC),
    onSecondaryContainer = Color(0xFF3B1E05),
    tertiary = Palette.Estimate,
    onTertiary = Palette.PrintWhite,
    background = Palette.Paper,
    onBackground = Palette.Ink,
    surface = Palette.Paper,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.PaperDeep,
    onSurfaceVariant = Palette.InkMid,
    surfaceContainerLowest = Palette.PrintWhite,
    surfaceContainerLow = Palette.Paper,
    surfaceContainer = Palette.PaperDeep,
    surfaceContainerHigh = Palette.PaperDeep,
    surfaceContainerHighest = Palette.PaperEdge,
    inverseSurface = Palette.Ink,
    inverseOnSurface = Palette.Paper,
    inversePrimary = Palette.Led,
    outline = Palette.InkLow,
    outlineVariant = Palette.PaperEdge,
    error = Palette.Problem,
    onError = Palette.PrintWhite,
    scrim = Color(0x99000000),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),  // prints: barely rounded paper corners
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(18.dp),      // camera back
    extraLarge = RoundedCornerShape(26.dp),
)

private val base = Typography()

private val typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = SerifFamily, letterSpacing = (-0.01).em),
    displayMedium = base.displayMedium.copy(fontFamily = SerifFamily, letterSpacing = (-0.01).em),
    displaySmall = base.displaySmall.copy(fontFamily = SerifFamily, fontSize = 38.sp, lineHeight = 42.sp),
    headlineLarge = base.headlineLarge.copy(fontFamily = SerifFamily, fontSize = 34.sp, lineHeight = 38.sp),
    headlineMedium = base.headlineMedium.copy(fontFamily = SerifFamily, fontSize = 30.sp, lineHeight = 34.sp),
    headlineSmall = base.headlineSmall.copy(fontFamily = SerifFamily, fontSize = 26.sp, lineHeight = 30.sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Medium),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Medium),
    titleSmall = base.titleSmall,
    bodyLarge = base.bodyLarge.copy(lineHeight = 24.sp),
    bodyMedium = base.bodyMedium.copy(lineHeight = 21.sp),
    bodySmall = base.bodySmall,
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.02.em),
    labelMedium = LabelMono,
    labelSmall = LabelMono.copy(fontSize = 10.sp, lineHeight = 14.sp),
)

@Composable
fun DateStampTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, shapes = shapes, typography = typography, content = content)
}
