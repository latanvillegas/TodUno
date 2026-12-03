# Foundation integrity checkpoint

Base: e96dc729a1f7fde15b2b0232100aa884ab16f63b. Candidate 0.0.4 / 20004. No version, signing, workflow, visual theme or schema changes.

Source fixes prepared:
- TD-001: share the 1800–2200 portable agenda range with the recurrence generator, ICS and JSON restore. Existing narrower UI date pickers are unchanged.
- TD-010: share title validation allowing line breaks and tabs; other control characters remain rejected.
- TD-003 (partial): include event end and active reminder definition in the merge key. Persistent external UID identity and full reconciliation of edits remain open.
- TD-005: manual note insertion checks duplicates transactionally using the existing case-insensitive date/title/category policy. Zero means not inserted; do not schedule another reminder.
- TD-004: use decimal discriminant and stable root formula with an API-24-compatible square root implementation.

Evidence: existing independent JVM probe for TD-004 passed 17 cases; this is not an Android Release test. Added JUnit/Robolectric regression cases have not run. No signed APK, no CI dispatch, no merge, no release reservation or publication.

Open: TD-002 (recoverable large backups without silently rejecting existing data), remaining TD-003 identity model, UI range navigation verification, runtime/performance/security review, complete Release tests/lint and physical-device upgrade checks. Do not use this document as reservation evidence.
