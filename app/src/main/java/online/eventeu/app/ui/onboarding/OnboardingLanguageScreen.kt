package online.eventeu.app.ui.onboarding

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.i18n.Languages
import online.eventeu.app.ui.components.EditorialPageHeader

/** First-run language selection (design reference 00). It never asks visitors to sign in. */
@Composable
fun OnboardingLanguageScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as EventEuApp
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf("") } // System default is the safe initial choice.
    var query by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val entries = remember(query) {
        Languages.UI.filter { code ->
            query.isBlank() ||
                (if (code.isBlank()) "system default" else Languages.nativeName(code))
                    .contains(query.trim(), ignoreCase = true) ||
                code.contains(query.trim(), ignoreCase = true)
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            EditorialPageHeader(
                title = stringResource(R.string.onboarding_welcome),
                eyebrow = "EUROPE · CULTURE · COMMUNITY",
                subtitle = stringResource(R.string.onboarding_subtitle),
            )
            Text(
                text = stringResource(R.string.language),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.filter_list)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(entries, key = { it.ifBlank { "system-default" } }) { code ->
                    val active = selected == code
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .selectable(selected = active, role = Role.RadioButton) { selected = code }
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    if (code.isBlank()) stringResource(R.string.language_system) else Languages.nativeName(code),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (code.isNotBlank()) {
                                    Text(
                                        code.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            RadioButton(selected = active, onClick = { selected = code })
                        }
                    }
                }
            }
            Button(
                enabled = !saving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                onClick = {
                    saving = true
                    scope.launch {
                        try {
                            app.container.settings.setOnboardingComplete()
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(selected))
                            onContinue()
                        } finally {
                            saving = false
                        }
                    }
                },
            ) {
                Text(stringResource(R.string.onboarding_continue))
            }
        }
    }
}
