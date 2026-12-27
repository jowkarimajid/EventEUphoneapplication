package online.eventeu.app.ui.report

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.RadioButton
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.errorCode
import online.eventeu.app.data.log.withCode
import online.eventeu.app.ui.detail.DetailViewModel

private data class ReportReasonOption(val value: String, val label: String)

private val reportReasons = listOf(
    ReportReasonOption("fake_scam", "Fake / Scam"),
    ReportReasonOption("spam", "Spam"),
    ReportReasonOption("inappropriate", "Inappropriate Content"),
    ReportReasonOption("illegal", "Illegal Content"),
    ReportReasonOption("privacy_violation", "Privacy Violation"),
    ReportReasonOption("harassment", "Harassment"),
    ReportReasonOption("misleading_link", "Misleading External Link"),
    ReportReasonOption("other", "Other"),
)

/** Dedicated report flow. Submission and duplicate states are driven by the real Go API response. */
@Composable
fun ReportListingScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    vm: DetailViewModel = viewModel(),
) {
    var selectedReason by rememberSaveable { mutableStateOf(reportReasons.first().value) }
    var explanation by rememberSaveable { mutableStateOf("") }
    var isSubmitted by rememberSaveable { mutableStateOf(false) }
    var isAlreadyReported by rememberSaveable { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitFailed by remember { mutableStateOf<ErrorCode?>(null) }
    val scope = rememberCoroutineScope()
    val adsAllowed = rememberAdsAllowed()
    val listing by vm.listing.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close report")
                    }
                    Text("Report Listing", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(48.dp))
                }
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
    ) { innerPadding ->
        Column(
            Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Reports are reviewed by EventEU moderators. Submitting a report does not automatically remove a listing.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AnimatedVisibility(isSubmitted) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Report submitted", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("Thank you. Our moderation team will review this listing.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            AnimatedVisibility(isAlreadyReported && !isSubmitted) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("You have already reported this listing.", Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }

            submitFailed?.let {
                Text("We could not submit your report. Please check your connection and try again.".withCode(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (!isSubmitted) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Select a reason", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                reportReasons.forEachIndexed { index, option ->
                                    Row(
                                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                            .clickable { selectedReason = option.value }
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        RadioButton(selected = selectedReason == option.value, onClick = { selectedReason = option.value })
                                        Text(option.label, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (index != reportReasons.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Additional explanation (optional)", style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(
                            value = explanation,
                            onValueChange = { explanation = it.take(2000) },
                            placeholder = { Text("Provide any helpful context for moderators...") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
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
                                    "Our team truly appreciates your contribution. By sharing this report, you play a vital role in keeping EventEU trustworthy, accurate, and welcoming for everyone across Europe.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onClose, shape = CircleShape, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (!isSubmitting && listing != null) {
                                    isSubmitting = true
                                    submitFailed = null
                                    scope.launch {
                                        val result = vm.report(selectedReason, explanation.trim())
                                        val apiError = result.exceptionOrNull() as? ApiException
                                        isAlreadyReported = apiError?.status == 409
                                        isSubmitted = result.isSuccess
                                        submitFailed = result.exceptionOrNull()?.takeUnless { isAlreadyReported }?.let { errorCode(ErrorCode.REPORT, it) }
                                        isSubmitting = false
                                    }
                                }
                            },
                            enabled = !isSubmitting && listing != null,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(if (isSubmitting) "Submitting..." else "Submit report", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}
