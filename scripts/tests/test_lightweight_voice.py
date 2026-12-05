"""Regression tests for the external-voice APK size and content gate."""
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import verify_lightweight_voice as gate

class LightweightVoiceTests(unittest.TestCase):
    def verify_entries(self, entries):
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "app.apk"
            with zipfile.ZipFile(apk, "w") as archive:
                for path, data in entries:
                    archive.writestr(path, data)
            return gate.verify(apk)

    def test_existing_androidx_libraries_allowed(self):
        paths = sorted(gate.ALLOWED_NATIVE_PATHS)
        self.assertEqual(len(paths), 8)
        self.assertEqual(self.verify_entries([(path, b"synthetic") for path in paths]), 8)

    def test_no_native_libraries_allowed(self):
        self.assertEqual(self.verify_entries([("classes.dex", b"synthetic")]), 0)

    def test_any_other_native_library_rejected(self):
        for path in ("lib/arm64-v8a/libsherpa-onnx-jni.so", "lib/x86/libonnxruntime.so",
                     "assets/libandroidx.graphics.path.so", "lib/unknown/libdatastore_shared_counter.so",
                     "lib/arm64-v8a/libwhisper.so", "lib/arm64-v8a/libarbitrary.so"):
            with self.subTest(path=path), self.assertRaisesRegex(ValueError, "Unexpected native library"):
                self.verify_entries([(path, b"synthetic")])

    def test_embedded_models_rejected(self):
        for suffix in gate.MODEL_SUFFIXES:
            with self.subTest(suffix=suffix), self.assertRaisesRegex(ValueError, "Unexpected embedded model"):
                self.verify_entries([("assets/model" + suffix.upper(), b"synthetic")])

    def test_voice_assets_rejected(self):
        for marker in gate.VOICE_ASSET_MARKERS:
            with self.subTest(marker=marker), self.assertRaisesRegex(ValueError, "Unexpected voice engine asset"):
                self.verify_entries([("assets/" + marker + "/data.txt", b"synthetic")])

    def test_size_budget_unchanged(self):
        with self.assertRaisesRegex(ValueError, "exceeds lightweight budget"):
            self.verify_entries([("assets/large.dat", b"0" * gate.MAX_APK_BYTES)])
