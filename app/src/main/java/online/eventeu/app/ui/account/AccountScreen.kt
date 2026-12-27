package online.eventeu.app.ui.account

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import online.eventeu.app.ui.apple.AlertDialog
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.Switch
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.ads.findActivity
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.data.api.ProfileInputDto
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.withCode
import online.eventeu.app.data.resultOf
import online.eventeu.app.data.sync.SyncWorker
import online.eventeu.app.i18n.Languages
import online.eventeu.app.ui.components.EditorialPageHeader
import online.eventeu.app.ui.components.EditorialPanel
import online.eventeu.app.ui.components.EditorialSectionHeader
import online.eventeu.app.ui.detail.openUrl
import online.eventeu.app.ui.publish.DraftValidator
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode

/** Shown wherever sign-in is required (publishing, own listings, Event Update Reports). */
@Composable
fun SignInPrompt(reason: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val c = (ctx.applicationContext as EventEuApp).container
    val activity = ctx.findActivity()
    val signIn by c.signIn.state.collectAsStateWithLifecycle()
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
                    enabled = !signIn.busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        c.startSignIn(activity)
                    },
                ) { Text(stringResource(R.string.sign_in_with_google)) }
                signIn.error?.let {
                    Text(signInErrorText(ctx, it, signIn.code), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}


@Composable
fun AccountScreen(
    onOpenGeographicScope: () -> Unit = {},
    onOpenLanguage: () -> Unit = {},
    onOpenDeleteAccount: () -> Unit = {},
    onOpenOfflineErrors: () -> Unit = {},
    onOpenFutureAddress: () -> Unit = {},
    onOpenLogCenter: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val activity = ctx.findActivity()
    val c = (ctx.applicationContext as EventEuApp).container
    val session by c.auth.session.collectAsStateWithLifecycle()
    val settings by c.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val privacyRequired by c.adsConsent.privacyOptionsRequired.collectAsStateWithLifecycle()
    val adsAllowed = rememberAdsAllowed()
    val scope = rememberCoroutineScope()
    var previewProfile by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var websiteUrl by remember { mutableStateOf("") }
    var profileExists by remember { mutableStateOf(false) }
    var profileLoading by remember { mutableStateOf(false) }
    var profileLoadError by remember { mutableStateOf<String?>(null) }
    var savingProfile by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val signIn by c.signIn.state.collectAsStateWithLifecycle()
    val saved = stringResource(R.string.profile_saved)
    val generic = stringResource(R.string.error_generic)
    val invalidProfileName = stringResource(R.string.error_display_name)
    val invalidProfileUrl = stringResource(R.string.error_url)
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
                    profileLoadError = (error.message ?: generic).withCode(c.errors.record(ErrorCode.PROFILE, error))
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

    val appearance: @Composable () -> Unit = {
        AppearanceSection(
            colorTheme = ColorTheme.fromId(settings?.colorTheme),
            darkMode = DarkMode.fromId(settings?.darkMode),
            onColorTheme = { scope.launch { c.settings.setColorTheme(it.id) } },
            onDarkMode = { scope.launch { c.settings.setDarkMode(it.id) } },
        )
    }

    val logCenter: @Composable () -> Unit = {
        val errors by c.errors.entries.collectAsStateWithLifecycle()
        LogCenterSection(errorsToday = errors.count { it.isToday() && it.code != ErrorCode.AD_NONE.id }, onOpen = onOpenLogCenter)
    }

    val stars: @Composable () -> Unit = { if (adsAllowed) AdStarsSection(stars = settings?.adStars ?: 0) }

    if (session == null) {
        AccountSignedOutScreen(
            appearanceContent = {
                logCenter()
                appearance()
                stars()
            },
            onOpenLanguage = onOpenLanguage,
            adsAllowed = adsAllowed && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank(),
            signInBusy = signIn.busy,
            signInError = signIn.error?.let { signInErrorText(ctx, it, signIn.code) },
            onContinueWithGoogle = { c.startSignIn(activity) },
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
            autoTranslate = settings?.autoTranslate ?: true,
            profileLoading = profileLoading,
            profileLoadError = profileLoadError,
            onRetryProfile = { scope.launch { loadProfile(signedIn.displayName) } },
            savingProfile = savingProfile,
            message = message,
            adsAllowed = adsAllowed && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank(),
            appearanceContent = {
                logCenter()
                appearance()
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
                                { (it.message ?: generic).withCode(c.errors.record(ErrorCode.PROFILE_NOT_SAVED, it)) },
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
            onOpenGeographicScope = onOpenGeographicScope,
            onSyncOfflineData = { SyncWorker.syncNow(ctx) },
            onOpenLanguage = onOpenLanguage,
            onAutoTranslateChange = { value -> scope.launch { c.settings.setAutoTranslate(value) } },
            onOpenPrivacyPolicy = { openUrl(ctx, BuildConfig.API_BASE_URL.trimEnd('/') + "/privacy") },
            onOpenTerms = { openUrl(ctx, BuildConfig.API_BASE_URL.trimEnd('/') + "/terms") },
            onOpenFutureAddress = onOpenFutureAddress,
            onOpenOfflineErrors = onOpenOfflineErrors,
            onDeleteAccount = onOpenDeleteAccount,
            extraAccountContent = {
                stars()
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


}
