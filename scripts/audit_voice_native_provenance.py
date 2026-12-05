#!/usr/bin/env python3
"""Read build provenance from the verified native AAR, without executing it."""
import hashlib
import json
from pathlib import Path
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]
AAR = ROOT / "voice-engine/libs/sherpa-onnx-2.0.3.aar"
EXPECTED = "7744a3a8f08f017d59c2d8ed8d9b700345561f5abe9f4e06dc6eaef3a0b977b4"
CANDIDATE = "33ca9628233dc8f002435e868d4c2e9f82766ca1"
with AAR.open("rb") as stream:
    digest = hashlib.file_digest(stream, "sha256").hexdigest()
if digest != EXPECTED:
    raise ValueError("AAR digest mismatch")

report = {"aar_sha256": digest, "candidate_source_commit": CANDIDATE, "libraries": []}
with zipfile.ZipFile(AAR) as archive:
    for name in sorted(archive.namelist()):
        if not re.fullmatch(r"jni/[^/]+/[^/]+\.so", name):
            continue
        data = archive.read(name)
        # ONNX Runtime's CMakeLists builds this literal using git log -1 --format=%h.
        records = sorted({s.decode("ascii") for s in re.findall(rb"ORT Build Info: [ -~]{1,1000}", data)})
        commits = sorted({m.lower() for record in records
                          for m in re.findall(r"git-commit-id=([0-9a-fA-F]{7,40})(?=[, ]|$)", record)})
        report["libraries"].append({"path": name, "sha256": hashlib.sha256(data).hexdigest(),
            "ort_build_info": records, "ort_commit_prefixes": commits})
    report["embedded_notices"] = sorted(n for n in archive.namelist() if re.search("licen[cs]e|notice|copying", n, re.I))

abis = {x["path"].split("/")[1] for x in report["libraries"]}
matches = {x["path"].split("/")[1] for x in report["libraries"] if x["ort_commit_prefixes"]
           and all(CANDIDATE.startswith(s) for s in x["ort_commit_prefixes"])}
conflicts = [x["path"] for x in report["libraries"] if any(not CANDIDATE.startswith(s) for s in x["ort_commit_prefixes"])]
report["abis_with_candidate_match"] = sorted(matches)
report["conflicting_libraries"] = conflicts
report["candidate_matches_every_abi"] = bool(abis) and abis == matches and not conflicts
report["redistribution_clearance"] = False
report["note"] = "Embedded commit prefix evidence is not a full native dependency inventory or legal clearance."
print(json.dumps(report, indent=2, ensure_ascii=False))
