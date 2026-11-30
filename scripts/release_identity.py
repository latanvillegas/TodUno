#!/usr/bin/env python3
"""Read literal app version declarations without executing Gradle."""
import re
import sys
from pathlib import Path

def read_identity(source: str) -> dict[str, str]:
    result = {}
    for key, pattern in {
        "versionName": r'^\s*versionName\s*=\s*"([0-9]+\.[0-9]+\.[0-9]+)"\s*$',
        "versionCode": r'^\s*versionCode\s*=\s*([1-9][0-9]*)\s*$',
    }.items():
        matches = re.findall(pattern, source, re.MULTILINE)
        if len(matches) != 1:
            raise ValueError(f"Expected exactly one literal {key}")
        result[key] = matches[0]
    if int(result["versionCode"]) > 2100000000:
        raise ValueError("Invalid Android versionCode")
    return result

if __name__ == "__main__":
    if len(sys.argv) != 2 or sys.argv[1] not in ("versionName", "versionCode"):
        sys.exit("Usage: release_identity.py versionName|versionCode")
    try:
        print(read_identity(Path("app/build.gradle.kts").read_text(encoding="utf-8"))[sys.argv[1]])
    except (OSError, ValueError) as exc:
        sys.exit(str(exc))
