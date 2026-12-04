#!/usr/bin/env python3
"""Provision the fixed official Sherpa Android AAR, verifying its release digest."""
import hashlib
import os
from pathlib import Path
import tempfile
import urllib.request

URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.13.8/sherpa-onnx-static-link-onnxruntime-1.13.8.aar"
SHA = "b22c3fc1b6a45666d28892bb2f7694beeb77a8362d7ebd77c1a5431ec9435471"
SIZE = 38691998
target = Path(__file__).resolve().parents[1] / "app/libs/sherpa-onnx-1.13.8.aar"
target.parent.mkdir(parents=True, exist_ok=True)
def valid(path):
    if not path.is_file() or path.stat().st_size != SIZE:
        return False
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest() == SHA
if not valid(target):
    fd, name = tempfile.mkstemp(dir=target.parent)
    temp = Path(name)
    try:
        with os.fdopen(fd, "wb") as out, urllib.request.urlopen(URL, timeout=90) as source:
            count = 0
            while chunk := source.read(65536):
                count += len(chunk)
                if count > SIZE:
                    raise ValueError("Unexpected AAR size")
                out.write(chunk)
        if not valid(temp):
            raise ValueError("Sherpa AAR digest mismatch")
        os.replace(temp, target)
    finally:
        temp.unlink(missing_ok=True)
print("Verified Sherpa AAR:", SHA)
