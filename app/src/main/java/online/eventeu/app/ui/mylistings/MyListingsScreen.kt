package online.eventeu.app.ui.mylistings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import online.eventeu.app.ui.LocalTabBarInset
import online.eventeu.app.ui.apple.AlertDialog
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.LinearProgressIndicator
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.BuildConfig
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.db.toEntity
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.withCode
import online.eventeu.app.data.outbox.toListing
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.account.SignInPrompt
import online.eventeu.app.ui.components.ListingImage
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.listingMetaLine
import online.eventeu.app.ui.components.listingTypeLabel

/** The publisher's own listings. All content and actions are backed by the authenticated Go API. */
@Composable
fun MyListingsScreen(
    onOpen: (String) -> Unit,
    onEdit: (String) -> Unit,
    onPublish: () -> Unit,
) {
    val context = LocalContext.current
    val c = (context.applicationContext as EventEuApp).container
    val session by c.auth.session.collectAsStateWithLifecycle()
    val adsAllowed = rememberAdsAllowed()
    var listings by remember { mutableStateOf<List<ListingDto>?>(null) }
    var error by remember { mutableStateOf<ErrorCode?>(null) }
    var loading by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<ListingDto?>(null) }
    var deletingId by remember { mutableStateOf<String?>(null) }
    var deleteFailed by remember { mutableStateOf<ErrorCode?>(null) }
    val scope = rememberCoroutineScope()

    if (session == null) {
        SignInPrompt(stringResource(R.string.sign_in_my_listings))
        return
    }

    val userId = session!!.userId
    val outbox by remember(userId) { c.outbox.observe(userId) }.collectAsStateWithLifecycle(emptyList())
    // What waits on this phone comes first, in place of the published version it changes.
    val waiting = remember(outbox) { outbox.associateBy { it.toListing() } }
    val current = listings?.let { all -> waiting.keys.toList() + all.filter { l -> outbox.none { it.listingId == l.id } } }
        ?: waiting.keys.toList().ifEmpty { null }

    // Runs again when the background has sent something.
    LaunchedEffect(userId, reload, outbox.size) {
        loading = true
        error = null
        if (listings == null) listings = c.listings.savedMyListings(userId)
        resultOf { c.listings.myListings(userId) }
            .onSuccess { listings = it }
            .onFailure { error = c.errors.record(ErrorCode.MY_LISTINGS, it) }
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.nav_my_listings),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(onClick = { reload++ }, enabled = !loading) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.retry),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error != null && current != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.error_network).withCode(error), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { reload++ }) { Text(stringResource(R.string.retry)) }
            }
        }

        PullToRefreshBox(
            isRefreshing = loading && current != null,
            onRefresh = { reload++ },
            modifier = Modifier.weight(1f),
        ) {
            when {
                error != null && current == null -> MessageState(
                    title = stringResource(R.string.error_network).withCode(error),
                    actionLabel = stringResource(R.string.retry),
                    onAction = { reload++ },
                )
                current != null && current.isEmpty() -> MessageState(
                    title = stringResource(R.string.my_listings_empty),
                    body = stringResource(R.string.my_listings_empty_hint),
                    actionLabel = stringResource(R.string.nav_publish),
                    onAction = onPublish,
                )
                current != null -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp + LocalTabBarInset.current),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        items(current, key = { waiting[it]?.id ?: it.id }) { listing ->
                            val entry = waiting[listing]
                            MyListingPost(
                                listing = listing,
                                status = when {
                                    entry == null -> null
                                    entry.rejection != null -> stringResource(R.string.listing_refused, entry.rejection)
                                    else -> stringResource(R.string.listing_waiting)
                                },
                                resolveImage = c.listings::absoluteUrl,
                                // Before it is published there is no page to open, only the form.
                                onOpen = { if (entry == null) onOpen(listing.id) else onEdit(entry.id) },
                                onEdit = { onEdit(entry?.id ?: listing.id) },
                                onDelete = { deleteFailed = null; pendingDelete = listing },
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        if (adsAllowed && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank()) {
                            item(key = "my-listings-banner-ad") {
                                BannerAd(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { listing ->
        AlertDialog(
            onDismissRequest = { if (deletingId == null) pendingDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.delete_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.delete_confirm_text, listing.title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (deleteFailed != null) {
                        Text(
                            text = stringResource(R.string.error_network).withCode(deleteFailed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = deletingId == null,
                    onClick = {
                        deletingId = listing.id
                        scope.launch {
                            val entry = waiting[listing]
                            // Not sent yet: only the version on this phone goes.
                            resultOf { if (entry != null) c.outbox.remove(entry.id) else c.listings.delete(listing.id) }
                                .onSuccess {
                                    if (entry == null) listings = listings.orEmpty().filterNot { it.id == listing.id }
                                    error = null
                                    pendingDelete = null
                                }
                                .onFailure { deleteFailed = c.errors.record(ErrorCode.LISTING_NOT_DELETED, it) }
                            deletingId = null
                        }
                    },
                ) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = deletingId == null,
                    onClick = { pendingDelete = null },
                ) { Text(stringResource(R.string.cancel)) }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
}

@Composable
private fun MyListingPost(
    listing: ListingDto,
    /** Shown instead of the server's status while the listing is only on this phone. */
    status: String?,
    resolveImage: (String?) -> String?,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val entity = remember(listing) {
        listing.toEntity(synced = false, now = System.currentTimeMillis(), resolveUrl = resolveImage)
    }
    val hasImage = entity.imageUrl != null
    val publisher = listing.organizerName?.takeIf { it.isNotBlank() }
        ?: listing.publisherName.takeIf { it.isNotBlank() }
        ?: listing.countryName
    val initial = publisher.firstOrNull()?.uppercaseChar()?.toString() ?: "E"
    val category = buildString {
        append(stringResource(listingTypeLabel(listing.listingType)))
        append(" · ")
        append(listing.categoryName)
        (listing.subcategoryName ?: listing.customSubcategoryName)
            ?.takeIf { it.isNotBlank() }
            ?.let { append(" · "); append(it) }
    }
    val cityStatus = listOfNotNull(
        listing.cityName?.takeIf { it.isNotBlank() },
        status ?: listing.status.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
    ).joinToString(" · ")
    val admission = when (listing.admissionType.lowercase()) {
        "free" -> stringResource(R.string.admission_free)
        "paid" -> stringResource(R.string.admission_paid)
        else -> listing.admissionType.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(bottom = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = if (listing.admissionType == "paid") MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = publisher,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = cityStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (status != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (status != null) 4 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (admission.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = if (listing.admissionType == "free") MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = admission,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        if (hasImage) {
            ListingImage(
                url = entity.imageUrl,
                listingType = listing.listingType,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clickable(onClick = onOpen),
            )
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpen),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = listingMetaLine(entity),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onOpen, modifier = Modifier.padding(horizontal = 2.dp)) {
                Text(stringResource(R.string.open), color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = onEdit, modifier = Modifier.padding(horizontal = 2.dp)) {
                Text(stringResource(R.string.edit), color = MaterialTheme.colorScheme.onSurface)
            }
            Box(Modifier.weight(1f))
            TextButton(onClick = onDelete, modifier = Modifier.padding(horizontal = 2.dp)) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
        }

        if (hasImage) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = listingMetaLine(entity),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
