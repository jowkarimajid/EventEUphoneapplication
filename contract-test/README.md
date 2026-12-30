# App ↔ server contract test

Runs the Android app's real networking code — `EventEuApi`, the DTOs in `ApiModels.kt`, the
token refresh (`AuthInterceptor`, `TokenRefresher`), the publish `Draft` and the Room mapping —
on a plain JVM against a live EventEU server with PostgreSQL. It signs in, uploads an image,
publishes, searches, opens the map and the publisher profile, edits, syncs, reports, refreshes
tokens, deletes and signs out, the way the app does.

It is a separate Gradle build so the Android build is untouched; the app sources are compiled
unchanged, with small JVM stand-ins for the Android classes they mention (`src/main/kotlin`).

Run locally (server from the `eventeubackend` repository):

```bash
# terminal 1: the server, with the development login ("dev:<email>:<name>" instead of a Google token)
EVENTEU_DEV_LOGIN=true EVENTEU_DATABASE_URL=postgres://… go run ./cmd/eventeu

# terminal 2
cd contract-test
EVENTEU_CONTRACT_URL=http://127.0.0.1:8080 gradle test
```

Without `EVENTEU_CONTRACT_URL` the tests are skipped. CI runs them on every pull request in
both repositories (`.github/workflows/contract.yml`).
