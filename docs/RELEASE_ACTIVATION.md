# Release activation checkpoint

Published GitHub release: v0.0.1 (source versionCode 20001). Published APK certificate verified independently by owner: 8388ac50c1cfba89cff8d0df9c08f196e612d91f4836ef425ce5b14138778afe.

Credential migration: run 46358279815, commit abf9094fea952b3cfdf23eef0beb5d2c3a7ee284, conclusion success. The owner confirmed that the five final protected environment secrets exist and the temporary environment secret was removed. Actual PAT revocation was not independently confirmed. No credential value or private key is recorded here.

The release workflow replaces the temporary administrative migration on main. The release identity guard runs before SDK/Gradle preparation. The owner-selected next version 0.0.2 / 20002 is reserved after the remote audit and owner attestation of the external high-water mark. The effective Gradle identity is updated for the candidate; the published version remains 0.0.1 / 20001. See RELEASE_0_0_2_PREPARATION.md for evidence and pending execution gates. Do not overwrite v0.0.1.

Preflight incompatibility: unmodified skill 6.1.1 scripts/check_wrapper.py hard-codes Gradle 8.13 JAR and distribution fingerprints and is called by controller.py preflight. TodUno uses reviewed Gradle 9.3.1 and AGP 9.1.1. Do not downgrade, bypass the controller or modify the frozen skill. The reviewed project-specific adapter preserves the frozen archive and updates the temporary verifier pins; dispatch remains subject to the original controller and its reservation and clean-checkout gates. The current agent environment also has no working GitHub DNS or authenticated gh checkout. No CI dispatch, Android compilation, tag or publication performed.

Pending: actual release-only tests/lint, dependency graph review and inventory, independent APK ZIP/ELF and manifest/testOnly verification, device upgrade, alarms, accessibility, performance, publication authorization. Retain previous credentials until signed release verification; no automated publication.

## 0.0.4 candidate checkpoint — 2026-12-01

The owner attested maximum issued/reserved versionCode 20003 and authorized preparation of 0.0.4 / 20004. The draft PR updates the Gradle identity and project-specific reservation gate, with no change to the frozen skill, workflow, signing identity or historical artifacts. See [RELEASE_0_0_4_PREPARATION.md](RELEASE_0_0_4_PREPARATION.md). Actual reservation in the existing private controller ledger, reviewed default-branch commit, release-only CI, independent signed APK verification and device checks remain pending. This is not a dispatch or publication approval record.
