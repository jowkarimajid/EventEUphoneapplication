package online.eventeu.app.ui.account

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.i18n.LayoutDir
import online.eventeu.app.i18n.LanguageOption
import online.eventeu.app.i18n.SUPPORTED_LANGUAGES
import online.eventeu.app.i18n.SYSTEM_DEFAULT_LANGUAGE

@Composable
fun LanguageSelectionScreen(onBack: () -> Unit) {
    val adsAllowed = rememberAdsAllowed() && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank()
    val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val current = remember(currentTag) {
        SUPPORTED_LANGUAGES.firstOrNull { it.localeTag.equals(currentTag, ignoreCase = true) } ?: SYSTEM_DEFAULT_LANGUAGE
    }
    var selected by remember { mutableStateOf(current) }
    var query by remember { mutableStateOf("") }
    var previewRtl by remember { mutableStateOf(current.dir == LayoutDir.RTL) }
    val filtered = remember(query) {
        SUPPORTED_LANGUAGES.filter {
            it.name.contains(query, true) || it.native.contains(query, true) || it.localeTag.contains(query, true)
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides if (previewRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Scaffold(
            topBar = {
                Column {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBackIos, contentDescription = "Back to Account") }
                        Text("Language (59)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { previewRtl = false }, modifier = Modifier.weight(1f), shape = CircleShape) { Text("LTR") }
                    Button(onClick = { previewRtl = true }, modifier = Modifier.weight(1f), shape = CircleShape) { Text("RTL") }
                }
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search languages") })
                Text("${filtered.size} languages", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    if (query.isBlank() || "system default".contains(query, true)) {
                        item(key = "system_default") {
                            LanguageOptionRow(SYSTEM_DEFAULT_LANGUAGE, selected == SYSTEM_DEFAULT_LANGUAGE) {
                                selected = SYSTEM_DEFAULT_LANGUAGE
                                previewRtl = false
                            }
                            HorizontalDivider()
                        }
                    }
                    items(filtered, key = { it.localeTag }) { language ->
                        LanguageOptionRow(language, selected == language) {
                            selected = language
                            previewRtl = language.dir == LayoutDir.RTL
                        }
                        HorizontalDivider()
                    }
                    if (filtered.isEmpty()) item { Text("No matching languages", Modifier.padding(16.dp)) }
                }
                Button(
                    onClick = {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(selected.localeTag))
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                ) { Text("Save") }
                if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun LanguageOptionRow(option: LanguageOption, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text(option.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(option.native, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
    }
}
