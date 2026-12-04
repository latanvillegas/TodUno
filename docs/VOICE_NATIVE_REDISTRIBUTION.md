# Voice native runtime: redistribution hold (2026-12-04)

Technical validation passed for e3aa773. The private test preview may be signed only after matching embedded ORT build provenance, original notices, pinned source archive license collection and complete Release validation. Production distribution remains explicitly held for final review.

## Verified provenance
- Sherpa-ONNX 2.0.3, official static Android AAR: https://github.com/k2-fsa/sherpa-onnx/releases/tag/v2.0.3
- Publisher SHA-256: 7744a3a8f08f017d59c2d8ed8d9b700345561f5abe9f4e06dc6eaef3a0b977b4; size 39999115. The provision script must verify the downloaded bytes, Kotlin API classes and ELF alignment; a metadata match alone does not verify the archive.
- Apache-2.0 Sherpa LICENSE already included at app/src/main/assets/licenses/sherpa-onnx.txt. The v2 migration removes integrated eSpeak NG / piper-phonemize: https://k2-fsa.github.io/sherpa/onnx/faqs/update-v1.x-to-v2.x-espeak-ng.html
- Exact static ARM64 ORT dependency named in https://github.com/k2-fsa/sherpa-onnx/blob/v2.0.3/cmake/onnxruntime-android-aarch64-static.cmake is vendor release 1.28.2: https://github.com/csukuangfj/onnxruntime-libs/releases/tag/v1.28.2 . Its static ARM64 archive digest is bc68410f35f13df82c260830bf476ee5565f5efd0ec7622297829a929613c6c0.
- Microsoft ONNX Runtime uses MIT for its own code; additional upstream notices apply to included components. Fetches of Microsoft v1.28.2 LICENSE and ThirdPartyNotices.txt returned 404. The main branch notice is not evidence of the exact linked source revision. See https://github.com/k2-fsa/sherpa-onnx/issues/4262 (same version provenance question; maintainer states original licenses apply).
- Official model file layouts confirmed for Supertonic 3: https://k2-fsa.github.io/sherpa/onnx/tts/supertonic.html . Models are independently imported by the user, not bundled.

## Exit criteria
1. Establish exact ONNX Runtime source commit(s) and native dependency inventory for the selected AAR across supported ABIs. Obtain matching LICENSE and third-party notices and fulfill any applicable source/attribution obligations.
2. Include those notices with the APK and accessible credits, review model licenses separately, record hashes and sources. Do not substitute an unrelated tag or falsely assert clearance.
3. Verify downloaded AAR SHA-256, JNI classes, ELF segments, unsigned Release tests, lint and APK alignment. Device-level JNI and actual model inference still require real runtime testing.
4. Only then restore the preview signing/upload and release gates in a reviewed commit. Do not merge main or publish a production release in this phase.

The current CI runs technical validation but intentionally skips APK signing/upload. The production workflow has a fail-closed hold. No signing credentials or verification checks are weakened.

## Additional provenance investigation
- Candidate revision: https://github.com/intel/onnxruntime/commit/33ca9628233dc8f002435e868d4c2e9f82766ca1 (2026-09-02, ORT 1.28.2 cherry-pick). VERSION_NUMBER confirms 1.28.2. LICENSE blob 48bc6bb4996ac924359e8e28b9ae88970e5ed3fc and ThirdPartyNotices.txt blob fbd9f9a95f6013d8ecaef81e02b0033e5882a675 are available at that exact revision. This is candidate evidence only; Microsoft commit lookup is unavailable. The four vendor Android static library archives were uploaded 2026-09-03, consistent with but not proof of this revision.
- The candidate source CMakeLists embeds ORT Build Info with git-commit-id. The isolated push-only audit extracts that literal and per-ABI native hashes from the exact verified AAR without executing native code or building an APK. Its output is a JSON evidence artifact only. Missing or inconsistent commit prefixes leave the hold in place; even a complete match requires review of the rest of Sherpa's native dependency notices. Existing PR technical validation is deliberately not interrupted.

## Evidence and preview gate (2026-12-04)
- Audit run https://github.com/latanvillegas/TodUno/actions/runs/47449253452 confirms commit prefixes 33ca96282 (ARM64, ARMv7, x86_64) and 33ca962 (x86 ORT library), no conflicts; candidate match for every ABI. AAR did not include standalone notice files.
- Integrated Release run https://github.com/latanvillegas/TodUno/actions/runs/47448903180 passed test/lint/assemble and unsigned APK identity/alignment. No signed artifact in that run.
- Exact ORT license and notices are committed at their verified Git blob IDs. The new notice collector verifies those bytes, verifies native provenance, downloads the exact source archives pinned in Sherpa CMake (including Eigen and direct/transitive speech dependencies), checks SHA-256 and includes original notice files and source references in a single offline exportable asset. Failure blocks private preview signing. This is a conservative technical preview gate, not a legal opinion or comprehensive production clearance; production remains blocked by its existing gate. Review native dependency inventory and model-specific licenses before any public distribution.
