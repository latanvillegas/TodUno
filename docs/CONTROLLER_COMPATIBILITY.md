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

## Adaptive release-first candidate compatibility — 2026-12-01

The owner supplied `android-principal-engineer-feat-adaptive-release-first-v7.zip`, SHA-256 `cfdc9ae77360be5de39f98cfa485d4a12be627771db56f1882fea4dbfefb823c`. Its SKILL.md still declares released metadata 6.1.2 and the changelog proposes 7.0.0 under Unreleased; do not describe this archive as a published stable v7. Both supplied ZIPs passed archive integrity checks and remain byte-for-byte unchanged. The candidate's controller.py is byte-identical to the frozen 6.1.2 controller (SHA-256 `ef80bf0d4a7a84110a5741b529ea18e00bf18d8db7b6b346d2b062a276d5e053`). The updated engine.py adds optional adaptive workflow matching and pagination; its default plan remains enterprise. TodUno's mandatory protected two-job CMS workflow and private exact-commit controller remain in force; no normal-CI substitution, local Android compilation, new signer, dependency or toolchain upgrade.

The project-owned adapter now recognizes only these two exact archive digests and their fixed member prefixes, retaining backward compatibility. It extracts only the original controller and engine and supplies the unchanged TodUno Gradle 9.3.1 wrapper verifier. It does not expose a profile override, relax private-path or reservation validation, change the 55-minute default budget, or add a dispatch path. Unknown archives fail closed. Both real archives were tested through prepare and the extracted controller CLI help; the resulting controller/engine files matched the corresponding archive members byte for byte. Three new Python regression tests passed, using only temporary synthetic inputs for dispatch guards. The candidate skill's offline Python suite passed 151/151 on Python 3.13.5, Pillow 12.3.0, PyYAML 6.0.3 (local versions, not the candidate CI dependency pins); no Android test or real dispatch occurred. Full clean-checkout preflight, authenticated plan, same existing private ledger and exact-commit reservation remain required.
