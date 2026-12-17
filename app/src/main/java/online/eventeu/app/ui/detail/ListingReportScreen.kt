package online.eventeu.app.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.ReportInputDto
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.components.LuxuryEyebrow
import online.eventeu.app.ui.components.LuxuryPanel
import online.eventeu.app.ui.components.LuxurySectionHeading
import online.eventeu.app.ui.components.reportReasonLabel

private val LISTING_REPORT_REASONS = listOf(
    "fake_scam", "spam", "inappropriate", "illegal",
    "privacy_violation", "harassment", "misleading_link", "other",
)

/** Dedicated moderation form from reference 06. A report never removes or edits a listing itself. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingReportScreen(listingId: String, onBack: () -> Unit) {
    val c = (LocalContext.current.applicationContext as EventEuApp).container
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("fake_scam") }
    var explanation by remember { mutableStateOf("") }
    var failure by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    val generic = stringResource(R.string.error_generic)
    val duplicate = stringResource(R.string.report_duplicate)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.report_listing_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        if (submitted) {
            Column(
                Modifier.padding(padding).fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                LuxuryPanel(padding = 24.dp) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    LuxurySectionHeading(
                        title = stringResource(R.string.report_thanks),
                        eyebrow = "EVENTEU  /  TRUST & SAFETY",
                        supporting = stringResource(R.string.report_received_body),
                    )
                    Text(stringResource(R.string.report_thank_you_body), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.back))
                    }
                }
            }
        } else {
            Column(
                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LuxurySectionHeading(
                    title = stringResource(R.string.report_listing_title),
                    eyebrow = "EVENTEU  /  TRUST & SAFETY",
                    supporting = stringResource(R.string.report_intro),
                    trailing = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                )
                LuxuryPanel {
                    Text(stringResource(R.string.report_moderation_notice), style = MaterialTheme.typography.bodyMedium)
                }
                LuxuryPanel {
                    LuxuryEyebrow("01  /  REASON")
                    Text(stringResource(R.string.report_reason_heading), style = MaterialTheme.typography.titleMedium)
                    LISTING_REPORT_REASONS.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .selectable(selected = reason == option, role = Role.RadioButton) { reason = option }
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = reason == option, onClick = { reason = option })
                            Text(
                                stringResource(reportReasonLabel(option)),
                                modifier = Modifier.weight(1f).padding(start = 8.dp),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
                LuxuryPanel {
                    LuxuryEyebrow("02  /  DETAILS")
                    OutlinedTextField(
                        value = explanation,
                        onValueChange = { explanation = it.take(2000) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.report_explanation)) },
                        minLines = 3,
                        maxLines = 5,
                    )
                }
                failure?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    onClick = {
                        busy = true
                        failure = null
                        scope.launch {
                            resultOf {
                                c.listings.report(ReportInputDto(listingId, reason, explanation.trim().ifBlank { null }))
                            }.fold(
                                onSuccess = { submitted = true },
                                onFailure = { error ->
                                    val apiError = error as? ApiException
                                    failure = when (apiError?.status) {
                                        409 -> duplicate
                                        else -> error.message?.takeIf(String::isNotBlank) ?: generic
                                    }
                                },
                            )
                            busy = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.report_submit)) }
                TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}
