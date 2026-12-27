package online.eventeu.app.ui.account

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import online.eventeu.app.data.api.LeavingFeedbackDto
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.Checkbox
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.OutlinedButton
import online.eventeu.app.BuildConfig
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.errorCode
import online.eventeu.app.data.log.withCode

@Composable
fun DeleteAccountScreen(
    onBack: () -> Unit,
    onConfirmDelete: suspend (LeavingFeedbackDto) -> Result<Unit>,
    onGoToDiscover: () -> Unit,
    adsAllowed: Boolean,
    modifier: Modifier = Modifier,
) {
    var confirmed by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var isDeleted by rememberSaveable { mutableStateOf(false) }
    var askWhy by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    if (askWhy) {
        LeavingDialog(
            onKeepAccount = { askWhy = false },
            onDelete = { feedback ->
                askWhy = false
                isDeleting = true
                scope.launch {
                    try {
                        onConfirmDelete(feedback).fold(
                            onSuccess = { isDeleted = true },
                            onFailure = { error = (it.message ?: "Account deletion failed. Please try again.").withCode(errorCode(ErrorCode.DELETE_ACCOUNT, it)) },
                        )
                    } finally {
                        isDeleting = false
                    }
                }
            },
        )
    }

    Column(
        modifier = modifier.fillMaxSize().padding(bottom = 8.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                androidx.compose.material3.IconButton(onClick = onBack, enabled = !isDeleting, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBackIos, contentDescription = "Back to Account")
                }
                Text("Delete Account", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AnimatedVisibility(visible = !isDeleted) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(24.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Important notice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                                Text("Deleting your EventEU account cannot be undone.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("What happens when you delete your account:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            BulletText("Your Google identity link and private account data are removed.")
                            BulletText("Your public publisher profile is deactivated.")
                            BulletText("All listings you published are removed from public discovery.")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !isDeleting) { confirmed = !confirmed },
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Checkbox(
                                checked = confirmed,
                                onCheckedChange = { confirmed = it },
                                enabled = !isDeleting,
                                color = MaterialTheme.colorScheme.error,
                                markColor = MaterialTheme.colorScheme.onError,
                            )
                            Text("I understand that my account, profile, and listings will be deleted.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                error = null
                                askWhy = true
                            },
                            enabled = confirmed && !isDeleting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                                disabledContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                disabledContentColor = MaterialTheme.colorScheme.onError.copy(alpha = 0.6f),
                            ),
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) { Text(if (isDeleting) "Deleting…" else "Delete account", fontWeight = FontWeight.SemiBold) }
                        OutlinedButton(onClick = onBack, enabled = !isDeleting, shape = CircleShape, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("Cancel")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isDeleted) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                        Text("Thank you for spending time with us", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Text("Your account has been deleted. We truly appreciate the time you shared with us and would be delighted to have you by our side again.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Text("You can continue browsing EventEU as a visitor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Button(onClick = onGoToDiscover, shape = CircleShape, modifier = Modifier.height(48.dp)) {
                            Text("Go to Discover", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }

        if (adsAllowed && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank()) {
            BannerAd(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun BulletText(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Text("•", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
    }
}
