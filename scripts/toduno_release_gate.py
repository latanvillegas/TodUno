"""Validate the external reservation record before authorizing a TodUno dispatch."""
import hashlib
import json
import os
from pathlib import Path
import re
import stat


def private_path(path: Path, root: Path, *, existing: bool) -> Path:
    path = path.absolute()
    if path.is_symlink() or path.parent.is_symlink():
        raise ValueError("State and evidence paths must not be symbolic links")
    parent = path.parent.resolve(strict=True)
    target = parent / path.name
    if target.is_relative_to(root.resolve()):
        raise ValueError("State and evidence must be outside the checkout")
    if os.name == "posix" and (parent.stat().st_mode & 0o077 or parent.stat().st_uid != os.getuid()):
        raise ValueError("Use an owner-only state directory")
    if existing or target.exists():
        info = target.stat()
        if not stat.S_ISREG(info.st_mode) or (os.name == "posix" and (info.st_mode & 0o077 or info.st_uid != os.getuid())):
            raise ValueError("State and evidence files must be private regular files")
    return target


def validate_reservation(root: Path, commit: str, record: Path) -> None:
    source = (root / "app/build.gradle.kts").read_text(encoding="utf-8")
    codes = re.findall(r'^\s*versionCode\s*=\s*([1-9][0-9]*)\s*$', source, re.MULTILINE)
    names = re.findall(r'^\s*versionName\s*=\s*"([^"\r\n]+)"\s*$', source, re.MULTILINE)
    if len(codes) != 1 or names != ["0.0.3"]:
        raise ValueError("Expected one effective 0.0.3 release identity")
    code = int(codes[0])
    if code != 20003:
        raise ValueError("Expected reserved candidate code 20003")
    with private_path(record, root, existing=True).open(encoding="utf-8") as handle:
        evidence = json.load(handle)
    if not isinstance(evidence, dict):
        raise ValueError("Invalid reservation record")
    maximum = evidence.get("previous_max")
    if (evidence.get("commit") != commit or evidence.get("versionName") != "0.0.3"
            or type(evidence.get("versionCode")) is not int or evidence["versionCode"] != code
            or type(maximum) is not int or maximum != 20002
            or evidence.get("all_channels_reviewed") is not True
            or not isinstance(evidence.get("evidence_sha256"), str)
            or not re.fullmatch(r"[0-9a-f]{64}", evidence["evidence_sha256"])
            or evidence["evidence_sha256"] != hashlib.sha256(
                (root / "docs/RELEASE_0_0_3_PREPARATION.md").read_bytes()).hexdigest()):
        raise ValueError("Reservation record does not match the reviewed release and historical maximum")
