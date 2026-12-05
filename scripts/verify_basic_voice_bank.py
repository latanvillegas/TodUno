#!/usr/bin/env python3
"""Verify generated audio files in the APK before signing."""
import gzip
import hashlib
import json
from pathlib import Path
import sys
import zipfile
from generate_basic_voice import clips, MAX_BANK, RATE

with zipfile.ZipFile(Path(sys.argv[1])) as z:
    prefix = "assets/voice_basic/"
    manifest = json.loads(z.read(prefix+"manifest.json"))
    assert manifest["sample_rate"] == RATE and manifest["encoding"] == "mu-law-centered-8"
    expected = {name+".ulaw.bin" for name in clips}
    assert set(manifest["clips"]) == expected
    actual = {name[len(prefix):] for name in z.namelist() if name.startswith(prefix) and name.endswith(".ulaw.bin")}
    assert actual == expected, f"Missing clips: {sorted(expected - actual)}; unexpected clips: {sorted(actual - expected)}"
    unexpected = {name for name in z.namelist() if name.startswith(prefix) and not name.endswith("/") and name != prefix+"manifest.json" and name[len(prefix):] not in expected}
    assert not unexpected, f"Unexpected voice assets: {sorted(unexpected)}"
    total = 0
    for name, digest in manifest["clips"].items():
        data = z.read(prefix+name)
        assert hashlib.sha256(data).hexdigest() == digest
        pcm = gzip.decompress(data)
        assert 0 < len(pcm) <= RATE*6
        total += len(data)
    assert total <= MAX_BANK
    print(f"Verified basic offline speech: {len(expected)} clips, {total} bytes")
