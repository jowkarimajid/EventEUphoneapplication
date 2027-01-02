package online.eventeu.app.ui.publisher

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import online.eventeu.app.ui.apple.CircularProgressIndicator
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.ui.apple.TopAppBar
import online.eventeu.app.BuildConfig
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.ListAdBox
import online.eventeu.app.ads.cardsWithAds
import online.eventeu.app.ads.rememberListAds
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.api.PublisherDto
import online.eventeu.app.data.log.withCode
import online.eventeu.app.ui.components.EditorialPanel
import online.eventeu.app.ui.components.ListingCard
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.detail.openUrl

/**
 * Public publisher profile (design system §08).
 *
 * All profile fields and listings are sourced from the Go API. The HTML prototype's sample
 * publisher, sample listing and Toggle Empty control are intentionally not shipped as app data:
 * the empty state is driven by the actual active-listings response.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublisherScreen(
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    vm: PublisherViewModel = viewModel(),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val adsAllowed = rememberAdsAllowed()
    val container = (LocalContext.current.applicationContext as EventEuApp).container
    val list = rememberLazyListState()
    val shown = (ui as? PublisherUi.Loaded)?.listings.orEmpty()
    val cardKeys = remember(shown) { shown.map { it.id } }
    val ads = rememberListAds(list, cardKeys, container.feedAds, sideMargins = 32.dp, allowed = adsAllowed)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.publisher_profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBackIos, stringResource(R.string.back))
                    }
                },
                actions = {
                    val loaded = ui as? PublisherUi.Loaded
                    if (loaded != null) {
                        IconButton(onClick = { shareProfile(ctx, loaded.publisher) }) {
                            Icon(Icons.Outlined.Share, stringResource(R.string.share_profile))
                        }
                    }
                },
            )
        },
    ) { padding ->
        when (val state = ui) {
            PublisherUi.Loading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            PublisherUi.NotFound -> MessageState(
                title = stringResource(R.string.publisher_not_found),
                icon = Icons.Outlined.EventBusy,
                modifier = Modifier.padding(padding),
            )

            is PublisherUi.Failed -> MessageState(
                title = stringResource(R.string.error_network).withCode(state.code),
                icon = Icons.Outlined.EventBusy,
                actionLabel = stringResource(R.string.retry),
                onAction = vm::load,
                modifier = Modifier.padding(padding),
            )

            is PublisherUi.Loaded -> LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item(key = "public-profile") {
                    PublicProfileCard(
                        publisher = state.publisher,
                        onWebsite = { openUrl(ctx, it) },
                    )
                }

                item(key = "active-listings-heading") {
                    Text(
                        text = stringResource(R.string.active_listings),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                if (state.listings.isEmpty()) {
                    item(key = "empty-active-listings") {
                        EditorialPanel {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EventBusy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = stringResource(R.string.no_active_listings),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.publisher_no_active_listings_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    cardsWithAds(
                        state.listings,
                        key = { it.id },
                        ads = ads,
                        spacing = 20.dp,
                        adBox = { ListAdBox(it, stringResource(R.string.ad_label)) },
                    ) { _, listing -> ListingCard(listing, onClick = { onOpen(listing.id) }) }
                }

                if (adsAllowed) {
                    item(key = "publisher-banner-ad") {
                        BannerAd()
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicProfileCard(
    publisher: PublisherDto,
    onWebsite: (String) -> Unit,
) {
    EditorialPanel {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initials(publisher.displayName),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = publisher.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.public_publisher_role),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (publisher.bio.isNotBlank()) {
                Text(
                    text = publisher.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            publisher.websiteUrl?.trim()?.takeIf(String::isNotEmpty)?.let { site ->
                OutlinedButton(
                    onClick = { onWebsite(site) },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = domainOf(site),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

private fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.substring(0, it.offsetByCodePoints(0, 1)).uppercase() }
        .ifEmpty { "?" }

private fun domainOf(url: String): String =
    runCatching { Uri.parse(url).host?.removePrefix("www.") }.getOrNull()?.ifBlank { null } ?: url

private fun profileUrl(p: PublisherDto) =
    BuildConfig.API_BASE_URL.trimEnd('/') + "/publishers/" + p.userId

private fun shareProfile(ctx: Context, p: PublisherDto) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, p.displayName)
        putExtra(Intent.EXTRA_TEXT, p.displayName + "\\n" + profileUrl(p))
    }
    ctx.startActivity(Intent.createChooser(send, null))
}
