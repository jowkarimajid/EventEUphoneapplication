package online.eventeu.app.ui.publisher

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import online.eventeu.app.BuildConfig
import online.eventeu.app.R
import online.eventeu.app.data.api.PublisherDto
import online.eventeu.app.ui.components.ListingCard
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.LuxuryEyebrow
import online.eventeu.app.ui.components.LuxuryPanel
import online.eventeu.app.ui.components.LuxurySectionHeading
import online.eventeu.app.ui.detail.openUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublisherScreen(onBack: () -> Unit, onOpen: (String) -> Unit, vm: PublisherViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.publisher_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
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
        when (val s = ui) {
            PublisherUi.Loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            PublisherUi.NotFound -> MessageState(
                title = stringResource(R.string.publisher_not_found),
                icon = Icons.Outlined.PersonOff,
                modifier = Modifier.padding(padding),
            )
            PublisherUi.Failed -> MessageState(
                title = stringResource(R.string.error_network),
                icon = Icons.Outlined.EventBusy,
                actionLabel = stringResource(R.string.retry),
                onAction = vm::load,
                modifier = Modifier.padding(padding),
            )
            is PublisherUi.Loaded -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "header") {
                    LuxuryPanel(padding = 20.dp) {
                        LuxuryEyebrow("EVENTEU  /  COMMUNITY")
                        ProfileHeader(s.publisher, onWebsite = { openUrl(ctx, it) })
                    }
                }
                item(key = "section") {
                    LuxurySectionHeading(
                        title = stringResource(R.string.active_listings),
                        eyebrow = "PUBLIC DIRECTORY",
                        supporting = stringResource(R.string.publisher_profile_supporting),
                    )
                }
                if (s.listings.isEmpty()) {
                    item(key = "empty") {
                        LuxuryPanel {
                            Text(
                                stringResource(R.string.no_active_listings),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(s.listings, key = { it.id }) { l -> ListingCard(l, onClick = { onOpen(l.id) }) }
            }
        }
    }
}

@Composable
private fun ProfileHeader(p: PublisherDto, onWebsite: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(64.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        initials(p.displayName),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(p.displayName, style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.active_listings_count, p.activeListings),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (p.bio.isNotBlank()) {
            Text(stringResource(R.string.publisher_about), style = MaterialTheme.typography.titleSmall)
            Text(p.bio, style = MaterialTheme.typography.bodyLarge)
        }
        val site = p.websiteUrl?.ifBlank { null }
        if (site != null) {
            OutlinedButton(onClick = { onWebsite(site) }) {
                Text(domainOf(site)); Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Outlined.OpenInNew, null)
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

private fun profileUrl(p: PublisherDto) = BuildConfig.API_BASE_URL.trimEnd('/') + "/publishers/" + p.userId

private fun shareProfile(ctx: Context, p: PublisherDto) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, p.displayName)
        putExtra(Intent.EXTRA_TEXT, p.displayName + "\n" + profileUrl(p))
    }
    ctx.startActivity(Intent.createChooser(send, null))
}
