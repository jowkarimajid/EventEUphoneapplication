package online.eventeu.app.ui.publish

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import online.eventeu.app.R
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.api.CategoryDto
import online.eventeu.app.data.api.SubcategoryDto
import online.eventeu.app.ui.components.listingTypeLabel
import online.eventeu.app.ui.components.localName

private data class PublishTypeChoice(
    val id: String,
    val titleRes: Int,
    val descriptionRes: Int,
)

private val publishTypeChoices = listOf(
    PublishTypeChoice("event", R.string.type_event, R.string.publish_type_event_hint),
    PublishTypeChoice("announcement", R.string.type_announcement, R.string.publish_type_announcement_hint),
    PublishTypeChoice("gathering", R.string.type_gathering, R.string.publish_type_gathering_hint),
    PublishTypeChoice("call_for_participation", R.string.type_call_for_participation, R.string.publish_type_call_hint),
)

/** First step of the real nine-step publishing flow; all taxonomy values come from the Go API. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishTypeCategoryStep(
    ui: PublishUi,
    vm: PublishViewModel,
    onCancel: () -> Unit,
    errors: Map<String, String>,
) {
    val draft = ui.draft
    val selectedCategory = ui.categories.firstOrNull { it.id == draft.categoryId }
    val selectedSubcategory = ui.subcategories.firstOrNull { it.id == draft.subcategoryId }
    val showCustom = draft.categoryIsOther || draft.subcategoryIsOther
    val adsAllowed = rememberAdsAllowed()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onCancel, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel_publishing))
                        }
                        Text(
                            text = stringResource(R.string.publish_step_progress, 1, Step.entries.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(40.dp))
                    }
                    LinearProgressIndicator(
                        progress = { 0.11f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text(
                        text = stringResource(R.string.step_type),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onCancel, modifier = Modifier.height(48.dp)) {
                            Text(
                                text = stringResource(R.string.cancel),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = vm::next,
                            enabled = !ui.uploading,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.publish_next_content),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.publish_what_are_you_publishing),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                publishTypeChoices.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { option ->
                            val selected = draft.listingType == option.id
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 76.dp)
                                    .clickable { vm.edit { it.copy(listingType = option.id) } },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Column(
                                    Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = stringResource(option.titleRes),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(option.descriptionRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PublishTaxonomyDropdown(
                    label = stringResource(R.string.field_category),
                    selected = selectedCategory?.localName().orEmpty(),
                    options = ui.categories,
                    optionLabel = { it.localName() },
                    error = errors["category_id"],
                    onSelect = vm::selectCategory,
                )
                if (ui.subcategories.isNotEmpty()) {
                    PublishTaxonomyDropdown(
                        label = stringResource(R.string.field_subcategory),
                        selected = selectedSubcategory?.let {
                            it.translations[java.util.Locale.getDefault().language] ?: it.name
                        }.orEmpty(),
                        options = ui.subcategories,
                        optionLabel = {
                            it.translations[java.util.Locale.getDefault().language] ?: it.name
                        },
                        error = errors["subcategory_id"],
                        onSelect = vm::selectSubcategory,
                    )
                } else if (selectedCategory != null && !selectedCategory.isOther) {
                    Text(
                        text = stringResource(R.string.publish_no_subcategories),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AnimatedVisibility(visible = showCustom) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.publish_custom_subcategory_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = draft.customSubcategory,
                            onValueChange = { value -> vm.edit { it.copy(customSubcategory = value.take(80)) } },
                            placeholder = { Text(stringResource(R.string.publish_custom_subcategory_hint)) },
                            supportingText = {
                                Text(
                                    text = errors["custom_subcategory_name"] ?: "${draft.customSubcategory.length}/80",
                                    color = if (errors["custom_subcategory_name"] != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            isError = errors["custom_subcategory_name"] != null,
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (adsAllowed) {
                BannerAd(Modifier.fillMaxWidth())
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> PublishTaxonomyDropdown(
    label: String,
    selected: String,
    options: List<T>,
    optionLabel: (T) -> String,
    error: String?,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
        ) {
            OutlinedTextField(
                value = selected,
                onValueChange = {},
                readOnly = true,
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.menuAnchor(androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            androidx.compose.material3.ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionLabel(option)) },
                        onClick = { onSelect(option); expanded = false },
                    )
                }
            }
        }
    }
}
