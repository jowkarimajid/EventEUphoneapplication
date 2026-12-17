package online.eventeu.app.ui.account

import android.text.format.DateUtils
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.AdPolicy
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.ads.findActivity
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.data.SignInCancelled
import online.eventeu.app.data.api.ProfileInputDto
import online.eventeu.app.data.resultOf
import online.eventeu.app.data.sync.SyncWorker
import online.eventeu.app.i18n.Languages
import online.eventeu.app.i18n.ALL_LANGUAGE_OPTIONS
import online.eventeu.app.ui.components.EditorialPageHeader
import online.eventeu.app.ui.components.EditorialPanel
import online.eventeu.app.ui.components.EditorialSectionHeader
import online.eventeu.app.ui.detail.openUrl
import online.eventeu.app.ui.discover.ScopePickerDialog
import online.eventeu.app.ui.publish.DraftValidator
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode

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
    val invalidProfileName = stringResource(R.string.error_display_name)
    val invalidProfileUrl = stringResource(R.string.error_url)
    Column(
        modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EditorialPanel {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                androidx.compose.material3.Icon(
                    Icons.Outlined.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                EditorialPageHeader(
                    title = reason,
                    subtitle = stringResource(R.string.sign_in_privacy_note),
                )
                Button(
                    enabled = !busy && activity != null,
                    modifier = Modifier.fillMaxWidth(),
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
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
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
    val adsAllowed = rememberAdsAllowed()
    var watching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var pickScope by remember { mutableStateOf(false) }
    var languagePickerOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var previewProfile by remember { mutableStateOf(false) }
    var offlineGalleryOpen by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var websiteUrl by remember { mutableStateOf("") }
    var profileExists by remember { mutableStateOf(false) }
    var profileLoading by remember { mutableStateOf(false) }
    var profileLoadError by remember { mutableStateOf<String?>(null) }
    var savingProfile by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var appearanceExpanded by remember { mutableStateOf(false) }
    var signInBusy by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }
    val saved = stringResource(R.string.profile_saved)
    val generic = stringResource(R.string.error_generic)
    val unavailable = stringResource(R.string.ad_unavailable)
    val failed = stringResource(R.string.sign_in_failed)
    val currentLanguage = Languages.normalize(AppCompatDelegate.getApplicationLocales().toLanguageTags())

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
        } else {
            loadProfile(current.displayName)
        }
    }

    if (session == null) {
        AccountSignedOutScreen(
            appearanceExpanded = appearanceExpanded,
            appearanceContent = {
                AppearanceSection(
                    colorTheme = ColorTheme.fromId(settings?.colorTheme),
                    darkMode = DarkMode.fromId(settings?.darkMode),
                    onColorTheme = { theme -> scope.launch { c.settings.setColorTheme(theme.id) } },
                    onDarkMode = { mode -> scope.launch { c.settings.setDarkMode(mode.id) } },
                )
            },
            onOpenAppearance = { appearanceExpanded = !appearanceExpanded },
            onOpenLanguage = { languagePickerOpen = true },
            adsAllowed = adsAllowed && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank(),
            signInBusy = signInBusy,
            signInError = signInError,
            onContinueWithGoogle = {
                val signInActivity = activity
                if (signInActivity != null && !signInBusy) {
                    signInBusy = true
                    signInError = null
                    scope.launch {
                        try {
                            c.auth.signIn(signInActivity).onFailure { error ->
                                if (error !is SignInCancelled) {
                                    signInError = failed + "\n" + (error.message ?: "")
                                }
                            }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            signInError = failed + "\n" + (error.message ?: "")
                        } finally {
                            signInBusy = false
                        }
                    }
                }
            },
        )
    } else {
        val signedIn = session!!
        AccountSignedInScreen(
            email = signedIn.email,
            displayName = displayName,
            bio = bio,
            websiteUrl = websiteUrl,
            geographicScopeLabel = listOfNotNull(settings?.cityName, settings?.countryName).joinToString(", ").ifEmpty { "—" },
            languageLabel = if (currentLanguage.isEmpty()) stringResource(R.string.language_system) else Languages.nativeName(currentLanguage),
            themeLabel = ColorTheme.fromId(settings?.colorTheme).displayName,
            autoTranslate = settings?.autoTranslate ?: true,
            profileLoading = profileLoading,
            profileLoadError = profileLoadError,
            onRetryProfile = { scope.launch { loadProfile(signedIn.displayName) } },
            savingProfile = savingProfile,
            message = message,
            adsAllowed = adsAllowed && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank(),
            appearanceExpanded = appearanceExpanded,
            appearanceContent = {
                AppearanceSection(
                    colorTheme = ColorTheme.fromId(settings?.colorTheme),
                    darkMode = DarkMode.fromId(settings?.darkMode),
                    onColorTheme = { theme -> scope.launch { c.settings.setColorTheme(theme.id) } },
                    onDarkMode = { mode -> scope.launch { c.settings.setDarkMode(mode.id) } },
                )
            },
            onDisplayNameChange = { displayName = it.take(80) },
            onBioChange = { bio = it.take(1000) },
            onWebsiteChange = { websiteUrl = it.take(500) },
            onSaveProfile = {
                val nameValid = displayName.trim().length in 2..80
                val websiteValid = websiteUrl.isBlank() || DraftValidator.isWebUrl(websiteUrl.trim())
                if (nameValid && websiteValid && !savingProfile && !profileLoading && profileLoadError == null) {
                    scope.launch {
                        savingProfile = true
                        try {
                            message = resultOf {
                                c.auth.updateProfile(ProfileInputDto(displayName.trim(), bio.trim(), websiteUrl.trim()))
                            }.fold(
                                { profileExists = true; saved },
                                { it.message ?: generic },
                            )
                        } finally {
                            savingProfile = false
                        }
                    }
                } else {
                    message = if (!nameValid) invalidProfileName else invalidProfileUrl
                }
            },
            onPreviewProfile = { previewProfile = true },
            onSignOut = { scope.launch { c.auth.signOut(ctx) } },
            onOpenGeographicScope = { pickScope = true },
            onSyncOfflineData = { SyncWorker.syncNow(ctx) },
            onOpenLanguage = { languagePickerOpen = true },
            onAutoTranslateChange = { value -> scope.launch { c.settings.setAutoTranslate(value) } },
            onOpenAppearance = { appearanceExpanded = !appearanceExpanded },
            onOpenPrivacyPolicy = { openUrl(ctx, BuildConfig.API_BASE_URL.trimEnd('/') + "/privacy") },
            onOpenTerms = { openUrl(ctx, BuildConfig.API_BASE_URL.trimEnd('/') + "/terms") },
            onOpenFutureAddress = { openUrl(ctx, "https://github.com/jowkarimajid/EventEUbackend/pull/20") },
            onOpenOfflineErrors = { offlineGalleryOpen = true },
            onDeleteAccount = { confirmDelete = true },
            extraAccountContent = {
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
                    OutlinedButton(onClick = { c.adsConsent.showPrivacyOptions(activity) }) {
                        Text(stringResource(R.string.privacy_settings))
                    }
                }
            },
        )
    }

    if (previewProfile) {
        AlertDialog(
            onDismissRequest = { previewProfile = false },
            title = { Text(displayName.ifBlank { stringResource(R.string.public_profile) }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (bio.isNotBlank()) Text(bio)
                    if (websiteUrl.isNotBlank()) Text(websiteUrl, color = MaterialTheme.colorScheme.primary)
                    if (bio.isBlank() && websiteUrl.isBlank()) Text(stringResource(R.string.public_profile_hint))
                }
            },
            confirmButton = { TextButton(onClick = { previewProfile = false }) { Text("Close") } },
        )
    }
    if (offlineGalleryOpen) {
        OfflineErrorStatesDialog(onDismiss = { offlineGalleryOpen = false })
    }

    if (pickScope) {
        ScopePickerDialog(
            onDismiss = { pickScope = false },
            onPicked = { country, city ->
                pickScope = false
                scope.launch { c.changeScope(country, city) }
            },
            onCustomCity = { country, _ ->
                pickScope = false
                scope.launch { c.changeScope(country, null) }
            },
        )
    }
    if (languagePickerOpen) {
        LanguagePickerDialog(
            selected = currentLanguage,
            onDismiss = { languagePickerOpen = false },
            onSelect = { tag ->
                languagePickerOpen = false
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
            },
        )
    }
    if (confirmDelete) {
        var typed by remember { mutableStateOf("") }
        val word = stringResource(R.string.delete_confirm_word)
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { EditorialPageHeader(title = stringResource(R.string.delete_account), subtitle = stringResource(R.string.delete_account_text)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(typed, { typed = it }, label = { Text(stringResource(R.string.delete_account_type, word)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = typed.trim().equals(word, ignoreCase = true), onClick = {
                    confirmDelete = false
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


@Composable
private fun LanguagePickerDialog(
    selected: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val entries = remember(query) {
        val q = query.trim()
        ALL_LANGUAGE_OPTIONS.filter { option ->
            q.isBlank() ||
                option.name.contains(q, ignoreCase = true) ||
                option.native.contains(q, ignoreCase = true) ||
                option.localeTag.contains(q, ignoreCase = true)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            EditorialPageHeader(
                title = stringResource(R.string.language),
                eyebrow = stringResource(R.string.language_picker_eyebrow),
                subtitle = stringResource(R.string.language_picker_subtitle),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.filter_list)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(entries, key = { it.localeTag.ifBlank { "system-default" } }) { option ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = { onSelect(option.localeTag) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(
                                        if (option.localeTag.isBlank()) stringResource(R.string.language_system)
                                        else option.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    if (option.localeTag.isNotBlank()) {
                                        Text(
                                            "${option.native} · ${option.dir.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (option.localeTag.equals(selected, ignoreCase = true)) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
