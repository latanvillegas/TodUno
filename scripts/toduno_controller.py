#!/usr/bin/env python3
"""TodUno-only enterprise adapter for explicitly reviewed immutable skill archives."""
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
ARCHIVE_SHA256 = "5a618451998e1235ece42e5e4dceab8dfd6701b7c8db752a07f8277142a5afd4"
ADAPTIVE_CANDIDATE_SHA256 = "cfdc9ae77360be5de39f98cfa485d4a12be627771db56f1882fea4dbfefb823c"
REVIEWED_ARCHIVES = {
    ARCHIVE_SHA256: "android-principal-engineer/scripts/",
    ADAPTIVE_CANDIDATE_SHA256: "android-principal-engineer-feat-adaptive-release-first-v7/scripts/",
}
MEMBERS = ("controller.py", "engine.py")


def prepare(archive: Path, destination: Path) -> None:
    data = archive.read_bytes()
    prefix = REVIEWED_ARCHIVES.get(hashlib.sha256(data).hexdigest())
    if prefix is None:
        raise ValueError("Skill archive differs from the reviewed immutable archives")
    import io
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for name in MEMBERS:
            member = prefix + name
            raw = z.read(member)
            (destination / name).write_bytes(raw)
    # Project-owned verifier for the already-reviewed Gradle 9.3.1 wrapper.
    # Upstream skill files are extracted unchanged; the starter-only verifier
    # is not used or edited. The original controller still performs preflight.
    verifier = Path(__file__).resolve().with_name("toduno_check_wrapper.py")
    (destination / "check_wrapper.py").write_bytes(verifier.read_bytes())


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
