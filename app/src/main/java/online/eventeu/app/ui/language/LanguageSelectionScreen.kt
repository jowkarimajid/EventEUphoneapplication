package online.eventeu.app.ui.language

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.i18n.LayoutDir
import online.eventeu.app.i18n.SUPPORTED_LANGUAGES
import online.eventeu.app.i18n.SYSTEM_DEFAULT_LANGUAGE

/** Account language editor. Uses the same canonical 59-language catalogue as onboarding. */
@Composable
fun LanguageSelectionScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appLocales = AppCompatDelegate.getApplicationLocales()
    val currentTag = appLocales.toLanguageTags()
    val initialOption = remember(currentTag) {
        if (appLocales.isEmpty || currentTag.isBlank()) SYSTEM_DEFAULT_LANGUAGE
        else SUPPORTED_LANGUAGES.firstOrNull {
            it.localeTag.equals(currentTag, ignoreCase = true) ||
                it.localeTag.substringBefore('-').equals(currentTag.substringBefore('-'), ignoreCase = true)
        } ?: SYSTEM_DEFAULT_LANGUAGE
    }
    var selectedLanguage by remember(initialOption) { mutableStateOf(initialOption) }
    var searchQuery by remember { mutableStateOf("") }
    var previewRtl by remember(initialOption) {
        mutableStateOf(
            if (initialOption == SYSTEM_DEFAULT_LANGUAGE) {
                java.util.Locale.getDefault().language in setOf("ar", "fa", "he", "ur", "ps", "ku")
            } else initialOption.dir == LayoutDir.RTL
        )
    }
    val adsAllowed = rememberAdsAllowed()
    val filteredLanguages = remember(searchQuery) {
        val query = searchQuery.trim()
        if (query.isBlank()) SUPPORTED_LANGUAGES
        else SUPPORTED_LANGUAGES.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.native.contains(query, ignoreCase = true) ||
                it.localeTag.contains(query, ignoreCase = true)
        }
    }
    val showSystemDefault = searchQuery.isBlank() ||
        SYSTEM_DEFAULT_LANGUAGE.name.contains(searchQuery.trim(), ignoreCase = true) ||
        SYSTEM_DEFAULT_LANGUAGE.native.contains(searchQuery.trim(), ignoreCase = true)

    CompositionLocalProvider(
        LocalLayoutDirection provides if (previewRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBackIos, contentDescription = "Back to Account")
                            }
                            Text(
                                "Language (${SUPPORTED_LANGUAGES.size})",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                        OutlinedButton(
                            onClick = { previewRtl = !previewRtl },
                            shape = CircleShape,
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text("Toggle RTL/LTR", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            },
            bottomBar = {
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onBack,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("Cancel", style = MaterialTheme.typography.labelLarge) }
                        Button(
                            onClick = {
                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags(selectedLanguage.localeTag),
                                )
                                onBack()
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text("Save", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (adsAllowed && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank()) {
                        BannerAd(Modifier.fillMaxWidth())
                    }
                }
            },
        ) { innerPadding ->
            Column(
                Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Search language", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        placeholder = { Text("Search ${SUPPORTED_LANGUAGES.size} languages…") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Search languages", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Sorted alphabetically (A–Z)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${filteredLanguages.size} languages", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        if (showSystemDefault) {
                            item(key = "system_default") {
                                LanguageRow(
                                    title = SYSTEM_DEFAULT_LANGUAGE.name,
                                    subtitle = SYSTEM_DEFAULT_LANGUAGE.native,
                                    selected = selectedLanguage == SYSTEM_DEFAULT_LANGUAGE,
                                    onClick = {
                                        selectedLanguage = SYSTEM_DEFAULT_LANGUAGE
                                        previewRtl = java.util.Locale.getDefault().language in setOf("ar", "fa", "he", "ur", "ps", "ku")
                                    },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                        items(filteredLanguages, key = { it.localeTag }) { language ->
                            LanguageRow(
                                title = language.name,
                                subtitle = "${language.native} · ${language.dir.name}",
                                selected = selectedLanguage == language,
                                onClick = {
                                    selectedLanguage = language
                                    previewRtl = language.dir == LayoutDir.RTL
                                },
                                rtlFont = language.useRtlFont,
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        if (filteredLanguages.isEmpty() && !showSystemDefault) {
                            item(key = "no_results") {
                                Text(
                                    "No matching languages",
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    rtlFont: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = if (rtlFont) online.eventeu.app.ui.theme.Vazirmatn else MaterialTheme.typography.labelSmall.fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(Icons.Default.CheckCircle, contentDescription = "Selected language", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
}
