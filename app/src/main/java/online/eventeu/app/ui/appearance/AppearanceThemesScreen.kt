package online.eventeu.app.ui.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import online.eventeu.app.BuildConfig
import online.eventeu.app.EventEuApp
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode
import online.eventeu.app.ui.theme.colorSchemeFor

private data class ThemeChoice(
    val theme: ColorTheme,
    val subtitle: String,
    val swatches: List<Color>,
)

private val themeChoices = listOf(
    ThemeChoice(ColorTheme.TEAL, "Premium, elegant, authoritative", listOf(Color(0xFF141618), Color(0xFF202326), Color(0xFFD2B477))),
    ThemeChoice(ColorTheme.OCEAN, "Technological, contemporary, energetic", listOf(Color(0xFF0B1220), Color(0xFF151F33), Color(0xFF58B8FF))),
    ThemeChoice(ColorTheme.VIOLET, "Calm, refined, editorial and minimalist", listOf(Color(0xFFF3F0E7), Color(0xFF28634D), Color(0xFF8FC6A8))),
    ThemeChoice(ColorTheme.SUNSET, "Youthful, expressive and energetic", listOf(Color(0xFFFFF2ED), Color(0xFFC44D42), Color(0xFFFF9B80))),
    ThemeChoice(ColorTheme.BERRY, "Classical, distinguished and prestigious", listOf(Color(0xFF0D2924), Color(0xFF183B34), Color(0xFFC6A86B))),
)

/** Dedicated appearance editor. Changes are previewed locally and persisted only after Save. */
@Composable
fun AppearanceThemesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val container = (context.applicationContext as EventEuApp).container
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val adsAllowed = rememberAdsAllowed()

    var selectedTheme by remember(settings?.colorTheme) {
        mutableStateOf(ColorTheme.fromId(settings?.colorTheme))
    }
    var selectedMode by remember(settings?.darkMode) {
        mutableStateOf(DarkMode.fromId(settings?.darkMode))
    }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val previewDark = selectedMode.isDark(isSystemInDarkTheme())
    val preview = colorSchemeFor(selectedTheme, previewDark)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Account")
                    }
                    Text(
                        "Appearance & Themes",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            if (adsAllowed && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank()) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        BannerAd(Modifier.fillMaxWidth())
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Live preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = preview.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = preview.surface,
                        border = BorderStroke(1.dp, preview.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text("Event · Music & Concerts", style = MaterialTheme.typography.labelSmall, color = preview.primary)
                            Text(
                                "Vienna Chamber Evening",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = preview.onSurface,
                            )
                            Text(
                                "Sat, 19 Dec · 19:30 CET · Vienna",
                                style = MaterialTheme.typography.bodyMedium,
                                color = preview.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(3.dp))
                            Surface(shape = CircleShape, color = preview.primary) {
                                Text(
                                    "Open Details",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = preview.onPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Brightness mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val modes = listOf(DarkMode.LIGHT, DarkMode.DARK, DarkMode.SYSTEM)
                    modes.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                            enabled = !saving,
                        ) {
                            Text(
                                when (mode) {
                                    DarkMode.LIGHT -> "Light"
                                    DarkMode.DARK -> "Dark"
                                    DarkMode.SYSTEM -> "System"
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Colour theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    themeChoices.forEach { choice ->
                        val selected = selectedTheme == choice.theme
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !saving) { selectedTheme = choice.theme },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(choice.theme.displayNameWithDefault(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(choice.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    choice.swatches.forEach { swatch ->
                                        Box(
                                            Modifier.size(21.dp).clip(CircleShape).background(swatch)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                        )
                                    }
                                }
                                if (selected) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected theme", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            saveError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    enabled = !saving,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Cancel") }
                Button(
                    onClick = {
                        if (!saving) {
                            saving = true
                            saveError = null
                            scope.launch {
                                try {
                                    container.settings.setColorTheme(selectedTheme.id)
                                    container.settings.setDarkMode(selectedMode.id)
                                    onBack()
                                } catch (error: Exception) {
                                    saveError = error.message ?: "Could not save appearance settings. Please try again."
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    },
                    enabled = !saving && settings != null,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text(if (saving) "Saving…" else "Save", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun ColorTheme.displayNameWithDefault(): String =
    if (this == ColorTheme.TEAL) "Obsidian Gold (Default)" else displayName
