"""Generate the offline national calendar catalog; only data, no Python runtime in APK."""
import hashlib
import importlib.metadata as metadata
import json
from pathlib import Path
import re
import sys
import unicodedata

import holidays

YEARS = range(2026, 2031)
VERSION = "0.110"

def flag(code):
    return "".join(chr(0x1F1E6 + ord(c) - ord("A")) for c in code)

def icon(title, code, kind):
    text = "".join(c for c in unicodedata.normalize("NFD", title.lower())
                   if not unicodedata.combining(c))
    for words, glyph in [
        (("navidad", "christmas", "natal"), "🎄"),
        (("ano nuevo", "new year", "ano novo"), "🎆"),
        (("trabajo", "labor day", "labour day", "trabalhador", "trabajador"), "👷"),
        (("pascua", "easter", "viernes santo", "good friday", "jueves santo"), "⛪"),
        (("madre", "mother's day", "dia das maes"), "💐"),
        (("padre", "father's day"), "👔"),
        (("halloween",), "🎃"),
        (("mujer", "women's day"), "🌷"),
    ]:
        if any(word in text for word in words):
            return glyph
    return flag(code) if kind == "H" else "🎉"

def country(code):
    dates = {}
    covered = []
    prototype = holidays.country_holidays(code, years=[], expand=False)
    languages = prototype.supported_languages
    language = next((lang for lang in ("es", "es_ES", "es_419") if lang in languages), None)
    for year in YEARS:
        public = holidays.country_holidays(code, years=[year], expand=False,
            categories=holidays.PUBLIC, observed=True, language=language)
        if not any(dt.year == year for dt in public):
            continue
        covered.append(year)
        groups = [("H", public)]
        if holidays.UNOFFICIAL in prototype.supported_categories:
            groups.append(("C", holidays.country_holidays(code, years=[year], expand=False,
                categories=holidays.UNOFFICIAL, observed=True, language=language)))
        for kind, source in groups:
            for date in sorted(source):
                if date.year != year:
                    continue
                for name in source.get_list(date):
                    name = " ".join(name.split())
                    if not name or len(name) > 256:
                        raise ValueError(f"Invalid holiday title: {code} {date}")
                    row = {"title": name, "icon": icon(name, code, kind), "kind": kind}
                    entries = dates.setdefault(date.isoformat(), [])
                    if not any(item["title"].casefold() == name.casefold() for item in entries):
                        entries.append(row)
                    if len(entries) > 32:
                        raise ValueError(f"Too many observances: {code} {date}")
    return {"version": 1, "country": code, "years": covered, "dates": dates}

def main():
    if metadata.version("holidays") != VERSION:
        raise SystemExit("Unexpected holidays version")
    output = Path(sys.argv[1])
    output.mkdir(parents=True, exist_ok=True)
    if any(output.glob("[A-Z][A-Z].json")):
        raise SystemExit("Catalog destination must be clean")
    countries = sorted(code for code in holidays.list_supported_countries(include_aliases=False)
                       if re.fullmatch(r"[A-Z]{2}", code))
    generated = {}
    for code in countries:
        data = country(code)
        if not data["years"]:
            print(f"Unavailable: {code}", flush=True)
            continue
        blob = (json.dumps(data, ensure_ascii=False, sort_keys=True, separators=(",", ":")) + "\n").encode("utf-8")
        if len(blob) > 512 * 1024:
            raise ValueError(f"Catalog too large: {code}")
        (output / f"{code}.json").write_bytes(blob)
        generated[code] = {"years": data["years"], "dates": len(data["dates"]),
                           "sha256": hashlib.sha256(blob).hexdigest()}
    if len(generated) < 100:
        raise SystemExit(f"Unexpected coverage: {len(generated)}")
    for code, date in (("US","2026-07-04"),("MX","2026-09-16"),("ES","2026-10-12"),
                       ("AR","2026-07-09"),("BR","2026-09-07"),("CL","2026-09-18"),
                       ("CO","2026-07-20"),("JP","2026-02-11"),("GB","2026-12-25")):
        doc = json.loads((output / f"{code}.json").read_text(encoding="utf-8"))
        assert any(row["kind"] == "H" for row in doc["dates"].get(date, [])), (code,date)
    (output / "manifest.json").write_text(json.dumps({"source":"holidays", "version": VERSION,
        "countries":generated}, ensure_ascii=False, indent=2, sort_keys=True) + "\n",encoding="utf-8")
    for package in ("holidays", "python-dateutil", "tzdata"):
        dist = metadata.distribution(package)
        files = [f for f in dist.files or [] if ".dist-info/" in str(f) and
                 f.name.upper().startswith(("LICENSE", "COPYING", "CONTRIBUTORS", "NOTICE", "AUTHORS"))]
        if not any(f.name.upper().startswith(("LICENSE", "COPYING")) for f in files):
            raise SystemExit(f"Missing license: {package}")
        for index, file in enumerate(files):
            (output / f"{package}-{index}-{file.name}.txt").write_bytes(dist.locate_file(file).read_bytes())
    print(f"Catalog: {len(generated)} countries/territories; {sum(x['dates'] for x in generated.values())} dates; {sum(p.stat().st_size for p in output.iterdir())} bytes")

if __name__ == "__main__":
    main()
