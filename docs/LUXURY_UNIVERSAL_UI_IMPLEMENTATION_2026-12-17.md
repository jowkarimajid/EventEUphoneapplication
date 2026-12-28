# EventEU Android — Luxury Universal UI implementation

> **History.** Since 2026-12-26 the controls and movement follow iOS (`ui/apple/`, pull request 45). Present state:
> [PROJECT_STATUS.md](PROJECT_STATUS.md).

- **Production date:** 2026-12-17
- **Reference source:** `17_eventeu_android_ui_ux_system/`
- **Target:** Native Kotlin + Jetpack Compose implementation in the existing EventEU Android application
- **Branch:** `feature/luxury-universal-ui-complete-20261217`

## Implementation rules

This implementation translates the 26 reference screens into the existing Android application. It does not replace the real app with the standalone sample in `all_kotlin_compose_code_complete_single_file.md`: that sample has a separate package, demo navigation and placeholder data. Existing Google authentication, application ID, repositories, ViewModels, Room database, offline sync, API contracts, map, ads, listing publication and edit flows remain the source of truth.

The visual system uses the five existing persisted palette IDs (Obsidian Gold, Midnight Electric, Ivory & Forest, Sunset Pop and Emerald Prestige), the existing Light / Dark / System modes, Inter for Latin UI and Vazirmatn for RTL scripts. A shared editorial component set provides page headings, section headings, bordered panels and publishing progress.

## Screen-by-screen delivery map

| Reference | Screen | Android destination / component | Delivery treatment |
|---|---|---|---|
| 00 | First-launch language selection | `ui/onboarding/OnboardingLanguageScreen.kt` | Native searchable language selection; system language is the initial choice; saved once in DataStore. |
| 01 | Discover home | `ui/discover/DiscoverScreen.kt` | Location-first header, separate country/city controls, editorial feed hierarchy and existing live/offline feed. |
| 02 | Geographic scope picker | `ui/discover/ScopePicker.kt` | Guided country-then-city selector, current discovery scope and cached reference data. |
| 03 | Search & filters | `DiscoverFiltersDialog` in `DiscoverScreen.kt` | Full-screen filter page: date presets, listing type, admission, attendance and content language; wired to API and parameterized Room query. |
| 04 | Map discovery | `ui/map/MapScreen.kt` | MapLibre remains operational; marker accent follows the active palette and map carries its own location header. |
| 05 | Event details | `ui/detail/DetailScreen.kt` | Editorial title and metadata sections; image, translation, publisher, location, accessibility, contact and outbound actions preserved. |
| 06 | Ordinary listing report | `ReportDialog` in `DetailScreen.kt` | Editorial reason panel and explanation field; existing moderation API retained. |
| 07 | Event Update Report | `ui/detail/UpdateReportScreen.kt` | Privacy note, event-change form and protected contact panel; sign-in and submission rules retained. |
| 08 | Public publisher profile | `ui/publisher/PublisherScreen.kt` | Editorial publisher panel and active-listing hierarchy; existing public profile API retained. |
| 09 | Publish type & category | `PublishScreen` — `Step.TYPE` | Existing category/subcategory and type selection retained in the nine-step wizard. |
| 10 | Publish content | `PublishScreen` — `Step.TEXT` | Existing title, description, language and tags remain connected to validation/API. |
| 11 | Publish schedule | `PublishScreen` — `Step.DATE` | Existing dates, time zone and expiry selection retained. |
| 12 | Publish location classification | `PublishScreen` — `Step.PLACE` | Existing country/city, location name, address, attendance and admission inputs retained. |
| 13 | Publish map location | `PublishScreen` — `Step.MAP` | Existing optional MapLibre location picker retained. |
| 14 | Publish organiser & links | `PublishScreen` — `Step.LINKS` | Existing organiser, website, registration, ticket, sales, refund and public-contact fields retained. |
| 15 | Publish image | `PublishScreen` — `Step.IMAGE` | Existing single-image upload, alt text and caption flow retained. |
| 16 | Publish additional information | `PublishScreen` — `Step.DETAILS` | Existing Go/API-backed event details retained (age, venue type, parking, accessibility, transport and facilities). |
| 17 | Publish preview & confirm | `PublishScreen` — `Step.PREVIEW` | Existing preview, server validation errors and create/update action retained. |
| 18 | My Listings | `ui/mylistings/MyListingsScreen.kt` | Editorial page heading; live list, edit, delete, refresh and sign-in actions retained. |
| 19 | Account — signed out | `AccountScreen` / shared `SignInPrompt` | Shared editorial Google sign-in panel used by account, My Listings, publishing and update-report entry points. |
| 20 | Account — signed in | `ui/account/AccountScreen.kt` | Profile editor panel, discovery scope, offline sync, language, translation preference, appearance, ad controls and account actions retained. |
| 21 | Appearance themes | `ui/account/AppearanceSection.kt`, `ui/theme/Theme.kt` | Five reference palettes and Light / Dark / System; persisted IDs remain backward-compatible. |
| 22 | Language selection | `LanguagePickerDialog` in `AccountScreen.kt` | Searchable list using the app's supported UI-language catalogue. |
| 23 | Account deletion | `AccountScreen.kt` | Editorial confirmation heading; explicit typed confirmation and existing delete-account API retained. |
| 24 | Offline & error states | `ui/components/Common.kt` | Unified editorial empty/error/offline state panel; network and retry behavior retained. |
| 25 | Future structured address/contact proposal | Not enabled in this delivery | Kept as a future contract proposal. No unsupported address schema or API behavior is invented. Existing supported event contact fields remain available in the publishing flow. |

## API and offline consistency

The new discovery filters use the current API query parameters: `type`, `admission`, `attendance`, `language`, `when`, `sort` and `tz`. Equivalent predicates are applied to the Room cache. The local date windows match the Go backend semantics, including Friday-evening weekend boundaries and the same local date in the following month.

The backend's current Go listing model and service support event detail and public contact fields. The future structured address proposal in screen 25 is deliberately not treated as an implemented endpoint or database contract.

## Validation

GitHub Actions is configured to run `testDebugUnitTest` and `assembleDebug` on this branch's pull request. The Debug APK artifact is retained for seven days after a successful workflow. CI results must be recorded with the pull request; this document does not claim that a build or test passed before the workflow reports it.

## Operational safety

- No production VPS deployment or backend migration is part of this UI branch.
- No Google OAuth client IDs, package/application IDs, Room schema or persisted theme IDs are changed.
- No production release or APK publication is performed by this branch.
