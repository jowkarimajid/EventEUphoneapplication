package online.eventeu.app.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import online.eventeu.app.R
import online.eventeu.app.ui.apple.RowHighlight

/**
 * Theme IDs are deliberately kept stable: existing DataStore values ("teal", "ocean", etc.)
 * must continue to resolve after the visual redesign. Only their visual identities change.
 */
enum class ColorTheme(val id: String, val displayName: String) {
    TEAL("teal", "Obsidian Gold"),
    OCEAN("ocean", "Midnight Electric"),
    VIOLET("violet", "Ivory & Forest"),
    SUNSET("sunset", "Sunset Pop"),
    BERRY("berry", "Emerald Prestige");

    companion object {
        fun fromId(id: String?): ColorTheme = when (id?.lowercase()) {
            "teal", "obsidian_gold", "obsidian-gold" -> TEAL
            "ocean", "midnight_electric", "midnight-electric" -> OCEAN
            "violet", "ivory_forest", "ivory-forest" -> VIOLET
            "sunset", "sunset_pop", "sunset-pop" -> SUNSET
            "berry", "emerald_prestige", "emerald-prestige" -> BERRY
            else -> TEAL
        }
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

private val ObsidianGoldLight = lightColorScheme(
    primary = Color(0xFF765A27), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFCDC9B), onPrimaryContainer = Color(0xFF271900),
    secondary = Color(0xFF5C4311), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEE1D1), onSecondaryContainer = Color(0xFF211B11),
    tertiary = Color(0xFF314769), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCE6F5), onTertiaryContainer = Color(0xFF101D32),
    background = Color(0xFFF6F4EF), onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFEEE1D1), onSurfaceVariant = Color(0xFF4E463A),
    outline = Color(0xFF7E7568), outlineVariant = Color(0xFFD1C5B5),
    error = Color(0xFFBA1A1A), onError = Color.White,
)
private val ObsidianGoldDark = darkColorScheme(
    primary = Color(0xFFE6C184), onPrimary = Color(0xFF271900),
    primaryContainer = Color(0xFF765A27), onPrimaryContainer = Color(0xFFFFDEAA),
    secondary = Color(0xFFD2B477), onSecondary = Color(0xFF261A00),
    secondaryContainer = Color(0xFF402D00), onSecondaryContainer = Color(0xFFFFDF9E),
    tertiary = Color(0xFFB1C7F0), onTertiary = Color(0xFF193151),
    tertiaryContainer = Color(0xFF344A68), onTertiaryContainer = Color(0xFFDCE6F5),
    background = Color(0xFF141618), onBackground = Color(0xFFF5F1E8),
    surface = Color(0xFF202326), onSurface = Color(0xFFF5F1E8),
    surfaceVariant = Color(0xFF292D31), onSurfaceVariant = Color(0xFFD1C5B5),
    outline = Color(0xFF9A8F81), outlineVariant = Color(0xFF3A3E42),
)

private val MidnightElectricLight = lightColorScheme(
    primary = Color(0xFF174A8B), onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E6FF), onPrimaryContainer = Color(0xFF071D38),
    secondary = Color(0xFF263B59), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE7F5), onSecondaryContainer = Color(0xFF14243B),
    tertiary = Color(0xFF6A4D9A), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEBDDFF), onTertiaryContainer = Color(0xFF271344),
    background = Color(0xFFF3F6FC), onBackground = Color(0xFF111C2B),
    surface = Color.White, onSurface = Color(0xFF111C2B),
    surfaceVariant = Color(0xFFE5EBF5), onSurfaceVariant = Color(0xFF3D4A5D),
    outline = Color(0xFF68778B), outlineVariant = Color(0xFFC9D3E1),
)
private val MidnightElectricDark = darkColorScheme(
    primary = Color(0xFF9CC5FF), onPrimary = Color(0xFF062C59),
    primaryContainer = Color(0xFF174A8B), onPrimaryContainer = Color(0xFFD7E6FF),
    secondary = Color(0xFFB9C9E2), onSecondary = Color(0xFF20344F),
    secondaryContainer = Color(0xFF2A3F5D), onSecondaryContainer = Color(0xFFDDE7F5),
    tertiary = Color(0xFFD2B5FF), onTertiary = Color(0xFF3B2463),
    tertiaryContainer = Color(0xFF503879), onTertiaryContainer = Color(0xFFEBDDFF),
    background = Color(0xFF0B1120), onBackground = Color(0xFFEAF1FC),
    surface = Color(0xFF111B2B), onSurface = Color(0xFFEAF1FC),
    surfaceVariant = Color(0xFF26354A), onSurfaceVariant = Color(0xFFC5D0E0),
    outline = Color(0xFF8999AF), outlineVariant = Color(0xFF3A4B63),
)

private val IvoryForestLight = lightColorScheme(
    primary = Color(0xFF1B5E43), onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE8D9), onPrimaryContainer = Color(0xFF082D1E),
    secondary = Color(0xFF405548), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE9DF), onSecondaryContainer = Color(0xFF17291F),
    tertiary = Color(0xFF76521A), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF2E2C5), onTertiaryContainer = Color(0xFF2D1D04),
    background = Color(0xFFFAF8F3), onBackground = Color(0xFF1B211C),
    surface = Color(0xFFFFFEFA), onSurface = Color(0xFF1B211C),
    surfaceVariant = Color(0xFFE9EDE5), onSurfaceVariant = Color(0xFF414B42),
    outline = Color(0xFF727D73), outlineVariant = Color(0xFFD0D8CE),
)
private val IvoryForestDark = darkColorScheme(
    primary = Color(0xFF9DD4B4), onPrimary = Color(0xFF073923),
    primaryContainer = Color(0xFF1B5E43), onPrimaryContainer = Color(0xFFCDE8D9),
    secondary = Color(0xFFB9CCBE), onSecondary = Color(0xFF24382B),
    secondaryContainer = Color(0xFF334B3C), onSecondaryContainer = Color(0xFFDCE9DF),
    tertiary = Color(0xFFE2C18A), onTertiary = Color(0xFF3E2A08),
    tertiaryContainer = Color(0xFF5C4116), onTertiaryContainer = Color(0xFFF2E2C5),
    background = Color(0xFF101A14), onBackground = Color(0xFFEAF1E9),
    surface = Color(0xFF19251D), onSurface = Color(0xFFEAF1E9),
    surfaceVariant = Color(0xFF2A3A30), onSurfaceVariant = Color(0xFFC5D2C7),
    outline = Color(0xFF899A8D), outlineVariant = Color(0xFF3B4D40),
)

private val SunsetPopLight = lightColorScheme(
    primary = Color(0xFF9B3515), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDFD2), onPrimaryContainer = Color(0xFF3B1003),
    secondary = Color(0xFF5D3C31), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF5E1D9), onSecondaryContainer = Color(0xFF2B1711),
    tertiary = Color(0xFF6A5100), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE7A8), onTertiaryContainer = Color(0xFF261B00),
    background = Color(0xFFFFF8F4), onBackground = Color(0xFF2A1D18),
    surface = Color.White, onSurface = Color(0xFF2A1D18),
    surfaceVariant = Color(0xFFF3E6E0), onSurfaceVariant = Color(0xFF57443D),
    outline = Color(0xFF866F65), outlineVariant = Color(0xFFDDCBC2),
)
private val SunsetPopDark = darkColorScheme(
    primary = Color(0xFFFFB69B), onPrimary = Color(0xFF5C1B06),
    primaryContainer = Color(0xFF873016), onPrimaryContainer = Color(0xFFFFDFD2),
    secondary = Color(0xFFE5C3B7), onSecondary = Color(0xFF442A21),
    secondaryContainer = Color(0xFF5D3C31), onSecondaryContainer = Color(0xFFF5E1D9),
    tertiary = Color(0xFFE9C65F), onTertiary = Color(0xFF3C2D00),
    tertiaryContainer = Color(0xFF574300), onTertiaryContainer = Color(0xFFFFE7A8),
    background = Color(0xFF1D1411), onBackground = Color(0xFFF5EAE5),
    surface = Color(0xFF2A1D18), onSurface = Color(0xFFF5EAE5),
    surfaceVariant = Color(0xFF40302A), onSurfaceVariant = Color(0xFFDCC8BF),
    outline = Color(0xFFA99186), outlineVariant = Color(0xFF57443D),
)

private val EmeraldPrestigeLight = lightColorScheme(
    primary = Color(0xFF145C46), onPrimary = Color.White,
    primaryContainer = Color(0xFFCBE9DC), onPrimaryContainer = Color(0xFF062E21),
    secondary = Color(0xFF4C4A35), onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAE7D5), onSecondaryContainer = Color(0xFF242313),
    tertiary = Color(0xFF76551B), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF4E2B9), onTertiaryContainer = Color(0xFF2C1D03),
    background = Color(0xFFF7F8F3), onBackground = Color(0xFF1B211D),
    surface = Color.White, onSurface = Color(0xFF1B211D),
    surfaceVariant = Color(0xFFE8EDE7), onSurfaceVariant = Color(0xFF414B44),
    outline = Color(0xFF717D75), outlineVariant = Color(0xFFD0D8D1),
)
private val EmeraldPrestigeDark = darkColorScheme(
    primary = Color(0xFF9AD6BC), onPrimary = Color(0xFF063A29),
    primaryContainer = Color(0xFF145C46), onPrimaryContainer = Color(0xFFCBE9DC),
    secondary = Color(0xFFD0CBAA), onSecondary = Color(0xFF33311E),
    secondaryContainer = Color(0xFF4C4A35), onSecondaryContainer = Color(0xFFEAE7D5),
    tertiary = Color(0xFFE5C47F), onTertiary = Color(0xFF3C2A05),
    tertiaryContainer = Color(0xFF5A4215), onTertiaryContainer = Color(0xFFF4E2B9),
    background = Color(0xFF0E1B16), onBackground = Color(0xFFEAF1EC),
    surface = Color(0xFF182720), onSurface = Color(0xFFEAF1EC),
    surfaceVariant = Color(0xFF293B31), onSurfaceVariant = Color(0xFFC4D2C8),
    outline = Color(0xFF899B90), outlineVariant = Color(0xFF3A4E42),
)

fun colorSchemeFor(theme: ColorTheme, dark: Boolean): ColorScheme {
    val scheme = when (theme) {
        ColorTheme.TEAL -> if (dark) ObsidianGoldDark else ObsidianGoldLight
        ColorTheme.OCEAN -> if (dark) MidnightElectricDark else MidnightElectricLight
        ColorTheme.VIOLET -> if (dark) IvoryForestDark else IvoryForestLight
        ColorTheme.SUNSET -> if (dark) SunsetPopDark else SunsetPopLight
        ColorTheme.BERRY -> if (dark) EmeraldPrestigeDark else EmeraldPrestigeLight
    }
    val themed = scheme.withThemeContainers(dark)
    // Match the exact surface-container tokens in the Obsidian Gold language-screen handoff.
    return if (theme == ColorTheme.TEAL) themed.copy(
        surfaceContainerLow = if (dark) Color(0xFF1A1D20) else Color(0xFFF6F4EF),
        surfaceContainer = if (dark) Color(0xFF202326) else Color(0xFFEFECE4),
        surfaceContainerHigh = if (dark) Color(0xFF292D31) else Color(0xFFE6E2D8),
    ) else themed
}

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

fun ColorTheme.swatch(): Color = colorSchemeFor(this, dark = false).primary

// Both files are variable fonts: without the variation settings every weight is drawn as regular.
@OptIn(ExperimentalTextApi::class)
private fun variableFamily(resId: Int) = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(resId, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    },
)

val Inter = variableFamily(R.font.inter)
val Vazirmatn = variableFamily(R.font.vazirmatn)

private val RTL_SCRIPT_LANGUAGES = setOf("fa", "ar", "ur", "ps", "ku")

fun editorialTypography(family: FontFamily, relaxed: Boolean): Typography {
    fun lh(latin: Int, arabic: Int) = (if (relaxed) arabic else latin).sp
    fun style(size: Int, weight: FontWeight, line: Int, arabicLine: Int, spacing: Double = 0.0) = TextStyle(
        fontFamily = family, fontSize = size.sp, fontWeight = weight,
        lineHeight = lh(line, arabicLine),
        letterSpacing = if (relaxed) 0.sp else spacing.sp,
    )
    return Typography(
        // Like iOS: bold sans titles, set tighter the larger they are.
        displaySmall = style(32, FontWeight.Bold, 38, 48, -0.7),
        headlineLarge = style(26, FontWeight.Bold, 32, 40, -0.55),
        headlineMedium = style(24, FontWeight.Bold, 30, 38, -0.5),
        headlineSmall = style(20, FontWeight.Bold, 26, 30, -0.4),
        titleLarge = style(18, FontWeight.SemiBold, 24, 30, -0.35),
        titleMedium = style(16, FontWeight.SemiBold, 22, 26, -0.25),
        titleSmall = style(14, FontWeight.SemiBold, 20, 24, -0.1),
        bodyLarge = style(16, FontWeight.Normal, 24, 28, -0.2),
        bodyMedium = style(14, FontWeight.Normal, 21, 24, 0.0),
        bodySmall = style(12, FontWeight.Normal, 17, 20, 0.0),
        labelLarge = style(14, FontWeight.SemiBold, 20, 22, -0.1),
        labelMedium = style(12, FontWeight.SemiBold, 16, 18),
        labelSmall = style(12, FontWeight.Medium, 16, 18),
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
    val typography = remember(arabicScript) {
        editorialTypography(if (arabicScript) Vazirmatn else Inter, arabicScript)
    }
    MaterialTheme(
        colorScheme = colorSchemeFor(colorTheme, dark),
        typography = typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(12.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        content = {
            val highlight = RowHighlight(MaterialTheme.colorScheme.onSurface)
            CompositionLocalProvider(LocalIndication provides highlight, content = content)
        },
    )
}
