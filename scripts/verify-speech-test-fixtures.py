"""Fail the full gate if licensed, reviewed fixtures are missing or altered."""
import hashlib
import json
import pathlib
import re
import wave

ROOT = pathlib.Path(__file__).resolve().parents[1]
FIXTURES = ROOT / "app/src/androidTest/assets/speech-fixtures"
MANIFEST = FIXTURES / "cases.json"
if not MANIFEST.is_file():
    raise SystemExit("FULL GATE BLOCKED: no approved Urdu/Hindi speech fixture manifest")
cases = json.loads(MANIFEST.read_text(encoding="utf-8"))
assert isinstance(cases, list) and len(cases) >= 8, "Need at least four real speech cases per language"
seen = set()
for case in cases:
    lang, filename = case["language"], case["file"]
    assert lang in {"ur", "hi"}
    assert re.fullmatch(r"[A-Za-z0-9_-]+\.wav", filename), filename
    assert filename not in seen, "Duplicate recording"
    seen.add(filename)
    assert all(isinstance(case[k], str) and case[k].strip() for k in
               ("license", "source", "review", "reference", "expectedTotal"))
    assert case["rows"], "Expected item fields required"
    for row in case["rows"]:
        assert all(k in row for k in ("names", "quantity", "unit", "mode", "price", "lineTotal"))
        assert row["names"]
    path = FIXTURES / filename
    assert hashlib.sha256(path.read_bytes()).hexdigest() == case["sha256"], filename
    with wave.open(str(path), "rb") as wav:
        assert (wav.getnchannels(), wav.getsampwidth(), wav.getframerate()) == (1, 2, 16000), filename
        assert 1600 <= wav.getnframes() <= 240000, filename
for lang in ("ur", "hi"):
    assert sum(c["language"] == lang for c in cases) >= 4, lang
print("Fixture files and format verified; licenses/pronunciation require separate human review.")
