package online.eventeu.app.ui.publish

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.res.stringResource
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.CircularProgressIndicator
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.LinearProgressIndicator
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.R
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.ads.rememberRewardOffer
import online.eventeu.app.data.log.withCode
import online.eventeu.app.ui.components.ListingImage
import online.eventeu.app.ui.components.admissionLabel
import online.eventeu.app.ui.components.attendanceLabel
import online.eventeu.app.ui.components.listingTypeLabel
import online.eventeu.app.ui.components.localName
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Final step: a live preview of the shared draft and a server-confirmed publish state. */
@Composable
fun PublishPreviewConfirmScreen(
    ui: PublishUi,
    vm: PublishViewModel,
    onViewMyListings: () -> Unit,
    onBackToDiscover: () -> Unit,
) {
    val draft = ui.draft
    val published = ui.publishedId != null || ui.savedOnPhone
    val adsAllowed = rememberAdsAllowed()
    val offerReward = rememberRewardOffer(enabled = published && adsAllowed)
    val category = ui.categories.firstOrNull { it.id == draft.categoryId }?.localName().orEmpty()
    val subcategory = if (draft.subcategoryIsOther) {
        draft.customSubcategory
    } else {
        ui.subcategories.firstOrNull { it.id == draft.subcategoryId }
            ?.let { it.translations[Locale.getDefault().language] ?: it.name }
            .orEmpty()
    }
    val categoryLine = listOf(
        androidx.compose.ui.res.stringResource(listingTypeLabel(draft.listingType)),
        category,
        subcategory,
    ).filter { it.isNotBlank() }.joinToString(" · ")
    val cityCountry = listOf(draft.cityName, draft.countryName).filter { it.isNotBlank() }.joinToString(", ")
    val schedule = draft.previewSchedule()
    val venue = listOf(draft.locationName, draft.address, cityCountry).filter { it.isNotBlank() }.joinToString(", ")
    val publisher = listOf(
        androidx.compose.ui.res.stringResource(attendanceLabel(draft.attendanceType)),
        draft.organizerName.takeIf { it.isNotBlank() }?.let { "Published by $it" },
    ).filterNotNull().joinToString(" · ")
    val successColor = if (isSystemInDarkTheme()) Color(0xFF55967A) else Color(0xFF2E7D5B)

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
                        androidx.compose.material3.IconButton(
                            onClick = { vm.back() },
                            modifier = Modifier.size(40.dp),
                            enabled = !published && !ui.submitting,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBackIos, contentDescription = "Back to Step 8", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Text("Step 9 of 9", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.size(40.dp))
                    }
                    LinearProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text("Preview & Publish", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            if (!published) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { vm.back() }, enabled = !ui.submitting, modifier = Modifier.height(48.dp)) {
                                Text("Edit", color = MaterialTheme.colorScheme.onSurface)
                            }
                            Button(
                                onClick = vm::submit,
                                enabled = !ui.submitting && !ui.uploading,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                if (ui.submitting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.size(8.dp))
                                }
                                Text(if (draft.editingId != null) "Save changes" else "Publish listing", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (published) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, successColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = successColor, modifier = Modifier.size(44.dp))
                        Text(
                            when {
                                ui.savedOnPhone -> stringResource(R.string.saved_on_phone)
                                draft.editingId != null -> "Listing updated"
                                else -> "Listing published"
                            }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (ui.savedOnPhone) stringResource(R.string.saved_on_phone_hint)
                            else "Your listing is now live in the EventEU directory" + cityCountry.takeIf { it.isNotBlank() }?.let { " for $it" }.orEmpty() + ".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { offerReward(onViewMyListings) }, shape = CircleShape, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text("View in My Listings", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(onClick = { offerReward(onBackToDiscover) }, shape = CircleShape, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text("Back to Discover")
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        ListingImage(draft.imageUrl ?: draft.remoteImageUrl.takeIf { it.isNotBlank() }, draft.listingType, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    categoryLine.ifBlank { "Event" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant)) {
                                    Text(
                                        androidx.compose.ui.res.stringResource(admissionLabel(draft.admissionType)),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Text(draft.title.ifBlank { "Untitled listing" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (schedule.isNotBlank()) PreviewFact(schedule)
                                if (venue.isNotBlank()) PreviewFact(venue)
                                if (publisher.isNotBlank()) PreviewFact(publisher)
                            }
                            if (draft.description.isNotBlank()) Text(draft.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                if (ui.submitError != null || ui.submitFailed || ui.serverErrors.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(ui.submitError ?: "The listing could not be published. Please try again.".withCode(ui.submitErrorCode), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                            ui.serverErrors.forEach { (field, message) ->
                                TextButton(onClick = { vm.goTo(DraftValidator.stepOf(field)) }) { Text(field + ": " + message) }
                            }
                        }
                    }
                }
            }
            if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PreviewFact(value: String) {
    Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun Draft.previewSchedule(): String {
    if (!hasDates) return expiryDays?.let { "Undated · Expires in $it days" } ?: "Undated"
    val date = startDate?.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())).orEmpty()
    val start = startTime?.format(DateTimeFormatter.ofPattern("HH:mm")).orEmpty()
    val endDateText = endDate ?: startDate
    val endDateValue = endDateText?.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())).orEmpty()
    val end = endTime?.format(DateTimeFormatter.ofPattern("HH:mm")).orEmpty()
    val range = listOf(start, end).filter { it.isNotBlank() }.joinToString("–")
    val datePart = if (endDateText != null && endDateText != startDate) "$date – $endDateValue" else date
    return listOf(
        listOf(datePart, range).filter { it.isNotBlank() }.joinToString(" · "),
        timezone.takeIf { it.isNotBlank() }?.let { "($it)" },
    ).filterNotNull().filter { it.isNotBlank() }.joinToString(" ")
}
