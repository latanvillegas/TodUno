# Foundation integrity checkpoint

Base: e96dc729a1f7fde15b2b0232100aa884ab16f63b. Candidate 0.0.4 / 20004. No version, signing, workflow, visual theme or schema changes.

Source fixes prepared:
- TD-001: share the 1800–2200 portable agenda range with the recurrence generator, ICS and JSON restore. Existing narrower UI date pickers are unchanged.
- TD-010: share title validation allowing line breaks and tabs; other control characters remain rejected.
- TD-003 (partial): include event end and active reminder definition in the merge key. Persistent external UID identity and full reconciliation of edits remain open.
- TD-005: manual note insertion checks duplicates transactionally using the existing case-insensitive date/title/category policy. Zero means not inserted; do not schedule another reminder.
- TD-004: use decimal discriminant and stable root formula with an API-24-compatible square root implementation.

Evidence: existing independent JVM probe for TD-004 passed 17 cases; this is not an Android Release test. Added JUnit/Robolectric regression cases have not run. No signed APK, no CI dispatch, no merge, no release reservation or publication.

Second source slice:
- TD-002: single JSON export enforces existing import limits. Settings can export one snapshot as separate bounded v1 files into a user-selected directory, using UUID-grouped names. Restore all parts sequentially starting with part 0001. Settings/history/alarms/timers are in the first part only. Failed exports explicitly report partial writes; existing stored rows are not capped or deleted. Per-file limits remain 5000 notes and 8 MiB; the current implementation still snapshots notes in memory and is not an unlimited-memory export guarantee.
- TD-011: parallel timer UI ticker runs only while lifecycle is STARTED and a timer is running; background alarm scheduling remains unchanged.
- TD-007 (partial): inexact note reminder windows reflect the Android 12+ ten-minute minimum. Traditional timer notification de-duplication/exactness requires separate design and physical validation; no new exact-alarm behavior introduced.

Added regression cases for count/byte partitioning, sequential v1 restores and reminder-window policy. They require the original Android Release CI. No Android build or tests executed in this session.

Third source slice:
- TD-008: both widget receivers are non-exported; the update callbacks filter IDs against the registered instances of their exact provider. System delivery is allowed for non-exported receivers. Added manifest and ID-filter regression tests. Launcher/device verification remains pending.
- TD-009 (partial): enable Room schema export via existing KSP, retain schema v5 and the two reviewed migrations. The compiler-generated v5 JSON and historical v3/v4 schema provenance are pending an authorized build; no fabricated schema or migration change.
- TD-003 (partial): deterministic ICS export UIDs now include the event end time, preventing a collision between events differing only in that field. External UID persistence would require an explicit schema evolution; do not conflate a content fingerprint with an externally persistent identity.
- TD-015: README now describes the PR #38 design, current Room version, and stabilization checkpoint. Historical release preparation/reservation document remains byte-for-byte unchanged.

References: https://developer.android.com/guide/topics/manifest/receiver-element ; https://developer.android.com/develop/ui/compose/glance/create-app-widget ; https://developer.android.com/training/data-storage/room/migrating-db-versions .

Fourth source slice:
- TD-006 (partial): calendar selection and month navigation now calculate on Dispatchers.Default in the persistent app. Cancel obsolete requests and publish the date, grid, phases and events together; preserve unrelated UI state. Preview/host mode retains synchronous default, with an injected dispatcher for coroutine regression tests. Initial ViewModel construction and midnight/resume computation remain synchronous; profile before expanding this change.
- TD-001: navigation and month/year dialog now share the portable 1800–2200 agenda bounds, with saturating month navigation. No layout or theme change.
- TD-013 (partial): extract calendar navigation calculation into a small independent source component without changing modules or dependencies.
- TD-008: isolated JVM widget ID filtering passed 6/6; the tested source Git blob e6d214865f4031294761c3fd47144e92927cfbd7 matches the committed file. Not a launcher/device test.

Added coroutine/navigation regression tests, not yet run under Android. The exact committed CalendarNavigation.kt (Git blob acc003d32759a95719fd020206964fe52eb42047) and AgendaPolicy.kt (976eda8097b525643d1ac1ce4c8f53e34844e0be) passed 9/9 isolated Kotlin/JVM cases with explicitly synthetic astronomy/state fixtures: range saturation, leap day, month browsing, reuse, selective merge, cancellation checkpoint and title policy. This is not a test of the actual astronomy engine or ViewModel coroutine integration. The EquationSolver.kt blob 6ac2f284c3e5db1172df23b8b1843d36b3ac49bc matches the previously tested local solver (17/17 JVM cases). The visible date stays at the last coherent snapshot until the newest calculation finishes. No measurements of latency or battery impact are claimed.

Open: external UID persistence (TD-003), remaining TD-006 startup/resume, TD-007 exactness/delivery checks, TD-009 generated schema history, runtime/performance review, complete Release tests/lint and physical-device upgrade checks. Do not use this document as reservation evidence.

## Fifth source slice: persistent external identity (candidate)

TD-003: add optional externalUid to the ICS model, Room and JSON v1. Distinct source UIDs are part of the content deduplication key. Identical reimports remain idempotent; changed content with the same UID is preserved as a distinct variant, not an automatic overwrite. Legacy null UIDs are not guessed or retroactively assigned; reimporting an externally identified legacy event can create a separate copy once. Generated TodUno local UIDs remain excluded from external identity unless an explicit extension is present. Split materialized variants preserve source identity via X-TODUNO-EXTERNAL-UID. This is not full CalDAV synchronization or conflict resolution.

TD-009: proposed non-destructive migration 5→6 adds a single nullable TEXT column; existing migrations, row IDs and signer unchanged. Synthetic 3→6 and round-trip regression tests added; actual Room schema generation, historical database and physical upgrade checks remain release gates. No migration is deployed by this branch.

ICS line unfolding now accumulates in StringBuilder instead of repeated concatenation. No dependency change. No Android compilation, signing, dispatch or publication. The existing reservation preparation document is unchanged.

## Sixth source slice: stale note alerts and verification

- TD-007: check the current reminder row and payload in an IO coroutine before showing a note notification, and reject deliveries before the current local scheduled time. Delete from Room before cancelling the corresponding alarm. Add an explicit approximation notice to note and traditional timer UI. Legacy pending intents with matching existing payloads still work. Database read failures fail closed (no stale notification, but delivery can be missed); an edit after the read remains a possible race. Traditional timer foreground/background exactly-once coordination and Doze verification remain open. No exact-alarm policy change.
- TD-009: the committed 5→6 SQL (single nullable TEXT addition) passed 8/8 checks against a synthetic SQLite 3.46.1 fixture created from the reviewed v3 SQL and existing migrations. Original note values/IDs, history, indices, default reminder values, nullable UID, writes and integrity verified. This is not Android/Room migration verification.

References: https://developer.android.com/develop/background-work/services/alarms ; https://developer.android.com/training/data-storage/room/migrating-db-versions .

## Seventh source slice: midnight, cache review and validation gates

- TD-006: midnight/resume calendar work now uses the same cancellable Default-dispatcher pipeline as navigation. Today markers and date/ephemeris data publish together. A unique request object prevents cancelled work from clearing a replacement request. Widget refresh for a changed day is launched outside Main. Initial calendar construction remains synchronous to preserve the existing immediate UI; cold-start profiling is required before introducing a loading state. New coroutine regression is unexecuted.
- TD-003: retain the previous local deterministic UID hash for events with no external UID, avoiding an unnecessary change to local wire identity in this source slice.
- TD-012: the exact unmodified cache Git blob 711cad1d97447a7cca97ae94e932c5c0b7ed7822 passed 4/4 synthetic JVM checks (distinct-key contention with a deliberately held 150 ms computation, same-key single computation with 32 requests, null/LRU, failure retry). This confirms lock granularity, not astronomical runtime cost. Keep bounded capacities, cache semantics and lock order until physical trace measurements justify a different design.
- TD-014: retain Google Services/Secrets build-time plugins and current dependency versions pending actual releaseRuntimeClasspath and packaged APK inspection. Do not infer runtime dependency inclusion from commented catalog entries. No changes to AI Studio, Gradle wrapper, controller, signing or dependency policy.
- TD-013: calendar navigation extracted; additional broad ViewModel decomposition is intentionally not a release prerequisite without an Android regression baseline.

Release gates: complete authorized PR Release tests/lint including actual Room 3→6 and 5→6 tests; generate and review authentic historical/current schemas; perform physical upgrade and widget/alarm/Doze validation; check CPU/GPU/PSS/battery/startup/APK bytes with measured evidence; merge only after review; reserve 20004 in existing private ledger for exact approved main commit; dispatch using unchanged protected controller; verify one production-signed APK independently. No dispatch, signing or publication from this checkpoint.

## Eighth source slice: first Android PR validation and JSON regression

PR #39, head 9c060586a206d64a36d348051a079c0f12f3a35e, run [47204918703](https://github.com/latanvillegas/TodUno/actions/runs/47204918703), job 144606317736, completed with failure on 2026-12-03. KSP and Release Kotlin compilation completed; lintRelease completed without reported failure; 151 tests completed, 150 passed, one failed (ExampleRobolectricTest JSON round-trip, line 307: expected readable Europe/Madrid in raw JSON). The synthetic Room 3→6 test, external UID persistence, multipart backup, reminder, widget, navigation and quadratic regression tests passed. Root cause identified from the removed v1 slash normalization and Android JSONObject serialization. Restore unescaped forward slash representation consistently in single/multipart serialization and byte accounting; preserve literal backslashes and all validation limits. Added regression coverage, pending the next PR CI execution. No change to existing failing assertion, workflow, signer, or release identity. Authentic generated schema files are not exposed by the current validation workflow; actual historical DB/device validation remains pending. No merge, signing, reservation, or publication authorized.

## Ninth source slice: direct v5→v6 regression and verified green baseline

- PR #39, head b385033708ef41885bc3c4adb0686b75b4271d6e, [run 47216234098](https://github.com/latanvillegas/TodUno/actions/runs/47216234098), job 144646379322: BUILD SUCCESSFUL, 152 passed and zero failed, Release KSP/Kotlin, unit/Robolectric and lint. JSON compatibility regression passed. This result belongs to that exact head.
- Add a direct synthetic v5→v6 Room test using both fresh v5 SQL and historical migrated column-default variants, reconstructed from reviewed main e96dc729a1f7fde15b2b0232100aa884ab16f63b. Assert preservation of timed event, series index access, enabled reminder, history, nullable external UID, new UID and generated ID, and reopen. New test is pending CI; no production source, signing, Gradle or workflow change. Synthetic fixtures are not authentic exported schemas or on-device upgrade evidence.
- Current CI exports no artifacts; authentic historical/current Room schema files and device/upgrade validation remain outstanding. No release dispatch or private reservation created. Do not merge until the documented migration review gate is satisfied.
