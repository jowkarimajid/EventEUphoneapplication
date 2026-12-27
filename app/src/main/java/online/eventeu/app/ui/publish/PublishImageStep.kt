package online.eventeu.app.ui.publish

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.LinearProgressIndicator
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.log.withCode
import online.eventeu.app.ui.components.ListingImage

@Composable
fun PublishImageStep(
    ui: PublishUi,
    vm: PublishViewModel,
    errors: Map<String, String>,
) {
    val draft = ui.draft
    val adsAllowed = rememberAdsAllowed()
    var imageUrlInput by rememberSaveable(draft.editingId) { mutableStateOf(draft.remoteImageUrl) }
    var statusMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var statusIsError by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            imageUrlInput = ""
            statusMessage = null
            vm.attachImage(it)
        }
    }
    val hasImage = !draft.imageUrl.isNullOrBlank() || draft.remoteImageUrl.isNotBlank()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = vm::back, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBackIos, contentDescription = "Back to Step 6")
                        }
                        Text("Step 7 of ${Step.entries.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.size(40.dp))
                    }
                    LinearProgressIndicator(
                        progress = { 0.77f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text("Primary Image (Optional)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = vm::back, modifier = Modifier.height(48.dp)) {
                            Text("Back", color = MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = vm::next,
                            enabled = !ui.uploading,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text("Next: Additional Info", fontWeight = FontWeight.SemiBold)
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
            Text("You may attach one optional primary image for this listing.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (hasImage) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        ListingImage(
                            draft.imageUrl ?: draft.remoteImageUrl.takeIf(String::isNotBlank),
                            draft.listingType,
                            Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                enabled = !ui.uploading,
                                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                shape = CircleShape,
                            ) { Text("Change Image") }
                            TextButton(onClick = { vm.removeImage(); imageUrlInput = ""; statusMessage = null }) {
                                Text("Remove Image", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                    Text("No image selected (optional)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        enabled = !ui.uploading,
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp),
                    ) { Text("Add Image", fontWeight = FontWeight.SemiBold) }
                }
            }

            if (ui.uploading) LinearProgressIndicator(Modifier.fillMaxWidth())
            ui.imageError?.let { code ->
                Text(
                    when (code) {
                        "too_small" -> "The image is too small (at least 200 × 200 pixels)."
                        "failed" -> "Upload failed. Please try again."
                        else -> code
                    }.withCode(ui.imageErrorCode),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Online poster or image link", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Optional", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Paste a direct link to an online poster or event image.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = imageUrlInput,
                            onValueChange = { imageUrlInput = it; statusMessage = null },
                            placeholder = { Text("https://example.com/poster.jpg") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        )
                        Button(
                            onClick = {
                                val candidate = imageUrlInput.trim()
                                if (!DraftValidator.isWebUrl(candidate)) {
                                    statusMessage = "Please enter a valid http:// or https:// image link."
                                    statusIsError = true
                                } else {
                                    vm.edit { old ->
                                        old.copy(
                                            remoteImageUrl = candidate,
                                            imageUrl = candidate,
                                            localImagePath = null,
                                            removeImage = old.editingId != null,
                                        )
                                    }
                                    statusMessage = "Online poster link applied to preview."
                                    statusIsError = false
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp),
                        ) { Text("Apply") }
                    }
                    statusMessage?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = if (statusIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    }
                    errors["remote_image_url"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
                }
            }

            // Preserve the existing accessibility metadata fields from the original publishing flow.
            Field(draft.remoteImageAltText, { value -> vm.edit { it.copy(remoteImageAltText = value) } }, "Online image alt text (optional)", maxLength = 500)
            Field(draft.remoteImageCaption, { value -> vm.edit { it.copy(remoteImageCaption = value) } }, "Online image caption (optional)", maxLength = 1000)
            Field(draft.imageAltText, { value -> vm.edit { it.copy(imageAltText = value) } }, "Uploaded image alt text (optional)", maxLength = 500)
            Field(draft.imageCaption, { value -> vm.edit { it.copy(imageCaption = value) } }, "Uploaded image caption (optional)", maxLength = 1000)

            if (adsAllowed) BannerAd(Modifier.fillMaxWidth())
        }
    }
}
