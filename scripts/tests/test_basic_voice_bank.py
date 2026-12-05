"""Regression for AAPT's special treatment of .gz asset names."""
import gzip
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
import zipfile

SCRIPTS = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(SCRIPTS))
from generate_basic_voice import clips, RATE

class BasicVoiceBankTest(unittest.TestCase):
    def verify_archive(self, rename=False, corrupt=False):
        payload = gzip.compress(bytes([128, 129, 127])*100, mtime=0)
        names = {name+".ulaw.bin": hashlib.sha256(payload).hexdigest() for name in clips}
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp)/"app.apk"
            with zipfile.ZipFile(apk, "w") as z:
                z.writestr("assets/voice_basic/manifest.json", json.dumps({
                    "sample_rate": RATE, "encoding": "mu-law-centered-8", "clips": names
                }))
                for index, name in enumerate(names):
                    target = name.removesuffix(".bin") if rename and index == 0 else name
                    z.writestr("assets/voice_basic/"+target, b"broken" if corrupt and index == 0 else payload)
            return subprocess.run([sys.executable, str(SCRIPTS/"verify_basic_voice_bank.py"), str(apk)],
                                  capture_output=True, text=True)
    def test_neutral_suffix_and_gzip_payload(self):
        result = self.verify_archive()
        self.assertEqual(result.returncode, 0, result.stderr)
    def test_renamed_asset_rejected(self):
        result = self.verify_archive(rename=True)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("Missing clips", result.stderr)
    def test_corrupt_audio_rejected(self):
        self.assertNotEqual(self.verify_archive(corrupt=True).returncode, 0)
