# EventEU — Jetpack Compose Kotlin Implementation (All 26 Screens)

All Jetpack Compose source files have been generated under `kotlin/eu/eventeu/ui/` matching the `DESIGN.md` tokens, 5-theme Material 3 system, 5-tab navigation (`Share events`, `Map`, `Discover` centered, `My Listings`, `Account`), `Free` (100% gold + black) / `Donation` (70%) / `Paid` (50%) badge hierarchy, and the online poster link input on Step 7.

## Generated Files

| Layer / Screens | File Path |
| :--- | :--- |
| **Root Gradle Settings & Plugins** | `kotlin/settings.gradle.kts`, `kotlin/root.build.gradle.kts` |
| **Android Manifest (RTL, Network, Launcher)** | `kotlin/AndroidManifest.xml` |
| **Gradle Configuration (Compose BOM, Material 3, Navigation)** | `kotlin/build.gradle.kts` |
| **App Entry Point (`ComponentActivity` + `EventEuTheme`)** | `kotlin/eu/eventeu/MainActivity.kt` |
| **Theme & Tokens (5 Themes, Light/Dark/System)** | `kotlin/eu/eventeu/ui/theme/EventEuTheme.kt` |
| **Shared Components (`AdmissionBadge`, Cards, Buttons, Bars)** | `kotlin/eu/eventeu/ui/components/EventEuComponents.kt` |
| **Navigation Graph (Routes 00–25)** | `kotlin/eu/eventeu/ui/navigation/EventEuNavGraph.kt` |
| **00 First Launch: Language Selection** | `kotlin/eu/eventeu/ui/screens/OnboardingLanguageScreen.kt` |
| **01 Discover / Home** | `kotlin/eu/eventeu/ui/screens/DiscoverHomeScreen.kt` |
| **02 Geographic Scope Picker** | `kotlin/eu/eventeu/ui/screens/GeographicScopePickerScreen.kt` |
| **03 Search & Filters** | `kotlin/eu/eventeu/ui/screens/SearchAndFiltersScreen.kt` |
| **04 Map Discovery** | `kotlin/eu/eventeu/ui/screens/MapDiscoveryScreen.kt` |
| **05 Event Details** | `kotlin/eu/eventeu/ui/screens/EventDetailsScreen.kt` |
| **06 Listing Report & 07 Update Report** | `kotlin/eu/eventeu/ui/screens/ReportingScreens.kt` |
| **08 Public Publisher Profile** | `kotlin/eu/eventeu/ui/screens/PublicPublisherProfileScreen.kt` |
| **09–12 Publish Wizard (Part 1)** | `kotlin/eu/eventeu/ui/screens/PublishWizardScreensPart1.kt` |
| **13–17 Publish Wizard (Part 2, incl. Online Poster Link)** | `kotlin/eu/eventeu/ui/screens/PublishWizardScreensPart2.kt` |
| **18 My Listings** | `kotlin/eu/eventeu/ui/screens/MyListingsScreen.kt` |
| **19 Signed Out & 20 Signed In Account** | `kotlin/eu/eventeu/ui/screens/AccountScreens.kt` |
| **21 Appearance, 22 Language, 23 Account Deletion** | `kotlin/eu/eventeu/ui/screens/SettingsScreens.kt` |
| **24 Offline/Errors (2 MB limit) & 25 Complete Address** | `kotlin/eu/eventeu/ui/screens/SystemAndProposalScreens.kt` |
