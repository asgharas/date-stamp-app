package com.luminalabs.datestamp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.luminalabs.datestamp.R

/**
 * One dark "camera body" world. The app is about film-era date imprints, so the ground
 * is a warm near-black (not neutral grey) and the only saturated colour is the LED
 * orange of the date stamp itself. It marks primary actions and the stamp, nothing else.
 */
object Palette {
    val Body = Color(0xFF13100E)        // window ground
    val Chrome = Color(0xFF1B1613)      // top and bottom bars
    val Tile = Color(0xFF241E1A)        // photo tile placeholder, cards
    val Sheet = Color(0xFF2A2320)       // sheets and dialogs
    val Raised = Color(0xFF342B27)      // pressed / outline variant
    val Hairline = Color(0xFF3E3430)

    val TextHigh = Color(0xFFF3ECE6)
    val TextMid = Color(0xFFBDB2AA)
    val TextLow = Color(0xFF8C8079)

    /** The LED. Close to the sodium-orange of classic film-camera date backs. */
    val Led = Color(0xFFFF8A2B)
    val LedDim = Color(0x33FF8A2B)      // unlit segments' glow layer
    val OnLed = Color(0xFF2A1405)

    /** Estimated dates: amber, set apart from the LED orange by hue and by an icon. */
    val Estimate = Color(0xFFE9C46A)
    /** No date / unreadable. */
    val Problem = Color(0xFFFF8C7A)
}

private val colors = darkColorScheme(
    primary = Palette.Led,
    onPrimary = Palette.OnLed,
    primaryContainer = Color(0xFF4A2A12),
    onPrimaryContainer = Color(0xFFFFDCC2),
    secondary = Palette.TextMid,
    onSecondary = Palette.Body,
    secondaryContainer = Palette.Raised,
    onSecondaryContainer = Palette.TextHigh,
    tertiary = Palette.Estimate,
    onTertiary = Color(0xFF2B2000),
    background = Palette.Body,
    onBackground = Palette.TextHigh,
    surface = Palette.Body,
    onSurface = Palette.TextHigh,
    surfaceVariant = Palette.Tile,
    onSurfaceVariant = Palette.TextMid,
    surfaceContainerLowest = Palette.Body,
    surfaceContainerLow = Palette.Chrome,
    surfaceContainer = Palette.Chrome,
    surfaceContainerHigh = Palette.Sheet,
    surfaceContainerHighest = Palette.Raised,
    inverseSurface = Palette.TextHigh,
    inverseOnSurface = Palette.Body,
    inversePrimary = Color(0xFF9A4A0B),
    outline = Palette.Hairline,
    outlineVariant = Palette.Raised,
    error = Palette.Problem,
    onError = Color(0xFF3B0A04),
    scrim = Color(0xCC000000),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Seven-segment face (DSEG7 Classic, SIL OFL 1.1). Used only for stamp dates. */
val LedFontFamily = FontFamily(Font(R.font.dseg7_classic_bold_italic))

@Composable
fun DateStampTheme(content: @Composable () -> Unit) {
    // Roboto (platform default) for all UI text: this is a tool, and the system face
    // reads best at small sizes. Character comes from the LED face, not the UI type.
    MaterialTheme(
        colorScheme = colors,
        typography = Typography(),
        shapes = shapes,
        content = content,
    )
}
