package online.eventeu.app.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.eventeu.app.R
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode
import online.eventeu.app.ui.theme.colorSchemeFor
import online.eventeu.app.ui.theme.swatch

@Composable
fun ColorTheme.label(): String = stringResource(
    when (this) {
        ColorTheme.TEAL -> R.string.theme_teal
        ColorTheme.OCEAN -> R.string.theme_ocean
        ColorTheme.VIOLET -> R.string.theme_violet
        ColorTheme.SUNSET -> R.string.theme_sunset
        ColorTheme.BERRY -> R.string.theme_berry
    },
)

@Composable
private fun ColorTheme.description(): String = stringResource(
    when (this) {
        ColorTheme.TEAL -> R.string.theme_teal_desc
        ColorTheme.OCEAN -> R.string.theme_ocean_desc
        ColorTheme.VIOLET -> R.string.theme_violet_desc
        ColorTheme.SUNSET -> R.string.theme_sunset_desc
        ColorTheme.BERRY -> R.string.theme_berry_desc
    },
)

@Composable
private fun DarkMode.label(): String = stringResource(
    when (this) {
        DarkMode.SYSTEM -> R.string.mode_system
        DarkMode.LIGHT -> R.string.mode_light
        DarkMode.DARK -> R.string.mode_dark
    },
)

/** Five Luxury Universal palettes. Existing preference IDs remain unchanged for upgrade safety. */
@Composable
fun AppearanceSection(
    colorTheme: ColorTheme,
    darkMode: DarkMode,
    onColorTheme: (ColorTheme) -> Unit,
    onDarkMode: (DarkMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.color_theme),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ColorTheme.entries.forEach { theme ->
                val selected = theme == colorTheme
                Card(
                    onClick = { onColorTheme(theme) },
                    modifier = Modifier.fillMaxWidth().selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onColorTheme(theme) },
                    ),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(
                        if (selected) 2.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
                        else MaterialTheme.colorScheme.surface,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(42.dp).background(theme.swatch(), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(theme.label(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                theme.description(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(12.dp).background(colorSchemeFor(theme, false).background, CircleShape))
                            Box(Modifier.size(12.dp).background(colorSchemeFor(theme, false).primary, CircleShape))
                            Box(Modifier.size(12.dp).background(colorSchemeFor(theme, true).background, CircleShape))
                        }
                        RadioButton(selected = selected, onClick = { onColorTheme(theme) })
                    }
                }
            }
        }

        Text(stringResource(R.string.mode), style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val modes = listOf(DarkMode.LIGHT, DarkMode.DARK, DarkMode.SYSTEM)
            modes.forEachIndexed { i, mode ->
                SegmentedButton(
                    selected = mode == darkMode,
                    onClick = { onDarkMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                ) { Text(mode.label(), maxLines = 1) }
            }
        }
    }
}
