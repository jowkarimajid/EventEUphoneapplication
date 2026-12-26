package online.eventeu.app.ui.publish

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Accessible
import androidx.compose.material.icons.filled.ContactMail
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Checkbox
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.LinearProgressIndicator
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val additionalFormats = listOf("", "concert", "festival", "conference", "workshop", "exhibition", "sports", "theatre", "market", "screening", "other")
private val additionalSettings = listOf("unknown", "indoor", "outdoor", "both")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishAdditionalInfoStep(
    ui: PublishUi,
    vm: PublishViewModel,
    errors: Map<String, String>,
) {
    val d = ui.draft
    val adsAllowed = rememberAdsAllowed()
    var formatExpanded by rememberSaveable { mutableStateOf(false) }
    var settingExpanded by rememberSaveable { mutableStateOf(false) }
    var expandFormat by rememberSaveable { mutableStateOf(true) }
    var expandAccessibility by rememberSaveable { mutableStateOf(false) }
    var expandContact by rememberSaveable { mutableStateOf(false) }
    var doorTimeText by rememberSaveable(d.doorTime) { mutableStateOf(d.doorTime?.format(DateTimeFormatter.ofPattern("HH:mm")).orEmpty()) }
    var doorTimeError by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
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
                            Icon(Icons.AutoMirrored.Filled.ArrowBackIos, contentDescription = "Back to Step 7")
                        }
                        Text("Step 8 of 9", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { vm.goTo(Step.PREVIEW) }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                            Text("Skip", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { 0.88f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text("Additional Info", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = vm::back, modifier = Modifier.height(48.dp)) {
                            Text("Back", color = MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = {
                                val parsed = if (doorTimeText.isBlank()) null else runCatching { LocalTime.parse(doorTimeText.trim()) }.getOrNull()
                                if (doorTimeText.isNotBlank() && parsed == null) {
                                    doorTimeError = "Enter door time in 24-hour HH:mm format."
                                } else {
                                    doorTimeError = null
                                    vm.edit { it.copy(doorTime = parsed) }
                                    vm.next()
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("Next: Preview", fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AdditionalSection(
                title = "Format & Age Guidance",
                icon = Icons.Default.EventNote,
                expanded = expandFormat,
                onToggle = { expandFormat = !expandFormat },
            ) {
                AdditionalDropdown(
                    label = "Event format (optional)",
                    value = d.eventFormat,
                    options = additionalFormats,
                    expanded = formatExpanded,
                    onExpandedChange = { formatExpanded = it },
                    labelFor = { if (it.isBlank()) "Not specified" else it.replace('_', ' ').replaceFirstChar(Char::uppercase) },
                    onSelect = { value -> vm.edit { it.copy(eventFormat = value) } },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AdditionalInput(
                        value = d.minimumAge,
                        onValueChange = { value -> if (value.all { it.isDigit() }) vm.edit { it.copy(minimumAge = value.take(3)) } },
                        label = "Minimum age",
                        placeholder = "e.g. 16",
                        keyboard = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                        error = errors["minimum_age"],
                    )
                    AdditionalDropdown(
                        label = "Setting",
                        value = d.indoorOutdoor,
                        options = additionalSettings,
                        expanded = settingExpanded,
                        onExpandedChange = { settingExpanded = it },
                        labelFor = { when (it) { "indoor" -> "Indoor"; "outdoor" -> "Outdoor"; "both" -> "Both"; else -> "Not specified" } },
                        onSelect = { value -> vm.edit { it.copy(indoorOutdoor = value) } },
                        modifier = Modifier.weight(1f),
                    )
                }
                AdditionalInput(
                    value = d.ageRestrictionNote,
                    onValueChange = { value -> vm.edit { it.copy(ageRestrictionNote = value) } },
                    label = "Age restriction note (optional)",
                    placeholder = "e.g. Under 16 accompanied by an adult",
                    singleLine = false,
                    maxLines = 3,
                )
            }

            AdditionalSection(
                title = "Accessibility, Parking & Transit",
                icon = Icons.Default.Accessible,
                expanded = expandAccessibility,
                onToggle = { expandAccessibility = !expandAccessibility },
            ) {
                AdditionalCheckRow(
                    label = "Wheelchair accessible",
                    checked = d.wheelchairAccessible == "true",
                    onCheckedChange = { checked -> vm.edit { it.copy(wheelchairAccessible = checked.toString()) } },
                )
                AdditionalCheckRow(
                    label = "Parking available",
                    checked = d.parkingAvailable == "true",
                    onCheckedChange = { checked -> vm.edit { it.copy(parkingAvailable = checked.toString()) } },
                )
                AdditionalInput(
                    value = d.publicTransportInfo,
                    onValueChange = { value -> vm.edit { it.copy(publicTransportInfo = value) } },
                    label = "Public transport information",
                    placeholder = "e.g. U-Bahn U1/U2/U4 Karlsplatz",
                    singleLine = false,
                    maxLines = 3,
                )
                AdditionalInput(
                    value = d.venueFacilities,
                    onValueChange = { value -> vm.edit { it.copy(venueFacilities = value) } },
                    label = "Venue facilities",
                    placeholder = "e.g. Cloakroom, accessible toilets",
                    singleLine = false,
                    maxLines = 3,
                )
                AdditionalInput(
                    value = doorTimeText,
                    onValueChange = { value ->
                        doorTimeText = value
                        doorTimeError = null
                        val parsed = if (value.isBlank()) null else runCatching { LocalTime.parse(value.trim()) }.getOrNull()
                        if (value.isBlank() || parsed != null) vm.edit { it.copy(doorTime = parsed) }
                    },
                    label = "Doors open (optional, 24-hour time)",
                    placeholder = "18:45",
                    keyboard = KeyboardType.Ascii,
                    error = doorTimeError ?: errors["door_time"],
                )
            }

            AdditionalSection(
                title = "Public Event Contact (Opt-In)",
                icon = Icons.Default.ContactMail,
                expanded = expandContact,
                onToggle = { expandContact = !expandContact },
            ) {
                Text(
                    "Only enter contact details you intend to publish publicly. Your private account email and phone are never prefilled here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AdditionalInput(
                    value = d.contactEmail,
                    onValueChange = { value -> vm.edit { it.copy(contactEmail = value) } },
                    label = "Public event contact email",
                    placeholder = "info@event-organiser.eu",
                    keyboard = KeyboardType.Email,
                    error = errors["contact_email"],
                )
                AdditionalInput(
                    value = d.contactPhone,
                    onValueChange = { value -> vm.edit { it.copy(contactPhone = value) } },
                    label = "Public event phone",
                    placeholder = "+43 ...",
                    keyboard = KeyboardType.Phone,
                    error = errors["contact_phone"],
                )
                AdditionalInput(
                    value = d.contactWhatsApp,
                    onValueChange = { value -> vm.edit { it.copy(contactWhatsApp = value) } },
                    label = "Public WhatsApp (optional)",
                    placeholder = "+43 ...",
                    keyboard = KeyboardType.Phone,
                    error = errors["contact_whatsapp"],
                )
            }

            if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun AdditionalSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    content()
                }
            }
        }
    }
}

@Composable
private fun AdditionalCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).toggleable(checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdditionalDropdown(
    label: String,
    value: String,
    options: List<String>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    labelFor: (String) -> String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onExpandedChange) {
            OutlinedTextField(
                value = labelFor(value),
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(labelFor(option)) },
                        onClick = { onSelect(option); onExpandedChange(false) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AdditionalInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    error: String? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            singleLine = singleLine,
            maxLines = maxLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            isError = error != null,
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
    }
}
