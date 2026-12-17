package online.eventeu.app.ui.account

import android.text.format.DateUtils
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.AdPolicy
import online.eventeu.app.ads.findActivity
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.data.SignInCancelled
import online.eventeu.app.data.api.ProfileInputDto
import online.eventeu.app.data.api.PrivateProfileInputDto
import online.eventeu.app.data.resultOf
import online.eventeu.app.data.sync.SyncWorker
import online.eventeu.app.i18n.Languages
import online.eventeu.app.ui.detail.openUrl
import online.eventeu.app.ui.discover.ScopePickerDialog
import online.eventeu.app.ui.publish.DraftValidator
import online.eventeu.app.ui.publish.Dropdown
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode
import online.eventeu.app.ui.components.LuxuryEyebrow
import online.eventeu.app.ui.components.LuxuryPanel
import online.eventeu.app.ui.components.LuxurySectionHeading

/** Shown wherever sign-in is required (publishing, own listings, Event Update Reports). */
@Composable
fun SignInPrompt(reason: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val c = (ctx.applicationContext as EventEuApp).container
    val activity = ctx.findActivity()
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val failed = stringResource(R.string.sign_in_failed)
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.material3.Icon(Icons.Outlined.AccountCircle, null, tint = MaterialTheme.colorScheme.primary)
        Text(reason, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 12.dp))
        Text(stringResource(R.string.sign_in_privacy_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(
            enabled = !busy && activity != null,
            modifier = Modifier.padding(top = 16.dp),
            onClick = {
                val signInActivity = activity ?: return@Button
                busy = true
                error = null
                scope.launch {
                    try {
                        c.auth.signIn(signInActivity).onFailure {
                            if (it !is SignInCancelled) error = failed + "\n" + (it.message ?: "")
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = failed + "\n" + (e.message ?: "")
                    } finally {
                        busy = false
                    }
                }
            },
        ) { Text(stringResource(R.string.sign_in_with_google)) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
    }
}


@Composable
fun AccountScreen() {
    val ctx = LocalContext.current
    val activity = ctx.findActivity()
    val c = (ctx.applicationContext as EventEuApp).container
    val session by c.auth.session.collectAsStateWithLifecycle()
    val settings by c.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val privacyRequired by c.adsConsent.privacyOptionsRequired.collectAsStateWithLifecycle()
    val canRequestAds by c.adsConsent.canShowAds.collectAsStateWithLifecycle()
    var watching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var pickScope by remember { mutableStateOf(false) }
    var languagePickerOpen by remember { mutableStateOf(false) }
    var languageSearch by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var pendingDeleteAcknowledged by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var websiteUrl by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phoneE164 by remember { mutableStateOf("") }
    var phoneVerified by remember { mutableStateOf(false) }
    var privateProfileLoading by remember { mutableStateOf(false) }
    var privateProfileError by remember { mutableStateOf<String?>(null) }
    var savingPrivateProfile by remember { mutableStateOf(false) }
    var profileExists by remember { mutableStateOf(false) }
    var profileLoading by remember { mutableStateOf(false) }
    var profileLoadError by remember { mutableStateOf<String?>(null) }
    var savingProfile by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val saved = stringResource(R.string.profile_saved)
    val privateSaved = stringResource(R.string.private_profile_saved)
    val generic = stringResource(R.string.error_generic)
    val unavailable = stringResource(R.string.ad_unavailable)

    suspend fun loadPrivateProfile() {
        privateProfileLoading = true
        privateProfileError = null
        try {
            resultOf { c.auth.privateProfile() }.fold(
                onSuccess = { profile ->
                    firstName = profile.firstName
                    lastName = profile.lastName
                    phoneE164 = profile.phoneE164
                    phoneVerified = profile.phoneVerified
                },
                onFailure = { privateProfileError = it.message ?: generic },
            )
        } finally {
            privateProfileLoading = false
        }
    }

    suspend fun loadProfile(fallbackDisplayName: String) {
        profileLoading = true
        profileLoadError = null
        try {
            resultOf { c.auth.profile() }.fold(
                onSuccess = { profile ->
                    profileExists = profile != null
                    // A legacy account may not yet have a publisher profile. Start with the
                    // verified Google name so the user can complete it without retyping.
                    displayName = profile?.displayName.orEmpty().ifBlank { fallbackDisplayName }
                    bio = profile?.bio.orEmpty()
                    websiteUrl = profile?.websiteUrl.orEmpty()
                },
                onFailure = { error ->
                    profileLoadError = error.message ?: generic
                    displayName = fallbackDisplayName
                },
            )
        } finally {
            profileLoading = false
        }
    }

    LaunchedEffect(session?.userId) {
        val current = session
        if (current == null) {
            profileExists = false
            profileLoadError = null
            displayName = ""
            bio = ""
            websiteUrl = ""
            firstName = ""
            lastName = ""
            phoneE164 = ""
            phoneVerified = false
            privateProfileError = null
        } else {
            loadProfile(current.displayName)
            loadPrivateProfile()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        LuxurySectionHeading(
            title = stringResource(R.string.nav_account),
            eyebrow = "EVENTEU  /  ACCOUNT",
            supporting = stringResource(R.string.account_settings_supporting),
        )
        val s = session
        if (s == null) {
            LuxuryPanel {
                SignInPrompt(stringResource(R.string.sign_in_benefits), Modifier.fillMaxWidth())
            }
        } else {
            LuxuryPanel {
            Text(stringResource(R.string.signed_in_as, s.email), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.public_profile), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.public_profile_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (profileLoading) {
                Text(stringResource(R.string.profile_loading), style = MaterialTheme.typography.bodySmall)
            }
            profileLoadError?.let {
                Text(stringResource(R.string.profile_load_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(enabled = !profileLoading, onClick = {
                    scope.launch { loadProfile(s.displayName) }
                }) { Text(stringResource(R.string.profile_retry)) }
            }
            val profileNeedsCompletion = !profileExists || displayName.trim().length < 2 || displayName == "EventEU Publisher"
            if (profileNeedsCompletion) {
                Text(stringResource(R.string.profile_complete_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            val nameInvalid = displayName.trim().length !in 2..80
            OutlinedTextField(
                displayName, { displayName = it.take(80) }, label = { Text(stringResource(R.string.display_name)) },
                isError = nameInvalid, supportingText = if (nameInvalid) { { Text(stringResource(R.string.error_display_name)) } } else null,
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(bio, { bio = it.take(1000) }, label = { Text(stringResource(R.string.bio)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
            val urlInvalid = websiteUrl.isNotBlank() && !DraftValidator.isWebUrl(websiteUrl.trim())
            OutlinedTextField(
                websiteUrl, { websiteUrl = it.take(500) }, label = { Text(stringResource(R.string.field_website)) },
                isError = urlInvalid, supportingText = if (urlInvalid) { { Text(stringResource(R.string.error_url)) } } else null,
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Button(enabled = !urlInvalid && !nameInvalid && !savingProfile && !profileLoading && profileLoadError == null, onClick = {
                scope.launch {
                    savingProfile = true
                    try {
                        message = resultOf { c.auth.updateProfile(ProfileInputDto(displayName.trim(), bio.trim(), websiteUrl.trim())) }
                            .fold(
                                { profileExists = true; saved },
                                { it.message ?: generic },
                            )
                    } finally {
                        savingProfile = false
                    }
                }
            }) { Text(stringResource(R.string.save)) }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            LuxuryPanel {
                Text(stringResource(R.string.account_private_contact), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.account_private_contact_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (privateProfileLoading) {
                    Text(stringResource(R.string.profile_loading), style = MaterialTheme.typography.bodySmall)
                }
                privateProfileError?.let {
                    Text(stringResource(R.string.profile_load_failed) + ": " + it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(enabled = !privateProfileLoading, onClick = {
                        scope.launch { loadPrivateProfile() }
                    }) { Text(stringResource(R.string.profile_retry)) }
                }
                OutlinedTextField(
                    firstName,
                    { firstName = it.take(80) },
                    label = { Text(stringResource(R.string.field_first_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    lastName,
                    { lastName = it.take(80) },
                    label = { Text(stringResource(R.string.field_last_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    phoneE164,
                    { phoneE164 = it.filter { ch -> ch.isDigit() || ch == '+' }.take(16) },
                    label = { Text(stringResource(R.string.field_phone_e164)) },
                    supportingText = { Text(stringResource(R.string.field_phone_e164_hint)) },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(if (phoneVerified) R.string.phone_verified else R.string.phone_not_verified),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (phoneVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    enabled = !savingPrivateProfile && !privateProfileLoading && privateProfileError == null,
                    onClick = {
                        scope.launch {
                            savingPrivateProfile = true
                            try {
                                message = resultOf {
                                    c.auth.updatePrivateProfile(PrivateProfileInputDto(firstName.trim(), lastName.trim(), phoneE164.trim()))
                                }.fold(
                                    { profile ->
                                        firstName = profile.firstName
                                        lastName = profile.lastName
                                        phoneE164 = profile.phoneE164
                                        phoneVerified = profile.phoneVerified
                                        stringResource(R.string.private_profile_saved)
                                    },
                                    { it.message ?: generic },
                                )
                            } finally {
                                savingPrivateProfile = false
                            }
                        }
                    },
                ) { Text(stringResource(R.string.save)) }
            }
        }

        HorizontalDivider()
        Text(stringResource(R.string.offline_area), style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(listOfNotNull(settings?.cityName, settings?.countryName).joinToString(", ").ifEmpty { "—" }, Modifier.weight(1f))
            TextButton(onClick = { pickScope = true }) { Text(stringResource(R.string.change)) }
        }
        OutlinedButton(onClick = { SyncWorker.syncNow(ctx) }) { Text(stringResource(R.string.sync_now)) }

        HorizontalDivider()
        LuxuryPanel {
            Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
            val activeLocales = AppCompatDelegate.getApplicationLocales()
            val activeTag = activeLocales.toLanguageTags().substringBefore('-')
            val current = Languages.normalize(activeTag)
            val selectedLanguage = Languages.UI.firstOrNull { it == current } ?: ""
            OutlinedButton(onClick = { languageSearch = ""; languagePickerOpen = true }) {
                Text(if (selectedLanguage.isBlank()) stringResource(R.string.language_system) else Languages.nativeName(selectedLanguage))
            }
        }
        if (languagePickerOpen) {
            val systemLanguage = stringResource(R.string.language_system)
            val filteredLanguages = Languages.UI.filter { tag ->
                val label = if (tag.isBlank()) systemLanguage else Languages.nativeName(tag)
                languageSearch.isBlank() || label.contains(languageSearch, ignoreCase = true) ||
                    tag.contains(languageSearch, ignoreCase = true)
            }
            AlertDialog(
                onDismissRequest = { languagePickerOpen = false },
                title = { Text(stringResource(R.string.language)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            languageSearch,
                            { languageSearch = it },
                            label = { Text(stringResource(R.string.language_search)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        LazyColumn(Modifier.heightIn(max = 420.dp)) {
                            items(filteredLanguages, key = { it.ifBlank { "system" } }) { tag ->
                                TextButton(
                                    onClick = {
                                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                                        languagePickerOpen = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        if (tag.isBlank()) stringResource(R.string.language_system) else Languages.nativeName(tag),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { languagePickerOpen = false }) { Text(stringResource(R.string.cancel)) } },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.auto_translate))
                Text(stringResource(R.string.auto_translate_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = settings?.autoTranslate ?: true, onCheckedChange = { v -> scope.launch { c.settings.setAutoTranslate(v) } })
        }

        HorizontalDivider()
        AppearanceSection(
            colorTheme = ColorTheme.fromId(settings?.colorTheme),
            darkMode = DarkMode.fromId(settings?.darkMode),
            onColorTheme = { t -> scope.launch { c.settings.setColorTheme(t.id) } },
            onDarkMode = { m -> scope.launch { c.settings.setDarkMode(m.id) } },
        )
        HorizontalDivider()
        if (canRequestAds && activity != null) {
            AdFreeSection(
                adFreeUntil = settings?.adFreeUntil ?: 0L,
                watching = watching,
                onWatch = {
                    watching = true
                    c.rewardedAds.loadAndShow(
                        activity,
                        onReward = {
                            scope.launch {
                                val now = System.currentTimeMillis()
                                c.settings.setAdFreeUntil(AdPolicy.extendAdFree(settings?.adFreeUntil ?: 0L, now))
                            }
                        },
                        onUnavailable = { message = unavailable },
                        onFinished = { watching = false },
                    )
                },
            )
        }
        if (privacyRequired && activity != null) {
            OutlinedButton(onClick = { c.adsConsent.showPrivacyOptions(activity) }) { Text(stringResource(R.string.privacy_settings)) }
        }

        HorizontalDivider()
        TextButton(onClick = { openUrl(ctx, BuildConfig.API_BASE_URL.trimEnd('/') + "/privacy") }) { Text(stringResource(R.string.privacy_policy)) }
        TextButton(onClick = { openUrl(ctx, BuildConfig.API_BASE_URL.trimEnd('/') + "/terms") }) { Text(stringResource(R.string.terms)) }
        if (session != null) {
            OutlinedButton(onClick = { scope.launch { c.auth.signOut(ctx) } }) { Text(stringResource(R.string.sign_out)) }
            TextButton(onClick = { pendingDeleteAcknowledged = false; confirmDelete = true }) { Text(stringResource(R.string.delete_account), color = MaterialTheme.colorScheme.error) }
        }
        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    if (pickScope) {
        ScopePickerDialog(onDismiss = { pickScope = false }) { country, city ->
            pickScope = false
            scope.launch { c.changeScope(country, city) }
        }
    }
    if (confirmDelete) {
        var typed by remember { mutableStateOf("") }
        val word = stringResource(R.string.delete_confirm_word)
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_account)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.delete_account_text))
                    Text(stringResource(R.string.account_delete_consequences), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pendingDeleteAcknowledged, onCheckedChange = { pendingDeleteAcknowledged = it })
                        Text(stringResource(R.string.delete_account_acknowledge), style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(typed, { typed = it }, label = { Text(stringResource(R.string.delete_account_type, word)) }, singleLine = true)
                }
                // The acknowledgement is intentionally part of the confirmation gate.
            },
            confirmButton = {
                TextButton(enabled = pendingDeleteAcknowledged && typed.trim().equals(word, ignoreCase = true), onClick = {
                    confirmDelete = false
                    pendingDeleteAcknowledged = false
                    scope.launch { message = resultOf { c.auth.deleteAccount(ctx) }.exceptionOrNull()?.message }
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Rewarded video: watching one hides all ads for 24 hours (spec §3.2, ads stay optional). */
@Composable
private fun AdFreeSection(adFreeUntil: Long, watching: Boolean, onWatch: () -> Unit) {
    HorizontalDivider()
    Text(stringResource(R.string.ad_free_title), style = MaterialTheme.typography.titleMedium)
    val now = System.currentTimeMillis()
    if (AdPolicy.isAdFree(adFreeUntil, now)) {
        val until = DateUtils.formatDateTime(LocalContext.current, adFreeUntil, DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
        Text(stringResource(R.string.ad_free_active, until), style = MaterialTheme.typography.bodyMedium)
    } else {
        Text(stringResource(R.string.ad_free_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    OutlinedButton(enabled = !watching, onClick = onWatch) { Text(stringResource(R.string.ad_free_button)) }
}
