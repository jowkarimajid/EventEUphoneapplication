package online.eventeu.app.ui.detail

import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MenuAnchorType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.TopAppBar
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.ProposedDataDto
import online.eventeu.app.data.api.UpdateReportInputDto
import online.eventeu.app.ads.findActivity
import online.eventeu.app.data.SignInCancelled

private data class ChangeTypeOption(val value: String, val label: String)

private val changeTypeOptions = listOf(
    ChangeTypeOption("date_change", "Date change"),
    ChangeTypeOption("time_change", "Time change"),
    ChangeTypeOption("venue_change", "Venue change"),
    ChangeTypeOption("address_correction", "Address correction"),
    ChangeTypeOption("cancelled", "Event cancelled"),
    ChangeTypeOption("no_longer_taking_place", "Event no longer taking place"),
    ChangeTypeOption("other_detail", "Other detail"),
    ChangeTypeOption("new_information", "New information"),
)

/**
 * Event Update Report for EventEU-published listings.
 * Authentication is taken from the real Google session; the screen never simulates sign-in.
 * Private contact details are sent only to the authenticated moderation endpoint.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateReportScreen(listingId: String, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val c = (context.applicationContext as EventEuApp).container
    val activity = context.findActivity()
    val session by c.auth.session.collectAsStateWithLifecycle()
    var email by remember(session) { mutableStateOf(session?.email.orEmpty()) }
    var phone by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(changeTypeOptions.first()) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var explanation by remember { mutableStateOf("") }
    var proposedDate by remember { mutableStateOf("") }
    var proposedVenue by remember { mutableStateOf("") }
    var proposedAddress by remember { mutableStateOf("") }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    var authBusy by remember { mutableStateOf(false) }
    var authFailure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val adsAllowed = rememberAdsAllowed()
    val required = androidx.compose.ui.res.stringResource(R.string.error_required)
    val invalidEmail = androidx.compose.ui.res.stringResource(R.string.error_email)
    val generic = androidx.compose.ui.res.stringResource(R.string.error_generic)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                TopAppBar(
                    title = { Text("Event Update Report", fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBackIos, contentDescription = "Back to Event Details")
                        }
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            if (adsAllowed) Surface(color = MaterialTheme.colorScheme.background) {
                Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    BannerAd(Modifier.fillMaxWidth())
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Suggest a correction for this administrator-created listing. Changes are reviewed before publication.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AnimatedVisibility(visible = session == null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.width(40.dp).height(40.dp))
                        Text("Google Sign-In required", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Sign in with Google to submit update reports for administrator-created events.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            enabled = !authBusy && activity != null,
                            onClick = {
                                val signInActivity = activity ?: return@Button
                                authBusy = true
                                authFailure = null
                                scope.launch {
                                    try {
                                        c.auth.signIn(signInActivity).onFailure { error ->
                                            if (error !is SignInCancelled) authFailure = error.message ?: "Google sign-in failed"
                                        }
                                    } catch (error: Exception) {
                                        authFailure = error.message ?: "Google sign-in failed"
                                    } finally {
                                        authBusy = false
                                    }
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) { Text(if (authBusy) "Signing in..." else "Sign in with Google") }
                        authFailure?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }

            AnimatedVisibility(visible = done) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Update report received", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            "Administrators will review your proposed correction. Submitting a report does not modify the published listing automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (session != null && !done) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Change type", style = MaterialTheme.typography.labelMedium)
                        ExposedDropdownMenuBox(
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                        ) {
                            OutlinedTextField(
                                value = selectedType.label,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                            ) {
                                changeTypeOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = { selectedType = option; dropdownExpanded = false },
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Explanation", style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(
                            value = explanation,
                            onValueChange = { explanation = it.take(4000) },
                            placeholder = { Text("Describe what changed and include a public source if possible...") },
                            minLines = 3,
                            maxLines = 5,
                            isError = "description" in errors,
                            supportingText = errors["description"]?.let { { Text(it) } },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        UpdateField("Proposed date (where relevant)", proposedDate, "YYYY-MM-DD", { proposedDate = it.take(40) })
                        UpdateField("Proposed venue (where relevant)", proposedVenue, "Updated venue name", { proposedVenue = it.take(200) })
                        UpdateField("Proposed address (where relevant)", proposedAddress, "Updated street address", { proposedAddress = it.take(300) })
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    "Your email and phone number are requested so administrators can verify this update. They remain private and are never shown publicly.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            UpdateField("Reporter email (private)", email, "name@example.eu", { email = it.take(254) }, KeyboardType.Email, "email" in errors, errors["email"])
                            UpdateField("Reporter phone (private)", phone, "+43 1 555 0192", { phone = it.take(40) }, KeyboardType.Phone, "phone" in errors, errors["phone"])
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.VolunteerActivism, null, tint = MaterialTheme.colorScheme.primary)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Thank you for helping us improve EventEU", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Our team truly appreciates your contribution. By keeping event details accurate and up to date, you play a vital role in making EventEU reliable and welcoming for everyone across Europe.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    failure?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                    Button(
                        enabled = !busy,
                        onClick = {
                            val validation = buildMap {
                                if (explanation.trim().length < 5) put("description", required)
                                if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) put("email", invalidEmail)
                                if (phone.count(Char::isDigit) < 5) put("phone", required)
                            }
                            errors = validation
                            if (validation.isNotEmpty()) return@Button
                            busy = true
                            failure = null
                            scope.launch {
                                try {
                                    c.listings.updateReport(
                                        UpdateReportInputDto(
                                            listingId = listingId,
                                            email = email.trim(),
                                            phone = phone.trim(),
                                            changeType = selectedType.value,
                                            description = explanation.trim(),
                                            proposedData = ProposedDataDto(
                                                startAt = proposedDate.trim().ifBlank { null },
                                                locationName = proposedVenue.trim().ifBlank { null },
                                                address = proposedAddress.trim().ifBlank { null },
                                            ),
                                        ),
                                    )
                                    done = true
                                } catch (ex: ApiException) {
                                    errors = ex.fields
                                    failure = ex.message.ifBlank { generic }
                                } catch (ex: Exception) {
                                    failure = generic
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Text(if (busy) "Submitting..." else "Submit update report", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (done) {
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Event Details") }
            }
        }
    }
}

@Composable
private fun UpdateField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    error: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            isError = isError,
            supportingText = error?.let { { Text(it) } },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
