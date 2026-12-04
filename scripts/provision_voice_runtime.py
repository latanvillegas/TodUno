#!/usr/bin/env python3
"""Provision the fixed official Sherpa Android AAR, verifying its release digest."""
import hashlib
import os
from pathlib import Path
import tempfile
import urllib.request
import zipfile
import re
from release_archive import check_elf

URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.3/sherpa-onnx-static-link-onnxruntime-2.0.3.aar"
SHA = "7744a3a8f08f017d59c2d8ed8d9b700345561f5abe9f4e06dc6eaef3a0b977b4"
SIZE = 39999115
target = Path(__file__).resolve().parents[1] / "app/libs/sherpa-onnx-2.0.3.aar"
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
with zipfile.ZipFile(target) as archive:
    if "classes.jar" not in archive.namelist():
        raise ValueError("Missing Sherpa Kotlin classes")
    natives = [name for name in archive.namelist() if name.endswith(".so")]
    if not natives:
        raise ValueError("Missing native libraries")
    for name in natives:
        match = re.fullmatch(r"jni/([^/]+)/[^/]+\\.so", name)
        if not match:
            raise ValueError("Unexpected native library path: " + name)
        check_elf(archive.read(name), match.group(1))
print("Verified Sherpa AAR:", SHA)
