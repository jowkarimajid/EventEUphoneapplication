package online.eventeu.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import online.eventeu.app.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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

private val TealLight = lightColorScheme(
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

private val TealDark = darkColorScheme(
    primary = Color(0xFF6FD3C7),
    onPrimary = Color(0xFF003732),
    primaryContainer = Color(0xFF005049),
    onPrimaryContainer = Color(0xFFCDEBE7),
    secondary = Color(0xFFB7C9D7),
    onSecondary = DeepNavy,
    secondaryContainer = Color(0xFF2A3D4B),
    onSecondaryContainer = Color(0xFFE3E8EA),
    tertiary = WarmAccent,
    onTertiary = Color(0xFF2C1800),
    tertiaryContainer = Color(0xFF2A3D4B),
    onTertiaryContainer = WarmAccent,
    background = Color(0xFF0F1B24),
    onBackground = Color(0xFFE3E8EA),
    surface = DeepNavy,
    onSurface = Color(0xFFE3E8EA),
    surfaceVariant = Color(0xFF2A3D4B),
    onSurfaceVariant = Color(0xFFC0CBD0),
)

/**
 * Key colors of one user-selectable palette. Every text/background pair below meets WCAG 2.2 AA
 * (4.5:1); measured ratios are in [ColorTheme]. The teal palette keeps its hand-tuned schemes.
 */
private data class Palette(
    val primary: Color, val primaryContainer: Color, val onPrimaryContainer: Color,
    val secondary: Color, val secondaryContainer: Color,
    val tertiary: Color, val tertiaryContainer: Color, val onTertiaryContainer: Color,
    val background: Color, val text: Color, val surfaceVariant: Color, val onSurfaceVariant: Color, val outline: Color,
    val darkPrimary: Color, val darkOnPrimary: Color, val darkPrimaryContainer: Color, val darkSecondary: Color,
    val darkTertiary: Color, val darkBackground: Color, val darkSurface: Color, val darkText: Color,
    val darkSurfaceVariant: Color, val darkOnSurfaceVariant: Color,
) {
    fun light() = lightColorScheme(
        primary = primary, onPrimary = Color.White,
        primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = secondary, onSecondary = Color.White,
        secondaryContainer = secondaryContainer, onSecondaryContainer = secondary,
        tertiary = tertiary, tertiaryContainer = tertiaryContainer, onTertiaryContainer = onTertiaryContainer,
        background = background, onBackground = text, surface = Color.White, onSurface = text,
        surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant, outline = outline,
    )

    fun dark() = darkColorScheme(
        primary = darkPrimary, onPrimary = darkOnPrimary,
        primaryContainer = darkPrimaryContainer, onPrimaryContainer = primaryContainer,
        secondary = darkSecondary, onSecondary = darkBackground,
        secondaryContainer = darkSurfaceVariant, onSecondaryContainer = darkText,
        tertiary = darkTertiary, onTertiary = darkBackground,
        tertiaryContainer = darkSurfaceVariant, onTertiaryContainer = darkTertiary,
        background = darkBackground, onBackground = darkText, surface = darkSurface, onSurface = darkText,
        surfaceVariant = darkSurfaceVariant, onSurfaceVariant = darkOnSurfaceVariant,
    )
}

/**
 * User-selectable color themes (only colors change, never content). Contrast, light / dark:
 * white on primary, primary on background, text on background; onPrimary on dark primary,
 * dark primary on dark background, text on dark background.
 */
enum class ColorTheme(val id: String) {
    /** Brand default. 5.9, 5.5, 12.2 / 7.4, 9.8, 14.1. */
    TEAL("teal"),
    /** 6.1, 5.7, 14.6 / 7.1, 9.9, 14.6. */
    OCEAN("ocean"),
    /** 7.3, 6.7, 15.0 / 7.8, 10.2, 15.1. */
    VIOLET("violet"),
    /** 5.7, 5.4, 14.8 / 7.4, 10.4, 15.1. */
    SUNSET("sunset"),
    /** 6.8, 6.3, 15.0 / 7.7, 10.6, 14.9. */
    BERRY("berry");

    companion object {
        fun fromId(id: String?): ColorTheme = entries.firstOrNull { it.id == id } ?: TEAL
    }
}

/** Light, dark, or follow the phone's setting. */
enum class DarkMode(val id: String) {
    SYSTEM("system"), LIGHT("light"), DARK("dark");

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromId(id: String?): DarkMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

private val Ocean = Palette(
    primary = Color(0xFF1D5FBF), primaryContainer = Color(0xFFD6E3FF), onPrimaryContainer = Color(0xFF001B3F),
    secondary = Color(0xFF17233A), secondaryContainer = Color(0xFFDAE2F0),
    tertiary = Color(0xFF7A5300), tertiaryContainer = Color(0xFFFFDFA6), onTertiaryContainer = Color(0xFF261900),
    background = Color(0xFFF4F7FC), text = Color(0xFF1B2430),
    surfaceVariant = Color(0xFFE1E7F0), onSurfaceVariant = Color(0xFF444D5A), outline = Color(0xFF6E7787),
    darkPrimary = Color(0xFF9DC2FF), darkOnPrimary = Color(0xFF00306B), darkPrimaryContainer = Color(0xFF0E4594),
    darkSecondary = Color(0xFFBCC7DB), darkTertiary = Color(0xFFF2B544),
    darkBackground = Color(0xFF0E1726), darkSurface = Color(0xFF17233A), darkText = Color(0xFFE2E8F2),
    darkSurfaceVariant = Color(0xFF2A3850), darkOnSurfaceVariant = Color(0xFFC2CAD8),
)

private val Violet = Palette(
    primary = Color(0xFF6236C9), primaryContainer = Color(0xFFE8DDFF), onPrimaryContainer = Color(0xFF21005E),
    secondary = Color(0xFF1E1830), secondaryContainer = Color(0xFFE4DFF0),
    tertiary = Color(0xFF00695F), tertiaryContainer = Color(0xFFB8F0E7), onTertiaryContainer = Color(0xFF00201C),
    background = Color(0xFFF7F5FC), text = Color(0xFF221D33),
    surfaceVariant = Color(0xFFE7E2F2), onSurfaceVariant = Color(0xFF4A4459), outline = Color(0xFF777089),
    darkPrimary = Color(0xFFC9B2FF), darkOnPrimary = Color(0xFF2E0F78), darkPrimaryContainer = Color(0xFF4A1FA8),
    darkSecondary = Color(0xFFCBC3DD), darkTertiary = Color(0xFF2EC4B6),
    darkBackground = Color(0xFF120E1F), darkSurface = Color(0xFF1E1830), darkText = Color(0xFFE8E3F5),
    darkSurfaceVariant = Color(0xFF332C47), darkOnSurfaceVariant = Color(0xFFCBC4DB),
)

private val Sunset = Palette(
    primary = Color(0xFFB4400F), primaryContainer = Color(0xFFFFE2D6), onPrimaryContainer = Color(0xFF380D00),
    secondary = Color(0xFF2A1F19), secondaryContainer = Color(0xFFF0E2DA),
    tertiary = Color(0xFF735C00), tertiaryContainer = Color(0xFFFFE17A), onTertiaryContainer = Color(0xFF231B00),
    background = Color(0xFFFCF7F3), text = Color(0xFF2B211C),
    surfaceVariant = Color(0xFFF2E6DF), onSurfaceVariant = Color(0xFF53443C), outline = Color(0xFF85736A),
    darkPrimary = Color(0xFFFFB38A), darkOnPrimary = Color(0xFF5A1E00), darkPrimaryContainer = Color(0xFF8A2E05),
    darkSecondary = Color(0xFFDCC7BD), darkTertiary = Color(0xFFF4C542),
    darkBackground = Color(0xFF1C1410), darkSurface = Color(0xFF2A1F19), darkText = Color(0xFFF2E8E2),
    darkSurfaceVariant = Color(0xFF3F322B), darkOnSurfaceVariant = Color(0xFFD8C8BF),
)

private val Berry = Palette(
    primary = Color(0xFFA8265B), primaryContainer = Color(0xFFFFD9E3), onPrimaryContainer = Color(0xFF3E001B),
    secondary = Color(0xFF2B1C24), secondaryContainer = Color(0xFFF1DEE6),
    tertiary = Color(0xFF5F42B0), tertiaryContainer = Color(0xFFE8DDFF), onTertiaryContainer = Color(0xFF1D0060),
    background = Color(0xFFFCF5F8), text = Color(0xFF2B1D24),
    surfaceVariant = Color(0xFFF2E3EA), onSurfaceVariant = Color(0xFF524349), outline = Color(0xFF84737A),
    darkPrimary = Color(0xFFFFADCB), darkOnPrimary = Color(0xFF5E0B2D), darkPrimaryContainer = Color(0xFF861A47),
    darkSecondary = Color(0xFFDDC2CD), darkTertiary = Color(0xFFCDBDFF),
    darkBackground = Color(0xFF1C1117), darkSurface = Color(0xFF2B1C24), darkText = Color(0xFFF2E4EA),
    darkSurfaceVariant = Color(0xFF41303A), darkOnSurfaceVariant = Color(0xFFD9C3CC),
)

private val OceanLight = Ocean.light(); private val OceanDark = Ocean.dark()
private val VioletLight = Violet.light(); private val VioletDark = Violet.dark()
private val SunsetLight = Sunset.light(); private val SunsetDark = Sunset.dark()
private val BerryLight = Berry.light(); private val BerryDark = Berry.dark()

fun colorSchemeFor(theme: ColorTheme, dark: Boolean): ColorScheme = when (theme) {
    ColorTheme.TEAL -> if (dark) TealDark else TealLight
    ColorTheme.OCEAN -> if (dark) OceanDark else OceanLight
    ColorTheme.VIOLET -> if (dark) VioletDark else VioletLight
    ColorTheme.SUNSET -> if (dark) SunsetDark else SunsetLight
    ColorTheme.BERRY -> if (dark) BerryDark else BerryLight
}.withThemeContainers(dark)

/**
 * Material 3 components (navigation bar, cards, menus, sheets) draw on the surfaceContainer roles,
 * which otherwise keep Material's default lavender tones. Derive them from each theme instead.
 */
private fun ColorScheme.withThemeContainers(dark: Boolean): ColorScheme {
    val base = if (dark) background else surface
    return copy(
        surfaceTint = primary,
        surfaceBright = if (dark) lerp(background, surfaceVariant, 0.5f) else surface,
        surfaceDim = if (dark) background else lerp(background, surfaceVariant, 0.5f),
        surfaceContainerLowest = if (dark) background else Color.White,
        surfaceContainerLow = lerp(base, surfaceVariant, 0.2f),
        surfaceContainer = lerp(base, surfaceVariant, 0.4f),
        surfaceContainerHigh = lerp(base, surfaceVariant, 0.65f),
        surfaceContainerHighest = surfaceVariant,
    )
}

/** Swatch shown in the theme picker (the light primary). */
fun ColorTheme.swatch(): Color = colorSchemeFor(this, dark = false).primary

/** Inter (Latin, Greek, Cyrillic) and Vazirmatn (Persian, Arabic, Urdu); both variable fonts, OFL. */
val Inter = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
)
val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.SemiBold),
    Font(R.font.vazirmatn, FontWeight.Bold),
)

private val RTL_SCRIPT_LANGUAGES = setOf("fa", "ar", "ur", "ps", "ku")

/** Type scale of the final design (sp): headline 26/24/20, title 18/16/14, body 16/14/12, label 14/12. */
fun editorialTypography(family: FontFamily, relaxed: Boolean): Typography {
    // Arabic-script text needs taller lines (design: body 16/28 instead of 16/24).
    fun lh(latin: Int, arabic: Int) = (if (relaxed) arabic else latin).sp
    fun style(size: Int, weight: FontWeight, line: Int, arabicLine: Int, spacing: Double = 0.0) = TextStyle(
        fontFamily = family, fontSize = size.sp, fontWeight = weight, lineHeight = lh(line, arabicLine),
        letterSpacing = if (relaxed) 0.sp else spacing.sp,
    )
    return Typography(
        displaySmall = style(32, FontWeight.SemiBold, 38, 48, -0.25),
        headlineLarge = style(26, FontWeight.Bold, 32, 40, -0.2),
        headlineMedium = style(24, FontWeight.SemiBold, 30, 38, -0.15),
        headlineSmall = style(20, FontWeight.SemiBold, 26, 30),
        titleLarge = style(18, FontWeight.SemiBold, 24, 30),
        titleMedium = style(16, FontWeight.SemiBold, 22, 26),
        titleSmall = style(14, FontWeight.SemiBold, 20, 24, 0.1),
        bodyLarge = style(16, FontWeight.Normal, 24, 28),
        bodyMedium = style(14, FontWeight.Normal, 21, 24, 0.1),
        bodySmall = style(12, FontWeight.Normal, 17, 20, 0.2),
        labelLarge = style(14, FontWeight.SemiBold, 20, 22, 0.1),
        labelMedium = style(12, FontWeight.SemiBold, 16, 18, 0.25),
        labelSmall = style(12, FontWeight.SemiBold, 16, 18, 0.3),
    )
}

@Composable
fun EventEuTheme(
    colorTheme: ColorTheme = ColorTheme.TEAL,
    darkMode: DarkMode = DarkMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = darkMode.isDark(isSystemInDarkTheme())
    val language = LocalConfiguration.current.locales[0]?.language.orEmpty()
    val arabicScript = language in RTL_SCRIPT_LANGUAGES
    val typography = remember(arabicScript) { editorialTypography(if (arabicScript) Vazirmatn else Inter, arabicScript) }
    MaterialTheme(
        colorScheme = colorSchemeFor(colorTheme, dark),
        typography = typography,
        // Design: 8 dp buttons and chips, 12 dp cards and fields, 16 dp featured cards and sheets.
        shapes = Shapes(
            extraSmall = RoundedCornerShape(4.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(24.dp),
        ),
        content = content,
    )
}
