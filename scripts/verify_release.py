#!/usr/bin/env python3
"""Fail-closed validation of TodUno APK identity, ZIP/ELF and production signature."""
from __future__ import annotations

import argparse
import hashlib
from pathlib import Path
import re
import shutil
import subprocess
import sys
import zipfile
from release_archive import inspect_zip


def run(*args: str) -> str:
    try:
        return subprocess.check_output(args, text=True, encoding="utf-8", stderr=subprocess.STDOUT, timeout=180)
    except FileNotFoundError as exc:
        raise RuntimeError(f"Required Android SDK tool not found: {args[0]}") from exc
    except subprocess.CalledProcessError as exc:
        raise RuntimeError(f"Command failed ({exc.returncode}): {args[0]}: {exc.output}") from exc
    except subprocess.TimeoutExpired as exc:
        raise RuntimeError(f"Android SDK tool timed out: {args[0]}") from exc


def manifest_errors(badging: str, package: str, version: str, code: int) -> list[str]:
    errors = []
    lines = [line for line in badging.splitlines() if line.startswith("package:")]
    fields = {}
    if len(lines) != 1:
        errors.append("Expected exactly one APK package record")
    else:
        for key, value in re.findall(r"([a-zA-Z][a-zA-Z0-9]*)='([^']*)'", lines[0]):
            if key in fields:
                errors.append(f"Duplicate package field: {key}")
            fields[key] = value
    for key, expected in (("name", package), ("versionName", version), ("versionCode", str(code))):
        if fields.get(key) != expected:
            errors.append(f"Unexpected {key}: {fields.get(key)!r}; expected {expected!r}")
    if fields.get("split") or fields.get("isFeatureSplit") not in (None, "false", "0"):
        errors.append("Split APK is forbidden")
    if re.search(r"^application-debuggable(?:\s|$)", badging, re.MULTILINE):
        errors.append("Debuggable APK is forbidden")
    # AAPT2 only prints testOnly when the manifest flag is nonzero.
    if re.search(r"^(?:testOnly\s*=|application-testOnly\b)", badging, re.MULTILINE):
        errors.append("Test-only APK is forbidden")
    # AOSP renamed sdkVersion to minSdkVersion in July 2023. Require exactly
    # one record and the same numeric value; do not weaken the SDK contract.
    for labels, expected, label in ((r"(?:minSdkVersion|sdkVersion)", "24", "minimum"),
                                    (r"targetSdkVersion", "36", "target")):
        values = re.findall(rf"^{labels}:[ \t]*'([^'\r\n]*)'[ \t]*\r?$", badging, re.MULTILINE)
        if values != [expected]:
            errors.append(f"Unexpected {label} SDK: {values!r}; expected {expected}")
    return errors


def signing_errors(signing: str, expected: str) -> list[str]:
    errors = []
    if re.search(r"^Signer #\d+ certificate DN:.*CN=Android Debug(?:,|$)", signing, re.MULTILINE | re.IGNORECASE):
        errors.append("Debug signing certificate is forbidden")
    signers = re.findall(r"^Signer #([0-9]+) certificate SHA-256 digest: ([0-9a-fA-F]{64})[ \t]*\r?$", signing, re.MULTILINE)
    if len(signers) != 1 or signers[0][0] != "1":
        errors.append("Expected exactly one verified APK signer")
    elif signers[0][1].lower() != expected.lower():
        errors.append(f"Signer certificate mismatch: {signers[0][1].lower()}; do not rotate the signing key")
    if not re.search(r"^Verified using v[234] scheme .*: true[ \t]*\r?$", signing, re.MULTILINE):
        errors.append("No modern APK signing scheme was reported as verified")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--expected-package", required=True)
    parser.add_argument("--expected-version", required=True)
    parser.add_argument("--expected-version-code", required=True, type=int)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--expected-cert")
    mode.add_argument("--manifest-only", action="store_true", help="Unsigned CI intermediate check; never qualifies as a signed APK")
    args = parser.parse_args()
    if args.expected_cert is not None and not re.fullmatch(r"[0-9a-fA-F]{64}", args.expected_cert):
        parser.error("--expected-cert must be a 64-digit SHA-256 fingerprint")
    if not args.apk.is_file() or args.apk.stat().st_size == 0:
        parser.error("APK is absent or empty")
    if args.expected_version_code < 1:
        parser.error("--expected-version-code must be positive")
    errors = []
    try:
        inspect_zip(args.apk)
    except (OSError, ValueError, RuntimeError, zipfile.BadZipFile) as exc:
        errors.append(f"ZIP/ELF: {exc}")
    try:
        badging_tool = shutil.which("aapt2") or shutil.which("aapt")
        if not badging_tool:
            raise RuntimeError("Neither aapt2 nor aapt is available")
        badging = run(badging_tool, "dump", "badging", str(args.apk))
        errors.extend(manifest_errors(badging, args.expected_package, args.expected_version, args.expected_version_code))
    except (OSError, ValueError, RuntimeError) as exc:
        errors.append(f"Manifest: {exc}")
    if not args.manifest_only:
        try:
            signing = run("apksigner", "verify", "--verbose", "--print-certs", "--min-sdk-version", "24", str(args.apk))
            errors.extend(signing_errors(signing, args.expected_cert))
        except (OSError, ValueError, RuntimeError) as exc:
            errors.append(f"Signature: {exc}")
        try:
            run("zipalign", "-c", "-P", "16", "-v", "4", str(args.apk))
        except (OSError, ValueError, RuntimeError) as exc:
            errors.append(f"ZIP alignment: {exc}")
    if errors:
        raise RuntimeError("\n - " + "\n - ".join(errors))
    with args.apk.open("rb") as source:
        sha = hashlib.file_digest(source, "sha256").hexdigest()
    print(f"Verified manifest and ZIP/ELF: {args.expected_package} versionCode={args.expected_version_code} versionName={args.expected_version} minSdk=24 targetSdk=36")
    print(f"APK SHA-256: {sha}")
    print(f"APK size: {args.apk.stat().st_size} bytes")
    if args.manifest_only:
        print("Unsigned intermediate only: signature and ZIP alignment NOT verified")
    else:
        print(f"Signer certificate SHA-256: {args.expected_cert.lower()}")
        print("Signature and 16-KB ZIP alignment: OK")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError, RuntimeError) as exc:
        sys.exit(f"Release validation failed: {exc}")
