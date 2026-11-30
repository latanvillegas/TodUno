#!/usr/bin/env python3
"""TodUno-only preflight/plan/dispatch adapter for the immutable 6.1.1 skill archive."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile
from toduno_release_gate import private_path, validate_reservation

REPO = "latanvillegas/TodUno"
ARCHIVE_SHA256 = "41542447c3abb66492ed2af4ad6a0c1a667187eddea6ea7fccf83e6823805976"
OLD_JAR = "81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f"
OLD_DIST = "20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78"
NEW_JAR = "b3a875ddc1f044746e1b1a55f645584505f4a10438c1afea9f15e92a7c42ec13"
NEW_DIST = "b266d5ff6b90eada6dc3b20cb090e3731302e553a27c5d3e4df1f0d76beaff06"
MEMBERS = ("controller.py", "engine.py", "check_wrapper.py")


def adapt_verifier(source: str) -> str:
    for old, new, count in ((OLD_JAR, NEW_JAR, 1), (OLD_DIST, NEW_DIST, 1), ("8.13", "9.3.1", 4)):
        if source.count(old) != count:
            raise ValueError("Unexpected upstream verifier; no compatibility adaptation applied")
        source = source.replace(old, new)
    return source


def prepare(archive: Path, destination: Path) -> None:
    data = archive.read_bytes()
    if hashlib.sha256(data).hexdigest() != ARCHIVE_SHA256:
        raise ValueError("Skill archive differs from the frozen 6.1.1 archive")
    import io
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for name in MEMBERS:
            member = "android-principal-engineer/scripts/" + name
            raw = z.read(member)
            if name == "check_wrapper.py":
                raw = adapt_verifier(raw.decode("utf-8")).encode("utf-8")
            (destination / name).write_bytes(raw)


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--skill", type=Path, required=True)
    p.add_argument("--root", type=Path, required=True)
    p.add_argument("--commit", required=True)
    p.add_argument("--budget", type=int, default=55)
    p.add_argument("--db", type=Path)
    p.add_argument("--reservation", type=Path)
    p.add_argument("--authorized", action="store_true")
    p.add_argument("--run-id", type=int)
    p.add_argument("command", choices=("preflight", "plan", "dispatch", "reconcile"))
    a = p.parse_args()
    try:
        root = a.root.resolve(strict=True)
        db = None
        if a.command in ("dispatch", "reconcile"):
            if a.db is None:
                raise ValueError("Persistent private state database required")
            db = private_path(a.db, root, existing=a.command == "reconcile")
        if a.command == "dispatch":
            if not a.authorized or a.reservation is None:
                raise ValueError("Explicit dispatch authorization and reviewed reservation required")
            validate_reservation(root, a.commit, a.reservation)
        if a.command == "reconcile" and (a.run_id is None or a.run_id <= 0):
            raise ValueError("Matching failed run ID required")
        with tempfile.TemporaryDirectory(prefix="toduno-controller-") as temp:
            work = Path(temp)
            prepare(a.skill, work)
            env = dict(os.environ)
            for key in ("PYTHONPATH", "PYTHONHOME", "GH_DEBUG"):
                env.pop(key, None)
            env["GH_PROMPT_DISABLED"] = "1"
            command = [sys.executable, "-E", "-s", str(work / "controller.py")]
            if a.command == "reconcile":
                subprocess.run(command + ["--db", str(db), "reconcile", REPO, a.commit, str(a.run_id)], env=env, check=True, cwd=work)
            else:
                subprocess.run(command + ["preflight", str(root), a.commit], env=env, check=True, cwd=work)
                if a.command == "plan":
                    subprocess.run(command + ["plan", REPO, a.commit, "--budget", str(a.budget)], env=env, check=True, cwd=work)
                elif a.command == "dispatch":
                    # The original controller repeats preflight, plans, claims and sends.
                    subprocess.run(command + ["--db", str(db), "dispatch", REPO, a.commit, "--budget", str(a.budget), "--root", str(root), "--authorized"], env=env, check=True, cwd=work)
        return 0
    except (OSError, ValueError, KeyError, zipfile.BadZipFile, subprocess.CalledProcessError) as exc:
        print(f"Compatibility preflight blocked: {type(exc).__name__}: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
