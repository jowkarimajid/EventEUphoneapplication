# EventEU — Luxury Universal UI implementation

This document records the native Android implementation of the supplied Stitch design package.

## Source package and implementation approach

The supplied ZIP includes both the Stitch HTML/Tailwind visual references and a separate Kotlin/Jetpack Compose source bundle (`all_kotlin_compose_code_complete_single_file.md`) covering the 26 screen concepts, shared components, theme, navigation, Gradle examples, and manifest. The supplied Kotlin bundle is a standalone prototype, not a drop-in replacement for this repository. It uses a different namespace/application ID (`eu.eventeu`), a reduced dependency set, a separate `MainActivity` with hard-coded theme/first-launch state, static sample event data, placeholder map/ad components, and a five-tab navigation variant with `Share events` rather than the production app's `Publish` destination. Its Gradle files and manifest must not overwrite this app's existing configuration. The bundle is therefore used as a detailed screen/component/visual reference; the production app remains the existing native Kotlin + Jetpack Compose + Material 3 implementation connected to its real Go API, Room cache, authentication, publishing, reports, ads/consent, and sync logic.

Existing API, authentication, Room cache, publishing rules, moderation/reporting, ads/consent, and navigation behavior are preserved. UI work must not introduce new business features or alter server data contracts. Prototype-only sample content and placeholder components are never copied into production.

## Brand direction

- Direction D: Luxury Universal.
- Default palette: Obsidian Gold.
- Visual language: premium European editorial, restrained champagne/bronze accents, tonal surfaces, hairline borders, clear hierarchy, and real listing photography.
- No glassmorphism, decorative gradients, neon effects, fabricated ratings, or social/ticketing features.
- 4dp spacing scale, 48dp minimum interactive targets, 12–20dp surface corners, reduced-motion awareness, and WCAG AA text contrast.
- Existing Inter and Vazirmatn font assets are used for body/UI text. Editorial display headings use the platform serif family as a robust fallback until the exact Crimson Pro font asset is added. Monospace is reserved for technical values such as coordinates/time zones.

## Theme preference compatibility

The existing DataStore values are intentionally retained so existing installations do not lose their saved appearance choice:

| Existing stored ID | New visible name |
|---|---|
| `teal` | Obsidian Gold (default) |
| `ocean` | Midnight Electric |
| `violet` | Ivory & Forest |
| `sunset` | Sunset Pop |
| `berry` | Emerald Prestige |

Each palette supports Light, Dark, and System mode. Changing the visible name or palette does not reset the stored preference. Sunset Pop's interactive light-mode primary is slightly darkened from the decorative reference hue to maintain WCAG AA contrast.

## Native screen mapping

| Design references | Existing Compose destination |
|---|---|
| 00 First Launch Language | Existing language/application locale flow |
| 01 Discover | `ui/discover/DiscoverScreen.kt` |
| 02 Geographic Scope | `ui/discover/ScopePicker.kt` |
| 03 Search & Filters | Existing Discover filters and query state |
| 04 Map Discovery | `ui/map/MapScreen.kt` |
| 05 Event Details | `ui/detail/DetailScreen.kt` |
| 06 Listing Report / 07 Update Report | `ui/detail/DetailScreen.kt`, `UpdateReportScreen` |
| 08 Publisher Profile | `ui/publisher/PublisherScreen.kt` |
| 09–17 Publish Wizard | `ui/publish/PublishScreen.kt` and existing form components |
| 18 My Listings | `ui/mylistings/MyListingsScreen.kt` |
| 19–20 Account | `ui/account/AccountScreen.kt` |
| 21 Appearance | `ui/account/AppearanceSection.kt` |
| 22 Language | Existing Android per-app locale picker |
| 23 Account Deletion | Existing Account deletion confirmation flow |
| 24 Offline / Error States | Existing shared message/offline/sync components |
| 25 Structured Address Proposal | Future proposal only; not enabled by this UI refresh |

## Implemented in this change set

- Replace the five old visible palette identities with the five approved Luxury Universal palettes while retaining legacy preference IDs.
- Make Obsidian Gold the default palette for new installs and preserve Light/Dark/System behavior.
- Apply editorial serif typography to display/headline hierarchy while keeping Inter/Vazirmatn for readable UI copy.
- Add an EventEU lettermark and editorial brand header on Discover.
- Refine the bottom navigation and surface colors.
- Refine Discover search field, listing cards, badges, Event Details title and publishing wizard surfaces.
- Rebuild Appearance as five descriptive selectable theme cards with three-way brightness mode.
- Group Account controls into consistent bordered surfaces.
- Make MapLibre event marker color follow the selected palette.
- Use the supplied Compose source bundle to cross-check screen hierarchy, component roles, palette intent, and screen coverage without replacing production infrastructure or binding mock data.

## Explicitly not changed

- API routes or request/response models.
- Database schema, migrations, production server, or deployment.
- Google Sign-In, user/profile privacy, publishing validation, reporting, image limits, AdMob/UMP policy, or offline synchronization semantics.
- Primary navigation destinations: Discover, Map, Publish, My Listings, Account.
- No public exposure of private account email/phone.
- No new DOB/age profile, chat, likes, social feed, attendee list, checkout, ticket payment, subscription, or in-app navigation.

## Verification required

Run the Android GitHub Actions workflow for unit tests and `assembleDebug`. Review theme contrast tests and validate screens at 360x800, 390x844, 412x915, and 430x932 dp, including RTL locales. This PR must not be merged or deployed until CI is green and the UI has been reviewed on an Android device/emulator.
