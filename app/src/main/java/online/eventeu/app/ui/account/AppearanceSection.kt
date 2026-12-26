package online.eventeu.app.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.eventeu.app.R
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.SegmentedControl
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode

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

private val brightnessModes = listOf(DarkMode.LIGHT to "Light", DarkMode.DARK to "Dark", DarkMode.SYSTEM to "System")

/** Brightness and color theme on the Account page. A tap applies to the whole app at once. */
@Composable
fun AppearanceSection(
    colorTheme: ColorTheme,
    darkMode: DarkMode,
    onColorTheme: (ColorTheme) -> Unit,
    onDarkMode: (DarkMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.account_appearance),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text("Brightness mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SegmentedControl(
            options = brightnessModes.map { it.second },
            selectedIndex = brightnessModes.indexOfFirst { it.first == darkMode },
            onSelect = { onDarkMode(brightnessModes[it].first) },
        )
        Text("Colour theme", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            themeChoices.forEach { choice ->
                ThemeRow(choice, selected = choice.theme == colorTheme, onClick = { onColorTheme(choice.theme) })
            }
        }
    }
}

@Composable
private fun ThemeRow(choice: ThemeChoice, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().clip(shape).selectable(selected, role = Role.RadioButton, onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else Hairline,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    if (choice.theme == ColorTheme.TEAL) "Obsidian Gold (Default)" else choice.theme.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(choice.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                choice.swatches.forEach { swatch ->
                    Box(
                        Modifier.size(21.dp).clip(CircleShape).background(swatch)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    )
                }
            }
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
