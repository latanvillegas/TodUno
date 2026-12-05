#!/usr/bin/env python3
"""Collect original notices from the exact pinned native sources; do not execute them."""
import hashlib
import io
import json
from pathlib import Path, PurePosixPath
import re
import subprocess
import sys
import tarfile
import tempfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "voice-engine/src/main/assets/licenses"
OUT = ASSETS / "voice-native-notices.txt"
PINS = json.loads((ROOT / "scripts/voice_native_sources.json").read_text())
MAX_ARCHIVE = 100 * 1024 * 1024
MAX_NOTICE = 4 * 1024 * 1024
MAX_TOTAL = 32 * 1024 * 1024
NOTICE_NAME = re.compile(r"^(?:licen[cs]e|copying|copyright|notices?|third[_ -]?party[_ -]?notices?)(?:[._ -].*)?$", re.I)

def download(pin, path):
    digest = hashlib.sha256()
    count = 0
    request = urllib.request.Request(pin["url"], headers={"User-Agent": "TodUno-native-notice-audit"})
    with urllib.request.urlopen(request, timeout=90) as response, path.open("wb") as output:
        while chunk := response.read(65536):
            count += len(chunk)
            if count > MAX_ARCHIVE:
                raise ValueError("Archive exceeds limit: " + pin["name"])
            digest.update(chunk)
            output.write(chunk)
    if digest.hexdigest() != pin["sha256"]:
        raise ValueError("Source digest mismatch: " + pin["name"])

def is_notice(name):
    path = PurePosixPath(name)
    return bool(NOTICE_NAME.fullmatch(path.name) or
                (any(p.lower() in ("licenses", "licences") for p in path.parts[:-1])
                 and path.suffix.lower() in ("", ".txt", ".md")))

def read_notices(path):
    if zipfile.is_zipfile(path):
        with zipfile.ZipFile(path) as archive:
            for item in archive.infolist():
                if item.is_dir() or not is_notice(item.filename):
                    continue
                if item.file_size > MAX_NOTICE:
                    raise ValueError("Oversized notice")
                yield item.filename, archive.read(item)
    else:
        with tarfile.open(path, "r:*") as archive:
            for item in archive:
                if not item.isfile() or not is_notice(item.name):
                    continue
                if item.size > MAX_NOTICE:
                    raise ValueError("Oversized notice")
                stream = archive.extractfile(item)
                if stream is not None:
                    yield item.name, stream.read()

def main():
    provenance = json.loads(subprocess.check_output(
        [sys.executable, str(ROOT / "scripts/audit_voice_native_provenance.py")]))
    if not provenance["candidate_matches_every_abi"]:
        raise ValueError("ORT source provenance not confirmed")
    for name, expected in (
        ("onnxruntime-license.txt", "48bc6bb4996ac924359e8e28b9ae88970e5ed3fc"),
        ("onnxruntime-third-party-notices.txt", "fbd9f9a95f6013d8ecaef81e02b0033e5882a675"),
    ):
        content = (ASSETS / name).read_bytes()
        # Verify exact Git blob rather than relying on file name.
        if hashlib.sha1(b"blob " + str(len(content)).encode() + b"\0" + content).hexdigest() != expected:
            raise ValueError("ORT notice source bytes do not match: " + name)
    sections = [
        b"TodUno - native voice engine notices and corresponding source references\n",
        b"Sherpa-ONNX 2.0.3: https://github.com/k2-fsa/sherpa-onnx/tree/v2.0.3\n",
        b"ONNX Runtime 1.28.2, matched embedded build commit prefixes: https://github.com/intel/onnxruntime/tree/33ca9628233dc8f002435e868d4c2e9f82766ca1\n",
        b"Model weights are user supplied and have independent licenses.\n",
    ]
    for name in ("sherpa-onnx.txt", "onnxruntime-license.txt", "onnxruntime-third-party-notices.txt"):
        sections.extend([("\n\n===== " + name + " =====\n").encode(), (ASSETS / name).read_bytes()])
    with tempfile.TemporaryDirectory() as directory:
        for pin in PINS:
            path = Path(directory) / "source"
            download(pin, path)
            notices = sorted(read_notices(path))
            if not notices:
                raise ValueError("No original notice found: " + pin["name"])
            sections.append(("\n\n===== " + pin["name"] + " =====\nSource: " + pin["url"] +
                "\nSHA256: " + pin["sha256"] + "\n").encode())
            for name, data in notices:
                sections.extend([("\n--- " + name + " ---\n").encode(), data, b"\n"])
            if sum(map(len, sections)) > MAX_TOTAL:
                raise ValueError("Notice bundle exceeds limit")
            print(pin["name"], "verified source, notice files:", len(notices))
            path.unlink()
    temp = OUT.with_suffix(".tmp")
    temp.write_bytes(b"".join(sections))
    temp.replace(OUT)
    print("Notice bundle:", OUT, OUT.stat().st_size, "bytes")

if __name__ == "__main__":
    main()
