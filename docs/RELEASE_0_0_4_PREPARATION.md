# Cosmic Premium 0.0.4 — pre-activation review

Date: 2026-11-30. Proposed name 0.0.4 and code 20004 in the existing owner-selected unstable 0.0.x series. This document is preparation, NOT a reservation, authorization record, or release activation.

## Verified remote observations

- Public release list: v0.0.1 only. Exact refs for v0.0.3 and v0.0.4 returned 404. This is not a complete audit of all tags.
- Main: 8e72492d6832285a83ca524012222e3bbdb20489. Run [46441283939](https://github.com/latanvillegas/TodUno/actions/runs/46441283939) concluded success on this SHA; both build and sign jobs succeeded, including the test/lint/assemble step and sign/verify step. Artifact app-release-apk (ID 15390185837) was listed as not expired. The artifact's reported digest is for the archive, not an independently computed APK hash. Do not reuse that digest as the APK SHA-256.
- Actions listing reported 74 runs and branch listing reported 19 branch heads. The prior documented history audit covered 71 runs; the current review checked the source version at the three newest run SHAs, the draft PR head a251b4be9282e08c2f077037bd7fb9bf5307c286 and the feature/cosmic-premium and fix/cosmic-dashboard-navigation-test heads. Each was 0.0.3 / 20003. No higher code was found in this limited review; this is not an exhaustive new historical audit. In-progress and queued queries returned zero.
- External stores, sideload distributions, other operators' reservations, and the private controller ledger are not visible. Therefore the global high-water mark cannot be established or attested here.

## Compatibility and activation requirements

Keep application ID com.aistudio.selenialunar.kxmpzq, production certificate SHA-256 8388ac50c1cfba89cff8d0df9c08f196e612d91f4836ef425ce5b14138778afe, min SDK 24, target SDK 36, reviewed Gradle/AGP stack, Room schema and compatible JSON v1. Recurring alarm records are an optional field. No new permissions or dependencies in the reviewed PR. New functionality is compatible in intent, but upgrade and device evidence are still required.

The effective Gradle identity and project-specific reservation gate still refer to 0.0.3 / 20003. Do not run the new source under the old identity. After a complete remote/external history review and owner attestation of the highest issued or reserved code, allocate the next unused code (20004 only if the maximum is 20003). Then update the app identity and project-owned gate together with its tests, review the final diff and synchronize documentation. Do not edit the frozen skill. Review and approve merging to the default branch before any signing dispatch; the workflow rejects non-default-branch builds. Use the same private controller ledger, with evidence for the exact reviewed default-branch SHA and private reservation record tied to the approved preparation document. No public reservation record or fabricated attestation.

## Quality and release gates

- Frozen skill ZIP SHA-256: 5a618451998e1235ece42e5e4dceab8dfd6701b7c8db752a07f8277142a5afd4. Local Python-only skill tests: 146 passed (not Android tests). No local Android build.
- Complete static source and dependency review; resolve third-party notices and resource rights. Record any unresolved coverage and do not claim a complete SBOM from declared dependencies.
- Confirm no active runs, check reusable exact-commit artifact, then use the original controller and project adapter with the existing reviewed CI budget and claim. One necessary Release-only attempt; no direct workflow bypass or new jobs.
- Verify exact-commit CI success, release tests/lint/assembly, separate protected signing and signed universal app-release.apk identity, signer, SHA-256 and size. If signing fails after build, review retained CMS and authorized sign-only recovery before considering another full attempt.
- Install the verified candidate on authorized physical devices. Check upgrade and data retention from the previous verified candidate; JSON round trip; alarms including Doze/reboot/permission denial; clock/date changes; TalkBack, font scaling, contrast, orientation and five owner-supplied reference screens. Compare genuine screenshots, not mockups.
- Publication is a distinct approval after all required gates and license/privacy/listing review.

## Current blockers

No authenticated gh CLI, working GitHub DNS/checkout, private reservation ledger, owner-attested external high-water mark or authorized physical devices in the current execution environment. The connected GitHub interface supports repository inspection and commits but exposes no fresh workflow dispatch operation. No release identity activation, merge, dispatch, tag or publication was performed. The existing signed candidate remains untouched.

## Follow-up evidence — 2026-11-30

The complete visible 19-branch head set from the preceding remote listing was checked against each head's app/build.gradle.kts (including the subsequent PR head 6489bcb7d58306e7b06f1ffc06e0b4bcd6cfec68). All returned a single identity from 0.0.1 / 20001 through 0.0.3 / 20003. The maximum observed on those heads and the three recent run SHAs is 20003. This is not proof of the maximum across external channels or every historical ref. No private ledger was available. The frozen ZIP was independently hashed again and its 146 Python-only tests passed; no Android tests were run locally.

Prior 0.0.3 evidence from the successful signing job 141928773317: reported APK SHA-256 ae92a6a87d9a20e6b219fac55d4e50fe90f166775f9c29f3c85ccc5aa24bcd6b; APK size 1684405 bytes; reported signer certificate SHA-256 8388ac50c1cfba89cff8d0df9c08f196e612d91f4836ef425ce5b14138778afe. These are CI log observations, not an independent download or local APK verification and do not apply to 0.0.4. The proposed identity remains inactive and the workflow remains undispatched.
