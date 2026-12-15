@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package online.eventeu.app.ui.detail

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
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
import online.eventeu.app.ui.components.IconLine
import online.eventeu.app.ui.components.ListingImage
import online.eventeu.app.ui.components.MessageState
import online.eventeu.app.ui.components.Pill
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
    vm: DetailViewModel = viewModel(),
) {
    val listing by vm.listing.collectAsStateWithLifecycle()
    val adsAllowed = rememberAdsAllowed()
    val gone by vm.gone.collectAsStateWithLifecycle()
    val failed by vm.loadFailed.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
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
            else -> DetailBody(l, vm, snackbar, onUpdateReport, onOpenMap, Modifier.padding(padding))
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
    modifier: Modifier,
) {
    val ctx = LocalContext.current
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

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ListingImage(l.imageUrl, l.listingType, Modifier.fillMaxWidth().heightIn(min = 180.dp).height(220.dp))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(stringResource(listingTypeLabel(l.listingType)))
                Pill(listOfNotNull(l.categoryName, l.subcategoryName ?: l.customSubcategoryName).joinToString(" · "))
                Pill(stringResource(admissionLabel(l.admissionType)), highlight = l.admissionType == "free")
                if (l.isAdminPublished) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Verified, null, tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.published_by_eventeu), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text(title, style = MaterialTheme.typography.headlineSmall)

            TranslationRow(translation, showOriginal, vm::translateNow, vm::toggleOriginal) { translationReportOpen = true }

            Dates.range(l.startAt, l.endAt, l.timezone)?.let { IconLine(Icons.Outlined.CalendarMonth, it) }
                ?: l.expiresAt?.let { IconLine(Icons.Outlined.CalendarMonth, stringResource(R.string.expires_on, Dates.day(it))) }
            val place = listOf(l.locationName, l.address, l.cityName.orEmpty(), l.countryName).filter { it.isNotBlank() }.joinToString(", ")
            if (place.isNotBlank()) IconLine(Icons.Outlined.Place, place)
            Text(stringResource(attendanceLabel(l.attendanceType)), style = MaterialTheme.typography.bodySmall)

            HorizontalDivider()
            Text(description, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider()

            Text(stringResource(R.string.detail_published_by, l.publisherName), style = MaterialTheme.typography.bodyMedium)
            l.organizerName?.let { Text(stringResource(R.string.detail_organizer, it), style = MaterialTheme.typography.bodyMedium) }
            if (l.tags.isNotBlank()) Text(l.tags.split(",").joinToString("  ") { "#$it" }, color = MaterialTheme.colorScheme.primary)

            // External links (EventEU never sells tickets; links lead to the organiser's services).
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                l.websiteUrl?.let { LinkButton(stringResource(R.string.link_website)) { openUrl(ctx, it) } }
                l.registrationUrl?.let { LinkButton(stringResource(R.string.link_registration)) { openUrl(ctx, it) } }
                l.ticketUrl?.let { LinkButton(stringResource(R.string.link_tickets)) { openUrl(ctx, it) } }
            }

            if (l.latitude != null && l.longitude != null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { openDirections(ctx, l.latitude, l.longitude) }) {
                        Icon(Icons.Outlined.Directions, null); Spacer(Modifier.padding(2.dp)); Text(stringResource(R.string.action_directions))
                    }
                    OutlinedButton(onClick = { onOpenMap(l.latitude, l.longitude) }) {
                        Icon(Icons.Outlined.Place, null); Spacer(Modifier.padding(2.dp)); Text(stringResource(R.string.action_show_on_map))
                    }
                }
            }

            if (adsAllowed) BannerAd(Modifier.padding(vertical = 4.dp))
            HorizontalDivider()
            TextButton(onClick = { reportOpen = true }) {
                Icon(Icons.Outlined.Flag, null); Spacer(Modifier.padding(2.dp)); Text(stringResource(R.string.action_report))
            }
            if (l.isAdminPublished) {
                TextButton(onClick = { onUpdateReport(l.id) }) {
                    Icon(Icons.Outlined.EditCalendar, null); Spacer(Modifier.padding(2.dp)); Text(stringResource(R.string.action_update_report))
                }
                if (session == null) {
                    Text(stringResource(R.string.update_report_sign_in_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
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
private fun LinkButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) {
        Text(label); Spacer(Modifier.padding(2.dp)); Icon(Icons.AutoMirrored.Outlined.OpenInNew, null)
    }
}

@Composable
private fun ReportDialog(onDismiss: () -> Unit, onSubmit: (String, String) -> Unit) {
    var reason by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.report_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                REPORT_REASONS.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = reason == r, role = Role.RadioButton) { reason = r },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = reason == r, onClick = null)
                        Text(stringResource(reportReasonLabel(r)), Modifier.padding(start = 8.dp))
                    }
                }
                OutlinedTextField(text, { text = it.take(2000) }, label = { Text(stringResource(R.string.report_explanation)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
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
