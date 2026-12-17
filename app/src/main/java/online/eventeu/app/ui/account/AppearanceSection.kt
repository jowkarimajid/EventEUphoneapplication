package online.eventeu.app.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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
import online.eventeu.app.ui.components.LuxuryEyebrow
import online.eventeu.app.ui.components.LuxuryPanel
import online.eventeu.app.ui.components.LuxurySectionHeading

@Composable
private fun DarkMode.label(): String = stringResource(
    when (this) {
        DarkMode.SYSTEM -> R.string.mode_system
        DarkMode.LIGHT -> R.string.mode_light
        DarkMode.DARK -> R.string.mode_dark
    },
)

/** Five named EventEU palettes plus Light / Dark / System. Persisted IDs remain backward compatible. */
@Composable
fun AppearanceSection(
    colorTheme: ColorTheme,
    darkMode: DarkMode,
    onColorTheme: (ColorTheme) -> Unit,
    onDarkMode: (DarkMode) -> Unit,
) {
    LuxuryPanel(padding = 18.dp) {
        LuxurySectionHeading(
            title = stringResource(R.string.appearance),
            eyebrow = "EVENTEU  /  THEME STUDIO",
            supporting = stringResource(R.string.theme_preview_supporting),
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                LuxuryEyebrow("LIVE PREVIEW")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier.size(34.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("EventEU", style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.nav_discover), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            stringResource(R.string.admission_free),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Text(
                    stringResource(R.string.theme_preview_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                androidx.compose.material3.Button(onClick = {}, enabled = false) {
                    Text(stringResource(R.string.theme_preview_action))
                }
            }
        }
        Text(stringResource(R.string.color_theme), style = MaterialTheme.typography.titleSmall)
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ColorTheme.entries.forEach { theme ->
                val selected = theme == colorTheme
                Column(
                    Modifier
                        .weight(1f)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onColorTheme(theme) })
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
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
                        theme.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        Text(stringResource(R.string.mode), style = MaterialTheme.typography.titleSmall)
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
