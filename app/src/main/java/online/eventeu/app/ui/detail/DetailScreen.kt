@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package online.eventeu.app.ui.detail

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import online.eventeu.app.ui.components.BadgeTone
import online.eventeu.app.ui.components.StatusBadge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.R
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.db.ListingEntity
import online.eventeu.app.ui.components.Dates
import online.eventeu.app.ui.components.EditorialPageHeader
import online.eventeu.app.ui.components.EditorialPanel
import online.eventeu.app.ui.components.EditorialSectionHeader
import online.eventeu.app.ui.components.ListingImage
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.admissionLabel
import online.eventeu.app.ui.components.attendanceLabel
import online.eventeu.app.ui.components.listingTypeLabel
import online.eventeu.app.ui.components.reportReasonLabel
import java.util.Locale

private val REPORT_REASONS = listOf("fake_scam", "spam", "inappropriate", "illegal", "privacy_violation", "harassment", "misleading_link", "other")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onUpdateReport: (String) -> Unit,
    onOpenMap: (Double, Double) -> Unit,
    onOpenPublisher: (String) -> Unit = {},
    vm: DetailViewModel = viewModel(),
) {
    val listing by vm.listing.collectAsStateWithLifecycle()
    val gone by vm.gone.collectAsStateWithLifecycle()
    val failed by vm.loadFailed.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
                },
                actions = {
                    val l = listing
                    if (l != null) {
                        val ctx = LocalContext.current
                        IconButton(onClick = { share(ctx, l) }) { Icon(Icons.Outlined.Share, stringResource(R.string.action_share)) }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val l = listing
        when {
            gone -> MessageState(stringResource(R.string.detail_expired), stringResource(R.string.detail_expired_hint), Icons.Outlined.EventBusy, modifier = Modifier.padding(padding))
            l == null && failed -> MessageState(stringResource(R.string.error_network), icon = Icons.Outlined.EventBusy, modifier = Modifier.padding(padding))
            l == null -> Unit
            else -> DetailBody(l, vm, snackbar, onUpdateReport, onOpenMap, onOpenPublisher, Modifier.padding(padding))
        }
    }
}

@Composable
private fun DetailBody(
    l: ListingEntity,
    vm: DetailViewModel,
    snackbar: SnackbarHostState,
    onUpdateReport: (String) -> Unit,
    onOpenMap: (Double, Double) -> Unit,
    onOpenPublisher: (String) -> Unit,
    modifier: Modifier,
) {
    val ctx = LocalContext.current
    val adsAllowed = rememberAdsAllowed()
    val translation by vm.translation.collectAsStateWithLifecycle()
    val showOriginal by vm.showOriginal.collectAsStateWithLifecycle()
    val session by vm.signedIn.collectAsStateWithLifecycle()
    var reportOpen by remember { mutableStateOf(false) }
    var translationReportOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val thanks = stringResource(R.string.report_thanks)
    val duplicate = stringResource(R.string.report_duplicate)
    val genericError = stringResource(R.string.error_generic)

    val shown = translation as? TranslationUi.Shown
    val title = if (shown != null && !showOriginal) shown.title else l.title
    val description = if (shown != null && !showOriginal) shown.description else l.description

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Publisher identity and admission state are populated from the selected backend listing.
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).clip(MaterialTheme.shapes.large).semantics { contentDescription = l.publisherName },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .35f)),
                ) {
                    Text(
                        l.publisherName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "E",
                        Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(l.publisherName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text(
                        listOfNotNull(l.cityName, l.countryName.takeIf { it.isNotBlank() }).joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            StatusBadge(
                stringResource(admissionLabel(l.admissionType)),
                if (l.admissionType == "free") BadgeTone.WARM else BadgeTone.NEUTRAL,
            )
        }

        // Two-page media/programme pager. The first page uses the real listing image;
        // the second page is composed from the listing's actual date and venue fields.
        val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { 2 })
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            androidx.compose.foundation.pager.HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
            ) { page ->
                if (page == 0) {
                    if (l.imageUrl != null) {
                        ListingImage(
                            l.imageUrl,
                            l.listingType,
                            Modifier.fillMaxSize().clip(MaterialTheme.shapes.large)
                                .semantics { contentDescription = l.imageAltText.ifBlank { l.remoteImageAltText.ifBlank { l.title } } },
                        )
                    } else {
                        Surface(
                            Modifier.fillMaxSize(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(Icons.Outlined.Place, null, tint = MaterialTheme.colorScheme.primary)
                                Text(l.categoryName, style = MaterialTheme.typography.titleMedium)
                                Text(l.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    Surface(
                        Modifier.fillMaxSize(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(
                            Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("PROGRAMME & VENUE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(l.locationName.ifBlank { l.cityName.orEmpty() }, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    Dates.range(l.startAt, l.endAt, l.timezone)
                                        ?: l.address.ifBlank { l.countryName },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                l.doorTime?.let {
                                    Text(
                                        stringResource(R.string.field_door_time) + ": " +
                                            runCatching { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.of(l.timezone)).toLocalTime().toString() }.getOrDefault(""),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            Text("Swipe to view event media", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text(
                    "${pagerState.currentPage + 1} / 2",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    listOfNotNull(stringResource(listingTypeLabel(l.listingType)), l.categoryName, l.subcategoryName ?: l.customSubcategoryName)
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (Dates.isToday(l.startAt, l.endAt, l.timezone)) StatusBadge(stringResource(R.string.chip_today), BadgeTone.WARM)
                if (l.isAdminPublished) StatusBadge(stringResource(R.string.published_by_eventeu), BadgeTone.OFFICIAL)
            }
            EditorialPageHeader(title = title)
        }

        TranslationRow(translation, showOriginal, vm::translateNow, vm::toggleOriginal) { translationReportOpen = true }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorialSectionHeader(title = stringResource(R.string.about_listing))
            Text(description, style = MaterialTheme.typography.bodyLarge)
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                EditorialSectionHeader(title = stringResource(R.string.event_details))
                val dates = Dates.range(l.startAt, l.endAt, l.timezone)
                if (dates != null) FactRow(Icons.Outlined.CalendarMonth, dates, stringResource(R.string.time_zone, Dates.zoneLabel(l.startAt, l.timezone)))
                val venue = l.locationName.ifBlank { null }
                val address = listOf(l.address, l.cityName.orEmpty(), l.countryName).filter { it.isNotBlank() }.joinToString(", ")
                if (venue != null || address.isNotBlank()) FactRow(Icons.Outlined.Place, venue ?: address, if (venue != null) address.ifBlank { null } else null)
                if (l.attendanceType.isNotBlank()) FactRow(Icons.Outlined.Groups, stringResource(attendanceLabel(l.attendanceType)))
                if (l.latitude != null && l.longitude != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenMap(l.latitude, l.longitude) }, Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Map, null); Spacer(Modifier.width(5.dp)); Text(stringResource(R.string.action_show_on_map))
                        }
                        Button(onClick = { openDirections(ctx, l.latitude, l.longitude) }, Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Directions, null); Spacer(Modifier.width(5.dp)); Text(stringResource(R.string.action_directions))
                        }
                    }
                }
            }
        }

        if (l.eventFormat.isNotBlank() || l.minimumAge != null || l.ageRestrictionNote.isNotBlank() ||
            l.indoorOutdoor != "unknown" || l.parkingAvailable != null || l.wheelchairAccessible != null ||
            l.publicTransportInfo.isNotBlank() || l.venueFacilities.isNotBlank() || l.doorTime != null
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Venue & Accessibility", style = MaterialTheme.typography.titleMedium)
                        StatusBadge("Future API", BadgeTone.NEUTRAL)
                    }
                    if (l.eventFormat.isNotBlank()) Text(l.eventFormat)
                    if (l.doorTime != null) Text(stringResource(R.string.field_door_time) + ": " + runCatching { java.time.Instant.ofEpochMilli(l.doorTime).atZone(java.time.ZoneId.of(l.timezone)).toLocalTime().toString() }.getOrDefault(""))
                    if (l.indoorOutdoor != "unknown") Text(l.indoorOutdoor)
                    l.wheelchairAccessible?.let { Text(stringResource(R.string.field_wheelchair) + ": " + stringResource(if (it) R.string.yes else R.string.no)) }
                    l.parkingAvailable?.let { Text(stringResource(R.string.field_parking) + ": " + stringResource(if (it) R.string.yes else R.string.no)) }
                    if (l.publicTransportInfo.isNotBlank()) Text(l.publicTransportInfo)
                    if (l.venueFacilities.isNotBlank()) Text(l.venueFacilities)
                    if (l.minimumAge != null) Text(stringResource(R.string.field_minimum_age) + ": " + l.minimumAge + "+")
                    if (l.ageRestrictionNote.isNotBlank()) Text(l.ageRestrictionNote)
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (l.isAdminPublished) stringResource(R.string.published_by_eventeu) else "Publisher · Organizer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(l.organizerName?.takeIf { it.isNotBlank() } ?: l.publisherName, style = MaterialTheme.typography.titleMedium)
                }
                l.publisherId?.let { pid ->
                    OutlinedButton(onClick = { onOpenPublisher(pid) }) { Text(stringResource(R.string.profile_link)) }
                }
            }
        }

        if (l.websiteUrl != null || l.registrationUrl != null || l.ticketUrl != null) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("External organiser links", style = MaterialTheme.typography.titleMedium)
                    Text("EventEU links directly to the organiser's services and does not sell tickets.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    l.ticketUrl?.let { LinkButton(stringResource(R.string.link_tickets)) { openUrl(ctx, it) } }
                    l.registrationUrl?.let { LinkButton(stringResource(R.string.link_registration)) { openUrl(ctx, it) } }
                    l.websiteUrl?.let { LinkButton(stringResource(R.string.link_organizer_website)) { openUrl(ctx, it) } }
                }
            }
        }

        if (l.isAdminPublished) {
            OutlinedButton(onClick = { onUpdateReport(l.id) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.EditCalendar, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.action_update_report))
            }
        }

        if (adsAllowed) BannerAd(Modifier.padding(vertical = 4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        TextButton(onClick = { reportOpen = true }, Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Flag, null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.action_report), color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(20.dp))
    }

    if (reportOpen) {
        ReportDialog(onDismiss = { reportOpen = false }) { reason, text ->
            reportOpen = false
            scope.launch {
                val r = vm.report(reason, text)
                val e = r.exceptionOrNull() as? ApiException
                snackbar.showSnackbar(
                    when {
                        r.isSuccess -> thanks
                        e?.status == 409 -> duplicate
                        else -> genericError
                    },
                )
            }
        }
    }
    if (translationReportOpen) {
        TranslationReportDialog(onDismiss = { translationReportOpen = false }) { note ->
            translationReportOpen = false
            scope.launch { snackbar.showSnackbar(if (vm.reportTranslation(note).isSuccess) thanks else genericError) }
        }
    }
}

@Composable
private fun TranslationRow(
    t: TranslationUi,
    showOriginal: Boolean,
    onTranslate: () -> Unit,
    onToggle: () -> Unit,
    onReport: () -> Unit,
) {
    when (t) {
        is TranslationUi.Shown -> Column {
            Text(
                stringResource(R.string.translated_from, Locale.forLanguageTag(t.from).displayLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row {
                TextButton(onClick = onToggle) { Text(stringResource(if (showOriginal) R.string.show_translation else R.string.show_original)) }
                TextButton(onClick = onReport) { Text(stringResource(R.string.report_translation)) }
            }
        }
        TranslationUi.Working -> Text(stringResource(R.string.translating), style = MaterialTheme.typography.bodySmall)
        TranslationUi.ModelMissing -> Column {
            TextButton(onClick = onTranslate) {
                Icon(Icons.Outlined.Translate, null); Spacer(Modifier.padding(2.dp)); Text(stringResource(R.string.translate))
            }
            Text(stringResource(R.string.translation_download_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TranslationUi.Unavailable -> Text(stringResource(R.string.translation_unavailable), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TranslationUi.Idle -> Unit
    }
}

@Composable
private fun FactRow(icon: ImageVector, primary: String, secondary: String? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(primary, style = MaterialTheme.typography.bodyLarge)
            if (secondary != null) {
                Text(secondary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LinkButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label); Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Outlined.OpenInNew, null)
    }
}

@Composable
private fun ReportDialog(onDismiss: () -> Unit, onSubmit: (String, String) -> Unit) {
    var reason by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { EditorialPageHeader(title = stringResource(R.string.report_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                EditorialPanel {
                    Column(Modifier.padding(horizontal = 12.dp)) {
                        REPORT_REASONS.forEach { r ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = reason == r, role = Role.RadioButton) { reason = r },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = reason == r, onClick = null)
                                Text(stringResource(reportReasonLabel(r)), Modifier.padding(start = 8.dp))
                            }
                            if (r != REPORT_REASONS.last()) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
                OutlinedTextField(
                    text, { text = it.take(2000) },
                    label = { Text(stringResource(R.string.report_explanation)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = reason != null, onClick = { onSubmit(reason!!, text) }) { Text(stringResource(R.string.report_submit)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun TranslationReportDialog(onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.report_translation)) },
        text = { OutlinedTextField(text, { text = it.take(1000) }, label = { Text(stringResource(R.string.report_explanation)) }, minLines = 2) },
        confirmButton = { TextButton(onClick = { onSubmit(text) }) { Text(stringResource(R.string.report_submit)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

fun webUrl(l: ListingEntity): String = BuildConfig.API_BASE_URL.trimEnd('/') + "/events/" + l.id + "/" + l.slug

private fun share(ctx: Context, l: ListingEntity) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, l.title)
        putExtra(Intent.EXTRA_TEXT, l.title + "\n" + webUrl(l))
    }
    ctx.startActivity(Intent.createChooser(send, null))
}

fun openUrl(ctx: Context, url: String) {
    val uri = Uri.parse(url)
    if (uri.scheme != "https" && uri.scheme != "http") return
    runCatching { CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(ctx, uri) }
        .onFailure { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) } }
}

/** Opens an external navigation app (spec §12.4); EventEU does not provide turn-by-turn navigation. */
fun openDirections(ctx: Context, lat: Double, lng: Double) {
    val url = "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"
    val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng"))
    runCatching { ctx.startActivity(Intent.createChooser(geo, null)) }
        .onFailure { openUrl(ctx, url) }
}
