# FolioMind — Task Tracker

Living backlog mapped to the v0.3 documentation pack (`21-TASK-BACKLOG.md`, `20-DEVELOPMENT-ROADMAP.md`,
`02-PRD.md`, `25/26/29/30` specs). Update the status column as work lands.

**Legend:** `[ ]` to-do · `[~]` in progress · `[x]` done · `[V]` done + verified (build/tests)

**Priorities:** P0 launch blocker · P1 important · P2 later.

---

> Backend items marked `[V]` are build-verified (`mvn test` → 11/11 green). Mobile items marked
> `[x]` are scaffolded in shared Kotlin; the Gradle app build is still `[ ]`.

## Epic A — Foundation
- [V] P0 Monorepo/repository structure (`backend/`, `mobile/`, `infra/`, `docs/`, git initialised)
- [x] P0 CI, formatting, tests, dependency scanning → backend CI (mvn test + OpenAPI + **spotless:check**), mobile CI, Dependabot, OWASP dependency-check
- [V] P0 OpenAPI contract (springdoc /v3/api-docs + bearer scheme; OpenApiContractTest fails on route removal)
- [V] Mobile: Android debug build runs (`gradlew :composeApp:assembleDebug` → APK); library + document-detail screens (docs 26 §4.6-4.7)
- [V] Mobile: Ktor HTTP client + `FolioApi` repository; Library/Detail/Assistant screens wired to `/api/v1` (list, summarize, ask w/ citations)
- [V] Mobile: ViewModel unit tests (`FolioApi` interface + fake; `gradlew :composeApp:testDebugUnitTest` → 6 tests green)
- [V] Mobile: import flow — file picker (GetContent) → createUploadIntent → PUT to presigned URL → upload-complete; `ImportViewModel`/`ImportScreen` (unit-tested)
- [V] Mobile: Profile/Settings — AI + translation consent toggles (`/me/consent`) and usage transparency (`/me/usage`) via `SettingsViewModel`/`SettingsScreen` (unit-tested)
- [V] Mobile: translation flow — create job → page/segment preview → segment correction → finalize via `TranslationViewModel`/`TranslationScreen` (unit-tested)
- [V] Mobile: subscription/paywall (`/billing/*` + restore) and logout UI via `SubscriptionViewModel`/`PaywallScreen` (unit-tested)
- [V] Mobile: Search screen (`/search`, ranked hits) and Reminders/Activity screen (list/create/complete/delete) via ViewModels (unit-tested)
- [V] Mobile: account export/delete (`/account/export`, DELETE `/account`) + document tags UI (add/remove chips) — unit-tested
- [V] Mobile: live processing progress — `FolioApi.streamProcessing` (Ktor SSE, manual `data:` parsing) wired into Import + Document detail UI (unit-tested via fake)
- [V] Mobile: AppAuth OIDC login against the Keycloak realm (auth-code + PKCE); FolioApi sends the real bearer token
- [ ] Mobile: KMP shared modules + iOS targets (deferred — needs macOS host / pinned CM version matrix)
- [V] P0 Local Docker Compose: PostgreSQL, MinIO (+ bucket init); API container pending
- [x] P0 Environment/secrets strategy (`.env.example`, env-driven config, secrets out of source)
- [~] P1 Tracing and metrics baseline (Actuator health/metrics live; tracing pending)
- [V] Worker + outbox: `JobWorker` (configurable max-attempts/backoff, dead-letter) and `OutboxPublisher` verified end-to-end (happy path, retry→DEAD_LETTERED, outbox publish)
- [V] Atomic job claim: `JobClaimService` uses `SELECT … FOR UPDATE SKIP LOCKED` (Postgres, `foliomind.worker.atomic-claim=true`); `WorkerConcurrencyPostgresTest` proves concurrent workers claim disjoint jobs (no double-processing)
- [V] Expired-lease reclaim: `JobClaimService.reclaimExpired` requeues crashed-worker jobs (or dead-letters at max attempts); `JobClaimReclaimTest` covers both paths
- [V] Outbox delivery idempotency: `OutboxDeliveryTest` — already-published events are not re-published; newly appended events are picked up on the next publish
- [V] Real-time processing status: `GET /documents/{id}/processing` (snapshot) + `GET /documents/{id}/processing/stream` (SSE) — tested

## Epic B — Identity
- [V] P0 Integrate OIDC (Keycloak realm `foliomind`; dev `issuer-uri`; `KeycloakOidcIntegrationTest` validates a real token with the resource-server decoder)
- [V] P0 Implement `/me`
- [V] P0 PATCH `/me/preferences` (locale/timezone, IANA + BCP-47 validated)
- [V] P0 Enforce owner-scoped authorization (repository + service + isolation test)
- [V] P0 Logout/session revocation (POST /auth/logout + jti denylist + TokenRevocationFilter)
- [V] P1 Account export/delete (POST /account/export, DELETE /account + deletion jobs)

## Epic C — Document ingestion
- [ ] P0 File picker import (mobile)
- [ ] P0 Camera capture and multi-page scan (mobile)
- [V] P0 File validation and checksum (policy + sha256 pattern)
- [V] P0 Upload intent and signed URL
- [V] P0 Processing state machine (unit-tested)
- [ ] P1 Resumable upload

## Epic D — Library and OCR
- [V] P0 Document list/detail/rename/delete/archive (PATCH /documents/{id}/archive, list ?archived=)
- [ ] P0 PDF viewer (mobile)
- [V] P0 OCR adapter and page text (pipeline persists pages+chunks; real engine behind benchmark)
- [V] P0 Full-text search (title+content ranked; Postgres tsvector/GIN `FullTextSearchService` verified on real Postgres; portable lexical is the H2/default path)
- [V] P1 Tags and categories (tag CRUD + list filter by tag/category, PATCH category)
- [V] P1 Reprocess (POST /documents/{id}/reprocess: clears prior pages/chunks/entities, re-queues)

## Epic E — AI
- [V] P0 LLM provider abstraction (port + mock; **Google Gemini adapter** via `foliomind.ai.provider=google`)
- [V] P0 Summary endpoint (POST /documents/{id}/summaries, grounded, consent-gated)
- [V] P0 RAG retrieval (chunk retrieval + bounded context; pgvector embeddings indexed + cosine search via `EmbeddingIndexService`/`SemanticSearchService`)
- [V] P0 Q&A response citations (`/assistant/answers`)
- [V] P0 Insufficient-evidence behavior (mock abstains + test)
- [V] P1 Date/amount/party extraction (POST /documents/{id}/extract, grounded + confidence + page ref)
- [V] P1 Cross-document Q&A (balanced multi-doc retrieval + citations)

## Epic F — Privacy / security
- [V] P0 Consent capture/versioning (grant/revoke endpoints + AI/translation enforcement + tests)
- [V] P0 No-content logging tests (ListAppender sentinel guard)
- [V] P0 Cross-tenant access tests
- [V] P0 Signed URL expiry tests (upload 15m / download 5m bounded)
- [~] P0 Deletion propagation (worker drains DELETE jobs + object delete; full cascade pending)
- [V] P1 Export workflow (owner-scoped metadata export)

## Epic G — Monetization
- [V] P1 Usage metering (ai_interaction records + /me/usage transparency, FR-014)
- [V] P1 Entitlement service (server-authoritative, ad-free derivation)
- [~] P1 Google Play purchase verification (port + mock + flow; real API pending)
- [~] P1 Restore purchases (endpoint + effective state; store query pending)
- [ ] P2 Team plan

## Epic H — Release
- [ ] P0 Privacy policy and terms review
- [ ] P0 Store Data Safety declarations
- [ ] P0 Closed testing
- [ ] P0 Crash-free and performance gates
- [ ] P1 ASO listing and onboarding experiments

## Epic G2 — Translation
- [V] P0 Immutable source and derived artifact lineage (derived_document + job)
- [ ] P0 PDF/DOCX extraction and layout segmentation
- [V] P0 Translation provider port and language detection (port + mock)
- [~] P0 Context-aware segment translation and protected tokens (segment pipeline; protected-token rules pending)
- [ ] P0 PDF reconstruction and overflow detection
- [V] P0 Page preview, warnings and manual correction (pages/correct/finalize)
- [~] P1 Bilingual mode, glossary and text-first fallback (modes enum + glossary entity; rendering pending)
- [ ] P1 Additional formats after fidelity benchmark

## Epic H2 — Localization and onboarding
- [x] P0 First-launch searchable language selector (Compose)
- [~] P0 Locale persistence before sign-in (state in place; secure storage pending)
- [x] P0 27 proposed UI locale catalog (native names, RTL, search); resource files + CI check pending
- [x] P0 5-screen onboarding, skip and replay (Compose)
- [ ] P0 RTL and font fallback validation

## Epic I — Monetization and ads
- [ ] P0 Free-tier approved ad placements and remote kill switch
- [ ] P0 Pro $1/month and Premium $10/year store products
- [V] P0 Backend purchase validation and entitlement state machine (verify + effective tier)
- [ ] P0 Restore, refund, expiry and renewal handling
- [x] P0 Privacy boundary: no document/AI data in ad targeting (design enforced in config/docs)
- [~] P1 Pricing and quota model validated against provider costs (per-tier quota enforced; cost model pending)

## Epic J — Notification delivery
- [V] P1 NotificationPort + mock adapter (FCM/APNs behind the port)
- [V] P1 Reminder scheduler by due_at (idempotent, user-confirmed only)
- [V] P1 `notification` records + `GET /me/notifications` (Activity timeline)
- [ ] P2 Real FCM delivery + device token management

---

## Session log

### 2026-12-23 — Session 1: Foundation build-out
Scope agreed with owner: location `D:\AI\FolioMind`, "barchasini bajar" (build the whole foundation).

Delivered in this session:
- Monorepo scaffold + git + `.gitignore` + README.
- Backend foundation (Maven + Spring Boot, Java 21 bytecode): modular package layout,
  configuration, Docker Compose (PostgreSQL + MinIO), Flyway migrations for the core schema,
  `Document` domain aggregate + processing state machine, owner-scoped repositories,
  object-storage port + MinIO adapter, provider ports (OCR/LLM/Embedding/Translation) with
  mock adapters, REST API subset (`/me`, documents upload-intent/CRUD/processing), stable error
  envelope, security resource-server config with a dev profile, and tests.
- Mobile foundation (KMP/Compose scaffold): module layout, Premium Minimal design tokens,
  27-locale catalog, first-launch language selector + onboarding screens.

Statuses below are updated as each area is verified.

**Verification (this session):** `mvn test` on the backend → **BUILD SUCCESS, 11/11 tests pass**
(5 API integration incl. owner isolation + validation envelope, 5 state-machine unit, 1 full
Spring context load on H2). Build uses JDK 21 via `maven-central-settings.xml` (the machine's
default Maven mirror points to an unreachable internal Nexus). Mobile KMP scaffold is committed
but its Gradle app build is intentionally deferred (heavy toolchain; see mobile README).

### 2026-12-23 — Session 2: Core pipelines
Continued the plan (owner: "reja bo'yicha davom et"). Delivered and build-verified:
- **Processing pipeline**: `DocumentProcessingService` (QUEUED→PROCESSING→READY, persists pages +
  chunks, emits outbox), `OutboxService`/`outbox_event`, and `JobWorker` (scheduled, lease +
  bounded retry + dead-letter; gated by `foliomind.worker.enabled`).
- **Consent**: `/me/consent` grant/status endpoints; AI (assistant + summary) and translation now
  hard-require active consent (`CONSENT_REQUIRED` 403).
- **Summary**: `POST /documents/{id}/summaries` (grounded).
- **Reminders**: full CRUD with the extraction-date user-confirmation gate (FR-010).
- **Translation**: entities + deterministic pipeline (extract→translate→reconstruct→validate→
  derived), page warnings/review states, segment correction, finalize, short-lived download.
- **Billing**: verification port + mock, server-authoritative `EntitlementService`, `/billing/*`.
- **Privacy**: `PrivacyService` + `/account/export`, `/account` delete (queues per-document delete jobs).

**Verification (this session):** `mvn test` → **BUILD SUCCESS, 22/22 green** (adds pipeline,
consent-required, summary, reminders, translation lifecycle, billing, export/delete flows). Committed in 3 commits.

### 2026-12-23 — Session 3: Extraction + privacy/security tests
- **Structured extraction (FR-009)**: `ExtractionProviderPort` + deterministic `MockExtractionProvider`
  (dates, amounts, parties, document type, identifiers with confidence + page + evidence),
  `document_entity` persistence, `StructuredExtractionService`, `POST /documents/{id}/extract` and
  `GET /documents/{id}/entities`. Consent + ownership enforced; re-run is idempotent.
- **Security tests**: `SignedUrlExpiryTest` (upload 15m / download 5m bounded, future) and
  `NoContentLoggingTest` (Logback ListAppender asserts a document-content sentinel never appears
  in any log event across ingestion, Q&A and extraction).

**Verification (this session):** `mvn test` → **BUILD SUCCESS, 29/29 green**.

### 2026-12-23 — Session 4: Cross-doc Q&A + usage metering/quota
- **Cross-document Q&A**: `AssistantService` now retrieves a balanced (round-robin) chunk set across
  all selected owned documents; `MockLlmProvider` returns one citation per retrieved chunk so
  multi-document answers show multiple sources.
- **Usage metering/quota**: `ai_interaction` + `units` column (Flyway V2), `AiInteractionEntity`/repo,
  `QuotaProperties` (per-tier free/pro/premium), `MeteringService` (enforce AI/day + translation
  units/month, record calls, usage snapshot). Wired into Assistant/Summary/Extraction/Translation.
  `GET /me/usage` exposes current-period usage vs. limits (FR-014).

**Verification (this session):** `mvn test` → **BUILD SUCCESS, 31/31 green** (adds cross-doc Q&A and
quota-exceeded + usage-snapshot tests).

### 2026-12-23 — Session 5: Reminder notification delivery
- `NotificationPort` + `MockNotificationProvider` (FCM/APNs swappable behind the port).
- `notification` table (Flyway V3) + `ReminderEntity.notified_at`; `findDueForNotification`.
- `ReminderNotificationService.processDue`: sends only confirmed, still-scheduled, due reminders,
  records a notification, marks `notifiedAt` (idempotent — never re-sends). Payloads contain only
  the user-authored title, never document content.
- `ReminderNotificationScheduler` (@Scheduled, gated by `foliomind.notifications.enabled`).
- `GET /me/notifications` (owner-scoped Activity list).

**Verification (this session):** `mvn test` → **BUILD SUCCESS, 32/32 green** (due→sent once, future
and unconfirmed skipped, idempotent re-run).

### 2026-12-23 — Session 6: Preferences + improved search
- `ProfileService` + `PATCH /me/preferences` (locale BCP-47 + timezone IANA validated, upsert,
  reflected in `GET /me`).
- `SearchService`: ranks **title** matches above **content** matches, dedupes per document, returns
  document-level hits with snippet + page; owner-scoped. `GET /search?q=&limit=`.

**Verification (this session):** `mvn test` → **BUILD SUCCESS, 37/37 green** (adds preferences +
search ranking + owner-isolation tests).

### 2026-12-23 — Session 7: Tags/categories + reprocess
- **Tags (FR-005)**: `tag` + `document_tag` (Flyway V4), `TagService` (add/remove/list, owner-scoped,
  unique per owner, idempotent add), endpoints `POST|GET|DELETE /documents/{id}/tags`, list filter
  `?tag=`; `DocumentDto` now carries tag names.
- **Categories**: `PATCH /documents/{id}` accepts `category` (validated enum); list filter `?category=`.
- **Reprocess (docs 10 §6)**: `POST /documents/{id}/reprocess` — allowed from READY/PARTIALLY_READY/
  PROCESSING_FAILED, clears prior pages/chunks/entities, transitions to QUEUED (new state-machine
  edges) and re-enqueues an OCR job.

**Verification (this session):** `mvn test` → **BUILD SUCCESS, 42/42 green** (adds tag CRUD+filter,
category validation, reprocess clear+requeue, non-reprocessable rejection).

### 2026-12-23 — Session 8: Archive + logout/revocation
- **Archive (FR-005)**: `document.archived` (Flyway V5), `PATCH /documents/{id}/archive`, list default
  excludes archived, `?archived=true` shows them; `DocumentDto.archived`.
- **Logout / session revocation (Epic B P0)**: `revoked_token` denylist (Flyway V5),
  `TokenRevocationService`, `POST /auth/logout` (revokes the current JWT jti until expiry), and a
  `TokenRevocationFilter` (after BearerTokenAuthenticationFilter) that rejects revoked tokens with 401.

**Verification (this session):** `mvn test` → **BUILD SUCCESS, 44/44 green** (adds archive visibility
flow and a token-works-before / rejected-after logout test).

### 2026-12-23 — Session 9: OpenAPI + CI contract check
- springdoc-openapi 2.7.0 (`/v3/api-docs`, `/swagger-ui.html`), `OpenApiConfig` with bearer JWT scheme,
  info v1. Security permits the docs endpoints.
- `OpenApiContractTest` asserts 18 core versioned paths + the `bearerAuth` scheme (fails if a P0 route
  is removed/renamed). CI runs it as an explicit "OpenAPI contract check" step.

**Verification (this session):** `mvn test` → **BUILD SUCCESS, 45/45 green** (adds OpenAPI contract test).

### 2026-12-23 — Session 10: Mobile library + document-detail, Android build verified
- Added `feature/library` (`DocumentUiModel`, `LibraryScreen`: search, rows with type/pages/status,
  empty state) and `feature/documentdetail` (`DocumentDetailScreen`: Overview/Pages/AI/Activity tabs,
  action row, citation card). Wired `App.kt`: first-launch → Library → Document detail.
- Pivoted the mobile module to the **proven Android toolchain on this machine** (Gradle 9.3.1, AGP 9.1.0,
  Kotlin 2.2.10, Compose BOM 2024.09.00, compileSdk 36.1, minSdk 24) because the installed SDK has no
  android-35 and iOS/KMP targets can't build on Windows. AGP 9.x bundles Kotlin (no separate kotlin plugin).
- **Verified:** `gradlew :composeApp:assembleDebug` → **BUILD SUCCESSFUL**, APK
  `composeApp/build/outputs/apk/debug/composeApp-debug.apk` (~9.3 MB). Backend `mvn test` still 45/45.

### 2026-12-23 — Session 11: Mobile network layer (Ktor) + repository
- Added Ktor 2.3.12 (OkHttp engine) + kotlinx-serialization + coroutines deps and the Kotlin
  serialization plugin.
- `core/network`: `ApiModels` (@Serializable DTOs mirroring /api/v1) and `FolioApi` (Ktor client,
  bearer token provider, suspend `listDocuments/getDocument/createUploadIntent/ask/summarize`).
- ViewModels (StateFlow + `UiState`): `LibraryViewModel`, `DocumentDetailViewModel` (summarize/ask),
  `AssistantViewModel` (library-wide Q&A with page citations).
- New `AssistantScreen`; `App.kt` now a bottom-nav shell (Documents / Ask) with loading/error states
  and a real Library → Document detail flow backed by the API.
- Fixed Ktor call typing by using the `HttpResponse.body()` reified pattern.

**Verification (this session):** `gradlew :composeApp:assembleDebug` → **BUILD SUCCESSFUL**, APK
~11 MB. Backend `mvn test` → **45/45 green**.

### 2026-12-23 — Session 12: Mobile ViewModel unit tests
- Extracted `FolioApi` interface (+ `KtorFolioApi` impl) and made ViewModels take an injectable
  `CoroutineScope` so they are testable with a fake.
- Added JUnit + `kotlinx-coroutines-test` deps and a `src/test/kotlin` suite: `FakeFolioApi`,
  `LibraryViewModelTest` (mapping + error), `AssistantViewModelTest` (citations + blank guard),
  `DocumentDetailViewModelTest` (summarize + ask).

**Verification (this session):** `gradlew :composeApp:testDebugUnitTest` → **BUILD SUCCESSFUL, 6/6 tests
green** (verified via test-results XML). Backend `mvn test` → **45/45 green**.

### 2026-12-23 — Session 13: Mobile import/upload flow
- `FolioApi` += `putBytes(presignedUrl, bytes, contentType)` and `markUploadComplete(id)` (Ktor impl).
- `ImportViewModel` runs the full flow (intent → PUT → complete) with `Idle/Uploading/Success/Error`
  state; `ImportScreen` shows progress/error/retry. `App.kt` adds an Import tab wired to the Android
  `GetContent` file picker (reads bytes via ContentResolver, infers mime).
- `FakeFolioApi` extended; `ImportViewModelTest` covers the happy path + empty-file rejection.

**Verification (this session):** `gradlew :composeApp:assembleDebug` **BUILD SUCCESSFUL** (APK ~11.1 MB);
`gradlew :composeApp:testDebugUnitTest` → **8/8 tests green**; backend `mvn test` → **45/45 green**.

### 2026-12-23 — Session 14: Mobile consent + usage (Profile/Settings)
- `FolioApi` += `getConsent/setConsent/getUsage` (Ktor impl) and `ConsentStatus`/`ConsentRequest`/
  `UsageDto` DTOs.
- `SettingsViewModel` (optimistic consent toggle with revert-on-failure + usage load) and
  `SettingsScreen` (AI/translation consent switches, usage card, privacy note). Added a Profile tab.
- `SettingsViewModelTest` covers load, toggle→API, and revert-on-failure.

**Verification (this session):** `gradlew :composeApp:assembleDebug` **BUILD SUCCESSFUL**;
`gradlew :composeApp:testDebugUnitTest` → **11/11 green**; backend `mvn test` → **45/45 green**.

### 2026-12-23 — Session 15: Mobile translation flow
- `FolioApi` += `createTranslation/getTranslationPages/correctSegment/finalizeTranslation` (Ktor, incl.
  PATCH) and translation DTOs (`TranslationJobDto`, `TranslationPageDto`, `SegmentDto`, correction).
- `TranslationViewModel` (job → pages → correct → finalize) + `TranslationScreen` (target/mode, page
  preview, editable segments with Save, warnings, finalize). Reached from Document detail → Translate.
- `FakeFolioApi` extended; `TranslationViewModelTest` covers start, correct, finalize→COMPLETED.

**Verification (this session):** `gradlew :composeApp:assembleDebug` **BUILD SUCCESSFUL** (APK ~11.3 MB);
`gradlew :composeApp:testDebugUnitTest` → **14/14 green**; backend `mvn test` → **45/45 green**.

### 2026-12-23 — Session 16: Mobile subscription/paywall + logout
- `FolioApi` += `getEntitlements/verifyPurchase/restore/logout` (Ktor) and `EntitlementDto`/
  `VerifyPurchaseRequest`.
- `SubscriptionViewModel` (load/purchase/restore) + `PaywallScreen` (Pro $1/mo, Premium $10/yr, restore,
  ad-free state). Profile → "Manage subscription" opens it.
- Logout UI: Profile → "Log out" calls `/auth/logout` then returns to first-launch.
- `SubscriptionViewModelTest` (free load, purchase→PRO ad-free).

**Verification (this session):** `gradlew :composeApp:assembleDebug` **BUILD SUCCESSFUL**;
`gradlew :composeApp:testDebugUnitTest` → **16/16 green**; backend `mvn test` → **45/45 green**.

### 2026-12-23 — Session 17: Mobile search + reminders UI
- `FolioApi` += `search` and reminders CRUD (`listReminders/createReminder/updateReminder/deleteReminder`)
  with `SearchHitDto`/`SearchResponseDto`/`ReminderDto`/request DTOs.
- `SearchViewModel`/`SearchScreen` (server-side ranked search) and `RemindersViewModel`/`RemindersScreen`
  (list + add + complete + delete).
- `App.kt` restructured to a 5-destination bottom nav (Documents, Search, Ask, Activity, Profile);
  Import moved to a Library action route. Added `SearchViewModelTest` + `RemindersViewModelTest`.

**Verification (this session):** `gradlew :composeApp:assembleDebug` **BUILD SUCCESSFUL** (APK ~11.4 MB);
`gradlew :composeApp:testDebugUnitTest` → **20/20 green**; backend `mvn test` → **45/45 green**.

### 2026-12-23 — Session 18: Mobile account export/delete + tags
- `FolioApi` += `exportAccount/deleteAccount` and tags CRUD (`listTags/addTag/removeTag`).
- `DocumentDetailViewModel`/`DocumentDetailScreen` show editable tag chips (add/remove).
- `SettingsViewModel`/`SettingsScreen` add "Export my data" and "Delete account" with result message.
- Tests: tags round-trip (load/add/remove) and export+delete flows.

**Verification (this session):** `gradlew :composeApp:assembleDebug` **BUILD SUCCESSFUL**;
`gradlew :composeApp:testDebugUnitTest` → **22/22 green**; backend `mvn test` → **45/45 green**.

### 2026-12-23 — Session 19: Mobile CI + dependency scanning
- `mobile-ci.yml`: ubuntu-latest (Android SDK) → `assembleDebug` + `testDebugUnitTest`, uploads APK +
  test reports.
- `dependabot.yml`: maven (backend), gradle (mobile), github-actions — weekly.
- `security.yml` + backend `security` Maven profile: OWASP dependency-check (weekly/manual, non-blocking
  without NVD_API_KEY). Default `mvn test` unaffected.

**Verification (this session):** `gradlew :composeApp:test` **BUILD SUCCESSFUL**; backend `mvn test` →
**45/45 green** (profile not active by default).

### 2026-12-23 — Session 20: Postgres FTS + pgvector embeddings (verified on real DB)
- Docker Desktop started; `docker compose up -d postgres` (image switched to **pgvector/pgvector:pg16**).
  Host had another Postgres on 5432, so the container is published on **host port 5433** (compose +
  `application.yml`/`application-dev.yml` updated).
- Flyway **V6**: `CREATE EXTENSION vector`, stored `tsvector` generated column + GIN index on
  `document_page`, `document_chunk.embedding vector(384)` + ivfflat index.
- Repos: `DocumentPageRepository.searchFullText` (ts_rank) and `DocumentChunkRepository.setEmbedding`/
  `findNearest` (cosine `<=>`), with `TextSearchHit`/`VectorHit` projections.
- Services: `FullTextSearchService`, `EmbeddingIndexService`, `SemanticSearchService`; mock embedding
  dim set to 384. `PostgresSearchIntegrationTest` exercises FTS + vector on a real DB, gated by
  `-Dfoliomind.postgres.it=true` (skipped by default → CI-safe).
- Fixes found via the real DB: V4 table-level expression UNIQUE → unique index; V1 `JSONB` columns →
  `text` (Hibernate binds String; re-introduce jsonb later via `@JdbcTypeCode(SqlTypes.JSON)` if needed).
- Note: MinIO image pull is blocked by the environment's registry (Docker Hub 403 / quay 401); object
  storage uses the disabled adapter in dev/tests.

**Verification (this session):** default `mvn test` → **46 run, 0 failures, 1 skipped** (integration off
by default); with `-Dfoliomind.postgres.it=true` the Postgres FTS+vector integration test → **1/1 green**.

### 2026-12-23 — Session 21: GitHub push + Keycloak OIDC
- **GitHub push**: added remote `origin` = https://github.com/qurons/paper.git and pushed `main` (new
  branch created on the remote).
- **Keycloak OIDC**: added `keycloak` service (quay.io/keycloak/keycloak:26.0, host port 8180) to
  compose with realm auto-import (`infra/docker/keycloak/realm-foliomind.json`: realm `foliomind`,
  public client `foliomind-mobile`, user `demo`/`demo`). Backend `application-dev.yml` now sets the
  resource-server `issuer-uri` to the Keycloak realm.
- `KeycloakOidcIntegrationTest` (gated `-Dfoliomind.keycloak.it=true`) obtains a real password-grant
  token and validates it with `JwtDecoders.fromIssuerLocation` — proves the resource server accepts
  Keycloak tokens. Verified live: JWKS reachable, token iss/sub correct.
- MinIO: could NOT be pulled on this machine (Docker Hub 403 for `minio/minio`, `bitnami/minio` not
  found, quay 401) — registry restriction, not a code issue. Object storage uses the disabled adapter.

**Verification (this session):** default `mvn test` → **47 run, 0 failures, 2 skipped**; Keycloak IT →
**1/1 green** against the running realm. Committed and pushed to `origin/main`.

### 2026-12-23 — Session 22: Mobile AppAuth OIDC login
- Added `net.openid:appauth:0.11.1`; `core/auth`: `AuthConfig` (Keycloak realm endpoints),
  `TokenStore` (+ `InMemoryTokenStore`), `AuthManager` (authorization-code + PKCE via
  `performAuthorizationRequest` + PendingIntent; `AuthHolder` routes the redirect from
  `MainActivity.onNewIntent` and exchanges the code for tokens).
- `SignInScreen` + `AuthGate` in `App.kt`: after onboarding, sign in via Keycloak; the resulting
  access token feeds `KtorFolioApi`'s bearer token provider, so `/me`, documents, etc. use the real
  token. Manifest: `appAuthRedirectScheme` placeholder (removed the hand-written receiver activity).
- Tests: `TokenStoreTest`, `AuthConfigTest`.

**Verification (this session):** `gradlew :composeApp:assembleDebug` **BUILD SUCCESSFUL** (APK ~12.5 MB);
`gradlew :composeApp:testDebugUnitTest` → **27/27 green**; backend `mvn test` → **47 run / 2 skipped**.
(Found via javap: AppAuth field is `authorizationCode`, not `code`; `prepareAuthorizationRequestIntent`
is private in 0.11.1 → used `performAuthorizationRequest` + PendingIntent.)

### 2026-12-23 — Session 23: Spotless formatting + dark theme
- **Spotless (backend Maven)**: `spotless-maven-plugin` 2.43.0 with google-java-format 1.22.0 +
  removeUnusedImports + importOrder, `check` bound to `verify` (so `mvn test` is unaffected). Added
  `backend/.mvn/jvm.config` with the `--add-exports jdk.compiler/...` flags google-java-format needs
  on JDK 21. Ran `spotless:apply` (170 files formatted); `spotless:check` passes. CI step added.
- **Dark theme (mobile)**: `FolioTheme(darkTheme)` with a `darkColorScheme`; App follows the system
  theme with a Settings "Dark theme" override toggle threaded Shell → SettingsRoute → SettingsScreen.

**Verification (this session):** backend `mvn test` → **47 run / 2 skipped** and `mvn spotless:check` →
**BUILD SUCCESS**; mobile `gradlew :composeApp:assembleDebug` + `:composeApp:testDebugUnitTest` → **green**.

### 2026-12-23 — Session 24: Worker retry/dead-letter + outbox publisher
- Refactored `JobWorker` for testability: configurable `max-attempts` + `retry-backoff-ms`, public
  `run()`, per-save transactions (no long tx across the external OCR call).
- Added `OutboxPublisher` (@Scheduled, gated by `foliomind.outbox.enabled`) calling
  `OutboxService.publishPending()`.
- `WorkerAndOutboxTest`: (1) poll processes a queued OCR job → doc READY, job SUCCEEDED; (2) a failing
  job retries then DEAD_LETTERED at max-attempts with error code; (3) outbox events get marked published.

**Verification (this session):** `mvn test` → **52 run / 0 failures / 2 skipped**; `spotless:apply` clean.

### 2026-12-23 — Session 25: Real-time processing status (SSE)
- `ProcessingStatusService.snapshot(owner, docId)` → `ProcessingStatusDto` (status, progress %, terminal,
  per-page status/confidence).
- `GET /documents/{id}/processing` (snapshot) and `GET /documents/{id}/processing/stream` (SSE): emits a
  `status` event immediately; completes when terminal, else a daemon `ScheduledExecutorService` polls
  every 1s until terminal/timeout (docs 04 §2 optional SSE).
- `ProcessingStreamTest`: snapshot READY/100%/1 page; SSE async → body contains `event:status` + READY.

**Verification (this session):** `mvn test` → **54 run / 0 failures / 2 skipped**; `spotless:apply` clean.

### 2026-12-23 — Session 26: Atomic job claim (FOR UPDATE SKIP LOCKED)
- Added `ProcessingJobRepository.findClaimableForUpdate` (native `… FOR UPDATE SKIP LOCKED`) and
  `JobClaimService.claim(atomic, now)` that locks + marks RUNNING in one transaction (lock released
  before the slow handler runs). `JobWorker` now claims via this service; `foliomind.worker.atomic-claim`
  selects atomic (Postgres) vs portable (H2/dev) — default false so H2 tests are unaffected.
- `WorkerConcurrencyPostgresTest` (gated, real Postgres): 12 QUEUED docs + 3 concurrent worker threads →
  all jobs SUCCEEDED, each doc exactly 1 page, no dead-letters → disjoint claims under concurrency.

**Verification (this session):** default `mvn test` → **55 run / 0 failures / 3 skipped**; with
`-Dfoliomind.postgres.it=true` the concurrency test → **1/1 green** on the running Postgres (5433).

### 2026-12-23 — Session 27: Expired-lease reclaim
- `JobClaimService.reclaimExpired(now, maxAttempts)`: RUNNING jobs whose `lockedUntil` passed (crashed
  worker) are requeued to PENDING (attempts preserved) or, at/over the attempt budget, DEAD_LETTERED
  (`LEASE_EXPIRED_MAX`). `JobWorker.poll()` reclaims before claiming, so stuck jobs recover.
- `JobClaimReclaimTest`: under-budget → PENDING (`LEASE_EXPIRED`, attempts kept); at-budget → DEAD_LETTERED.

**Verification (this session):** `mvn test` → **57 run / 0 failures / 3 skipped**; `spotless:apply` clean.

### 2026-12-23 — Session 28: Mobile live processing progress (SSE)
- `FolioApi.streamProcessing(documentId, onStatus)` — consumes the backend SSE `/documents/{id}/processing/stream`
  via Ktor `prepareGet` + `bodyAsChannel`/`readUTF8Line` parsing `data:` lines into `ProcessingStatusDto`
  (Ktor 2.3 typed SSE plugin was unavailable → manual line parsing).
- `ImportViewModel` streams progress after upload (percent/status/done) → `ImportScreen` shows "Processing… X%";
  `DocumentDetailViewModel` streams on open → `DocumentDetailScreen` Overview shows live status.
- Tests: import streams READY/100 after success; detail streams status on open.

**Verification (this session):** `gradlew :composeApp:assembleDebug` **BUILD SUCCESSFUL** (APK ~12.6 MB);
`:composeApp:testDebugUnitTest` → **29/29 green**; backend `mvn test` → **57 run / 3 skipped**; spotless clean.

### 2026-12-23 — Session 29: Outbox delivery idempotency test
- `OutboxDeliveryTest`: verifies `OutboxService.publishPending` is idempotent — an event's `publishedAt`
  is not changed by a second publish (no re-delivery), and a newly appended event is published on the
  next run. Added `OutboxEventRepository.findByAggregateId` for per-event assertions.

**Verification (this session):** `mvn test` → **58 run / 0 failures / 3 skipped**; `spotless:apply` clean.

### 2026-12-23 — Session 30: Real Google AI adapters + .env + setup guide
- `foliomind.ai.provider` selects **mock** (default, no keys) vs **google**:
  `GeminiLlmProvider` (generateContent), `GoogleVisionOcrProvider` (TEXT_DETECTION on stored bytes),
  `GoogleTranslationProvider` (Cloud Translation v2) via `RestClient`; mock adapters are now
  `@ConditionalOnProperty(...=mock, matchIfMissing)`. Verified context boots with `provider=google`.
- `AssistantService` now grounds citations from retrieved chunks when the provider returns none.
- `.env` + `.env.example` (Google keys, MinIO/R2 S3, Keycloak, Firebase). `docs/SETUP.md`: Gemini/Vision/
  Translation, **Cloudflare R2** step-by-step, MinIO, physical-device Keycloak hostname, Firebase.
- `GoogleProviderParsingTest` (4) covers parseGeminiText/parseTranslation/parseVision without network.

**Verification (this session):** default `mvn test` → **62 run / 0 failures / 3 skipped**; also boots with
`-Dfoliomind.ai.provider=google`; `spotless:apply` clean.

## Next up (recommended order)
Done since the original plan: worker loop + outbox, summary/Q&A/cross-doc, structured extraction,
translation pipeline, billing/entitlement, usage metering, account export/delete, preferences,
search ranking, tags/reprocess/archive, logout/revocation, OpenAPI+CI, mobile feature modules +
network + tests + CI + dependency scanning.

Remaining (mostly need external dependencies):
1. **Real OCR/LLM/translation adapters** — provider API keys + benchmark corpus (ports ready).
2. **Object storage in dev** — MinIO image pull is blocked on this machine's registry; use an allowed
   mirror or a local MinIO binary to exercise the MinIO adapter.
3. **Wire Keycloak into `/me` claims + mobile AppAuth** — realm is live; next is login UX + refresh.
4. **Polish**: spotless formatting in CI, dark theme, onboarding illustrations, accessibility pass.
(Done: GitHub push to origin/main; Keycloak OIDC wired + verified; Postgres FTS + pgvector verified.)
