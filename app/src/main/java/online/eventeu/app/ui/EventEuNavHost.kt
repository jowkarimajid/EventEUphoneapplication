package online.eventeu.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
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
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
import online.eventeu.app.ui.account.AccountScreen
import online.eventeu.app.ui.detail.DetailScreen
import online.eventeu.app.ui.detail.UpdateReportScreen
import online.eventeu.app.ui.discover.DiscoverScreen
import online.eventeu.app.ui.map.MapScreen
import online.eventeu.app.ui.mylistings.MyListingsScreen
import online.eventeu.app.ui.publish.PublishScreen
import online.eventeu.app.ui.publisher.PublisherScreen

/** The five primary destinations (spec §21.4). */
enum class Tab(val route: String, @param:StringRes val label: Int, val icon: ImageVector) {
    DISCOVER("discover", R.string.nav_discover, Icons.Outlined.Explore),
    MAP("map", R.string.nav_map, Icons.Outlined.Map),
    PUBLISH("publish", R.string.nav_publish, Icons.Outlined.AddCircleOutline),
    MINE("mine", R.string.nav_my_listings, Icons.AutoMirrored.Outlined.ListAlt),
    ACCOUNT("account", R.string.nav_account, Icons.Outlined.AccountCircle),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEuNavHost(nav: NavHostController = rememberNavController()) {
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination
    val tab = Tab.entries.firstOrNull { t -> current?.hierarchy?.any { it.route?.substringBefore('?') == t.route } == true }
    InterstitialOnLeavingListing(nav)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            when (tab) {
                null -> Unit
                // Final design: the brand name sits at the start of Discover's top bar.
                Tab.DISCOVER -> TopAppBar(
                    title = {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp),
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    Text(
                                        "E",
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif),
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(0.dp)) {
                                Text(
                                    stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    stringResource(R.string.brand_tagline),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
                else -> CenterAlignedTopAppBar(
                    title = { Text(stringResource(tab.label)) },
                    colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            }
        },
        bottomBar = {
            if (tab != null) {
                androidx.compose.foundation.layout.Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), thickness = 1.dp)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { nav.switchTab(t.route) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            icon = {
                                if (t == Tab.PUBLISH) {
                                    // Publish is the emphasised centre action of the bar.
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                                        Icon(
                                            Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        )
                                    }
                                } else {
                                    Icon(t.icon, contentDescription = null)
                                }
                            },
                            label = { Text(stringResource(t.label)) },
                        )
                    }
                    }
                }
            }
        },
    ) { padding ->
        val base = BuildConfig.API_BASE_URL.trimEnd('/')
        NavHost(nav, startDestination = Tab.DISCOVER.route, modifier = Modifier.padding(padding)) {
            composable(Tab.DISCOVER.route) { DiscoverScreen(onOpen = { nav.navigate("detail/$it") }) }
            composable(
                "map?lat={lat}&lng={lng}",
                arguments = listOf(
                    navArgument("lat") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("lng") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { e ->
                MapScreen(
                    onOpen = { nav.navigate("detail/$it") },
                    focusLat = e.arguments?.getString("lat")?.toDoubleOrNull(),
                    focusLng = e.arguments?.getString("lng")?.toDoubleOrNull(),
                )
            }
            composable(Tab.PUBLISH.route) { PublishScreen(onDone = { id -> nav.navigate("detail/$id") }) }
            composable(Tab.MINE.route) {
                MyListingsScreen(
                    onOpen = { nav.navigate("detail/$it") },
                    onEdit = { nav.navigate("edit/$it") },
                    onPublish = { nav.switchTab(Tab.PUBLISH.route) },
                )
            }
            composable(Tab.ACCOUNT.route) { AccountScreen() }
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
                )
            }
            composable(
                "publisher/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                deepLinks = listOf(navDeepLink { uriPattern = "$base/publishers/{id}" }),
            ) {
                PublisherScreen(onBack = { if (!nav.popBackStack()) nav.switchTab(Tab.DISCOVER.route) }, onOpen = { nav.navigate("detail/$it") })
            }
            composable("update-report/{id}") { e ->
                UpdateReportScreen(listingId = e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable("edit/{id}") { e ->
                PublishScreen(editId = e.arguments?.getString("id"), onDone = { id ->
                    nav.popBackStack()
                    nav.navigate("detail/$id")
                })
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
