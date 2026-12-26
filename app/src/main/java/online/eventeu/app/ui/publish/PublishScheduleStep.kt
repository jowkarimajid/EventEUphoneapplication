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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.LinearProgressIndicator
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.R
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val designedTimeZones = listOf(
    "Europe/Vienna", "Europe/Berlin", "Europe/Prague", "Europe/Lisbon", "Europe/Nicosia",
)
private val designedExpiryChoices = listOf(7, 14, 30, 60, 90, 180, 365)
private val scheduleMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val scheduleHours = (0..23).map { it.toString().padStart(2, '0') }
private val scheduleMinutes = (0..11).map { (it * 5).toString().padStart(2, '0') }

/** Third step of the real publishing flow; edits the same Draft that is submitted to the Go API. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishScheduleStep(
    ui: PublishUi,
    vm: PublishViewModel,
    errors: Map<String, String>,
) {
    val draft = ui.draft
    val adsAllowed = rememberAdsAllowed()
    var timezoneExpanded by remember { mutableStateOf(false) }
    val validZone = remember(draft.timezone) {
        runCatching { ZoneId.of(draft.timezone) }.getOrDefault(ZoneId.systemDefault())
    }
    val defaultStart = remember(validZone) {
        java.time.ZonedDateTime.now(validZone).plusHours(1).withMinute(0).withSecond(0).withNano(0)
    }
    val defaultEnd = remember(defaultStart) { defaultStart.plusHours(2) }
    val displayStartDate = draft.startDate ?: defaultStart.toLocalDate()
    val displayEndDate = draft.endDate ?: defaultEnd.toLocalDate()
    val displayStartTime = draft.startTime ?: defaultStart.toLocalTime()
    val displayEndTime = draft.endTime ?: defaultEnd.toLocalTime()
    val years = remember(displayStartDate.year, displayEndDate.year) {
        val first = minOf(LocalDate.now(validZone).year, displayStartDate.year, displayEndDate.year)
        (first..maxOf(first + 1, displayStartDate.year, displayEndDate.year)).map(Int::toString)
    }
    val timeZones = remember(draft.timezone) {
        (designedTimeZones + draft.timezone.takeIf { it !in designedTimeZones }.orEmpty())
            .filter { it.isNotBlank() }
    }
    val expiryChoices = (ui.meta?.expiryChoicesDays?.takeIf { it.isNotEmpty() } ?: designedExpiryChoices)
    val selectedExpiry = draft.expiryDays ?: expiryChoices.firstOrNull { it == 30 } ?: expiryChoices.first()
    val startSummary = remember(displayStartDate, displayStartTime) {
        DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm").format(displayStartDate.atTime(displayStartTime))
    }
    val endSummary = remember(displayEndDate, displayEndTime) {
        DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm").format(displayEndDate.atTime(displayEndTime))
    }

    LaunchedEffect(draft.hasDates, draft.startDate, draft.startTime, draft.endDate, draft.endTime, draft.expiryDays) {
        if (draft.hasDates && (draft.startDate == null || draft.startTime == null || draft.endDate == null || draft.endTime == null)) {
            vm.edit { current ->
                val startDate = current.startDate ?: defaultStart.toLocalDate()
                val startTime = current.startTime ?: defaultStart.toLocalTime()
                current.copy(
                    startDate = startDate,
                    startTime = startTime,
                    endDate = current.endDate ?: defaultEnd.toLocalDate(),
                    endTime = current.endTime ?: defaultEnd.toLocalTime(),
                )
            }
        } else if (!draft.hasDates && draft.expiryDays == null) {
            vm.edit { it.copy(expiryDays = selectedExpiry) }
        }
    }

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
                        IconButton(onClick = vm::back, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBackIos,
                                contentDescription = stringResource(R.string.publish_back_to_step_two),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            stringResource(R.string.publish_step_progress, 3, Step.entries.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(40.dp))
                    }
                    LinearProgressIndicator(
                        progress = { 0.33f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text(
                        stringResource(R.string.publish_schedule_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = vm::back, modifier = Modifier.height(48.dp)) {
                            Text(stringResource(R.string.back), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = vm::next,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(stringResource(R.string.publish_next_location), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ScheduleModeButton(
                        label = stringResource(R.string.publish_specific_dates),
                        selected = draft.hasDates,
                        onClick = { vm.edit { it.copy(hasDates = true) } },
                        modifier = Modifier.weight(1f),
                    )
                    ScheduleModeButton(
                        label = stringResource(R.string.publish_undated_expiry),
                        selected = !draft.hasDates,
                        onClick = { vm.edit { it.copy(hasDates = false) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            AnimatedVisibility(visible = draft.hasDates) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ScheduleDateTimeCard(
                        title = stringResource(R.string.publish_start),
                        date = displayStartDate,
                        time = displayStartTime,
                        years = years,
                        summary = startSummary,
                        onDateChange = { value -> vm.edit { it.copy(startDate = value) } },
                        onTimeChange = { value -> vm.edit { it.copy(startTime = value) } },
                    )
                    ScheduleDateTimeCard(
                        title = stringResource(R.string.publish_end),
                        date = displayEndDate,
                        time = displayEndTime,
                        years = years,
                        summary = endSummary,
                        onDateChange = { value -> vm.edit { it.copy(endDate = value) } },
                        onTimeChange = { value -> vm.edit { it.copy(endTime = value) } },
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.publish_timezone_iana), style = MaterialTheme.typography.labelMedium)
                        ExposedDropdownMenuBox(
                            expanded = timezoneExpanded,
                            onExpandedChange = { timezoneExpanded = !timezoneExpanded },
                        ) {
                            OutlinedTextField(
                                value = draft.timezone,
                                onValueChange = {},
                                readOnly = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = timezoneExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                ),
                                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = timezoneExpanded,
                                onDismissRequest = { timezoneExpanded = false },
                            ) {
                                timeZones.forEach { zone ->
                                    DropdownMenuItem(
                                        text = { Text(zone, fontFamily = FontFamily.Monospace) },
                                        onClick = {
                                            vm.edit { it.copy(timezone = zone) }
                                            timezoneExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                        errors["timezone"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                    Text(
                        stringResource(R.string.publish_schedule_validation_hint, ui.meta?.maxFutureDays ?: 365),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    errors["start_at"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    errors["end_at"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }

            AnimatedVisibility(visible = !draft.hasDates) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.publish_listing_expiration), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.publish_expiration_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        expiryChoices.take(6).chunked(3).forEach { rowItems ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { days ->
                                    ExpiryOption(
                                        label = pluralStringResource(R.plurals.days, days, days),
                                        selected = selectedExpiry == days,
                                        onClick = { vm.edit { it.copy(expiryDays = days) } },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        expiryChoices.drop(6).forEach { days ->
                            ExpiryOption(
                                label = pluralStringResource(R.plurals.days, days, days),
                                selected = selectedExpiry == days,
                                onClick = { vm.edit { it.copy(expiryDays = days) } },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    errors["expiry_days"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }

            if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ScheduleModeButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ScheduleDateTimeCard(
    title: String,
    date: LocalDate,
    time: LocalTime,
    years: List<String>,
    summary: String,
    onDateChange: (LocalDate) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ScheduleWheel(
                    label = stringResource(R.string.publish_day),
                    values = (1..YearMonth.from(date).lengthOfMonth()).map { it.toString().padStart(2, '0') },
                    selected = date.dayOfMonth.toString().padStart(2, '0'),
                    modifier = Modifier.weight(1f),
                    onSelect = { day -> onDateChange(safeDate(date.year, date.monthValue, day.toInt())) },
                )
                ScheduleWheel(
                    label = stringResource(R.string.publish_month),
                    values = scheduleMonths,
                    selected = scheduleMonths[date.monthValue - 1],
                    modifier = Modifier.weight(1f),
                    onSelect = { month -> onDateChange(safeDate(date.year, scheduleMonths.indexOf(month) + 1, date.dayOfMonth)) },
                )
                ScheduleWheel(
                    label = stringResource(R.string.publish_year),
                    values = years,
                    selected = date.year.toString(),
                    modifier = Modifier.weight(1f),
                    onSelect = { year -> onDateChange(safeDate(year.toInt(), date.monthValue, date.dayOfMonth)) },
                )
                ScheduleWheel(
                    label = stringResource(R.string.publish_hour),
                    values = scheduleHours,
                    selected = time.hour.toString().padStart(2, '0'),
                    modifier = Modifier.weight(1f),
                    onSelect = { hour -> onTimeChange(time.withHour(hour.toInt())) },
                )
                ScheduleWheel(
                    label = stringResource(R.string.publish_minute),
                    values = scheduleMinutes,
                    selected = (time.minute / 5 * 5).toString().padStart(2, '0'),
                    modifier = Modifier.weight(1f),
                    onSelect = { minute -> onTimeChange(time.withMinute(minute.toInt())) },
                )
            }
        }
    }
}

@Composable
private fun ScheduleWheel(
    label: String,
    values: List<String>,
    selected: String,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
) {
    val selectedIndex = values.indexOf(selected).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0))
    LaunchedEffect(selectedIndex) { listState.animateScrollToItem((selectedIndex - 1).coerceAtLeast(0)) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(112.dp),
        ) {
            LazyColumn(state = listState) {
                items(values) { item ->
                    val active = item == selected
                    Box(
                        Modifier.fillMaxWidth().height(36.dp)
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { onSelect(item) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            item,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
private fun ExpiryOption(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else Hairline,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun safeDate(year: Int, month: Int, day: Int): LocalDate {
    val safeMonth = month.coerceIn(1, 12)
    val maxDay = YearMonth.of(year, safeMonth).lengthOfMonth()
    return LocalDate.of(year, safeMonth, day.coerceIn(1, maxDay))
}
