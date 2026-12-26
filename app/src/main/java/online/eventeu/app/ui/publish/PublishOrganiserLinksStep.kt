package online.eventeu.app.ui.publish

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.LinearProgressIndicator
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed

/** Sixth publishing step. All optional organiser and external-link fields update the real Draft. */
@Composable
fun PublishOrganiserLinksStep(
    ui: PublishUi,
    vm: PublishViewModel,
    errors: Map<String, String>,
) {
    val draft = ui.draft
    val adsAllowed = rememberAdsAllowed()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = vm::back, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBackIos,
                                contentDescription = "Back to Step 5",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            "Step 6 of ${Step.entries.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(40.dp))
                    }
                    LinearProgressIndicator(
                        progress = { 0.66f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text(
                        "Organiser & External Links",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = vm::back, modifier = Modifier.height(48.dp)) {
                            Text("Back", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = vm::next,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            // Event Details is retained as step 7 in the existing publishing flow.
                            Text("Next: Image", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "All fields below are optional. EventEU does not sell tickets or process payments; external links open the organiser's own website.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }

            OrganiserLinkField(
                label = "Organiser name (optional)",
                value = draft.organizerName,
                onValueChange = { value -> vm.edit { it.copy(organizerName = value) } },
                keyboardType = KeyboardType.Text,
                error = errors["organizer_name"],
            )
            OrganiserLinkField(
                label = "Website URL (optional)",
                value = draft.websiteUrl,
                onValueChange = { value -> vm.edit { it.copy(websiteUrl = value) } },
                placeholder = "https://example.eu",
                keyboardType = KeyboardType.Uri,
                error = errors["website_url"],
            )
            OrganiserLinkField(
                label = "Registration URL (optional)",
                value = draft.registrationUrl,
                onValueChange = { value -> vm.edit { it.copy(registrationUrl = value) } },
                placeholder = "https://...",
                keyboardType = KeyboardType.Uri,
                error = errors["registration_url"],
            )
            OrganiserLinkField(
                label = "External ticket URL (optional)",
                value = draft.ticketUrl,
                onValueChange = { value -> vm.edit { it.copy(ticketUrl = value) } },
                placeholder = "https://...",
                keyboardType = KeyboardType.Uri,
                error = errors["ticket_url"],
            )

            if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun OrganiserLinkField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    placeholder: String = "",
    error: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (placeholder.isNotEmpty()) ({ Text(placeholder) }) else null,
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        )
    }
}
