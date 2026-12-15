package online.eventeu.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

// Palette from spec §21.2, with measured WCAG contrast ratios:
//   Deep Navy on Soft Background 13.5:1, Main Text on White 13.2:1.
//   White on the spec Teal #16877D is only 4.38:1 (fails AA for normal text), so buttons and
//   links use the deeper TealAccessible #117068 (5.9:1 on white, 5.5:1 on Soft Background).
//   Warm Accent on white is 2.16:1, so it is used for decoration only, never for text.
val DeepNavy = Color(0xFF172B3A)
val Teal = Color(0xFF16877D)
val SoftBackground = Color(0xFFF5F7F6)
val MainText = Color(0xFF263238)
val WarmAccent = Color(0xFFE7A34B)
val TealAccessible = Color(0xFF117068)

private val Light = lightColorScheme(
    primary = TealAccessible,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEBE7),
    onPrimaryContainer = Color(0xFF00201D),
    secondary = DeepNavy,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7E3EC),
    onSecondaryContainer = DeepNavy,
    tertiary = Color(0xFF8A5A12), // darkened warm accent for readable text
    tertiaryContainer = Color(0xFFFFE3BE),
    onTertiaryContainer = Color(0xFF2C1800),
    background = SoftBackground,
    onBackground = MainText,
    surface = Color.White,
    onSurface = MainText,
    surfaceVariant = Color(0xFFE6ECEA),
    onSurfaceVariant = Color(0xFF475459),
    outline = Color(0xFF6F7C80),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF6FD3C7),
    onPrimary = Color(0xFF003732),
    primaryContainer = Color(0xFF005049),
    onPrimaryContainer = Color(0xFFCDEBE7),
    secondary = Color(0xFFB7C9D7),
    onSecondary = DeepNavy,
    tertiary = WarmAccent,
    background = Color(0xFF0F1B24),
    onBackground = Color(0xFFE3E8EA),
    surface = DeepNavy,
    onSurface = Color(0xFFE3E8EA),
    surfaceVariant = Color(0xFF2A3D4B),
    onSurfaceVariant = Color(0xFFC0CBD0),
)

private val EditorialTypography = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp),
    )
}

@Composable
fun EventEuTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = EditorialTypography,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(20.dp),
        ),
        content = content,
    )
}
