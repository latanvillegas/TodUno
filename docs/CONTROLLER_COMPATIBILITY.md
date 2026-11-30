# TodUno controller compatibility checkpoint

The frozen Android Principal Engineer 6.1.1 archive remains byte-for-byte unchanged:
SHA-256 41542447c3abb66492ed2af4ad6a0c1a667187eddea6ea7fccf83e6823805976.

The skill's existing-project compatibility policy preserves a reviewed compatible toolchain; its wrapper preflight nevertheless pins Gradle 8.13. Official AGP 9.1.1 notes require Gradle 9.3.1 and Build Tools 36.0.0. The reviewed project JAR Git blob 61285a659d17295f1de7c53e24fdf13ad755c379 (46175 bytes) matches the official Gradle v9.3.1 source tree. Official SHA-256 pins:
- JAR b3a875ddc1f044746e1b1a55f645584505f4a10438c1afea9f15e92a7c42ec13
- Binary distribution b266d5ff6b90eada6dc3b20cb090e3731302e553a27c5d3e4df1f0d76beaff06

Sources: https://gradle.org/release-checksums/ ; https://github.com/gradle/gradle/tree/v9.3.1/gradle/wrapper ; https://developer.android.com/build/releases/agp-9-1-0-release-notes .

scripts/toduno_controller.py verifies the exact archive hash and extracts the original controller and engine unchanged into a private temporary directory. Only the reviewed wrapper version and two digest pins in a temporary copy of check_wrapper.py are changed. All original wrapper syntax and identity checks remain. The adapter supports preflight, plan, guarded dispatch and reconciliation through the original controller; no Gradle or credential mutation occurs in the adapter itself. The temporary copy is removed on completion.

Local Python checks passed: exact controller/engine bytes, reversible pin-only diff, controller CLI load, wrong JAR rejection, wrong archive rejection, changed verifier rejection, archive integrity. Actual clean-checkout preflight and authenticated plan are pending on the owner's AntiGem checkout; the wrapper JAR was retrieved as Base64 and its SHA-256 independently matched the reviewed pin. A real checkout is still required. The original controller's run-history and budget restrictions remain intact. Do not use manual dispatch to bypass these restrictions.

Published version remains 0.0.1 / 20001; the owner selected and reserved 0.0.2 / 20002 after the remote audit and external high-water-mark attestation. See RELEASE_0_0_2_PREPARATION.md. No new Android build or release has been performed.
