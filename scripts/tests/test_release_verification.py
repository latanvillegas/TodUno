"""Offline regression tests for release identity, archive and tool output."""
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest.mock import patch

SCRIPTS = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(SCRIPTS))
import release_identity
import verify_release


class ReleaseIdentityTests(unittest.TestCase):
    def test_literal_identity(self):
        self.assertEqual(release_identity.read_identity('versionName = "0.0.2"\nversionCode = 20002'),
                         {"versionName": "0.0.2", "versionCode": "20002"})

    def test_duplicate_version_is_rejected(self):
        with self.assertRaises(ValueError):
            release_identity.read_identity('versionName = "0.0.2"\nversionCode = 20002\nversionCode = 20003')

    def test_dynamic_version_is_rejected(self):
        with self.assertRaises(ValueError):
            release_identity.read_identity('versionName = computeVersion()\nversionCode = 20002')


class ReleaseVerifierTests(unittest.TestCase):
    CERT = "a" * 64
    PACKAGE = "com.aistudio.selenialunar.kxmpzq"
    BADGING = "package: name='com.aistudio.selenialunar.kxmpzq' versionCode='20002' versionName='0.0.2'\nsdkVersion:'24'\ntargetSdkVersion:'36'\n"

    def verify(self, badging=None, cert=None, signing=None, alignment="", unsigned=False, entries=None):
        with tempfile.TemporaryDirectory() as temp:
            apk = Path(temp) / "app-release.apk"
            with zipfile.ZipFile(apk, "w") as z:
                for name, data in (entries if entries is not None else [("AndroidManifest.xml", b"synthetic manifest"), ("classes.dex", b"synthetic dex")]):
                    z.writestr(name, data)
            args = ["verify_release.py", "--apk", str(apk), "--expected-package", self.PACKAGE,
                    "--expected-version", "0.0.2", "--expected-version-code", "20002"]
            args += ["--manifest-only"] if unsigned else ["--expected-cert", self.CERT]
            if signing is None:
                signing = "Signer #1 certificate SHA-256 digest: " + (cert or self.CERT) + "\nVerified using v2 scheme (APK Signature Scheme v2): true\n"
            calls = [self.BADGING if badging is None else badging] + ([] if unsigned else [signing, alignment])
            with patch.object(sys, "argv", args), patch.object(verify_release.shutil, "which", return_value="aapt2"), patch.object(verify_release, "run", side_effect=calls) as sdk:
                try:
                    return verify_release.main()
                finally:
                    self.assertEqual(sdk.call_count, 1 if unsigned else 3)

    def test_legacy_sdk_label(self):
        self.assertEqual(self.verify(), 0)

    def test_current_sdk_label(self):
        self.assertEqual(self.verify(self.BADGING.replace("sdkVersion:", "minSdkVersion:")), 0)

    def test_current_sdk_crlf(self):
        self.assertEqual(self.verify(self.BADGING.replace("sdkVersion:", "minSdkVersion:").replace("\n", "\r\n")), 0)

    def test_unsigned_manifest(self):
        self.assertEqual(self.verify(unsigned=True), 0)

    def test_unexpected_higher_version_code_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "versionCode"):
            self.verify(self.BADGING.replace("20002", "20003"))

    def test_wrong_package_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "Unexpected name"):
            self.verify(self.BADGING.replace(self.PACKAGE, "com.example"))

    def test_wrong_version_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "versionName"):
            self.verify(self.BADGING.replace("0.0.2", "0.0.3"))

    def test_debuggable_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "Debuggable"):
            self.verify(self.BADGING + "application-debuggable\n")

    def test_test_only_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "Test-only"):
            self.verify(self.BADGING + "testOnly='-1'\n")

    def test_split_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "Split APK"):
            self.verify(self.BADGING.replace("versionCode=", "split='config.arm64_v8a' versionCode="))

    def test_wrong_min_sdk_rejected_both_formats(self):
        for label in ("sdkVersion", "minSdkVersion"):
            with self.subTest(label=label), self.assertRaisesRegex(RuntimeError, "minimum SDK"):
                self.verify(self.BADGING.replace("sdkVersion:'24'", f"{label}:'25'"))

    def test_missing_sdk_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "minimum SDK"):
            self.verify(self.BADGING.replace("sdkVersion:'24'\n", ""))

    def test_conflicting_sdk_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "minimum SDK"):
            self.verify(self.BADGING + "minSdkVersion:'25'\n")

    def test_wrong_target_sdk_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "target SDK"):
            self.verify(self.BADGING.replace("targetSdkVersion:'36'", "targetSdkVersion:'35'"))

    def test_wrong_signer_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "Signer certificate mismatch"):
            self.verify(cert="b" * 64)

    def test_duplicate_signer_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "exactly one verified APK signer"):
            self.verify(signing=f"Signer #1 certificate SHA-256 digest: {self.CERT}\nSigner #2 certificate SHA-256 digest: {self.CERT}\nVerified using v2 scheme (APK Signature Scheme v2): true\n")

    def test_old_scheme_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "No modern APK signing scheme"):
            self.verify(signing=f"Signer #1 certificate SHA-256 digest: {self.CERT}\nVerified using v1 scheme (JAR signing): true\n")

    def test_alignment_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "ZIP alignment"):
            self.verify(alignment=RuntimeError("bad alignment"))

    def test_missing_dex_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "ZIP/ELF"):
            self.verify(entries=[("AndroidManifest.xml", b"manifest")])

    def test_invalid_elf_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "ELF"):
            self.verify(entries=[("AndroidManifest.xml", b"manifest"), ("classes.dex", b"dex"), ("lib/arm64-v8a/libbad.so", b"not ELF")])

    def test_aggregate_errors(self):
        with self.assertRaises(RuntimeError) as result:
            self.verify(self.BADGING.replace("sdkVersion:'24'", "minSdkVersion:'25'"), cert="b" * 64, alignment=RuntimeError("bad alignment"))
        for expected in ("minimum SDK", "Signer certificate mismatch", "ZIP alignment"):
            self.assertIn(expected, str(result.exception))


if __name__ == "__main__":
    unittest.main()
