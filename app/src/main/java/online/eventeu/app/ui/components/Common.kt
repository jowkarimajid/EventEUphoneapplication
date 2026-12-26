package online.eventeu.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import online.eventeu.app.ui.apple.Card
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.R
import online.eventeu.app.data.db.ListingEntity

/** Badge tones of the final design: warm (Today, Free), neutral (Paid), official (EventEU). */
enum class BadgeTone { WARM, NEUTRAL, OFFICIAL }

@Composable
fun StatusBadge(text: String, tone: BadgeTone, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val bg = when (tone) {
        BadgeTone.WARM -> cs.tertiaryContainer
        BadgeTone.OFFICIAL -> cs.secondaryContainer
        BadgeTone.NEUTRAL -> cs.surfaceVariant
    }
    val fg = when (tone) {
        BadgeTone.WARM -> cs.onTertiaryContainer
        BadgeTone.OFFICIAL -> cs.onSecondaryContainer
        BadgeTone.NEUTRAL -> cs.onSurfaceVariant
    }
    Surface(shape = CircleShape, color = bg, modifier = modifier) {
        Text(
            text,
            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
        )
    }
}

/** The one badge a card shows: Published by EventEU, then Free / Paid. (No "Today" tag: it was shown on every long-running event.) */
@Composable
fun ListingBadge(item: ListingEntity) {
    when {
        item.isAdminPublished -> StatusBadge(stringResource(R.string.published_by_eventeu), BadgeTone.OFFICIAL)
        item.admissionType == "free" -> StatusBadge(stringResource(R.string.admission_free), BadgeTone.WARM)
        item.admissionType == "paid" -> StatusBadge(stringResource(R.string.admission_paid), BadgeTone.NEUTRAL)
    }
}

/** "Event · Music & Concerts" plus the card's badge. */
@Composable
fun ListingKicker(item: ListingEntity) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Text(
            text = stringResource(listingTypeLabel(item.listingType)) + " · " + item.categoryName,
            style = MaterialTheme.typography.labelMedium,
            color = if (item.isAdminPublished) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ListingBadge(item)
    }
}

/** "Fri, 18 Dec · 21:00 · Paris, France" (or "Listed until …" for undated listings). */
@Composable
fun listingMetaLine(item: ListingEntity): String {
    val date = Dates.short(item.startAt, item.endAt, item.timezone)
        ?: item.expiresAt?.let { stringResource(R.string.expires_on, Dates.day(it)) }
    val place = listOfNotNull(item.cityName?.ifBlank { null }, item.countryName.ifBlank { null }).joinToString(", ")
    return listOfNotNull(date, place.ifBlank { null }).joinToString(" · ")
}

/**
 * Listing card (final design, component sheet A2). Three states: large with image ([featured]),
 * compact with a thumbnail, and text-only with a short summary when there is no image (never a
 * grey placeholder box).
 */
@Composable
fun ListingCard(item: ListingEntity, onClick: () -> Unit, modifier: Modifier = Modifier, featured: Boolean = false) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = if (featured) MaterialTheme.shapes.large else MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (item.imageUrl == null && item.isAdminPublished) MaterialTheme.colorScheme.surfaceContainerLow
            else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        val url = item.imageUrl
        when {
            url != null && featured -> {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ListingKicker(item)
                    Text(item.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    MetaText(listingMetaLine(item))
                    PublishedByLine(item)
                }
            }
            url != null -> Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.width(96.dp).aspectRatio(1f).clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListingKicker(item)
                    Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    MetaText(listingMetaLine(item))
                }
            }
            else -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ListingKicker(item)
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (item.description.isNotBlank()) {
                    Text(
                        item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                MetaText(listingMetaLine(item))
            }
        }
    }
}

@Composable
private fun MetaText(text: String) {
    if (text.isNotEmpty()) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PublishedByLine(item: ListingEntity) {
    if (!item.isAdminPublished && item.publisherName.isNotBlank()) {
        Text(
            stringResource(R.string.detail_published_by, item.publisherName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun IconLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun Pill(text: String, highlight: Boolean = false) {
    StatusBadge(text, if (highlight) BadgeTone.WARM else BadgeTone.NEUTRAL)
}

/** Image or a polished fallback for listings without an image (spec §10.4). */
@Composable
fun ListingImage(url: String?, listingType: String, modifier: Modifier = Modifier) {
    if (url != null) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Event, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(32.dp))
        }
    }
}

/** Empty, error and offline states (spec §21.8). */
@Composable
fun MessageState(
    title: String,
    body: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EditorialPanel {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                if (body != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(body, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(20.dp))
                    OutlinedButton(onClick = onAction) { Text(actionLabel) }
                }
            }
        }
    }
}

@Composable
fun OfflineBanner(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.offline_banner)
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer, modifier = modifier.fillMaxWidth().semantics { contentDescription = label }) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CloudOff, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}
