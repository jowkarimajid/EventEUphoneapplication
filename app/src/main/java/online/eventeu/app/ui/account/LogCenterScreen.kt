package online.eventeu.app.ui.account

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.eventeu.app.BuildConfig
import online.eventeu.app.R
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.LoggedError
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.TopAppBar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun LoggedError.day(): LocalDate = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()

internal fun LoggedError.isToday(): Boolean = day() == LocalDate.now()

/** The button on the Account page, also for people who are not signed in. */
@Composable
fun LogCenterSection(errorsToday: Int, onOpen: () -> Unit) {
    Panel {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.log_center), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(
                    stringResource(R.string.log_center_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (errorsToday > 0) {
                Text("$errorsToday", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** The errors of the last days with their codes, today first. [errors] come newest first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogCenterScreen(errors: List<LoggedError>, onBack: () -> Unit) {
    val today = LocalDate.now()
    val earlier = errors.groupBy { it.day() }.filterKeys { it != today }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.log_center)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBackIos, stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        SelectionContainer(Modifier.padding(padding)) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.log_center_intro), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "EventEU ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item { DayTitle(stringResource(R.string.log_center_today)) }
                val todays = errors.filter { it.day() == today }
                if (todays.isEmpty()) {
                    item { Text(stringResource(R.string.log_center_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(todays) { ErrorCard(it) }
                earlier.forEach { (day, list) ->
                    item { DayTitle(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(day)) }
                    items(list) { ErrorCard(it) }
                }
            }
        }
    }
}

@Composable
private fun DayTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))

@Composable
private fun ErrorCard(error: LoggedError) {
    val code = ErrorCode.byId(error.code)
    val step = ErrorCode.byId(error.step)
    Panel {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(error.code, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                Text(
                    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(Instant.ofEpochMilli(error.time).atZone(ZoneId.systemDefault())) +
                        if (error.count > 1) "  ×${error.count}" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            code?.let { Text(stringResource(it.title), style = MaterialTheme.typography.bodyLarge) }
            // What the app was doing, when the code names the connection, the server or the phone.
            step?.takeIf { it != code }?.let {
                Text(stringResource(it.title), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (error.detail.isNotBlank()) {
                Text(error.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}
