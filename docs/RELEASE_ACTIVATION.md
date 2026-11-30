# Release activation checkpoint

Published GitHub release: v0.0.1 (source versionCode 20001). Published APK certificate verified independently by owner: 8388ac50c1cfba89cff8d0df9c08f196e612d91f4836ef425ce5b14138778afe.

Credential migration: run 46358279815, commit abf9094fea952b3cfdf23eef0beb5d2c3a7ee284, conclusion success. The owner confirmed that the five final protected environment secrets exist and the temporary environment secret was removed. Actual PAT revocation was not independently confirmed. No credential value or private key is recorded here.

The release workflow replaces the temporary administrative migration on main. The release identity guard runs before SDK/Gradle preparation. The owner-selected next version 0.0.2 / 20002 is reserved after the remote audit and owner attestation of the external high-water mark. The effective Gradle identity is updated for the candidate; the published version remains 0.0.1 / 20001. See RELEASE_0_0_2_PREPARATION.md for evidence and pending execution gates. Do not overwrite v0.0.1.

Preflight incompatibility: unmodified skill 6.1.1 scripts/check_wrapper.py hard-codes Gradle 8.13 JAR and distribution fingerprints and is called by controller.py preflight. TodUno uses reviewed Gradle 9.3.1 and AGP 9.1.1. Do not downgrade, bypass the controller or modify the frozen skill. The reviewed project-specific adapter preserves the frozen archive and updates the temporary verifier pins; dispatch remains subject to the original controller and its reservation and clean-checkout gates. The current agent environment also has no working GitHub DNS or authenticated gh checkout. No CI dispatch, Android compilation, tag or publication performed.

Pending: actual release-only tests/lint, dependency graph review and inventory, independent APK ZIP/ELF and manifest/testOnly verification, device upgrade, alarms, accessibility, performance, publication authorization. Retain previous credentials until signed release verification; no automated publication.
