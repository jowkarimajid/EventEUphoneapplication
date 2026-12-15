package online.eventeu.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import online.eventeu.app.BuildConfig
import online.eventeu.app.R
import online.eventeu.app.ui.account.AccountScreen
import online.eventeu.app.ui.detail.DetailScreen
import online.eventeu.app.ui.detail.UpdateReportScreen
import online.eventeu.app.ui.discover.DiscoverScreen
import online.eventeu.app.ui.map.MapScreen
import online.eventeu.app.ui.mylistings.MyListingsScreen
import online.eventeu.app.ui.publish.PublishScreen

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

    Scaffold(
        topBar = {
            if (tab != null) CenterAlignedTopAppBar(title = { Text(stringResource(if (tab == Tab.DISCOVER) R.string.app_name else tab.label)) })
        },
        bottomBar = {
            if (tab != null) {
                NavigationBar {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { nav.switchTab(t.route) },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(stringResource(t.label)) },
                        )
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
                )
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
