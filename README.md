# EventEU Android

Native Android app for [EventEU](https://eventeu.online), the free European event directory.

To work on the code start with [CLAUDE.md](CLAUDE.md). Versions, decisions and open items:
[docs/PROJECT_STATUS.md](docs/PROJECT_STATUS.md). The section numbers below refer to the original specification,
[EVENTEU_MASTER_SPECIFICATION_v2.0.md](https://github.com/jowkarimajid/RUST_EventEU_backend-/blob/main/docs/EVENTEU_MASTER_SPECIFICATION_v2.0.md)
in the backend repository.

Kotlin · Jetpack Compose · Room · WorkManager · Credential Manager (Google Sign-In) · MapLibre Native ·
ML Kit on-device translation · AdMob + UMP. No Firebase, no Google Maps SDK.

## What is in the app

| Spec | Implementation |
|---|---|
| §21.4 navigation | Five tabs: Discover, Map, Publish, My Listings, Account |
| §21.5 Discover | Country/city scope, search, Today / This weekend / This month / This season / This year, all categories in a scrolling strip, a filter page (date, type, admission, attendance, language); today and coming dates first |
| §21.6 detail | Image or fallback art, type/category, date in the event's own time zone, place, description, publisher, organiser, admission, external links, directions, show on map, share, report; "Report an event update" on EventEU-published events |
| §21.7 publishing | Nine steps: type and category → title and text → date or listing period → country and city → optional map point → organiser and links → optional single image → more details → preview and publish. Edit and delete from My Listings. A listing is stored in the phone's database first and then sent, at once or when there is a connection; its id is the `Idempotency-Key`, so a repeated attempt never publishes it twice |
| §18 offline sync | All cities of the chosen country are downloaded once (paginated bootstrap, continues after an interruption, with progress); every time the app opens only the changes are fetched (incremental `sync/listings` with cursor); each batch and its cursor are written in one Room transaction; `resync_required` triggers a new bootstrap; expired listings are deleted locally, also offline; WorkManager every 6 h on network, no push needed |
| §4.2 Google Sign-In | Credential Manager with the web client ID from `GET /api/v1/meta`; ID token + nonce exchanged at `POST /api/v1/auth/google`; access token refreshed automatically; rotated refresh token stored encrypted (Android Keystore AES-GCM), excluded from backups |
| §10.2 images | Photo picker → EXIF orientation applied → max 1600 px → JPEG q≈80, target ≤400 KB; re-encoding removes all metadata including GPS |
| §12 maps | MapLibre Native; the style URL comes from the backend (`map.style_url`), tiles load directly from the provider; viewport-bounded `map/listings`; tap to choose a point when publishing (no GPS permission, no reverse geocoding); directions open an external app |
| §13.3 translation | ML Kit on device. Auto-translates when the language model is already on the phone; otherwise a Translate button downloads it once (~30 MB). Original text is never overwritten, "Show original" is always available, translations are cached per listing version, and "Report incorrect translation" files a report |
| §3.2–3.3 ads | UMP consent is gathered first; the Mobile Ads SDK starts only when UMP allows ads. An ad box after every 10 cards in Discover (labelled "Advertisement"); all placements are listed under [Ads](#ads-admob) |
| §13.5 / §21.9 | 59 languages in the picker (see `i18n/Languages.kt`); full UI translation in English (default), Persian, Arabic, Turkish, Spanish, French, Italian, German, Portuguese, Russian, Hindi, Urdu and Chinese, English UI fallback for the rest; RTL for Persian, Arabic, Urdu and Hebrew; per-app language switch; listings can be published in any language (English not required) and are translated on the device into the reader's app language; locale-aware dates, 48 dp targets from Material 3, screen-reader labels, palette contrast checked (see `ui/theme/Theme.kt`) |

## Build

Step-by-step install guide in Persian: [docs/INSTALL_fa.md](docs/INSTALL_fa.md).
Error codes that the app shows (Log center): [docs/error-codes.md](docs/error-codes.md).


Requirements: JDK 17+, Android SDK with platform 36 (`ANDROID_HOME` or `local.properties`).

```bash
./gradlew testDebugUnitTest      # unit tests (JVM + Robolectric)
./gradlew assembleDebug          # debug APK, talks to https://eventeu.online
./gradlew assembleDebug -Peventeu.apiBaseUrl=http://10.0.2.2:8080   # local backend from the emulator
```

Release configuration is passed as Gradle properties (for example in `~/.gradle/gradle.properties`),
never committed:

| Property | Default | Purpose |
|---|---|---|
| `eventeu.apiBaseUrl` | `https://eventeu.online` | Backend base URL |
| `eventeu.admobAppId` | EventEU App ID (release), test App ID (debug) | AdMob app ID override |

### Ads (AdMob)

Debug builds always use Google's public test units, so a developer's phone never loads live ads.
Release builds use EventEU's own units, which are public IDs and live in `app/build.gradle.kts`:

| Format | Release units, in turn | Where it shows | Override property |
|---|---|---|---|
| Banner | `ca-app-pub-3994187681552110/2894590050`, `ca-app-pub-3994187681552110/4091499537`, `ca-app-pub-3994187681552110/4918044785` | Discover (end of the list), listing, publisher, map, My Listings, Account, publishing steps, reports, language and location pages | `eventeu.admobBannerUnitId` |
| Interstitial | `ca-app-pub-3994187681552110/2319398658`, `ca-app-pub-3994187681552110/4615305807` | After closing a listing, at most every 4th time and 10 minutes apart | `eventeu.admobInterstitialUnitId` |
| Rewarded interstitial | `ca-app-pub-3994187681552110/2511446673`, `ca-app-pub-3994187681552110/7401929867` | After publishing a listing, behind a dialog that can be refused; gives 1 star | `eventeu.admobRewardedInterstitialUnitId` |
| Rewarded | `ca-app-pub-3994187681552110/3137656305`, `ca-app-pub-3994187681552110/1984759684` | Account: the "Watch ad" button; gives 1 star | `eventeu.admobRewardedUnitId` |
| Native | `ca-app-pub-3994187681552110/1273764504`, `ca-app-pub-3994187681552110/9897065413` | After every 10th card in Discover; a banner when there is no native ad. Loaded when the app opens; a box is filled only while it is off the screen, so the cards never jump (`ads/ListAds.kt`) | `eventeu.admobNativeUnitId` |
| App open | `ca-app-pub-3994187681552110/9511492966`, `ca-app-pub-3994187681552110/2786705469` | On returning to the app, never at the first start or within a minute of another full-screen ad | `eventeu.admobAppOpenUnitId` |

The table names EventEU's own units. After them come the units of mk's other apps (mk, 2027-01-02): 14 more banners and
3 more of every other format, listed in `app/build.gradle.kts`.

Every place takes the next unit of its format (`ads/AdRotation.kt`). A unit without an ad is skipped, each place asks
at most five units, a unit that failed rests for a minute, and nothing more is asked when the connection is the problem. The override properties take
several IDs separated by commas.

Release App ID: `ca-app-pub-3994187681552110~8857289798`. No ads are requested before UMP consent. A star is
only a count on the Account page, kept on the phone; no feature depends on it.

## Server-side setup the app needs

1. **Google Sign-In** — in the same Google Cloud project as the web client, create an *Android*
   OAuth client for package `online.eventeu.app` (and `online.eventeu.app.debug` for debug builds)
   with the SHA-1 of each signing key. For the Play copy these are Google Play's own signing keys, not the upload
   key (list in [docs/PROJECT_STATUS.md](docs/PROJECT_STATUS.md)). The app requests ID tokens for the **web** client ID
   (served by `/api/v1/meta` as `google_client_id`), so the backend's `EVENTEU_GOOGLE_CLIENT_IDS`
   must keep the web client ID first.
2. **Map style** — set the backend's map style URL to a MapLibre style from the chosen tile provider.
   If it is empty the app shows "Map is not available" and the list still works.
3. **App links** — to open `https://eventeu.online/events/...` links directly in the app, publish
   `/.well-known/assetlinks.json` on the website with the release signing certificate.

## Architecture

```
app/src/main/java/online/eventeu/app/
  data/api        OkHttp + kotlinx.serialization client for /api/v1 (envelope + error format)
  data/auth       session store (encrypted), bearer interceptor, refresh authenticator, Google Sign-In
  data/db         Room entities, DAOs, local discover query builder
  data/sync       SyncEngine (bootstrap/incremental/resync/expiry), SyncManager (app opened, country changed) and SyncWorker
  data/outbox     listings written on the phone and not yet on the server
  data/image      upload preparation
  translate       ML Kit on-device translation with cache
  ads             UMP consent, all ad formats and their limits
  ui/...          Compose screens and view models
```

Discover, search, filters, the map and listing details read from Room, for the chosen country, online and
offline. Search ignores case and accents and needs every word to occur in the listing. The server is asked
only for "all countries", for the map outside the chosen country and for publisher pages. Deleting a
published listing, reports and the first sign-in need a connection. The UI never relies on client checks alone; the backend
validates every write.

## Tests

`app/src/test` covers the API client and error envelope, local filters and date windows
(weekend, DST), publishing validation and UTC/IANA conversion, image sizing, the sync engine
(pagination, resumed downloads, tombstones, cursor safety on failure, `resync_required`, expiry), the
outbox (waiting, repeated, refused and corrected listings), the database migration and token
refresh/rotation. Device, MapLibre, AdMob, consent and translation behaviour still need testing on
real phones (spec §28.4).

### Against the real backend

`BackendContractTest` runs the app's API client against a running
[Rust backend](https://github.com/jowkarimajid/RUST_EventEU_backend-): reference data, filters, paging,
map, sync, a whole country on the phone, publishing through the outbox and with an image, reports, profile, private contact and token refresh. It is
skipped unless a **local** backend is given, and it writes and deletes data there:

```bash
psql "$EVENTEU_DATABASE_URL" -f tools/contract/sign_in.sql   # test accounts; before every run
EVENTEU_CONTRACT_URL=http://127.0.0.1:8080 ./gradlew testDebugUnitTest --tests '*BackendContractTest'
```

## Building for Google Play

Google Play does not accept the debug key. Point `EVENTEU_UPLOAD_KEY_PROPERTIES` to a properties file
outside the repository (`storeFile` as a full path, `storePassword`, `keyAlias`, `keyPassword`), raise
`versionCode` for every upload, and run `./gradlew bundleRelease`. The file to upload is
`app/build/outputs/bundle/release/app-release.aab`.

## Open items

See [docs/PROJECT_STATUS.md](docs/PROJECT_STATUS.md). Still undecided from the specification: the production map tile
provider (shared with the website) and a legal review of the privacy policy and the data safety form.

## Translations

UI strings are generated, not edited by hand: English and Persian live in `tools/i18n/strings.py`, other languages in `tools/i18n/tr/<lang>.txt` (`key|text`). Run `python3 tools/i18n/strings.py app/src/main/res` after changing them; the script fails if a language is missing a key or a `%1$s`-style placeholder. The non-English, non-Persian translations were machine-written and should get a native-speaker review before release.
