package online.eventeu.app.ui.detail

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.ProposedDataDto
import online.eventeu.app.data.api.UpdateReportInputDto
import online.eventeu.app.ui.account.SignInPrompt
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.LuxuryEyebrow
import online.eventeu.app.ui.components.LuxuryPanel
import online.eventeu.app.ui.components.LuxurySectionHeading
import online.eventeu.app.ui.components.changeTypeLabel
import online.eventeu.app.ui.publish.Dropdown

private val CHANGE_TYPES = listOf(
    "date_change", "time_change", "venue_change", "address_correction",
    "cancelled", "no_longer_taking_place", "other_detail", "new_information",
)

/**
 * Event Update Report for EventEU-published events (spec §9): Google sign-in, email and phone are
 * required (no OTP). Contact details are visible to EventEU staff only. Submitting never edits the event.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateReportScreen(listingId: String, onBack: () -> Unit) {
    val c = (LocalContext.current.applicationContext as EventEuApp).container
    val session by c.auth.session.collectAsStateWithLifecycle()
    var email by remember(session) { mutableStateOf(session?.email.orEmpty()) }
    var phone by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(CHANGE_TYPES.first()) }
    var description by remember { mutableStateOf("") }
    var proposedDate by remember { mutableStateOf("") }
    var proposedVenue by remember { mutableStateOf("") }
    var proposedAddress by remember { mutableStateOf("") }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val required = stringResource(R.string.error_required)
    val invalidEmail = stringResource(R.string.error_email)
    val generic = stringResource(R.string.error_generic)

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.update_report_title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) } },
        )
    }) { padding ->
        when {
            done -> Column(
                Modifier.padding(padding).fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                LuxuryPanel(padding = 24.dp) {
                    androidx.compose.material3.Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    LuxurySectionHeading(
                        title = stringResource(R.string.update_report_thanks),
                        eyebrow = "EVENTEU  /  REVIEW RECEIVED",
                        supporting = stringResource(R.string.update_report_received_body),
                    )
                    Text(stringResource(R.string.report_thank_you_body), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.back)) }
                }
            }
            session == null -> Column(
                Modifier.padding(padding).fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LuxurySectionHeading(
                    title = stringResource(R.string.update_report_title),
                    eyebrow = "EVENTEU  /  TRUST & SAFETY",
                )
                LuxuryPanel {
                    SignInPrompt(stringResource(R.string.update_report_sign_in_hint), Modifier.fillMaxWidth())
                }
            }
            else -> Column(
                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LuxurySectionHeading(
                    title = stringResource(R.string.update_report_title),
                    eyebrow = "EVENTEU  /  EVENT ACCURACY",
                    supporting = stringResource(R.string.update_report_intro),
                )
                LuxuryPanel {
                    Text(stringResource(R.string.update_report_received_body), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.update_report_privacy),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LuxuryPanel {
                    LuxuryEyebrow("01  /  CORRECTION")
                    Text(stringResource(R.string.update_change_type), style = MaterialTheme.typography.titleMedium)
                    Dropdown(stringResource(R.string.update_change_type), CHANGE_TYPES, type, { stringResource(changeTypeLabel(it)) }) { type = it }
                    OutlinedTextField(description, { description = it.take(4000) }, label = { Text(stringResource(R.string.update_description)) },
                        minLines = 3, isError = "description" in errors, supportingText = errors["description"]?.let { { Text(it) } }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(proposedDate, { proposedDate = it.take(200) }, label = { Text(stringResource(R.string.proposed_date)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(proposedVenue, { proposedVenue = it.take(200) }, label = { Text(stringResource(R.string.field_location_name)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(proposedAddress, { proposedAddress = it.take(300) }, label = { Text(stringResource(R.string.field_address)) }, modifier = Modifier.fillMaxWidth())
                }
                LuxuryPanel {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        LuxurySectionHeading(
                            title = stringResource(R.string.reporter_contact_private),
                            eyebrow = "02  /  PRIVATE TO EVENTEU",
                        )
                    }
                    Text(stringResource(R.string.update_report_privacy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(email, { email = it.trim() }, label = { Text(stringResource(R.string.field_email)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), isError = "email" in errors,
                        supportingText = errors["email"]?.let { { Text(it) } }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it.take(40) }, label = { Text(stringResource(R.string.field_phone)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), isError = "phone" in errors,
                        supportingText = errors["phone"]?.let { { Text(it) } }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                failure?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val e = buildMap {
                            if (description.isBlank()) put("description", required)
                            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) put("email", invalidEmail)
                            if (phone.count { it.isDigit() } < 6) put("phone", required)
                        }
                        errors = e
                        if (e.isNotEmpty()) return@Button
                        busy = true
                        failure = null
                        scope.launch {
                            try {
                                c.listings.updateReport(
                                    UpdateReportInputDto(
                                        listingId = listingId, email = email, phone = phone, changeType = type, description = description,
                                        proposedData = ProposedDataDto(
                                            locationName = proposedVenue.ifBlank { null },
                                            address = proposedAddress.ifBlank { null },
                                            other = proposedDate.ifBlank { null },
                                        ),
                                    ),
                                )
                                done = true
                            } catch (ex: ApiException) {
                                errors = ex.fields
                                failure = ex.message.ifBlank { generic }
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) { Text(stringResource(R.string.submit)) }
            }
        }
    }
}
