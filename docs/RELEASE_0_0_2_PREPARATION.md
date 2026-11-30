# TodUno Foundation 0.0.2 — preparation checkpoint

Date: 2026-11-30. Reviewed default branch: 1423ab383dd1dd66cd3d15d2754374e0be44d7ef.

## Version decision

The owner explicitly selected 0.0.2, superseding the 0.1.0 recommendation. The pre-1.0 version is owner-selected; the integrated changes include fixes and backward-compatible Settings/About functionality, so this is not a claim that all changes are PATCH-only under the skill's stable-contract policy.

| Field | Published baseline | Proposed candidate |
| --- | --- | --- |
| versionName | 0.0.1 | 0.0.2 |
| versionCode | 20001 | 20002 (reserved) |
| Application ID | com.aistudio.selenialunar.kxmpzq | unchanged |

## Remote history evidence

- GitHub Releases lists v0.0.1 as the only currently published release.
- Twelve Git tags were inspected: v0.0.1 (20001) and v1.0.3 through v1.0.13 (1). Tag v0.0.2 was absent.
- The app build configuration history includes 1.0.14 / 14 and 2.0.0 / 20000. The maximum literal versionCode observed is 20001.
- All 66 visible Actions runs were listed; 61 belong to the historical Android release workflow (ID 400946349). The Gradle identity declarations at all 57 distinct run head commits were inspected: 32 at 20001, 7 at 20000, 5 at 14, and 13 at 1. No active run was observed at the checkpoint. These are source declarations, not independent inspection of every historical APK.
- All nine visible branch heads were inspected (including main and the migration branch); none declares a code above 20001.
- Historical runs 44212992111 (publication), 45286823348 (signed 2.0.0 candidate without publication), and 45291680864 (published 0.0.1) corroborate the release history. Do not rewrite old tags or artifacts.

Sources: https://github.com/latanvillegas/TodUno/actions ; https://github.com/latanvillegas/TodUno/tags ; https://github.com/latanvillegas/TodUno/releases .

## Fail-closed gates

On 2026-11-30 the owner confirmed there are no externally distributed, published or reserved APKs with a versionCode greater than 20001. Combined with the remote source history audit, the accepted high-water mark is 20001. Reserve 20002 exclusively for Foundation 0.0.2. This is an owner attestation, not an independent inspection of external APKs or stores. Do not reuse this code for a different delivered release.

The original skill archive SHA-256 matches the frozen checkpoint. The execution environment cannot resolve github.com for git checkout and has no authenticated gh CLI. The draft adapter now exposes dispatch and reconciliation via the original controller, with a private reservation evidence record and the original persistent ledger. A real clean-checkout preflight, authenticated plan, review of the adapter and actual authorized dispatch remain pending; do not use manual dispatch as a bypass.

Set app/build.gradle.kts to 0.0.2 / 20002. Keep CHANGELOG.md Unreleased until actual publication; prepare release notes for the reserved code while preserving historical metadata. The manual workflow remains unchanged. No tag, CI dispatch, Android build, signature change, credential change or publication has been performed by this reservation. Preserve the existing signer, toolchain, APK-only contract and isolated signing.

## Additional dispatch safeguards (draft)

The adapter requires a private, external JSON reservation record with the exact reviewed commit, versionName (0.0.2), versionCode, previous_max, all_channels_reviewed (true), and evidence_sha256 (lowercase SHA-256 of the independently retained evidence). The record is an operator attestation, not proof of history. Do not create it until the external audit is complete. State DB and reservation must be outside the checkout, in an owner-only directory, and dispatch requires explicit --authorized. The adapter delegates to the frozen original controller for preflight, remote planning, budget, persistent dispatch claims and reconciliation. No additional workflow or build is introduced.

Local validation: the original 141 skill Python tests and nine reservation-gate unit tests passed. Adapter integration and actual authenticated checkout/plan/dispatch are not yet verified. The external-channel high-water mark is established by the owner's attestation above; no historical offline binaries were independently inspected.

## Reservation activation checks

At allocation, GitHub showed no active Actions runs, no v0.0.2 tag, and the preparation PR was mergeable against the unchanged reviewed main. The frozen ZIP SHA-256 was recomputed. All 141 upstream Python tests and all nine reservation-gate tests passed again; the tested gate and test sources match their Git blob IDs. Actual Android tests, authenticated controller plan and device verification remain pending. The canonical effective version is app/build.gradle.kts. No separate version configuration is introduced.

## Consolidated CI remediation

Run 46364672403 executed 55 Gradle tasks and discovered 48 host tests (37 passed, 11 failed). All 11 failures were in the two classes using createComposeRule, reported at RoboMonitoringInstrumentation. The short console output did not preserve the exception message. AGP release host tests cannot rely on the debug helper manifest: a test-only ReleaseComposeHost now explicitly registers ComponentActivity in Robolectric and launches it only where UI content is needed. Non-UI backup/Room/bitmap tests no longer launch an Activity. Existing test assertions are retained, and UI lazy-list targets are scrolled into view before use. Full failure causes and stack traces are enabled. The same Release-only Gradle invocation uses --continue to collect independent test/lint/assembly failures; nonzero exit still blocks transfer and signing. No test failure is ignored. No change to app runtime source, signer, version, dependencies of the production variant or skill archive. Actual test/build/sign success remains to be verified in CI.
