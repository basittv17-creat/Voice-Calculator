import os
from pathlib import Path
from xml.etree import ElementTree as ET

reports = Path("quality-reports")
reports.mkdir(exist_ok=True)
delivery = Path("apk-delivery")
env = os.environ

def job(key):
    return {"success": "PASS", "failure": "FAIL", "skipped": "BLOCKED"}.get(env.get(key), "NOT RUN")

def result(stage):
    file = reports / f"{stage}.status"
    if env.get("APK_METADATA_ONLY") == "true":
        return "PENDING (see final report from the same run)"
    return file.read_text().strip() if file.exists() else "BLOCKED"

unit = list(case for path in Path("app/build/test-results").rglob("TEST-*.xml") for case in ET.parse(path).iter("testcase"))
unit_failed = sum(case.find("failure") is not None or case.find("error") is not None for case in unit)
unit_skipped = sum(case.find("skipped") is not None for case in unit)
unit_missing = env.get("UNIT_RESULT") == "success" and (not unit or unit_skipped > 0)
unit_status = "FAIL (missing or skipped cases)" if unit_missing else job("UNIT_RESULT")
summary = [
    f"Debug APK integrity and signing: {job('APK_RESULT')}",
    f"JVM unit tests: {unit_status} ({len(unit)} cases, {unit_failed} failed, {unit_skipped} skipped)",
    f"Android lint: {job('LINT_RESULT')}",
    f"Emulator workflow: {job('DEVICE_RESULT')}",
    f"Emulator localization, storage, voice state, AudioRecord and FLEURS human PCM to UI (general speech): {result('core')}",
    f"Pinned Sherpa native model smoke (silence, initialization/decode only): {result('native')}",
    f"Reviewed spoken Urdu and Hindi grocery corpus: {result('corpus')}",
    f"Packaged guide playback: {result('guides') if env.get('GUIDES') == 'true' else 'BLOCKED (recordings absent)'}",
    "Physical ARM64 phone, full mic-to-transcript acoustics and Play acceptance: NOT RUN",
]
overall = "NOT FULLY TESTED"
text = "\n".join([f"Overall quality: {overall}", *summary]) + "\n"
print(text, end="")
(reports / "QUALITY-SUMMARY.txt").write_text(text)
with open(env["GITHUB_STEP_SUMMARY"], "a") as step:
    step.write("## Android quality evidence\n\n" + "\n".join(f"- {line}" for line in summary) + "\n")
if env.get("APK_RESULT") == "success":
    apk = delivery / "Voice-Calculator-debug.apk"
    apk_hash = (delivery / "SHA256SUMS.txt").read_text().split()[0]
    print(f"Verified APK bytes: {apk.stat().st_size}; SHA-256: {apk_hash}")
    badging = (reports / "apk-badging.txt").read_text()
    abi = next(line for line in badging.splitlines() if line.startswith("native-code:"))
    run = f"{env['GITHUB_SERVER_URL']}/{env['GITHUB_REPOSITORY']}/actions/runs/{env['GITHUB_RUN_ID']}"
    (delivery / "BUILD-INFO.txt").write_text(
        f"Commit: {env['GITHUB_SHA']}\nRun: {run}\n"
        f"Variant: debug\nApplication ID: com.awasigogera.voicecalculator\nVersion: 1.0 (1)\n"
        f"APK bytes: {apk.stat().st_size}\nSHA-256: {apk_hash}\n{abi}\n\n{text}"
    )
if unit_missing:
    raise SystemExit("JVM test report missing or contains skipped cases")
if env.get("APK_METADATA_ONLY") == "true":
    raise SystemExit(0)
if env.get("QUALITY_SUITE") == "full" and (
    result("corpus") != "PASS" or result("guides") != "PASS"
):
    raise SystemExit("Full acceptance blocked or failed. Independent build and reports are retained.")
