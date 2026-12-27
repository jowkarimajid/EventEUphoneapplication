package online.eventeu.app.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import online.eventeu.app.ui.apple.PUSH_MILLIS
import online.eventeu.app.ui.apple.PushEasing
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.ui.account.AccountScreen
import online.eventeu.app.ui.account.CompleteAddressScreen
import online.eventeu.app.ui.account.DeleteAccountScreen
import online.eventeu.app.ui.account.LanguageSelectionScreen
import online.eventeu.app.ui.account.OfflineAndErrorStatesScreen
import online.eventeu.app.data.resultOf
import online.eventeu.app.data.sync.SyncWorker
import online.eventeu.app.ui.account.LogCenterScreen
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
enum class Tab(
    val route: String,
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
) {
    PUBLISH("publish", R.string.nav_share_events, Icons.Outlined.AddCircleOutline),
    MAP("map", R.string.nav_map, Icons.Outlined.Map, Icons.Filled.Map),
    DISCOVER("discover", R.string.nav_discover, Icons.Outlined.Explore, Icons.Filled.Explore),
    MINE("mine", R.string.nav_my_listings, Icons.AutoMirrored.Outlined.ListAlt, Icons.AutoMirrored.Filled.ListAlt),
    ACCOUNT("account", R.string.nav_account, Icons.Outlined.AccountCircle, Icons.Filled.AccountCircle),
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
                BottomTabBar(selected = tab, onSelect = { nav.switchTab(it.route) })
            }
        },
    ) { padding ->
        val base = BuildConfig.API_BASE_URL.trimEnd('/')
        // These tabs scroll on under the floating menu; every other screen ends above it.
        val underMenu = tab == Tab.DISCOVER || tab == Tab.MINE || tab == Tab.ACCOUNT
        val menuInset = if (underMenu) padding.calculateBottomPadding() else 0.dp
        CompositionLocalProvider(LocalTabBarInset provides menuInset) {
            NavHost(
                nav,
                startDestination = if (startWithLanguagePicker) "onboarding-language" else Tab.DISCOVER.route,
                modifier = Modifier.padding(
                    start = padding.calculateStartPadding(LocalLayoutDirection.current),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(LocalLayoutDirection.current),
                    bottom = if (underMenu) 0.dp else padding.calculateBottomPadding(),
                ),
                enterTransition = { pushEnter() },
                exitTransition = { pushExit() },
                popEnterTransition = { popEnter() },
                popExitTransition = { popExit() },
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
                    // It rises over the tab before it, so it needs a ground of its own.
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        PublishScreen(
                            onViewMyListings = { nav.switchTab(Tab.MINE.route) },
                            onBackToDiscover = { nav.switchTab(Tab.DISCOVER.route) },
                            onCancel = { nav.switchTab(Tab.DISCOVER.route) },
                        )
                    }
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
                        onOpenLanguage = { nav.navigate("language-selection") },
                        onOpenDeleteAccount = { nav.navigate("delete-account") },
                        onOpenOfflineErrors = { nav.navigate("offline-error-states") },
                        onOpenFutureAddress = { nav.navigate("complete-address") },
                        onOpenLogCenter = { nav.navigate("log-center") },
                    )
                }
                composable("log-center") {
                    val container = (LocalContext.current.applicationContext as EventEuApp).container
                    val errors by container.errors.entries.collectAsStateWithLifecycle()
                    LogCenterScreen(errors, onBack = { nav.popBackStack() })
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
                        onConfirmDelete = { feedback -> 
                            resultOf { container.auth.deleteAccount(context, feedback) }
                                .onFailure { container.errors.record(ErrorCode.DELETE_ACCOUNT, it) }
                        },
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
}

private typealias Navigation = AnimatedContentTransitionScope<NavBackStackEntry>

private val NavBackStackEntry.tab: Tab?
    get() = Tab.entries.firstOrNull { it.route == destination.route?.substringBefore('?') }
private val Navigation.betweenTabs get() = initialState.tab != null && targetState.tab != null
private val push = tween<IntOffset>(PUSH_MILLIS, easing = PushEasing)

/*
 * The movement of iOS: a new screen slides in over the old one, which gives way by a third.
 * Tabs change with a short fade, and the publishing form rises from the bottom. The map is
 * drawn by a view of its own that cannot move along, so it stays in place.
 */
private fun Navigation.pushEnter() = when {
    targetState.tab == Tab.PUBLISH -> slideIntoContainer(SlideDirection.Up, push)
    betweenTabs || targetState.tab == Tab.MAP -> fadeIn(tween(180))
    else -> slideIntoContainer(SlideDirection.Start, push)
}

private fun Navigation.pushExit() = when {
    targetState.tab == Tab.PUBLISH || initialState.tab == Tab.MAP -> ExitTransition.KeepUntilTransitionsFinished
    betweenTabs || targetState.tab == Tab.MAP -> fadeOut(tween(180))
    else -> slideOutOfContainer(SlideDirection.Start, push) { it / 3 }
}

private fun Navigation.popEnter() = when {
    targetState.tab == Tab.MAP || initialState.tab == Tab.PUBLISH -> EnterTransition.None
    betweenTabs || initialState.tab == Tab.MAP -> fadeIn(tween(180))
    else -> slideIntoContainer(SlideDirection.End, push) { it / 3 }
}

private fun Navigation.popExit() = when {
    initialState.tab == Tab.PUBLISH -> slideOutOfContainer(SlideDirection.Down, push)
    betweenTabs || initialState.tab == Tab.MAP -> fadeOut(tween(180))
    else -> slideOutOfContainer(SlideDirection.End, push)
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
