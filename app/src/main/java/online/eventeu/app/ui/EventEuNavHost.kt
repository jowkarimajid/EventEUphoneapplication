package online.eventeu.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import online.eventeu.app.BuildConfig
import online.eventeu.app.EventEuApp
import online.eventeu.app.ads.findActivity
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.R
import online.eventeu.app.ui.account.AccountScreen
import online.eventeu.app.ui.account.CompleteAddressScreen
import online.eventeu.app.ui.account.DeleteAccountScreen
import online.eventeu.app.ui.account.LanguageSelectionScreen
import online.eventeu.app.ui.account.OfflineAndErrorStatesScreen
import online.eventeu.app.data.resultOf
import online.eventeu.app.data.sync.SyncWorker
import online.eventeu.app.ui.appearance.AppearanceThemesScreen
import online.eventeu.app.ui.detail.DetailScreen
import online.eventeu.app.ui.detail.UpdateReportScreen
import online.eventeu.app.ui.discover.DiscoverScreen
import online.eventeu.app.ui.map.MapScreen
import online.eventeu.app.ui.mylistings.MyListingsScreen
import online.eventeu.app.ui.onboarding.OnboardingLanguageScreen
import online.eventeu.app.ui.publish.PublishScreen
import online.eventeu.app.ui.publisher.PublisherScreen
import online.eventeu.app.ui.scope.GeographicScopeScreen
import online.eventeu.app.ui.report.ReportListingScreen

/** The five primary destinations (spec §21.4). */
enum class Tab(val route: String, @param:StringRes val label: Int, val icon: ImageVector) {
    PUBLISH("publish", R.string.nav_share_events, Icons.Outlined.AddCircleOutline),
    MAP("map", R.string.nav_map, Icons.Outlined.Map),
    DISCOVER("discover", R.string.nav_discover, Icons.Outlined.Explore),
    MINE("mine", R.string.nav_my_listings, Icons.AutoMirrored.Outlined.ListAlt),
    ACCOUNT("account", R.string.nav_account, Icons.Outlined.AccountCircle),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEuNavHost(
    nav: NavHostController = rememberNavController(),
    startWithLanguagePicker: Boolean = false,
) {
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination
    val tab = Tab.entries.firstOrNull { t -> current?.hierarchy?.any { it.route?.substringBefore('?') == t.route } == true }
    InterstitialOnLeavingListing(nav)

    Scaffold(
        topBar = {
            when (tab) {
                null, Tab.MAP, Tab.DISCOVER, Tab.PUBLISH, Tab.MINE, Tab.ACCOUNT -> Unit
                else -> CenterAlignedTopAppBar(title = { Text(stringResource(tab.label)) })
            }
        },
        bottomBar = {
            if (tab != null && tab != Tab.PUBLISH) {
                // Floating five-destination dock from the Luxury Universal handoff.
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Tab.entries.forEach { t ->
                            val selected = tab == t
                            Surface(
                                onClick = { nav.switchTab(t.route) },
                                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    if (t == Tab.PUBLISH) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Outlined.Add,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                )
                                            }
                                        }
                                    } else {
                                        Icon(
                                            t.icon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        stringResource(t.label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        val base = BuildConfig.API_BASE_URL.trimEnd('/')
        NavHost(
            nav,
            startDestination = if (startWithLanguagePicker) "onboarding-language" else Tab.DISCOVER.route,
            modifier = Modifier.padding(padding),
        ) {
            composable("onboarding-language") {
                OnboardingLanguageScreen(
                    onContinue = {
                        nav.navigate(Tab.DISCOVER.route) {
                            popUpTo("onboarding-language") { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(Tab.DISCOVER.route) {
                val customCity by nav.currentBackStackEntry!!.savedStateHandle
                    .getStateFlow<String?>("discover_custom_city", null)
                    .collectAsStateWithLifecycle()
                DiscoverScreen(
                    onOpen = { nav.navigate("detail/$it") },
                    onOpenScope = { nav.navigate("geographic-scope") },
                    initialCustomCityQuery = customCity,
                )
            }
            composable("geographic-scope") {
                val context = LocalContext.current
                val container = (context.applicationContext as EventEuApp).container
                val scope = rememberCoroutineScope()
                GeographicScopeScreen(
                    onBack = { nav.popBackStack() },
                    onApply = { country, city, customCity ->
                        nav.previousBackStackEntry?.savedStateHandle?.set("discover_custom_city", customCity)
                        scope.launch {
                            container.changeScope(country, city)
                            nav.popBackStack()
                        }
                    },
                )
            }
            composable(
                "map?lat={lat}&lng={lng}",
                arguments = listOf(
                    navArgument("lat") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("lng") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { e ->
                MapScreen(
                    onOpen = { nav.navigate("detail/$it") },
                    onOpenScope = { nav.navigate("geographic-scope") },
                    onOpenFilters = { nav.switchTab(Tab.DISCOVER.route) },
                    focusLat = e.arguments?.getString("lat")?.toDoubleOrNull(),
                    focusLng = e.arguments?.getString("lng")?.toDoubleOrNull(),
                )
            }
            composable(Tab.PUBLISH.route) {
                PublishScreen(
                    onViewMyListings = { nav.switchTab(Tab.MINE.route) },
                    onBackToDiscover = { nav.switchTab(Tab.DISCOVER.route) },
                    onCancel = { nav.switchTab(Tab.DISCOVER.route) },
                )
            }
            composable(Tab.MINE.route) {
                MyListingsScreen(
                    onOpen = { nav.navigate("detail/$it") },
                    onEdit = { nav.navigate("edit/$it") },
                    onPublish = { nav.switchTab(Tab.PUBLISH.route) },
                )
            }
            composable(Tab.ACCOUNT.route) {
                AccountScreen(
                    onOpenGeographicScope = { nav.navigate("geographic-scope") },
                    onOpenAppearance = { nav.navigate("appearance-themes") },
                    onOpenLanguage = { nav.navigate("language-selection") },
                    onOpenDeleteAccount = { nav.navigate("delete-account") },
                    onOpenOfflineErrors = { nav.navigate("offline-error-states") },
                    onOpenFutureAddress = { nav.navigate("complete-address") },
                )
            }
            composable("appearance-themes") {
                AppearanceThemesScreen(onBack = { nav.popBackStack() })
            }
            composable("language-selection") {
                LanguageSelectionScreen(onBack = { nav.popBackStack() })
            }
            composable("complete-address") {
                CompleteAddressScreen(onBack = { nav.popBackStack() })
            }
            composable("delete-account") {
                val context = LocalContext.current
                val container = (context.applicationContext as EventEuApp).container
                DeleteAccountScreen(
                    onBack = { nav.popBackStack() },
                    onConfirmDelete = { resultOf { container.auth.deleteAccount(context) } },
                    onGoToDiscover = { nav.switchTab(Tab.DISCOVER.route) },
                    adsAllowed = rememberAdsAllowed(),
                )
            }
            composable("offline-error-states") {
                val context = LocalContext.current
                val container = (context.applicationContext as EventEuApp).container
                val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
                val scopeLabel = listOfNotNull(settings?.cityName, settings?.countryName).joinToString(", ").ifBlank { "your selected area" }
                OfflineAndErrorStatesScreen(
                    onBack = { nav.popBackStack() },
                    onRetryInternet = { SyncWorker.syncNow(context) },
                    onRetrySync = { SyncWorker.syncNow(context) },
                    onRetryImageUpload = { nav.switchTab(Tab.PUBLISH.route) },
                    onOpenSettings = {
                        context.startActivity(
                            android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:${context.packageName}"),
                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    selectedScopeLabel = scopeLabel,
                    adsAllowed = rememberAdsAllowed(),
                )
            }
            composable(
                "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "$base/events/{id}" },
                    navDeepLink { uriPattern = "$base/events/{id}/{slug}" },
                ),
            ) {
                DetailScreen(
                    onBack = { if (!nav.popBackStack()) nav.switchTab(Tab.DISCOVER.route) },
                    onUpdateReport = { nav.navigate("update-report/$it") },
                    onOpenMap = { lat, lng -> nav.navigate("map?lat=$lat&lng=$lng") },
                    onOpenPublisher = { nav.navigate("publisher/$it") },
                    onReportListing = { nav.navigate("report/$it") },
                )
            }
            composable(
                "publisher/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                deepLinks = listOf(navDeepLink { uriPattern = "$base/publishers/{id}" }),
            ) {
                PublisherScreen(onBack = { if (!nav.popBackStack()) nav.switchTab(Tab.DISCOVER.route) }, onOpen = { nav.navigate("detail/$it") })
            }
            composable(
                "report/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) {
                ReportListingScreen(onClose = { nav.popBackStack() })
            }
            composable("update-report/{id}") { e ->
                UpdateReportScreen(listingId = e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable("edit/{id}") { e ->
                PublishScreen(
                    editId = e.arguments?.getString("id"),
                    onViewMyListings = {
                        nav.popBackStack()
                        nav.switchTab(Tab.MINE.route)
                    },
                    onBackToDiscover = { nav.switchTab(Tab.DISCOVER.route) },
                    onCancel = { nav.popBackStack() },
                )
            }
        }
    }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private const val DETAIL_ROUTE = "detail/{id}"

/**
 * Interstitials only at a natural transition (spec §3.2): the person closed a listing and is back
 * on one of the main tabs. Opening the map from a listing does not count, since the listing stays
 * on the back stack. The pacer in [online.eventeu.app.ads.InterstitialAds] keeps them rare.
 */
@Composable
private fun InterstitialOnLeavingListing(nav: NavHostController) {
    val context = LocalContext.current
    val container = (context.applicationContext as EventEuApp).container
    val adsAllowed = rememberAdsAllowed()
    val allowed by rememberUpdatedState(adsAllowed)
    LaunchedEffect(adsAllowed) { if (adsAllowed) container.interstitials.preload() }
    DisposableEffect(nav, context) {
        var previous: String? = null
        val listener = NavController.OnDestinationChangedListener { controller, destination, _ ->
            val route = destination.route
            val toTab = Tab.entries.any { it.route == route?.substringBefore('?') }
            val listingClosed = previous == DETAIL_ROUTE &&
                controller.currentBackStack.value.none { it.destination.route == DETAIL_ROUTE }
            if (allowed && toTab && listingClosed) {
                context.findActivity()?.let { container.interstitials.onNaturalTransition(it) }
            }
            previous = route
        }
        nav.addOnDestinationChangedListener(listener)
        onDispose { nav.removeOnDestinationChangedListener(listener) }
    }
}
