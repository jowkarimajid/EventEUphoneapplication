package online.eventeu.app.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import online.eventeu.app.R
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode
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
private fun DarkMode.label(): String = stringResource(
    when (this) {
        DarkMode.SYSTEM -> R.string.mode_system
        DarkMode.LIGHT -> R.string.mode_light
        DarkMode.DARK -> R.string.mode_dark
    },
)

/** Color theme swatches plus light / dark / system mode. Only colors change, never content. */
@Composable
fun AppearanceSection(
    colorTheme: ColorTheme,
    darkMode: DarkMode,
    onColorTheme: (ColorTheme) -> Unit,
    onDarkMode: (DarkMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.color_theme))
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ColorTheme.entries.forEach { theme ->
                val selected = theme == colorTheme
                Column(
                    Modifier
                        .width(68.dp)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onColorTheme(theme) })
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .then(
                                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape).padding(4.dp)
                                else Modifier,
                            )
                            .background(theme.swatch(), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                    }
                    Text(
                        theme.label(),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        Text(stringResource(R.string.mode))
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
