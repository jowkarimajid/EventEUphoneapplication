package online.eventeu.app.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.ads.findActivity
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.OutlinedButton

/** The person's stars and the button that plays a rewarded ad for one more. */
@Composable
fun AdStarsSection(stars: Int) {
    val context = LocalContext.current
    // Leaving the page cancels this scope, so an ad that loads late never opens over another page.
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    AdStarsCard(stars, busy, unavailable, onWatch = {
        val ads = (context.applicationContext as EventEuApp).container.rewardedAds
        val activity = context.findActivity()
        if (activity != null) scope.launch {
            busy = true
            unavailable = false
            if (ads.load()) {
                ads.show(activity) { busy = false }
            } else {
                unavailable = true
                busy = false
            }
        }
    })
}

@Composable
fun AdStarsCard(stars: Int, busy: Boolean, unavailable: Boolean, onWatch: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.ad_stars_count, stars),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                stringResource(R.string.ad_stars_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onWatch, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ad_watch))
            }
            if (unavailable) {
                Text(
                    stringResource(R.string.ad_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
