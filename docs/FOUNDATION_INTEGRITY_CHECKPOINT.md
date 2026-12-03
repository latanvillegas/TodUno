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

Open: remaining TD-003 identity model, TD-006 calendar scheduling, TD-007 exactness/delivery checks, TD-009 generated schema history, UI range navigation verification, runtime/performance review, complete Release tests/lint and physical-device upgrade checks. Do not use this document as reservation evidence.
