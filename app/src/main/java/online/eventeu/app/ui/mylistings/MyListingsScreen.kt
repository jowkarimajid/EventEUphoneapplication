package online.eventeu.app.ui.mylistings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.db.toEntity
import online.eventeu.app.data.resultOf
import online.eventeu.app.ui.account.SignInPrompt
import online.eventeu.app.ui.components.ListingCard
import online.eventeu.app.ui.components.MessageState

/** The publisher's own listings: open, edit, delete (spec §21.4, My Listings). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyListingsScreen(onOpen: (String) -> Unit, onEdit: (String) -> Unit, onPublish: () -> Unit) {
    val c = (LocalContext.current.applicationContext as EventEuApp).container
    val session by c.auth.session.collectAsStateWithLifecycle()
    var items by remember { mutableStateOf<List<ListingDto>?>(null) }
    var error by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var toDelete by remember { mutableStateOf<ListingDto?>(null) }
    val scope = rememberCoroutineScope()

    if (session == null) {
        SignInPrompt(stringResource(R.string.sign_in_my_listings))
        return
    }
    LaunchedEffect(session?.userId, reload) {
        loading = true
        error = false
        resultOf { c.listings.myListings() }.onSuccess { items = it }.onFailure { error = true }
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        PullToRefreshBox(isRefreshing = false, onRefresh = { reload++ }) {
            val list = items
            when {
                error && list == null -> MessageState(stringResource(R.string.error_network), actionLabel = stringResource(R.string.retry), onAction = { reload++ })
                list != null && list.isEmpty() -> MessageState(
                    stringResource(R.string.my_listings_empty), stringResource(R.string.my_listings_empty_hint), Icons.Outlined.EditNote,
                    actionLabel = stringResource(R.string.nav_publish), onAction = onPublish,
                )
                list != null -> LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item(key = "editorial_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                stringResource(R.string.app_name).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                stringResource(R.string.nav_my_listings),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                    items(list, key = { it.id }) { l ->
                        Column {
                            val now = System.currentTimeMillis()
                            ListingCard(l.toEntity(false, now, c.listings::absoluteUrl), onClick = { onOpen(l.id) })
                            Row {
                                if (l.status != "active") Text(l.status, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onEdit(l.id) }) { Text(stringResource(R.string.edit)) }
                                TextButton(onClick = { toDelete = l }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { l ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_text, l.title)) },
            confirmButton = {
                TextButton(onClick = {
                    toDelete = null
                    scope.launch { resultOf { c.listings.delete(l.id) }.onSuccess { reload++ }.onFailure { error = true } }
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
