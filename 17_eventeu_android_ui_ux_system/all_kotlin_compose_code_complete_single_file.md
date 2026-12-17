# EventEU — Complete Kotlin & Jetpack Compose Source Code (All 26 Screens)

This single file contains the complete, up-to-date Android / Jetpack Compose source code for all 26 EventEU screens (`00` through `25`), including theme tokens, shared components (floating pill bottom dock, prominence-tiered admission badges), navigation graph, Gradle build configuration, and manifest.

## `settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "EventEU"
include(":app")
```

## `root.build.gradle.kts`

```kotlin
plugins {
    id("com.android.application") version "8.8.0" apply false
    id("org.jetbrains.kotlin.android") version "2.1.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.10" apply false
}
```

## `build.gradle.kts`

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "eu.eventeu"
    compileSdk = 35

    defaultConfig {
        applicationId = "eu.eventeu"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)

    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.7")
    implementation("io.coil-kt:coil-compose:2.7.0")
}
```

## `AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <application
        android:allowBackup="true"
        android:label="EventEU"
        android:supportsRtl="true"
        android:theme="@android:style/Theme.Material.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>

</manifest>
```

## `eu/eventeu/MainActivity.kt`

```kotlin
package eu.eventeu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.navigation.compose.rememberNavController
import eu.eventeu.ui.navigation.EventEuNavGraph
import eu.eventeu.ui.navigation.ScreenRoute
import eu.eventeu.ui.theme.BrightnessMode
import eu.eventeu.ui.theme.EventEuTheme
import eu.eventeu.ui.theme.EventEuThemePreset

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isFirstLaunch = false // Toggle to true for first-launch onboarding language picker
            val navController = rememberNavController()
            val preset by remember { mutableStateOf(EventEuThemePreset.OBSIDIAN_GOLD) }
            val mode by remember { mutableStateOf(BrightnessMode.DARK) }

            EventEuTheme(preset = preset, brightnessMode = mode) {
                EventEuNavGraph(
                    navController = navController,
                    startDestination = if (isFirstLaunch) {
                        ScreenRoute.OnboardingLanguage.route
                    } else {
                        ScreenRoute.DiscoverHome.route
                    }
                )
            }
        }
    }
}
```

## `eu/eventeu/ui/theme/EventEuTheme.kt`

```kotlin
package eu.eventeu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class EventEuThemePreset(val displayName: String, val subtitle: String) {
    OBSIDIAN_GOLD("Obsidian Gold (Default)", "Premium, elegant, authoritative"),
    MIDNIGHT_ELECTRIC("Midnight Electric", "Technological, contemporary, energetic"),
    IVORY_FOREST("Ivory & Forest", "Calm, refined, editorial and minimalist"),
    SUNSET_POP("Sunset Pop", "Youthful, expressive and energetic"),
    EMERALD_PRESTIGE("Emerald Prestige", "Classical, distinguished and prestigious")
}

enum class BrightnessMode { LIGHT, DARK, SYSTEM }

object EventEuTokens {
    val GoldAccent = Color(0xFFD2B477)
    val DarkPrimaryGold = Color(0xFFE6C184)
    val LightSuccess = Color(0xFF2E7D5B)
    val DarkSuccess = Color(0xFF55967A)
    val LightWarning = Color(0xFFAC6600)
    val DarkWarning = Color(0xFFBB7C1E)

    val GutterXs = 4.dp
    val GutterSm = 8.dp
    val GutterMd = 12.dp
    val GutterLg = 16.dp
    val GutterXl = 24.dp
    val SectionGap = 32.dp
    val PageMargin = 16.dp
    val MinTouchTarget = 48.dp
}

private val ObsidianGoldDark = darkColorScheme(
    primary = Color(0xFFE6C184),
    onPrimary = Color(0xFF271900),
    primaryContainer = Color(0xFF765A27),
    onPrimaryContainer = Color(0xFFFFDEAA),
    secondary = Color(0xFFD2B477),
    onSecondary = Color(0xFF261A00),
    secondaryContainer = Color(0xFF402D00),
    onSecondaryContainer = Color(0xFFFFDF9E),
    tertiary = Color(0xFFB1C7F0),
    onTertiary = Color(0xFF193151),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF141618),
    onBackground = Color(0xFFF5F1E8),
    surface = Color(0xFF202326),
    onSurface = Color(0xFFF5F1E8),
    surfaceVariant = Color(0xFF292D31),
    onSurfaceVariant = Color(0xFFD1C5B5),
    outline = Color(0xFF9A8F81),
    outlineVariant = Color(0xFF3A3E42)
)

private val ObsidianGoldLight = lightColorScheme(
    primary = Color(0xFF765A27),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFCDC9B),
    onPrimaryContainer = Color(0xFF271900),
    secondary = Color(0xFF5C4311),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEE1D1),
    onSecondaryContainer = Color(0xFF211B11),
    tertiary = Color(0xFF314769),
    onTertiary = Color(0xFFFFFFFF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF6F4EF),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFEEE1D1),
    onSurfaceVariant = Color(0xFF4E463A),
    outline = Color(0xFF7E7568),
    outlineVariant = Color(0xFFD1C5B5)
)

private val MidnightElectricDark = ObsidianGoldDark.copy(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0A192F),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    background = Color(0xFF0B1120),
    surface = Color(0xFF111827)
)

private val IvoryForestLight = ObsidianGoldLight.copy(
    primary = Color(0xFF1B5E43),
    primaryContainer = Color(0xFFC8E6D8),
    onPrimaryContainer = Color(0xFF0A2E1F),
    background = Color(0xFFFAF8F5)
)

private val SunsetPopLight = ObsidianGoldLight.copy(
    primary = Color(0xFFC2410C),
    primaryContainer = Color(0xFFFFEDD5),
    onPrimaryContainer = Color(0xFF431407),
    background = Color(0xFFFFFBF7)
)

private val EmeraldPrestigeDark = ObsidianGoldDark.copy(
    primary = Color(0xFFD2B477),
    background = Color(0xFF0D1B18),
    surface = Color(0xFF132622)
)

val EventEuShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

// Replace FontFamily.Serif / SansSerif / Monospace with res/font CrimsonPro, Inter (Vazirmatn fallback), SourceCodePro
val EventEuTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun EventEuTheme(
    preset: EventEuThemePreset = EventEuThemePreset.OBSIDIAN_GOLD,
    brightnessMode: BrightnessMode = BrightnessMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (brightnessMode) {
        BrightnessMode.LIGHT -> false
        BrightnessMode.DARK -> true
        BrightnessMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors: ColorScheme = when (preset) {
        EventEuThemePreset.OBSIDIAN_GOLD -> if (isDark) ObsidianGoldDark else ObsidianGoldLight
        EventEuThemePreset.MIDNIGHT_ELECTRIC -> if (isDark) MidnightElectricDark else ObsidianGoldLight
        EventEuThemePreset.IVORY_FOREST -> if (isDark) ObsidianGoldDark else IvoryForestLight
        EventEuThemePreset.SUNSET_POP -> if (isDark) ObsidianGoldDark else SunsetPopLight
        EventEuThemePreset.EMERALD_PRESTIGE -> if (isDark) EmeraldPrestigeDark else IvoryForestLight
    }
    MaterialTheme(
        colorScheme = colors,
        typography = EventEuTypography,
        shapes = EventEuShapes,
        content = content
    )
}
```

## `eu/eventeu/ui/components/EventEuComponents.kt`

```kotlin
package eu.eventeu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.eventeu.ui.navigation.NavTab
import eu.eventeu.ui.theme.EventEuTokens

enum class AdmissionType(val label: String) {
    FREE("Free"),
    DONATION("Donation"),
    PAID("Paid"),
    INVITATION_ONLY("Invitation Only"),
    NOT_APPLICABLE("Not Applicable")
}

/**
 * Prominence hierarchy:
 * - Free (100%): Solid gold fill + black text + highest elevation
 * - Donation (70%): Warm bronze-gold container + medium elevation
 * - Paid (50%): Neutral surface-variant + subtle elevation
 */
@Composable
fun AdmissionBadge(
    type: AdmissionType,
    modifier: Modifier = Modifier
) {
    val (containerColor, contentColor, borderColor, elevation) = when (type) {
        AdmissionType.FREE -> listOf(
            EventEuTokens.DarkPrimaryGold,
            Color.Black,
            EventEuTokens.DarkPrimaryGold,
            6.dp
        )
        AdmissionType.DONATION -> listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            3.dp
        )
        AdmissionType.PAID,
        AdmissionType.INVITATION_ONLY,
        AdmissionType.NOT_APPLICABLE -> listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurface,
            MaterialTheme.colorScheme.outlineVariant,
            1.dp
        )
    }
    Surface(
        modifier = modifier.shadow(elevation as androidx.compose.ui.unit.Dp, CircleShape),
        shape = CircleShape,
        color = containerColor as Color,
        contentColor = contentColor as Color,
        border = BorderStroke(1.dp, borderColor as Color)
    ) {
        Text(
            text = type.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (type == AdmissionType.FREE || type == AdmissionType.DONATION) FontWeight.SemiBold else FontWeight.Medium
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun EventEuPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
        modifier = modifier.defaultMinSize(minHeight = EventEuTokens.MinTouchTarget)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun EventEuSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
            .shadow(1.dp, CircleShape)
            .defaultMinSize(minHeight = EventEuTokens.MinTouchTarget)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ElevatedSurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .shadow(3.dp, RoundedCornerShape(16.dp))
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = cardModifier,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = cardModifier,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(content = content)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEuTopBackBar(
    title: String,
    onBack: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null
) {
    TopAppBar(
        title = { Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = { if (trailingAction != null) trailingAction() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

/**
 * Premium 5-tab floating pill bottom navigation:
 * 1. Share events | 2. Map | 3. Discover (Center) | 4. My Listings | 5. Account
 */
@Composable
fun EventEuBottomBar(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit
) {
    val items = listOf(
        Triple(NavTab.SHARE_EVENTS, "Share events", Icons.Outlined.Add),
        Triple(NavTab.MAP, "Map", Icons.Outlined.Map),
        Triple(NavTab.DISCOVER, "Discover", Icons.Outlined.Explore),
        Triple(NavTab.MY_LISTINGS, "My Listings", Icons.Outlined.Checklist),
        Triple(NavTab.ACCOUNT, "Account", Icons.Outlined.PersonOutline)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (tab, label, icon) ->
                    val isSelected = selectedTab == tab
                    val isShare = tab == NavTab.SHARE_EVENTS
                    Surface(
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 56.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                        ) {
                            when {
                                isShare -> Surface(
                                    modifier = Modifier
                                        .width(40.dp)
                                        .height(28.dp)
                                        .shadow(4.dp, CircleShape),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(icon, contentDescription = label, modifier = Modifier.size(19.dp))
                                    }
                                }
                                isSelected -> Surface(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .shadow(2.dp, CircleShape),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
                                    }
                                }
                                else -> Box(
                                    modifier = Modifier.height(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = label,
                                        modifier = Modifier.size(21.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleAdBannerPlaceholder(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(4.dp)) {
                    Text("Ad", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
                Column {
                    Text("Google Ads", style = MaterialTheme.typography.labelMedium)
                    Text("European cultural & travel partner", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Learn more", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
```

## `eu/eventeu/ui/navigation/EventEuNavGraph.kt`

```kotlin
package eu.eventeu.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import eu.eventeu.ui.screens.*

enum class NavTab { SHARE_EVENTS, MAP, DISCOVER, MY_LISTINGS, ACCOUNT }

sealed class ScreenRoute(val route: String) {
    data object OnboardingLanguage : ScreenRoute("onboarding_language")
    data object DiscoverHome : ScreenRoute("discover")
    data object ScopePicker : ScreenRoute("scope_picker")
    data object SearchFilters : ScreenRoute("search_filters")
    data object MapDiscovery : ScreenRoute("map_discovery")
    data object EventDetails : ScreenRoute("event_details")
    data object ListingReport : ScreenRoute("listing_report")
    data object UpdateReport : ScreenRoute("update_report")
    data object PublisherProfile : ScreenRoute("publisher_profile")
    data object PublishType : ScreenRoute("publish_type")
    data object PublishContent : ScreenRoute("publish_content")
    data object PublishSchedule : ScreenRoute("publish_schedule")
    data object PublishLocation : ScreenRoute("publish_location")
    data object PublishMap : ScreenRoute("publish_map")
    data object PublishLinks : ScreenRoute("publish_links")
    data object PublishImage : ScreenRoute("publish_image")
    data object PublishAdditional : ScreenRoute("publish_additional")
    data object PublishPreview : ScreenRoute("publish_preview")
    data object MyListings : ScreenRoute("my_listings")
    data object AccountSignedOut : ScreenRoute("account_signed_out")
    data object AccountSignedIn : ScreenRoute("account_signed_in")
    data object AppearanceThemes : ScreenRoute("appearance")
    data object LanguageSelection : ScreenRoute("language_selection")
    data object AccountDeletion : ScreenRoute("account_deletion")
    data object OfflineErrors : ScreenRoute("offline_errors")
    data object FutureAddress : ScreenRoute("future_address")
}

@Composable
fun EventEuNavGraph(
    navController: NavHostController,
    startDestination: String = ScreenRoute.DiscoverHome.route
) {
    val onSelectTab: (NavTab) -> Unit = { tab ->
        val dest = when (tab) {
            NavTab.SHARE_EVENTS -> ScreenRoute.PublishType.route
            NavTab.MAP -> ScreenRoute.MapDiscovery.route
            NavTab.DISCOVER -> ScreenRoute.DiscoverHome.route
            NavTab.MY_LISTINGS -> ScreenRoute.MyListings.route
            NavTab.ACCOUNT -> ScreenRoute.AccountSignedIn.route
        }
        navController.navigate(dest) { launchSingleTop = true }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(ScreenRoute.OnboardingLanguage.route) { OnboardingLanguageScreen { navController.navigate(ScreenRoute.DiscoverHome.route) } }
        composable(ScreenRoute.DiscoverHome.route) { DiscoverHomeScreen(navController, onSelectTab) }
        composable(ScreenRoute.ScopePicker.route) { GeographicScopePickerScreen { navController.popBackStack() } }
        composable(ScreenRoute.SearchFilters.route) { SearchAndFiltersScreen { navController.popBackStack() } }
        composable(ScreenRoute.MapDiscovery.route) { MapDiscoveryScreen(navController, onSelectTab) }
        composable(ScreenRoute.EventDetails.route) { EventDetailsScreen(navController) }
        composable(ScreenRoute.ListingReport.route) { OrdinaryListingReportScreen { navController.popBackStack() } }
        composable(ScreenRoute.UpdateReport.route) { EventUpdateReportScreen { navController.popBackStack() } }
        composable(ScreenRoute.PublisherProfile.route) { PublicPublisherProfileScreen(navController) }
        composable(ScreenRoute.PublishType.route) { PublishTypeCategoryScreen(navController) }
        composable(ScreenRoute.PublishContent.route) { PublishContentScreen(navController) }
        composable(ScreenRoute.PublishSchedule.route) { PublishScheduleScreen(navController) }
        composable(ScreenRoute.PublishLocation.route) { PublishLocationClassificationScreen(navController) }
        composable(ScreenRoute.PublishMap.route) { PublishMapLocationScreen(navController) }
        composable(ScreenRoute.PublishLinks.route) { PublishOrganiserLinksScreen(navController) }
        composable(ScreenRoute.PublishImage.route) { PublishImageScreen(navController) }
        composable(ScreenRoute.PublishAdditional.route) { PublishAdditionalInfoScreen(navController) }
        composable(ScreenRoute.PublishPreview.route) { PublishPreviewConfirmScreen(navController) }
        composable(ScreenRoute.MyListings.route) { MyListingsScreen(navController, onSelectTab) }
        composable(ScreenRoute.AccountSignedOut.route) { AccountSignedOutScreen(navController, onSelectTab) }
        composable(ScreenRoute.AccountSignedIn.route) { AccountSignedInScreen(navController, onSelectTab) }
        composable(ScreenRoute.AppearanceThemes.route) { AppearanceThemesScreen { navController.popBackStack() } }
        composable(ScreenRoute.LanguageSelection.route) { LanguageSelectionScreen { navController.popBackStack() } }
        composable(ScreenRoute.AccountDeletion.route) { AccountDeletionScreen { navController.popBackStack() } }
        composable(ScreenRoute.OfflineErrors.route) { OfflineAndErrorStatesScreen { navController.popBackStack() } }
        composable(ScreenRoute.FutureAddress.route) { FutureAddressProposalScreen { navController.popBackStack() } }
    }
}
```

## `eu/eventeu/ui/screens/OnboardingLanguageScreen.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.eventeu.ui.components.ElevatedSurfaceCard
import eu.eventeu.ui.components.EventEuPrimaryButton
import eu.eventeu.ui.theme.EventEuTokens

data class LanguageOption(val code: String, val englishName: String, val nativeName: String, val isRtl: Boolean = false)

val AllAppLanguages = listOf(
    LanguageOption("ar", "Arabic", "العربية", isRtl = true),
    LanguageOption("bg", "Bulgarian", "Български"),
    LanguageOption("ca", "Catalan", "Català"),
    LanguageOption("hr", "Croatian", "Hrvatski"),
    LanguageOption("cs", "Czech", "Čeština"),
    LanguageOption("da", "Danish", "Dansk"),
    LanguageOption("nl", "Dutch", "Nederlands"),
    LanguageOption("en", "English", "English"),
    LanguageOption("et", "Estonian", "Eesti"),
    LanguageOption("fi", "Finnish", "Suomi"),
    LanguageOption("fr", "French", "Français"),
    LanguageOption("de", "German", "Deutsch"),
    LanguageOption("el", "Greek", "Ελληνικά"),
    LanguageOption("hu", "Hungarian", "Magyar"),
    LanguageOption("it", "Italian", "Italiano"),
    LanguageOption("fa", "Persian", "فارسی", isRtl = true),
    LanguageOption("pl", "Polish", "Polski"),
    LanguageOption("pt", "Portuguese", "Português"),
    LanguageOption("ro", "Romanian", "Română"),
    LanguageOption("es", "Spanish", "Español"),
    LanguageOption("sv", "Swedish", "Svenska"),
    LanguageOption("tr", "Turkish", "Türkçe"),
    LanguageOption("uk", "Ukrainian", "Українська")
).sortedBy { it.englishName }

@Composable
fun OnboardingLanguageScreen(onContinue: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var selectedCode by remember { mutableStateOf("en") }
    val filtered = remember(query) {
        AllAppLanguages.filter {
            it.englishName.contains(query, ignoreCase = true) || it.nativeName.contains(query, ignoreCase = true)
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterLg)
        ) {
            Text("Welcome to EventEU", style = MaterialTheme.typography.displayLarge)
            Text(
                "Choose your preferred language to get started.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search language...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            ElevatedSurfaceCard(modifier = Modifier.weight(1f)) {
                LazyColumn {
                    items(filtered, key = { it.code }) { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCode = lang.code }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(lang.englishName, style = MaterialTheme.typography.titleMedium)
                                Text(lang.nativeName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selectedCode == lang.code) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            EventEuPrimaryButton(
                text = "Continue",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
```

## `eu/eventeu/ui/screens/DiscoverHomeScreen.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import eu.eventeu.ui.components.*
import eu.eventeu.ui.navigation.NavTab
import eu.eventeu.ui.navigation.ScreenRoute
import eu.eventeu.ui.theme.EventEuTokens

data class EventSummaryItem(
    val id: String,
    val category: String,
    val title: String,
    val scheduleLocation: String,
    val publisher: String,
    val cityCountry: String,
    val admission: AdmissionType,
    val hasPhoto: Boolean = false,
    val isFeaturedCarousel: Boolean = false
)

private data class StoryCategory(
    val label: String,
    val icon: ImageVector
)

private val StoryCategories = listOf(
    StoryCategory("All", Icons.Outlined.AutoAwesome),
    StoryCategory("Music", Icons.Outlined.MusicNote),
    StoryCategory("Art", Icons.Outlined.Palette),
    StoryCategory("Cinema", Icons.Outlined.Movie),
    StoryCategory("Theatre", Icons.Outlined.TheaterComedy),
    StoryCategory("Festivals", Icons.Outlined.Celebration),
    StoryCategory("Calls", Icons.Outlined.Campaign)
)

val SampleDiscoverEvents = listOf(
    EventSummaryItem("1", "Event · Music & Concerts", "Vienna Chamber Evening at Musikverein", "Sat, 19 Dec · 19:30 CET · Vienna, Austria", "Gesellschaft der Musikfreunde", "Vienna, Austria", AdmissionType.PAID, hasPhoto = true, isFeaturedCarousel = true),
    EventSummaryItem("2", "Event · Art & Galleries", "Travertine & Shadow: Winter Exhibition", "20 Dec · 10:00–18:00 · Lisbon, Portugal", "Museu Coleção Berardo", "Lisbon, Portugal", AdmissionType.FREE, hasPhoto = true),
    EventSummaryItem("3", "Announcement · Calls for Participation", "Central European Civic Design Open Call", "Expires 15 Jan · Vienna, Austria · Translated from German", "Architekturzentrum Wien", "Vienna, Austria", AdmissionType.FREE, hasPhoto = false),
    EventSummaryItem("4", "Event · Cinema & Film", "Prague Winter Short Film Retrospective", "21 Dec · 20:00 CET · Prague, Czechia", "Kino Lucerna", "Prague, Czechia", AdmissionType.DONATION, hasPhoto = true),
    EventSummaryItem("5", "Event · Business & Tech", "Nordic Civic Architecture Dialogue", "22 Dec · 18:00 CET · Copenhagen, Denmark", "Danish Architecture Center", "Copenhagen, Denmark", AdmissionType.FREE, hasPhoto = true)
)

@Composable
fun DiscoverHomeScreen(navController: NavController, onSelectTab: (NavTab) -> Unit) {
    var selectedCategory by remember { mutableStateOf("All") }
    var freeOnly by remember { mutableStateOf(true) }

    Scaffold(
        bottomBar = { EventEuBottomBar(selectedTab = NavTab.DISCOVER, onSelectTab = onSelectTab) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(top = EventEuTokens.GutterMd, bottom = EventEuTokens.GutterLg)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = EventEuTokens.PageMargin),
                    verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterMd)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("EventEU", style = MaterialTheme.typography.headlineLarge)
                        AssistChip(
                            onClick = { navController.navigate(ScreenRoute.ScopePicker.route) },
                            label = { Text("Vienna, AT") },
                            leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { navController.navigate(ScreenRoute.SearchFilters.route) },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = null)
                                Text("Search events, cities, venues...", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        FilledTonalIconButton(
                            onClick = { navController.navigate(ScreenRoute.SearchFilters.route) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Tune, contentDescription = "Open filters")
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = false, onClick = {}, label = { Text("Today") })
                        FilterChip(selected = false, onClick = {}, label = { Text("This Weekend") })
                        FilterChip(selected = freeOnly, onClick = { freeOnly = !freeOnly }, label = { Text("Free Admission") })
                    }
                }
            }

            // Instagram Story-Style Horizontal Category Rings
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = EventEuTokens.PageMargin, vertical = EventEuTokens.GutterMd),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(StoryCategories) { story ->
                        val isSelected = selectedCategory == story.label
                        Column(
                            modifier = Modifier
                                .width(64.dp)
                                .clickable { selectedCategory = story.label },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(story.icon, contentDescription = story.label, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                            Text(
                                text = story.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Instagram-Style Vertical Post Feed
            items(SampleDiscoverEvents, key = { it.id }) { event ->
                InstagramEventPostCard(
                    event = event,
                    onOpenDetails = { navController.navigate(ScreenRoute.EventDetails.route) },
                    onOpenPublisher = { navController.navigate(ScreenRoute.PublisherProfile.route) },
                    onOpenMap = { navController.navigate(ScreenRoute.MapDiscovery.route) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            item {
                Box(modifier = Modifier.padding(EventEuTokens.PageMargin)) {
                    GoogleAdBannerPlaceholder()
                }
            }
        }
    }
}

@Composable
private fun InstagramEventPostCard(
    event: EventSummaryItem,
    onOpenDetails: () -> Unit,
    onOpenPublisher: () -> Unit,
    onOpenMap: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(bottom = 16.dp)
    ) {
        // Post Header: Publisher avatar + name + city + AdmissionBadge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenPublisher),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = event.publisher.firstOrNull()?.uppercase() ?: "E",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.publisher,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = event.cityCountry,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            AdmissionBadge(type = event.admission)
        }

        // Media Stage: HorizontalPager carousel for featured post, 4:3 visual for photo posts, or editorial poster
        when {
            event.isFeaturedCarousel -> {
                val pagerState = rememberPagerState(pageCount = { 2 })
                Box(modifier = Modifier.fillMaxWidth()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                    ) { page ->
                        if (page == 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable(onClick = onOpenDetails),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Image, contentDescription = event.title, modifier = Modifier.size(44.dp))
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable(onClick = onOpenDetails)
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Programme & Venue", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Musikverein · Golden Hall", style = MaterialTheme.typography.headlineLarge)
                                    Text(event.scheduleLocation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("Swipe back for stage photo →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / 2",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            event.hasPhoto -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onOpenDetails),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = event.title, modifier = Modifier.size(40.dp))
                }
            }
            else -> {
                Surface(
                    onClick = onOpenDetails,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .shadow(2.dp, RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(event.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(event.title, style = MaterialTheme.typography.headlineLarge)
                        Text(event.scheduleLocation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.clickable(onClick = onOpenDetails),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = "Details", modifier = Modifier.size(22.dp))
                    Text("Details", style = MaterialTheme.typography.labelMedium)
                }
                Icon(
                    Icons.Outlined.LocationOn,
                    contentDescription = "View on map",
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onOpenMap),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Open →",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onOpenDetails)
            )
        }

        // Caption & Details (for photo / carousel posts)
        if (event.hasPhoto) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDetails)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = event.title,
                    style = if (event.isFeaturedCarousel) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleMedium
                )
                Text(
                    text = event.scheduleLocation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
```

## `eu/eventeu/ui/screens/GeographicScopePickerScreen.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.eventeu.ui.components.ElevatedSurfaceCard
import eu.eventeu.ui.components.EventEuPrimaryButton
import eu.eventeu.ui.components.EventEuTopBackBar
import eu.eventeu.ui.theme.EventEuTokens

val EuropeanCountries = listOf(
    "Albania", "Andorra", "Austria", "Belarus", "Belgium", "Bosnia and Herzegovina",
    "Bulgaria", "Croatia", "Cyprus", "Czechia", "Denmark", "Estonia", "Finland",
    "France", "Germany", "Greece", "Hungary", "Iceland", "Ireland", "Italy",
    "Kosovo", "Latvia", "Liechtenstein", "Lithuania", "Luxembourg", "Malta",
    "Moldova", "Monaco", "Montenegro", "Netherlands", "North Macedonia", "Norway",
    "Poland", "Portugal", "Romania", "San Marino", "Serbia", "Slovakia",
    "Slovenia", "Spain", "Sweden", "Switzerland", "Ukraine", "United Kingdom"
)

@Composable
fun GeographicScopePickerScreen(onBack: () -> Unit) {
    var countryQuery by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf("Austria") }
    var selectedCity by remember { mutableStateOf("Vienna") }
    val cities = remember(selectedCountry) {
        when (selectedCountry) {
            "Austria" -> listOf("Vienna", "Graz", "Linz", "Salzburg", "Innsbruck")
            "Germany" -> listOf("Berlin", "Munich", "Hamburg", "Cologne", "Frankfurt")
            "France" -> listOf("Paris", "Lyon", "Marseille", "Nice", "Bordeaux")
            else -> listOf("Capital City", "Central District")
        }
    }

    Scaffold(topBar = { EventEuTopBackBar("Geographic Scope", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterMd)
        ) {
            OutlinedTextField(
                value = countryQuery,
                onValueChange = { countryQuery = it },
                placeholder = { Text("Search 44 European countries...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Country", style = MaterialTheme.typography.titleMedium)
            ElevatedSurfaceCard(modifier = Modifier.weight(1f)) {
                LazyColumn {
                    items(EuropeanCountries.filter { it.contains(countryQuery, ignoreCase = true) }) { country ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCountry = country; selectedCity = cities.first() }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(country, style = MaterialTheme.typography.bodyLarge)
                            if (selectedCountry == country) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            Text("City", style = MaterialTheme.typography.titleMedium)
            ElevatedSurfaceCard(modifier = Modifier.height(160.dp)) {
                LazyColumn {
                    items(cities) { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCity = city }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(city, style = MaterialTheme.typography.bodyLarge)
                            if (selectedCity == city) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            EventEuPrimaryButton(text = "Apply Scope ($selectedCity)", onClick = onBack, modifier = Modifier.fillMaxWidth())
        }
    }
}
```

## `eu/eventeu/ui/screens/SearchAndFiltersScreen.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.eventeu.ui.components.EventEuPrimaryButton
import eu.eventeu.ui.components.EventEuSecondaryButton
import eu.eventeu.ui.components.EventEuTopBackBar
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun SearchAndFiltersScreen(onBack: () -> Unit) {
    var searchText by remember { mutableStateOf("") }
    var dateRange by remember { mutableStateOf("This Weekend") }
    var attendance by remember { mutableStateOf("In Person") }
    var admission by remember { mutableStateOf("Free") }

    Scaffold(
        topBar = { EventEuTopBackBar("Search & Filters", onBack) },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EventEuSecondaryButton(
                        text = "Clear",
                        onClick = { searchText = ""; dateRange = "Any"; attendance = "Any"; admission = "Any" },
                        modifier = Modifier.weight(1f)
                    )
                    EventEuPrimaryButton(text = "Apply Filters", onClick = onBack, modifier = Modifier.weight(1f))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterLg)
        ) {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Keyword, venue, organiser...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Date Range", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Today", "This Weekend", "This Month", "Any").forEach { opt ->
                    FilterChip(selected = dateRange == opt, onClick = { dateRange = opt }, label = { Text(opt) })
                }
            }

            Text("Attendance", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("In Person", "Online", "Hybrid").forEach { opt ->
                    FilterChip(selected = attendance == opt, onClick = { attendance = opt }, label = { Text(opt) })
                }
            }

            Text("Admission", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Free", "Donation", "Paid").forEach { opt ->
                    FilterChip(selected = admission == opt, onClick = { admission = opt }, label = { Text(opt) })
                }
            }
        }
    }
}
```

## `eu/eventeu/ui/screens/MapDiscoveryScreen.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import eu.eventeu.ui.components.*
import eu.eventeu.ui.navigation.NavTab
import eu.eventeu.ui.navigation.ScreenRoute
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun MapDiscoveryScreen(navController: NavController, onSelectTab: (NavTab) -> Unit) {
    Scaffold(
        bottomBar = { EventEuBottomBar(selectedTab = NavTab.MAP, onSelectTab = onSelectTab) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            // MapLibre + OSM container placeholder
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("MapLibre + OpenStreetMap View", style = MaterialTheme.typography.titleMedium)
                    Text("Listings without coordinates appear in Discover", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Selected Marker Summary Sheet (Instagram-Style Post Card)
            Surface(
                onClick = { navController.navigate(ScreenRoute.EventDetails.route) },
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = EventEuTokens.PageMargin, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .align(Alignment.CenterHorizontally)
                            .background(MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("G", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Event · Music & Concerts", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Sat, 19 Dec · 19:30 CET · Vienna", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        AdmissionBadge(type = AdmissionType.PAID)
                    }
                    Text("Vienna Chamber Evening at Musikverein", style = MaterialTheme.typography.headlineMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Listings without coordinates appear in Discover",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        EventEuPrimaryButton(
                            text = "Open Details",
                            onClick = { navController.navigate(ScreenRoute.EventDetails.route) }
                        )
                    }
                }
            }
        }
    }
}
```

## `eu/eventeu/ui/screens/EventDetailsScreen.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import eu.eventeu.ui.components.*
import eu.eventeu.ui.navigation.ScreenRoute
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun EventDetailsScreen(navController: NavController) {
    var showOriginal by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { 2 })

    Scaffold(
        topBar = {
            EventEuTopBackBar(
                title = "Event Details",
                onBack = { navController.popBackStack() },
                trailingAction = {
                    IconButton(onClick = {}, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterLg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                ) { page ->
                    if (page == 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = "Hero Image", modifier = Modifier.size(48.dp))
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Programme & Venue", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Musikverein · Brahms Hall", style = MaterialTheme.typography.headlineLarge)
                                Text("Doors open 18:45 · Concert starts 19:30 CET", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Swipe back for stage photo →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.8f)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / 2",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Event · Music & Concerts · Chamber", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                AdmissionBadge(type = AdmissionType.PAID)
            }

            Text("Vienna Chamber Evening at Musikverein", style = MaterialTheme.typography.displayLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (showOriginal) "Showing Original (German)" else "Translated from German",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { showOriginal = !showOriginal }) {
                    Text(if (showOriginal) "Show Translated" else "Show Original")
                }
            }

            Text(
                "An intimate winter chamber performance featuring works by Schubert, Brahms, and contemporary Central European composers in the historic Brahms Hall.",
                style = MaterialTheme.typography.bodyLarge
            )

            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sat, 19 Dec 2026 · 19:30 – 21:30 (CET)", style = MaterialTheme.typography.titleMedium)
                    Text("Musikverein (Brahms Hall), Vienna, Austria", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EventEuSecondaryButton(text = "Show on map", onClick = { navController.navigate(ScreenRoute.MapDiscovery.route) }, modifier = Modifier.weight(1f))
                        EventEuPrimaryButton(text = "Directions", onClick = {}, modifier = Modifier.weight(1f))
                    }
                }
            }

            ElevatedSurfaceCard(onClick = { navController.navigate(ScreenRoute.PublisherProfile.route) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("G", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Column {
                            Text("Publisher", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Gesellschaft der Musikfreunde", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Text("View profile", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }

            EventEuSecondaryButton(
                text = "Report event update",
                onClick = { navController.navigate(ScreenRoute.UpdateReport.route) },
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(
                onClick = { navController.navigate(ScreenRoute.ListingReport.route) },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Report inappropriate content", color = MaterialTheme.colorScheme.error)
            }

            GoogleAdBannerPlaceholder()
        }
    }
}
```

## `eu/eventeu/ui/screens/ReportingScreens.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.eventeu.ui.components.ElevatedSurfaceCard
import eu.eventeu.ui.components.EventEuPrimaryButton
import eu.eventeu.ui.components.EventEuSecondaryButton
import eu.eventeu.ui.components.EventEuTopBackBar
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun OrdinaryListingReportScreen(onBack: () -> Unit) {
    val reasons = listOf(
        "Spam or commercial solicitation",
        "Incorrect date, time, or venue",
        "Cancelled or postponed event",
        "Duplicate listing",
        "Inappropriate or offensive content",
        "Misleading pricing or admission",
        "Broken external link",
        "Other"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var note by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }

    Scaffold(topBar = { EventEuTopBackBar("Report Listing", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterMd)
        ) {
            if (submitted) {
                ElevatedSurfaceCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Report Submitted", style = MaterialTheme.typography.titleMedium)
                        Text("Thank you for helping keep EventEU accurate.", style = MaterialTheme.typography.bodyMedium)
                        EventEuPrimaryButton(text = "Done", onClick = onBack, modifier = Modifier.fillMaxWidth())
                    }
                }
            } else {
                Text("Select a reason", style = MaterialTheme.typography.titleMedium)
                ElevatedSurfaceCard {
                    reasons.forEach { reason ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedReason = reason }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedReason == reason, onClick = { selectedReason = reason })
                            Spacer(Modifier.width(8.dp))
                            Text(reason, style = MaterialTheme.typography.bodyMedium)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Additional details (optional)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EventEuSecondaryButton(text = "Cancel", onClick = onBack, modifier = Modifier.weight(1f))
                    EventEuPrimaryButton(text = "Submit Report", onClick = { submitted = true }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun EventUpdateReportScreen(onBack: () -> Unit) {
    var changeType by remember { mutableStateOf("Time or Date Change") }
    var proposedDetails by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }

    Scaffold(topBar = { EventEuTopBackBar("Report Event Update", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterMd)
        ) {
            if (submitted) {
                ElevatedSurfaceCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Update Request Sent", style = MaterialTheme.typography.titleMedium)
                        Text("Thank you for contributing an update.", style = MaterialTheme.typography.bodyMedium)
                        EventEuPrimaryButton(text = "Back", onClick = onBack, modifier = Modifier.fillMaxWidth())
                    }
                }
            } else {
                Text("Change Type", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Time or Date Change", "Venue Change", "Cancellation").forEach { type ->
                        FilterChip(selected = changeType == type, onClick = { changeType = type }, label = { Text(type) })
                    }
                }
                OutlinedTextField(
                    value = proposedDetails,
                    onValueChange = { proposedDetails = it },
                    label = { Text("Proposed correction details") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    label = { Text("Private contact email (never shown publicly)") },
                    modifier = Modifier.fillMaxWidth()
                )
                EventEuPrimaryButton(text = "Submit Update", onClick = { submitted = true }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
```

## `eu/eventeu/ui/screens/PublicPublisherProfileScreen.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import eu.eventeu.ui.components.AdmissionBadge
import eu.eventeu.ui.components.AdmissionType
import eu.eventeu.ui.components.ElevatedSurfaceCard
import eu.eventeu.ui.components.EventEuTopBackBar
import eu.eventeu.ui.navigation.ScreenRoute
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun PublicPublisherProfileScreen(navController: NavController) {
    Scaffold(topBar = { EventEuTopBackBar("Publisher Profile", { navController.popBackStack() }) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterLg)
        ) {
            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Gesellschaft der Musikfreunde", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Historic Viennese concert society presenting chamber music, orchestral evenings, and cultural recitals.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("https://musikverein.at", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }

            Text("Active Listings", style = MaterialTheme.typography.titleMedium)

            ElevatedSurfaceCard(onClick = { navController.navigate(ScreenRoute.EventDetails.route) }) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Event · Music & Concerts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Vienna Chamber Evening at Musikverein", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sat, 19 Dec · 19:30 CET · Vienna", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AdmissionBadge(type = AdmissionType.PAID)
                    }
                }
            }
        }
    }
}
```

## `eu/eventeu/ui/screens/PublishWizardScreensPart1.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import eu.eventeu.ui.components.*
import eu.eventeu.ui.navigation.ScreenRoute
import eu.eventeu.ui.theme.EventEuTokens

@Composable
private fun WizardScaffold(
    step: Int,
    title: String,
    nextLabel: String,
    onBack: () -> Unit,
    onNext: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = { EventEuTopBackBar("Step $step of 9", onBack) },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EventEuSecondaryButton(text = "Back", onClick = onBack)
                    EventEuPrimaryButton(text = nextLabel, onClick = onNext, modifier = Modifier.weight(1f))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterMd)
        ) {
            LinearProgressIndicator(progress = { step / 9f }, modifier = Modifier.fillMaxWidth())
            Text(title, style = MaterialTheme.typography.headlineLarge)
            content()
        }
    }
}

@Composable
fun PublishTypeCategoryScreen(navController: NavController) {
    var selectedType by remember { mutableStateOf("Event") }
    var selectedCategory by remember { mutableStateOf("Music & Concerts") }
    WizardScaffold(1, "Type & Category", "Next: Content", { navController.popBackStack() }, { navController.navigate(ScreenRoute.PublishContent.route) }) {
        Text("Listing Type", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Event", "Announcement", "Gathering").forEach { t ->
                FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
            }
        }
        Text("Category", style = MaterialTheme.typography.titleMedium)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Music & Concerts", "Art & Galleries", "Cinema & Film", "Business & Tech", "Community").forEach { c ->
                FilterChip(selected = selectedCategory == c, onClick = { selectedCategory = c }, label = { Text(c) })
            }
        }
    }
}

@Composable
fun PublishContentScreen(navController: NavController) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    WizardScaffold(2, "Event Content", "Next: Schedule", { navController.popBackStack() }, { navController.navigate(ScreenRoute.PublishSchedule.route) }) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title (3–160 characters)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description (10–10,000 characters)") },
            minLines = 5,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PublishScheduleScreen(navController: NavController) {
    var startDate by remember { mutableStateOf("2026-12-19") }
    var startTime by remember { mutableStateOf("19:30") }
    var timezone by remember { mutableStateOf("Europe/Vienna") }
    WizardScaffold(3, "Schedule & Timezone", "Next: Location", { navController.popBackStack() }, { navController.navigate(ScreenRoute.PublishLocation.route) }) {
        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start Time") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = timezone, onValueChange = { timezone = it }, label = { Text("IANA Timezone") }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun PublishLocationClassificationScreen(navController: NavController) {
    var selectedCountry by remember { mutableStateOf("Austria") }
    var customCity by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf("Vienna") }
    var venue by remember { mutableStateOf("Musikverein (Brahms Hall)") }
    var selectedAdmission by remember { mutableStateOf(AdmissionType.FREE) }

    WizardScaffold(4, "Location & Classification", "Next: Map Pin", { navController.popBackStack() }, { navController.navigate(ScreenRoute.PublishMap.route) }) {
        OutlinedTextField(value = selectedCountry, onValueChange = { selectedCountry = it }, label = { Text("Country (44 European Countries)") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = customCity, onValueChange = { customCity = it }, label = { Text("City (or add new)") }, modifier = Modifier.weight(1f))
            EventEuPrimaryButton(text = "Add", onClick = { if (customCity.isNotBlank()) { selectedCity = customCity; customCity = "" } })
        }
        Text("Selected City: $selectedCity", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text("Venue / place name (optional)") }, modifier = Modifier.fillMaxWidth())

        Text("Admission type", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(AdmissionType.FREE, AdmissionType.DONATION, AdmissionType.PAID).forEach { adm ->
                Box(modifier = Modifier.padding(vertical = 4.dp)) {
                    AdmissionBadge(type = adm)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdmissionType.entries.forEach { adm ->
                FilterChip(selected = selectedAdmission == adm, onClick = { selectedAdmission = adm }, label = { Text(adm.label) })
            }
        }
    }
}
```

## `eu/eventeu/ui/screens/PublishWizardScreensPart2.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import eu.eventeu.ui.components.*
import eu.eventeu.ui.navigation.ScreenRoute
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun PublishMapLocationScreen(navController: NavController) {
    Scaffold(
        topBar = { EventEuTopBackBar("Step 5 of 9", { navController.popBackStack() }) },
        bottomBar = {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EventEuSecondaryButton(text = "Back", onClick = { navController.popBackStack() })
                EventEuPrimaryButton(text = "Next: Links", onClick = { navController.navigate(ScreenRoute.PublishLinks.route) }, modifier = Modifier.weight(1f))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(EventEuTokens.PageMargin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Map Pin (Optional)", style = MaterialTheme.typography.headlineLarge)
            Box(
                modifier = Modifier.fillMaxWidth().height(260.dp).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Place, contentDescription = "Pin", modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun PublishOrganiserLinksScreen(navController: NavController) {
    var ticketUrl by remember { mutableStateOf("") }
    var websiteUrl by remember { mutableStateOf("") }
    Scaffold(
        topBar = { EventEuTopBackBar("Step 6 of 9", { navController.popBackStack() }) },
        bottomBar = {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EventEuSecondaryButton(text = "Back", onClick = { navController.popBackStack() })
                EventEuPrimaryButton(text = "Next: Image", onClick = { navController.navigate(ScreenRoute.PublishImage.route) }, modifier = Modifier.weight(1f))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(EventEuTokens.PageMargin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Organiser & Links", style = MaterialTheme.typography.headlineLarge)
            OutlinedTextField(value = ticketUrl, onValueChange = { ticketUrl = it }, label = { Text("External ticket URL (optional)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = websiteUrl, onValueChange = { websiteUrl = it }, label = { Text("Organiser website (optional)") }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun PublishImageScreen(navController: NavController) {
    var posterUrl by remember { mutableStateOf("") }
    var appliedUrl by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = { EventEuTopBackBar("Step 7 of 9", { navController.popBackStack() }) },
        bottomBar = {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EventEuSecondaryButton(text = "Back", onClick = { navController.popBackStack() })
                EventEuPrimaryButton(text = "Next: Additional Info", onClick = { navController.navigate(ScreenRoute.PublishAdditional.route) }, modifier = Modifier.weight(1f))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Primary Image (Optional)", style = MaterialTheme.typography.headlineLarge)
            ElevatedSurfaceCard {
                Box(modifier = Modifier.fillMaxWidth().height(180.dp).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(40.dp))
                        if (appliedUrl != null) {
                            Text("Online poster linked", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    EventEuSecondaryButton(text = "Change Image", onClick = {})
                    TextButton(onClick = {
                        appliedUrl = null
                        posterUrl = ""
                    }) { Text("Remove Image", color = MaterialTheme.colorScheme.error) }
                }
            }

            // Online Poster / Image Link Card
            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Online poster or image link (Optional)", style = MaterialTheme.typography.titleMedium)
                    Text("Paste a direct link to an online poster or event image.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = posterUrl,
                            onValueChange = { posterUrl = it },
                            placeholder = { Text("https://example.com/poster.jpg") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        EventEuPrimaryButton(
                            text = "Apply",
                            onClick = {
                                val trimmed = posterUrl.trim()
                                if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
                                    appliedUrl = trimmed
                                }
                            }
                        )
                    }
                    if (appliedUrl != null) {
                        Text("Applied: $appliedUrl", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun PublishAdditionalInfoScreen(navController: NavController) {
    var doorTime by remember { mutableStateOf("") }
    var wheelchairAccessible by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { EventEuTopBackBar("Step 8 of 9", { navController.popBackStack() }) },
        bottomBar = {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EventEuSecondaryButton(text = "Back", onClick = { navController.popBackStack() })
                EventEuPrimaryButton(text = "Next: Preview", onClick = { navController.navigate(ScreenRoute.PublishPreview.route) }, modifier = Modifier.weight(1f))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(EventEuTokens.PageMargin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Additional Info (Optional)", style = MaterialTheme.typography.headlineLarge)
            OutlinedTextField(value = doorTime, onValueChange = { doorTime = it }, label = { Text("Door time (e.g., 18:45)") }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = wheelchairAccessible, onCheckedChange = { wheelchairAccessible = it })
                Text("Wheelchair accessible")
            }
        }
    }
}

@Composable
fun PublishPreviewConfirmScreen(navController: NavController) {
    var published by remember { mutableStateOf(false) }
    Scaffold(
        topBar = { EventEuTopBackBar("Step 9 of 9", { navController.popBackStack() }) },
        bottomBar = {
            if (!published) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EventEuSecondaryButton(text = "Back", onClick = { navController.popBackStack() })
                    EventEuPrimaryButton(text = "Publish Listing", onClick = { published = true }, modifier = Modifier.weight(1f))
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(EventEuTokens.PageMargin), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Preview & Confirm", style = MaterialTheme.typography.headlineLarge)
            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Event · Music & Concerts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        AdmissionBadge(type = AdmissionType.PAID)
                    }
                    Text("Vienna Chamber Evening at Musikverein", style = MaterialTheme.typography.headlineLarge)
                    Text("Sat, 19 Dec 2026 · 19:30–21:30 (Europe/Vienna)", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (published) {
                Text("Your listing is now live!", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
```

## `eu/eventeu/ui/screens/MyListingsScreen.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import eu.eventeu.ui.components.*
import eu.eventeu.ui.navigation.NavTab
import eu.eventeu.ui.navigation.ScreenRoute
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun MyListingsScreen(navController: NavController, onSelectTab: (NavTab) -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = { EventEuBottomBar(selectedTab = NavTab.MY_LISTINGS, onSelectTab = onSelectTab) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(vertical = EventEuTokens.GutterLg)
        ) {
            item {
                Text(
                    "My Listings",
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.padding(horizontal = EventEuTokens.PageMargin, vertical = EventEuTokens.GutterSm)
                )
            }

            // Listing Post Card 1 (Photo)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("G", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Event · Music & Concerts", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Vienna · Published", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        AdmissionBadge(type = AdmissionType.PAID)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { navController.navigate(ScreenRoute.EventDetails.route) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = "Vienna Chamber Evening", modifier = Modifier.size(40.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { navController.navigate(ScreenRoute.EventDetails.route) }) { Text("Open") }
                        TextButton(onClick = { navController.navigate(ScreenRoute.PublishType.route) }) { Text("Edit", color = MaterialTheme.colorScheme.onSurface) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { showDeleteDialog = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Vienna Chamber Evening at Musikverein", style = MaterialTheme.typography.headlineLarge)
                        Text("19 Dec · Vienna, Austria", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Listing Post Card 2 (Editorial Poster)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("L", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Announcement · Community", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Lisbon · Active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        AdmissionBadge(type = AdmissionType.FREE)
                    }
                    Surface(
                        onClick = { navController.navigate(ScreenRoute.EventDetails.route) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .shadow(2.dp, RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Announcement · Community", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text("Lisbon Civic Architecture Open Call", style = MaterialTheme.typography.headlineLarge)
                            Text("Expires in 30 days · Lisbon, Portugal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { navController.navigate(ScreenRoute.EventDetails.route) }) { Text("Open") }
                        TextButton(onClick = { navController.navigate(ScreenRoute.PublishType.route) }) { Text("Edit", color = MaterialTheme.colorScheme.onSurface) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { showDeleteDialog = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            item {
                Box(modifier = Modifier.padding(EventEuTokens.PageMargin)) {
                    GoogleAdBannerPlaceholder()
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete listing?") },
            text = { Text("This permanently removes the listing from EventEU. This action cannot be undone.") },
            confirmButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }
}
```

## `eu/eventeu/ui/screens/AccountScreens.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import eu.eventeu.ui.components.*
import eu.eventeu.ui.navigation.NavTab
import eu.eventeu.ui.navigation.ScreenRoute
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun AccountSignedOutScreen(navController: NavController, onSelectTab: (NavTab) -> Unit) {
    Scaffold(
        bottomBar = { EventEuBottomBar(selectedTab = NavTab.ACCOUNT, onSelectTab = onSelectTab) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterLg)
        ) {
            Text("Account", style = MaterialTheme.typography.headlineLarge)
            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Sign in to EventEU", style = MaterialTheme.typography.titleMedium)
                    Text("Publish events, manage your listings, and sync preferences across devices.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    EventEuPrimaryButton(
                        text = "Sign in with Google",
                        onClick = { navController.navigate(ScreenRoute.AccountSignedIn.route) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            AccountSettingsLinks(navController)
            GoogleAdBannerPlaceholder()
        }
    }
}

@Composable
fun AccountSignedInScreen(navController: NavController, onSelectTab: (NavTab) -> Unit) {
    var displayName by remember { mutableStateOf("Elena Rossi") }
    var bio by remember { mutableStateOf("Cultural curator & chamber music organiser in Vienna.") }

    Scaffold(
        bottomBar = { EventEuBottomBar(selectedTab = NavTab.ACCOUNT, onSelectTab = onSelectTab) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterLg)
        ) {
            Text("Account", style = MaterialTheme.typography.headlineLarge)

            ElevatedSurfaceCard {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(displayName, style = MaterialTheme.typography.titleMedium)
                        Text("elena.rossi@example.eu", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { navController.navigate(ScreenRoute.AccountSignedOut.route) }) { Text("Sign out") }
                }
            }

            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Public Publisher Profile", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    EventEuPrimaryButton(text = "Save Profile", onClick = {}, modifier = Modifier.fillMaxWidth())
                }
            }

            AccountSettingsLinks(navController)

            TextButton(
                onClick = { navController.navigate(ScreenRoute.AccountDeletion.route) },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Delete Account", color = MaterialTheme.colorScheme.error)
            }

            GoogleAdBannerPlaceholder()
        }
    }
}

@Composable
private fun AccountSettingsLinks(navController: NavController) {
    ElevatedSurfaceCard {
        val rows = listOf(
            "Appearance & Themes" to ScreenRoute.AppearanceThemes.route,
            "Language Selection" to ScreenRoute.LanguageSelection.route,
            "Offline & Error States" to ScreenRoute.OfflineErrors.route,
            "Complete Address Proposal" to ScreenRoute.FutureAddress.route
        )
        rows.forEachIndexed { index, (label, route) ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { navController.navigate(route) }.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                Icon(Icons.Outlined.ChevronRight, contentDescription = null)
            }
            if (index < rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
```

## `eu/eventeu/ui/screens/SettingsScreens.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.eventeu.ui.components.*
import eu.eventeu.ui.theme.BrightnessMode
import eu.eventeu.ui.theme.EventEuThemePreset
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun AppearanceThemesScreen(onBack: () -> Unit) {
    var selectedMode by remember { mutableStateOf(BrightnessMode.DARK) }
    var selectedPreset by remember { mutableStateOf(EventEuThemePreset.OBSIDIAN_GOLD) }

    Scaffold(topBar = { EventEuTopBackBar("Appearance & Themes", onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(EventEuTokens.GutterLg)
        ) {
            Text("Brightness mode", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrightnessMode.entries.forEach { mode ->
                    FilterChip(selected = selectedMode == mode, onClick = { selectedMode = mode }, label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }

            Text("Colour theme", style = MaterialTheme.typography.titleMedium)
            EventEuThemePreset.entries.forEach { preset ->
                Surface(
                    onClick = { selectedPreset = preset },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (selectedPreset == preset) 2.dp else 1.dp, if (selectedPreset == preset) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(preset.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(preset.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EventEuSecondaryButton(text = "Cancel", onClick = onBack, modifier = Modifier.weight(1f))
                EventEuPrimaryButton(text = "Save", onClick = onBack, modifier = Modifier.weight(1f))
            }
            GoogleAdBannerPlaceholder()
        }
    }
}

@Composable
fun LanguageSelectionScreen(onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var selectedCode by remember { mutableStateOf("en") }

    Scaffold(topBar = { EventEuTopBackBar("Language", onBack) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(EventEuTokens.PageMargin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search languages...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ElevatedSurfaceCard(modifier = Modifier.weight(1f)) {
                LazyColumn {
                    items(AllAppLanguages.filter { it.englishName.contains(query, ignoreCase = true) || it.nativeName.contains(query, ignoreCase = true) }, key = { it.code }) { lang ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { selectedCode = lang.code }.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(lang.englishName, style = MaterialTheme.typography.titleMedium)
                                Text(lang.nativeName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selectedCode == lang.code) Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EventEuSecondaryButton(text = "Cancel", onClick = onBack, modifier = Modifier.weight(1f))
                EventEuPrimaryButton(text = "Save", onClick = onBack, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun AccountDeletionScreen(onBack: () -> Unit) {
    var confirmed by remember { mutableStateOf(false) }

    Scaffold(topBar = { EventEuTopBackBar("Delete Account", onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Before you go", style = MaterialTheme.typography.titleMedium)
                    Text("Deleting your account removes your profile and active listings from EventEU. Thank you for being part of our community—you are always welcome back anytime.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { confirmed = !confirmed }) {
                Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                Text("I understand my listings and profile will be removed.", style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EventEuSecondaryButton(text = "Cancel", onClick = onBack, modifier = Modifier.weight(1f))
                Button(
                    onClick = onBack,
                    enabled = confirmed,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Delete Account")
                }
            }
        }
    }
}
```

## `eu/eventeu/ui/screens/SystemAndProposalScreens.kt`

```kotlin
package eu.eventeu.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.eventeu.ui.components.ElevatedSurfaceCard
import eu.eventeu.ui.components.EventEuPrimaryButton
import eu.eventeu.ui.components.EventEuTopBackBar
import eu.eventeu.ui.theme.EventEuTokens

@Composable
fun OfflineAndErrorStatesScreen(onBack: () -> Unit) {
    Scaffold(topBar = { EventEuTopBackBar("Offline & Error States", onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("You are offline", style = MaterialTheme.typography.titleMedium)
                    Text("Showing cached listings. Connect to refresh.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Image upload failed", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                    Text("File exceeds max 2 MB limit.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Map unavailable", style = MaterialTheme.typography.titleMedium)
                    Text("Switch to Discover feed to browse listings.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun FutureAddressProposalScreen(onBack: () -> Unit) {
    var country by remember { mutableStateOf("Austria") }
    var city by remember { mutableStateOf("Vienna") }
    var customCity by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("Near Musikverein / Karlsplatz") }

    Scaffold(topBar = { EventEuTopBackBar("Complete Address", onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(EventEuTokens.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Complete Address & Contact", style = MaterialTheme.typography.headlineLarge)
            ElevatedSurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country (44 European Countries)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = customCity, onValueChange = { customCity = it }, label = { Text("City (or type & add)") }, modifier = Modifier.weight(1f))
                        EventEuPrimaryButton(text = "Add", onClick = { if (customCity.isNotBlank()) { city = customCity; customCity = "" } })
                    }
                    Text("Selected City: $city", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(value = landmark, onValueChange = { landmark = it }, label = { Text("Well-known places or easier to find") }, modifier = Modifier.fillMaxWidth())
                }
            }
            EventEuPrimaryButton(text = "Save Address", onClick = onBack, modifier = Modifier.fillMaxWidth())
        }
    }
}
```

