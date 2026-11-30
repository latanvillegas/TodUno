# TodUno Foundation 0.0.2 — preparation checkpoint

Date: 2026-11-30. Reviewed default branch: 1423ab383dd1dd66cd3d15d2754374e0be44d7ef.

## Version decision

The owner explicitly selected 0.0.2, superseding the 0.1.0 recommendation. The pre-1.0 version is owner-selected; the integrated changes include fixes and backward-compatible Settings/About functionality, so this is not a claim that all changes are PATCH-only under the skill's stable-contract policy.

| Field | Published baseline | Proposed candidate |
| --- | --- | --- |
| versionName | 0.0.1 | 0.0.2 |
| versionCode | 20001 | 20002 (not reserved) |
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

The candidate 20002 is NOT allocated. Before changing the effective Gradle version or merging a release-identity change, establish the highest code across offline APKs, external stores/channels and any independent reservations, and coordinate the allocation. If the maximum is 20001 and 20002 is unused, reserve 20002; otherwise allocate an unused integer above the confirmed high-water mark.

The original skill archive SHA-256 matches the frozen checkpoint. The execution environment cannot resolve github.com for git checkout and has no authenticated gh CLI. The compatible adapter presently supports preflight/plan only. A real clean-checkout preflight, authenticated plan and authorized controller dispatch path are still required; do not use a manual dispatch as a bypass.

Keep app/build.gradle.kts at 0.0.1 / 20001 so the existing release identity guard remains closed. Keep CHANGELOG.md Unreleased and historical store metadata unchanged until the candidate is reviewed and reserved. No tag, CI dispatch, Android build, signature change, credential change, or publication is authorized by this preparation record. Preserve the existing signer, toolchain, APK-only contract and isolated signing.
