# Project status

State on **2027-01-02**. This file replaces the chat history: what is released, what the owner (mk) decided, what is
open. Keep it short and current.

## Versions

- `main` is version 0.1.0, `versionCode` **18**: 17 plus several ad units per format, used in turn. No bundle of 18 was
  built for Google Play yet.
- Version 17 was built on 2026-12-30 for the upload to Google Play. Whether mk has uploaded it is not recorded here.
- Version 17 is also meant for the download box on the website (mk, 2026-12-30). In its Play Console release choose
  "Turn off protection for this release" (automatic protection). With the protection, as in 16, people who install the
  APK from the website are sent to Google Play. Then upload the APK of that release in the backend's Admin Panel, Files.
- mk has the app from Google Play on a phone (version 16 seen on 2026-12-27). Whether it is in a test track or public
  is not recorded here: `[UNKNOWN]`, ask mk.
- The backend that the app needs is live, including the privacy page for the app (installed 2026-12-30).

## Being solved now: Google sign-in in the Google Play copy (E104)

Cause, confirmed on mk's phone on 2026-12-27: Google Play signs the installed copy with a key that was not registered
in Google Cloud.

| Key | SHA-1 | Use |
|---|---|---|
| Play signing key 1 | `FA:4C:70:F6:B4:3B:10:E3:0F:5B:0B:B2:56:F1:E5:7B:E5:F9:BD:F1` | shown in Play Console; has an Android client in Google Cloud |
| Play signing key 2 | `71:BE:E5:A3:FD:FA:83:72:E9:6E:9C:7A:C9:9B:82:E0:BC:90:9F:DA` | read from the copy on mk's phone (Android 10) |
| Upload key | `B7:DC:ED:10:5F:0A:70:51:47:ED:C8:43:82:70:96:F0:EC:D2:A1:EB` | made 2026-12-30, signs the bundle that is uploaded; Google accepts it only after "Request upload key reset" in Play Console, asked of mk that day |
| Old upload key | `7C:57:FF:9D:...:06:59` | lost with the earlier Claude project |
| Registered debug key | `6D:BE:3E:16:AC:2F:3E:35:22:B4:4E:1A:44:A7:DD:C2:EB:54:17:A1` | Android Studio key of mk; expected by the GitHub check |
| Shared test key | `93:75:27:0C:85:76:0A:C6:94:47:F3:06:64:C5:E0:0F:05:D3:D7:6C` | test APKs made by Claude; Google sign-in does not work in them |

1. mk was asked to create a **second** Android client in Google Cloud project `887907974698` for `online.eventeu.app`
   with key 2, and to keep the client of key 1. Not confirmed yet. No new build is needed for this.
2. From version 17 `PLAY_SIGNING_SHA1` (`data/auth/AppIdentity.kt`) accepts both keys. In version 16 E104 appears
   wrongly on phones with key 2.

Not known: why Play uses two keys (a key upgrade is a guess). E101 in a test APK proves nothing. The app asks for a
token for the **web** client, so the Android client's ID or JSON never goes into the app.

## Open

**For mk**
- Step 1 above.
- **E807, no ads:** AdMob has no published European consent message for this app. Create and publish it in AdMob,
  Privacy & messaging. Until then the app shows no ads on phones that never gave consent. No app change.
- Replace the GitHub secret `EVENTEU_DEBUG_KEYSTORE_BASE64` with the debug key `6D:BE...`, so that the check can pass.
- Play Console forms (the pages are live): privacy policy `https://eventeu.online/privacy`, account deletion
  `https://eventeu.online/privacy#delete-account`. New personal accounts need 12 testers for 14 days before the public
  release; whether that applies to mk's account is not known.
- After the public release: enter the store address in the backend's Admin Panel, Settings. Only then consider hiding
  the website.

**In code**
- Site links do not open in the app: `/.well-known/assetlinks.json` is missing on the website. It needs the SHA-256 of
  the Play signing keys.
- The texts of about 70 error codes exist only in English and Persian; other languages show English.
- The technical lines under sign-in errors could be shortened before the public release.

**Live ads, seen by mk on 2027-01-02 with a test APK:** ads do load with consent status UNKNOWN; most requests get no ad
(17 filled, 313 failed). The consent message still has to be published (E807 above).

**Never tested on a real phone by Claude:** map, live ads, consent, on-device translation.

## Decisions

- The app keeps the events of the whole chosen country on the phone, searches there, and asks the server only for
  changes. A listing is stored on the phone first and then sent.
- Discover shows today and coming dates first, then events that started earlier. "All countries" keeps the server's order.
- The look follows iOS (animated bottom tabs, `ui/apple/`), with the colours and layout unchanged.
- Theme choices are on the Account page, also for people who are not signed in, and apply at once.
- Before deleting an account the app asks why; the answer goes to the Admin Panel without name or email.
- Error log ("Log center", «مرکز لوگ» on the Account page): kept 7 days, only on the phone.
- The app does not read the phone's location.
- **Fixed rule (mk, 2027-01-02):** one ad box after every 10 cards of a scrolled list (`CARDS_PER_AD`, Discover and the
  publisher page). When the app opens, ads are downloaded first and the events right after, without waiting for each other.
  Cards must not jump while scrolling: a box gets its ad only while it is off the screen, and keeps it.
- Ad units of one format are used in turn, and a unit without an ad makes room for the next one (mk, 2027-01-02). The
  new units come first, then the ones from before, then 29 units of mk's other apps (Learn Real Magic and more). mk chose
  to add those after being told that Google's SDK team advises against using one app's units in another: their income is
  reported under the other apps. If AdMob objects, take them out of `app/build.gradle.kts`; nothing else depends on them.

## Old pull requests: do not merge

Open since before 2026-12-22, replaced by later work, and in conflict with it or built for the old Go backend:

| Pull request | Replaced by |
|---|---|
| 12 contract tests against the Go backend | `BackendContractTest` and `tools/contract/` (Rust backend) |
| 13 event details | 14 |
| 17 offline sync by city | 43 (whole country) |
| 18, 20, 24 first versions of the new look | 19, 21, 23, 26, then 45 |
| 27 language list | the same files are in `main` |
| 30 stable debug signing | the same step is in `main` |
| 39 all categories in circles | 41 |

`17_eventeu_android_ui_ux_system/` and `docs/LUXURY_UNIVERSAL_UI_IMPLEMENTATION_2026-12-17.md` describe the design before
the iOS look (pull request 45).

## Kept outside GitHub, on purpose

- **The upload key for Google Play and its passwords** (`eventeu-upload.jks`, `eventeu-upload-key.properties`): in the
  files of the Claude project "EventEU", under `android-app/signing/google-play-upload/`. mk needs a private copy:
  without this key no update can be uploaded until Google resets it again.
- The shared test key, store pictures, finished bundles (`android-app/google-play/`) and test APKs: also in the Claude
  project's files. Bundles and APKs can be built again.
