# Stability: backup persistence

Baseline: main at 6f1a2716c2074111934aad0ab462bc8701952b71. Scope: backup import correctness and migration regression coverage.

Acceptance criteria:
- Distinct notes and calculations containing delimiters are not accidentally collapsed.
- Concurrent backup imports deduplicate inside one Room transaction.
- JSON null badge labels remain null; raw strings respect declared limits.
- An interrupted preference write after a database merge is reported explicitly; retrying the same backup does not duplicate retained notes/history.
- A synthetic version-3 SQLite fixture migrates to version 4 while retaining identifiers, timestamps and records and setting reminder defaults.

The schema version, existing migration, application ID, signing identity, backup format and retention limit remain unchanged. Room and DataStore are independent stores, so this is not a distributed transaction or a crash-recovery journal. The synthetic migration fixture is not a historical production database. A full process-death recovery design, exported Room schemas, actual historical upgrade and alarm reconciliation after partial restore remain follow-up work.

No Android tests or builds have been executed for this slice. RED and GREEN CI evidence are pending. The current main workflow still runs Debug tasks; do not open a main-targeted PR or trigger that workflow until the release-only CI conflict has been resolved. No release version or published artifacts have been changed.
