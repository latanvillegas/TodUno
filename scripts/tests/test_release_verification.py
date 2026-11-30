"""Offline regression tests for release identity and verification."""
import importlib.util
import sys
import tempfile
import unittest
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
    BADGING = "package: name='com.aistudio.selenialunar.kxmpzq' versionCode='20002' versionName='0.0.2'\nsdkVersion:'24'\ntargetSdkVersion:'36'\n"

    def verify(self, badging, cert=None):
        with tempfile.TemporaryDirectory() as temp:
            apk = Path(temp) / "app-release.apk"
            apk.write_bytes(b"synthetic fixture; SDK calls mocked")
            args = ["verify_release.py", "--apk", str(apk), "--expected-package",
                    "com.aistudio.selenialunar.kxmpzq", "--expected-version", "0.0.2",
                    "--expected-version-code", "20002", "--expected-cert", self.CERT]
            signing = "Signer #1 certificate SHA-256 digest: " + (cert or self.CERT) + "\nVerified using v2 scheme (APK Signature Scheme v2): true\n"
            with patch.object(sys, "argv", args), patch.object(verify_release.shutil, "which", return_value="aapt2"), patch.object(verify_release, "run", side_effect=[badging, signing, ""]):
                return verify_release.main()

    def test_exact_identity(self):
        self.assertEqual(self.verify(self.BADGING), 0)

    def test_unexpected_higher_version_code_rejected(self):
        with self.assertRaises(RuntimeError):
            self.verify(self.BADGING.replace("20002", "20003"))

    def test_debuggable_rejected(self):
        with self.assertRaises(RuntimeError):
            self.verify(self.BADGING + "application-debuggable\n")

    def test_wrong_sdk_rejected(self):
        with self.assertRaises(RuntimeError):
            self.verify(self.BADGING.replace("targetSdkVersion:'36'", "targetSdkVersion:'35'"))

    def test_wrong_signer_rejected(self):
        with self.assertRaises(RuntimeError):
            self.verify(self.BADGING, "b" * 64)

if __name__ == "__main__":
    unittest.main()
