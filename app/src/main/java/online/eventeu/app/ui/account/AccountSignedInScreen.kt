package online.eventeu.app.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import online.eventeu.app.ui.LocalTabBarInset
import online.eventeu.app.ui.apple.AlertDialog
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Checkbox
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.Switch
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.BannerAd

@Composable
fun AccountSignedInScreen(
    email: String,
    displayName: String,
    bio: String,
    websiteUrl: String,
    geographicScopeLabel: String,
    languageLabel: String,
    themeLabel: String,
    autoTranslate: Boolean,
    profileLoading: Boolean,
    profileLoadError: String?,
    onRetryProfile: () -> Unit,
    savingProfile: Boolean,
    message: String?,
    adsAllowed: Boolean,
    appearanceExpanded: Boolean,
    appearanceContent: @Composable () -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onWebsiteChange: (String) -> Unit,
    onSaveProfile: () -> Unit,
    onPreviewProfile: () -> Unit,
    onSignOut: () -> Unit,
    onOpenGeographicScope: () -> Unit,
    onSyncOfflineData: () -> Unit,
    onOpenLanguage: () -> Unit,
    onAutoTranslateChange: (Boolean) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenFutureAddress: () -> Unit,
    onOpenOfflineErrors: () -> Unit,
    onDeleteAccount: () -> Unit,
    extraAccountContent: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Sticky account header: the content below scrolls independently.
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Account",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(onClick = onSignOut) { Text("Sign out") }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalTabBarInset.current),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            AccountSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Signed in via Google (Private)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            email,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Icon(
                        Icons.Default.VerifiedUser,
                        contentDescription = "Verified account",
                        tint = Color(0xFF55967A),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            AccountSectionCard {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Public Publisher Profile",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TextButton(onClick = onPreviewProfile) { Text("Preview") }
                    }
                    if (profileLoading) {
                        Text("Loading profile…", style = MaterialTheme.typography.bodySmall)
                    }
                    profileLoadError?.let {
                        Text(
                            "Profile could not be loaded: $it",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(onClick = onRetryProfile, enabled = !profileLoading) { Text("Retry") }
                    }
                    AccountProfileField(
                        "Display name",
                        displayName,
                        onDisplayNameChange,
                        singleLine = true,
                        keyboardType = KeyboardType.Text,
                    )
                    AccountProfileField(
                        "Bio (optional)",
                        bio,
                        onBioChange,
                        singleLine = false,
                        minLines = 2,
                    )
                    AccountProfileField(
                        "Public website (optional)",
                        websiteUrl,
                        onWebsiteChange,
                        singleLine = true,
                        keyboardType = KeyboardType.Uri,
                    )
                    Text(
                        "Country and city are managed through the canonical Geographic scope picker below. Phone and structured address fields are not supported by the current public-profile API; see the proposal link below. No local-only fields are presented as if they were saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onSaveProfile,
                        enabled = !savingProfile && !profileLoading && profileLoadError == null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (savingProfile) "Saving…" else "Save profile")
                    }
                    message?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (it.contains("saved", ignoreCase = true)) Color(0xFF55967A) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Discovery & Preferences",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                AccountSectionCard {
                    Column {
                        AccountPreferenceRow("Geographic scope", geographicScopeLabel, onOpenGeographicScope)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        AccountPreferenceAction("Synchronize offline data", Icons.Default.Sync, onSyncOfflineData)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        AccountPreferenceRow("Language", languageLabel, onOpenLanguage)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onAutoTranslateChange(!autoTranslate) }.padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(top = 8.dp, bottom = 8.dp, end = 12.dp)) {
                                Text("Automatic translation", style = MaterialTheme.typography.bodyLarge)
                                Text("Translate event descriptions into your selected app language.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = autoTranslate, onCheckedChange = onAutoTranslateChange)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        AccountPreferenceRow("Appearance & Colour Theme", themeLabel, onOpenAppearance, trailingPrimary = true)
                        if (appearanceExpanded) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(Modifier.fillMaxWidth().padding(16.dp)) { appearanceContent() }
                        }
                    }
                }
            }

            AccountSectionCard {
                Column {
                    AccountLegalRow("Privacy Policy", Icons.AutoMirrored.Filled.OpenInNew, onOpenPrivacyPolicy)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AccountLegalRow("Terms of Service", Icons.AutoMirrored.Filled.OpenInNew, onOpenTerms)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AccountLegalRow("Future Address & Contact Proposal (PR #20)", Icons.Default.ChevronRight, onOpenFutureAddress, primary = true)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AccountLegalRow("Offline & Error States Gallery", Icons.Default.ChevronRight, onOpenOfflineErrors, primary = true)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AccountLegalRow("Delete account", Icons.Default.DeleteForever, onDeleteAccount, danger = true)
                }
            }

            extraAccountContent()

            Text(
                "EventEU Android · Version ${BuildConfig.VERSION_NAME}",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (adsAllowed && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank()) {
                BannerAd(Modifier.fillMaxWidth().padding(vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun AccountSectionCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

@Composable
private fun AccountProfileField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AccountPreferenceRow(
    label: String,
    trailing: String,
    onClick: () -> Unit,
    trailingPrimary: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            trailing,
            style = MaterialTheme.typography.labelMedium,
            color = if (trailingPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AccountPreferenceAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun AccountLegalRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    primary: Boolean = false,
    danger: Boolean = false,
) {
    val tint = when {
        danger -> MaterialTheme.colorScheme.error
        primary -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (danger) FontWeight.SemiBold else FontWeight.Normal,
            color = tint,
            modifier = Modifier.weight(1f),
        )
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun OfflineErrorStatesDialog(onDismiss: () -> Unit) {
    val examples = listOf(
        "Offline banner" to "Showing cached listings for the selected geographic scope.",
        "No internet connection" to "Browsing cached content remains available; retry when online.",
        "Sync in progress" to "Offline data is currently being synchronized.",
        "Sync failure" to "The server could not be reached. Retry synchronization later.",
        "Expired listing" to "Expired listings are excluded from active discovery.",
        "Translation unavailable" to "The original event description remains visible.",
        "Image upload failure" to "The upload did not complete; the user can retry.",
        "Map unavailable" to "Map tiles need an active connection; list discovery remains available.",
        "Location permission denied" to "Location is optional; manual country and city selection still works.",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Offline & Error States Gallery") },
        text = {
            Column(
                Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                examples.forEach { (title, description) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
