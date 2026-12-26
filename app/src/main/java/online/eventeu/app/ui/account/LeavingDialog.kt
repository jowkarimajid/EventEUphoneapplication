package online.eventeu.app.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.eventeu.app.data.api.LeavingFeedbackDto
import online.eventeu.app.ui.apple.AlertDialog
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.RadioButton
import online.eventeu.app.ui.apple.TextButton

/** The server knows these codes (`Farewell` in its `src/contact.rs`) and shows them as text to administrators. */
private val leavingReasons = listOf(
    "not_useful" to "I do not use the app enough",
    "missing_events" to "I could not find the events I want",
    "hard_to_use" to "The app is hard to use",
    "technical_problems" to "Technical problems",
    "privacy" to "Privacy concerns",
    "too_many_ads" to "Too many ads",
    "other" to "Other",
    "no_answer" to "Prefer not to say",
)

private const val MAX_SUGGESTION = 2000

/** The last step before an account is deleted: why the person leaves and what we could do better. */
@Composable
fun LeavingDialog(onKeepAccount: () -> Unit, onDelete: (LeavingFeedbackDto) -> Unit) {
    var reason by rememberSaveable { mutableStateOf<String?>(null) }
    var suggestion by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onKeepAccount,
        title = { Text("Why are you leaving?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Your answer goes to the EventEU team without your name or email.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Column(Modifier.selectableGroup()) {
                    leavingReasons.forEach { (code, label) ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 44.dp)
                                .selectable(reason == code, role = Role.RadioButton) { reason = code }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(selected = reason == code, onClick = null)
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Text("How can we make the app better? (optional)", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = suggestion,
                    onValueChange = { suggestion = it.take(MAX_SUGGESTION) },
                    placeholder = { Text("Your suggestion") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { reason?.let { onDelete(LeavingFeedbackDto(it, suggestion.trim())) } },
                enabled = reason != null,
            ) {
                Text(
                    "Delete account",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error.copy(alpha = if (reason != null) 1f else 0.4f),
                )
            }
        },
        dismissButton = { TextButton(onClick = onKeepAccount) { Text("Keep my account") } },
    )
}
