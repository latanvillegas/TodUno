# Voice native runtime: redistribution hold (2026-12-04)

Technical validation is authorized; distribution is not cleared. Preview-28 remains the last installable validated preview. This hold is a conservative project decision, not a determination that the binary is unlawfully licensed.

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
