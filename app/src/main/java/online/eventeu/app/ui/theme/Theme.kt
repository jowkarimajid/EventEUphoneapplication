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
    primary = Color(0xFF765A27), onPrimary = Color.White,
    primaryContainer = Color(0xFFFCDC9B), onPrimaryContainer = Color(0xFF271900),
    secondary = Color(0xFF5C4311), onSecondary = Color.White,
    secondaryContainer = Color(0xFFEEE1D1), onSecondaryContainer = Color(0xFF211B11),
    tertiary = Color(0xFF314769), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6E2F8), onTertiaryContainer = Color(0xFF0B1C32),
    background = Color(0xFFF6F4EF), onBackground = Color(0xFF1A1C1E),
    surface = Color.White, onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFEEE1D1), onSurfaceVariant = Color(0xFF4E463A),
    outline = Color(0xFF7E7568), outlineVariant = Color(0xFFD1C5B5),
)

private val TealDark = darkColorScheme(
    primary = Color(0xFFE6C184), onPrimary = Color(0xFF271900),
    primaryContainer = Color(0xFF765A27), onPrimaryContainer = Color(0xFFFFDEAA),
    secondary = Color(0xFFD2B477), onSecondary = Color(0xFF261A00),
    secondaryContainer = Color(0xFF402D00), onSecondaryContainer = Color(0xFFFFDF9E),
    tertiary = Color(0xFFB1C7F0), onTertiary = Color(0xFF193151),
    tertiaryContainer = Color(0xFF293A52), onTertiaryContainer = Color(0xFFDCE7FF),
    background = Color(0xFF141618), onBackground = Color(0xFFF5F1E8),
    surface = Color(0xFF202326), onSurface = Color(0xFFF5F1E8),
    surfaceVariant = Color(0xFF292D31), onSurfaceVariant = Color(0xFFD1C5B5),
    outline = Color(0xFF9A8F81), outlineVariant = Color(0xFF3A3E42),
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
    /** Obsidian Gold. Legacy preference id retained. */
    TEAL("teal"),
    /** Midnight Electric. Legacy preference id retained. */
    OCEAN("ocean"),
    /** Ivory & Forest. Legacy preference id retained. */
    VIOLET("violet"),
    /** Sunset Pop. Legacy preference id retained. */
    SUNSET("sunset"),
    /** Emerald Prestige. Legacy preference id retained. */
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
    primary = Color(0xFF1556A4), primaryContainer = Color(0xFFD9E7FF), onPrimaryContainer = Color(0xFF001B3F),
    secondary = Color(0xFF15243C), secondaryContainer = Color(0xFFDCE5F4),
    tertiary = Color(0xFF735C00), tertiaryContainer = Color(0xFFFFE0A6), onTertiaryContainer = Color(0xFF261900),
    background = Color(0xFFF4F7FC), text = Color(0xFF172235),
    surfaceVariant = Color(0xFFE1E9F5), onSurfaceVariant = Color(0xFF3F4C61), outline = Color(0xFF68778D),
    darkPrimary = Color(0xFF58B8FF), darkOnPrimary = Color(0xFF052B47), darkPrimaryContainer = Color(0xFF174B72),
    darkSecondary = Color(0xFFA8D9FF), darkTertiary = Color(0xFFFFCA80),
    darkBackground = Color(0xFF0B1220), darkSurface = Color(0xFF151F33), darkText = Color(0xFFF2F6FC),
    darkSurfaceVariant = Color(0xFF26344A), darkOnSurfaceVariant = Color(0xFFD0D9E8),
)

private val Violet = Palette(
    primary = Color(0xFF28634D), primaryContainer = Color(0xFFD4E9DC), onPrimaryContainer = Color(0xFF082D20),
    secondary = Color(0xFF243E32), secondaryContainer = Color(0xFFDDE9E0),
    tertiary = Color(0xFF775B28), tertiaryContainer = Color(0xFFF1E2C2), onTertiaryContainer = Color(0xFF30210A),
    background = Color(0xFFF3F0E7), text = Color(0xFF1C2922),
    surfaceVariant = Color(0xFFE3E7DC), onSurfaceVariant = Color(0xFF46564B), outline = Color(0xFF718174),
    darkPrimary = Color(0xFF8FC6A8), darkOnPrimary = Color(0xFF0B2C20), darkPrimaryContainer = Color(0xFF24543F),
    darkSecondary = Color(0xFFC1D9CA), darkTertiary = Color(0xFFE1C38B),
    darkBackground = Color(0xFF101E19), darkSurface = Color(0xFF192B24), darkText = Color(0xFFEAF3EC),
    darkSurfaceVariant = Color(0xFF2A4036), darkOnSurfaceVariant = Color(0xFFC5D8CC),
)

private val Sunset = Palette(
    primary = Color(0xFFB7463C), primaryContainer = Color(0xFFFFDAD3), onPrimaryContainer = Color(0xFF3F0805),
    secondary = Color(0xFF492B28), secondaryContainer = Color(0xFFF4E1DD),
    tertiary = Color(0xFF765000), tertiaryContainer = Color(0xFFFFE0A6), onTertiaryContainer = Color(0xFF2A1900),
    background = Color(0xFFFFF2ED), text = Color(0xFF2B1D1A),
    surfaceVariant = Color(0xFFF3E3DE), onSurfaceVariant = Color(0xFF59433E), outline = Color(0xFF876F69),
    darkPrimary = Color(0xFFFF9B80), darkOnPrimary = Color(0xFF421006), darkPrimaryContainer = Color(0xFF873A2F),
    darkSecondary = Color(0xFFFFC1B0), darkTertiary = Color(0xFFFFCF78),
    darkBackground = Color(0xFF241512), darkSurface = Color(0xFF35221D), darkText = Color(0xFFFFF0EB),
    darkSurfaceVariant = Color(0xFF4A302A), darkOnSurfaceVariant = Color(0xFFE8C9C0),
)

private val Berry = Palette(
    primary = Color(0xFF1F5B4C), primaryContainer = Color(0xFFD0E9DF), onPrimaryContainer = Color(0xFF062E24),
    secondary = Color(0xFF1C4037), secondaryContainer = Color(0xFFDCEAE4),
    tertiary = Color(0xFF765A2D), tertiaryContainer = Color(0xFFF2E2C3), onTertiaryContainer = Color(0xFF2B1E0A),
    background = Color(0xFFF4F1E8), text = Color(0xFF1A2A25),
    surfaceVariant = Color(0xFFE3E7DE), onSurfaceVariant = Color(0xFF45564E), outline = Color(0xFF718177),
    darkPrimary = Color(0xFFC6A86B), darkOnPrimary = Color(0xFF2B210E), darkPrimaryContainer = Color(0xFF70572C),
    darkSecondary = Color(0xFFD8C28F), darkTertiary = Color(0xFF9ED0B7),
    darkBackground = Color(0xFF0D2924), darkSurface = Color(0xFF183B34), darkText = Color(0xFFEAF3EF),
    darkSurfaceVariant = Color(0xFF285148), darkOnSurfaceVariant = Color(0xFFC4DDD3),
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
        displayLarge = style(36, FontWeight.SemiBold, 42, 48, -0.5).copy(fontFamily = FontFamily.Serif),
        displayMedium = style(32, FontWeight.SemiBold, 38, 44, -0.25).copy(fontFamily = FontFamily.Serif),
        displaySmall = style(28, FontWeight.SemiBold, 34, 42, -0.25).copy(fontFamily = FontFamily.Serif),
        headlineLarge = style(24, FontWeight.SemiBold, 30, 38, -0.2).copy(fontFamily = FontFamily.Serif),
        headlineMedium = style(22, FontWeight.SemiBold, 28, 36, -0.15).copy(fontFamily = FontFamily.Serif),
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
