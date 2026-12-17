# EventEU — Jetpack Compose Implementation Handoff (Deliverable H)

## Architecture & Token Mapping
- **Compose Foundation:** Material 3 (`MaterialTheme` colorScheme mapped directly to `DESIGN.md` light/dark tokens for all 5 themes).
- **Typography:** `CrimsonPro` (Display/Headline), `Inter` (Body/Title/Label) with `Vazirmatn` fallback for `fa`, `ar`, `ur` locales, `SourceCodePro` (Monospace).
- **Spacing & Touch Targets:** 4dp grid (`4.dp`, `8.dp`, `12.dp`, `16.dp`, `24.dp`, `32.dp`). Minimum interactive target `48.dp` (`Modifier.defaultMinSize(minHeight = 48.dp)`).
- **RTL/LTR:** Use `Arrangement.Start` / `Modifier.padding(start = ...)` and `LocalLayoutDirection` (`LayoutDirection.Rtl` for `ar`, `fa`, `ur`). Do not mirror universal icons (clock, map pin, check).

## Screen-by-Screen Handoff Summary

| Screen | Purpose & Navigation | Key Components | States & Responsive / RTL Notes |
| :--- | :--- | :--- | :--- |
| **01 Discover** | Primary editorial feed; Destination 1 | Top scope pill, Search bar, Quick filter chips, Category scroller, Featured & Compact Event Cards, Native Ad card, Bottom Nav | Loading shimmer, No scope prompt, Empty results, Offline banner, Syncing/Sync error, Image fallback, Translation fallback, Ad shown/hidden |
| **02 Scope Picker** | Select country & city | Searchable country/city list, current selection badge | Empty filter state, loading |
| **03 Search & Filters** | Full query & attribute filtering | Search input, Date/Attendance/Admission chips, progressive Advanced accordion, Apply/Clear bar | Active filter count badge, Empty, Error |
| **04 Map Discovery** | MapLibre + OSM event browsing; Destination 2 | MapLibre view, cluster/pin markers, shared filter bar, bottom event summary sheet | Map unavailable fallback, No-coords exclusion note |
| **05 Event Details** | Full listing inspection | Hero image (0–1), title, badges, schedule/timezone, venue/map action, external links, translation bar, future metadata block | Translation in progress/unavailable, Show Original toggle, Admin-only Update Report button |
| **06 Listing Report** | Report listing dialog/sheet | 8 reason radio items, optional multiline note, Submit/Cancel | Success, Duplicate report, Error |
| **07 Update Report** | Admin-listing correction (Google Auth) | Change type selector, proposed fields, private email/phone with privacy notice | Signed-out Google Sign-In prompt, Validation, Loading, Success, Error |
| **08 Publisher Profile** | Public publisher view | Display name, bio, website, active listings | Empty active listings state; private email/phone strictly omitted |
| **09–17 Publish Wizard** | 9-step listing creation; Destination 3 | Stepper header, selection cards, validated inputs, IANA timezone/date pickers, optional MapLibre pin, single image picker, collapsible future section, live preview | Signed-out gate, inline validation (3–160 title, 10–10000 desc, <=365d future), upload progress/error, publish confirmation |
| **18 My Listings** | Manage own listings; Destination 4 | Action cards (Open, Edit, Delete) | Loading, Empty, Offline read-only notice, Delete dialog, Success/Error |
| **19–20 Account** | Auth & Settings; Destination 5 | Google Sign-In card (out); Grouped settings & profile editor (in), rewarded ad card, legal links | Save loading/success, sync status |
| **21 Appearance** | 5-theme & Light/Dark/System picker | 5 theme preview cards, 3-way mode segmented control | Instant live preview |
| **22 Language** | ~59 languages + RTL/LTR | Search bar, native script list, System default | Automatic `LayoutDirection` switch |
| **23 Account Deletion** | Permanent account removal | Consequences list, confirmation checkbox/button, Delete/Cancel | Loading, Success, Failure |
| **24 Offline & Errors** | Unified system states catalogue | Offline banner, Sync status, Empty/Error/Permission/Map/Upload templates | Consistent across all 5 themes |
| **25 Future Address** | PR #20 structured address proposal | 5 progressive collapsible sections (22 fields) | Clearly badged as Draft Proposal |
