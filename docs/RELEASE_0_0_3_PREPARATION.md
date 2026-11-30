# Cosmic Premium 0.0.3 — release preparation

Date: 2026-11-30. Owner explicitly selected the existing 0.0.x development series and requested no changes to the original skill. Candidate 0.0.3 / 20003; this is not a signed APK or a published release.

## Compatibility and identity

- Last public release: v0.0.1 / 20001. Last verified signed candidate: 0.0.2 / 20002, run 46367685081, commit 685d7df680fad89c890c6c6f28d558783e4aa3f1.
- Review of 71 remote Actions runs (62 distinct commit SHAs; prior audit covered 57), the five subsequent build commits, and 16 current branch heads found no versionCode above 20002 in the reviewed source history. GitHub releases list only v0.0.1. Tag endpoint was unavailable for a new full tag audit; no claim of exhaustive current tag inspection. The previous audit observed no higher code. External store, sideload and reservation history after 0.0.2 is not independently visible.
- Candidate code 20003 is conditional on operator attestation that no other issued or reserved code exceeds 20002 and that v0.0.3 is unused. Do not dispatch without that attestation. If a higher code is found, stop and review a new allocation.
- Compatible optional preference fields and UI changes, no removed supported feature or Room schema migration. User-directed pre-1.0 numbering; this is not a claim that compatible new functionality is a patch under stable SemVer.
- Preserve application ID com.aistudio.selenialunar.kxmpzq, certificate SHA-256 8388ac50c1cfba89cff8d0df9c08f196e612d91f4836ef425ce5b14138778afe, min SDK 24, target SDK 36, Gradle 9.3.1, AGP 9.1.1 and Release-only CI.

## Controller

Use the original android-principal-engineer-v6.1.2.zip with SHA-256 5a618451998e1235ece42e5e4dceab8dfd6701b7c8db752a07f8277142a5afd4. No modification to the skill archive or extracted controller/engine. The TodUno-only adapter supplies a separate project-owned check_wrapper implementation with previously reviewed Gradle 9.3.1 pins; no policy bypass, no additional runner or job. Use the same private controller database, a 55-minute maximum reservation, exact main commit and an owner-attested private reservation record tied to this document. Review successful exact-commit runs before dispatch and use sign-only recovery when authorized if build succeeded but signing failed. Do not publish automatically.

## Gates

Static inspection and Python tooling checks are not Android tests. All Android tests, lint, assembly, signing, final APK inspection, real-device upgrades, contrast, widget resize and visual checks remain pending for 0.0.3. Do not represent prior 0.0.2 CI as evidence for this candidate. No new workflow run for documentation.
