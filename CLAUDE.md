# EventEU Android app: start here

The Android app of [eventeu.online](https://eventeu.online), a free directory of events in Europe. It is the main
product. The Rust backend, website and Admin Panel are a second repository:
[RUST_EventEU_backend-](https://github.com/jowkarimajid/RUST_EventEU_backend-).

**Read next: [docs/PROJECT_STATUS.md](docs/PROJECT_STATUS.md)** (versions, the owner's decisions, what is open).
You do not need chat history or old pull requests to continue. When the state or a decision changes, update that
file in the same pull request. What the app does and how it is built: [README.md](README.md).

## The owner

- The owner (mk) writes Persian and is not a developer: answer in Persian, in plain words.
- When mk has to do something (phone, Google Cloud, AdMob, Play Console), give **one short step per message** and
  wait for the answer. No Claude tool reaches those consoles; mk does the clicks.
- Never ask for passwords, tokens or private keys in a chat.
- mk wants small changes only, and a picture of the new look **before** a change to the interface is built.
- Merging needs mk's yes.

## Rules for every code change (set by mk)

1. Before writing code, restate the goal, inputs, outputs, limits and edge cases in 3 to 5 points. Separate
   confirmed facts from assumptions.
2. Never invent APIs, versions, flags, paths, columns, environment variables or test results. Use only what
   you saw in the repository or in tool output. If something is missing, write `[UNKNOWN]` and look or ask.
3. Find the root cause: list the likely causes with evidence for and against. No workarounds, no swallowed
   errors, no refactoring that nobody asked for.
4. Make the smallest change that fixes the cause. Name the commands that prove it, and how it could still fail.
5. Check every changed line (types, nulls, races, broken contracts, security, secrets, dead code) and report
   what is uncertain or untested. Mark claims you cannot verify as unverified.

## Rules of this app

- Every error the app shows carries a code. A new error needs an entry in `ErrorCode.kt`, its texts and a line in
  [docs/error-codes.md](docs/error-codes.md) (a test checks the file). A code never changes meaning and is never reused.
- Do not change colours, the main layout or the menus without mk's word. New screens take their controls (Button,
  Switch, TopAppBar and others) from `ui/apple/`, not from `material3`.
- On the Account page the privacy section with "Delete account" is always the last thing in the scroll.
- Do not bring back ad-free time as a reward (mk removed it on 2026-12-21). The rewarded ads give "1 star", a count
  on the phone only. The reward must be stated and refusable before the ad.
- Website features (contact page, site ads, cookie banner) are not added to the app without mk's decision.
- Texts are generated: edit `tools/i18n/`, not `strings.xml` (see the README, Translations).
- Raising the Room version needs a migration and the new schema file in `app/schemas/`.
- Never commit keys (`*.jks`, `*.keystore`) or their passwords.

## Build and test

JDK 17 and Android SDK platform 36.

```bash
./gradlew testDebugUnitTest      # unit tests
./gradlew assembleDebug          # test APK, talks to the live server
```

- Google Play bundle: README, "Building for Google Play". Raise `versionCode` for every upload.
- Tests against a local backend: README, "Against the real backend".
- The GitHub check fails at the step "Prepare and verify stable debug keystore" until mk replaces the secret
  `EVENTEU_DEBUG_KEYSTORE_BASE64`; it then says nothing about the code. Run the tests yourself.
- Screens can be drawn without an emulator with a Robolectric test (`@GraphicsMode(NATIVE)`), drawing the root
  view to a bitmap. The map does not render that way.
- In a cloud sandbox Maven Central may throttle; a `~/.gradle/init.gradle` that points to Google's Maven Central
  mirror helps, and Robolectric's `android-all` jar may have to be put into `~/.m2` by hand.
