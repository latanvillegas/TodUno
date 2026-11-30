#!/usr/bin/env python3
"""TodUno project-owned Gradle 9.3.1 wrapper identity check (no execution)."""
import hashlib
import re
from pathlib import Path

JAR = "b3a875ddc1f044746e1b1a55f645584505f4a10438c1afea9f15e92a7c42ec13"
DIST = "b266d5ff6b90eada6dc3b20cb090e3731302e553a27c5d3e4df1f0d76beaff06"


def verify(root):
    folder = Path(root) / "gradle/wrapper"
    jar, prop = folder / "gradle-wrapper.jar", folder / "gradle-wrapper.properties"
    if any(p.is_symlink() or not p.is_file() for p in (jar, prop)):
        raise ValueError("Missing or unsafe wrapper files")
    if hashlib.sha256(jar.read_bytes()).hexdigest() != JAR:
        raise ValueError("Wrapper JAR digest mismatch for Gradle 9.3.1")
    pairs = {}
    for line in prop.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.lstrip().startswith(("#", "!")):
            continue
        if not re.fullmatch(r"[A-Za-z][A-Za-z0-9]*=[^\r\n]*", line) or line.endswith("\\"):
            raise ValueError("Unsupported wrapper property syntax")
        k, v = line.split("=", 1)
        if k in pairs:
            raise ValueError("Duplicate wrapper property")
        pairs[k] = v
    allowed = {"distributionBase", "distributionPath", "distributionUrl", "distributionSha256Sum",
               "networkTimeout", "validateDistributionUrl", "zipStoreBase", "zipStorePath"}
    if set(pairs) - allowed:
        raise ValueError("Unexpected wrapper properties")
    for k in ("distributionBase", "zipStoreBase"):
        if pairs.get(k, "GRADLE_USER_HOME") != "GRADLE_USER_HOME":
            raise ValueError("Unexpected wrapper base")
    for k in ("distributionPath", "zipStorePath"):
        if pairs.get(k, "wrapper/dists") != "wrapper/dists":
            raise ValueError("Unexpected wrapper path")
    if pairs.get("validateDistributionUrl", "true") != "true":
        raise ValueError("Distribution URL validation must remain enabled")
    if not re.fullmatch(r"[0-9]{1,6}", pairs.get("networkTimeout", "10000")):
        raise ValueError("Invalid network timeout")
    if (pairs.get("distributionUrl") != r"https\://services.gradle.org/distributions/gradle-9.3.1-bin.zip"
            or pairs.get("distributionSha256Sum") != DIST):
        raise ValueError("Distribution identity mismatch")
    return "Wrapper JAR and distribution identity match reviewed Gradle 9.3.1."
