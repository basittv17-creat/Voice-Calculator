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
    return file.read_text().strip() if file.exists() else "BLOCKED"

unit = list(case for path in Path("app/build/test-results").rglob("TEST-*.xml") for case in ET.parse(path).iter("testcase"))
unit_failed = sum(case.find("failure") is not None or case.find("error") is not None for case in unit)
unit_skipped = sum(case.find("skipped") is not None for case in unit)
summary = [
    f"Debug APK integrity and signing: {job('APK_RESULT')}",
    f"JVM unit tests: {job('UNIT_RESULT')} ({len(unit)} cases, {unit_failed} failed, {unit_skipped} skipped)",
    f"Android lint: {job('LINT_RESULT')}",
    f"Emulator workflow: {job('DEVICE_RESULT')}",
    f"Emulator localization, storage, voice state and AudioRecord: {result('core')}",
    f"Pinned Sherpa native model smoke (silence, initialization/decode only): {result('native')}",
    f"Reviewed Urdu and Hindi speech corpus: {result('corpus')}",
    f"Packaged guide playback: {'NOT RUN' if env.get('GUIDES') == 'true' else 'BLOCKED (recordings absent)'}",
    "Physical ARM64 phone, full mic-to-transcript acoustics and Play acceptance: NOT RUN",
]
overall = "NOT FULLY TESTED"
text = "\n".join([f"Overall quality: {overall}", *summary]) + "\n"
(reports / "QUALITY-SUMMARY.txt").write_text(text)
with open(env["GITHUB_STEP_SUMMARY"], "a") as step:
    step.write("## Android quality evidence\n\n" + "\n".join(f"- {line}" for line in summary) + "\n")
if env.get("APK_RESULT") == "success":
    apk = delivery / "Voice-Calculator-debug.apk"
    apk_hash = (delivery / "SHA256SUMS.txt").read_text().split()[0]
    badging = (reports / "apk-badging.txt").read_text()
    abi = next(line for line in badging.splitlines() if line.startswith("native-code:"))
    run = f"{env['GITHUB_SERVER_URL']}/{env['GITHUB_REPOSITORY']}/actions/runs/{env['GITHUB_RUN_ID']}"
    (delivery / "BUILD-INFO.txt").write_text(
        f"Commit: {env['GITHUB_SHA']}\nRun: {run}\n"
        f"Variant: debug\nApplication ID: com.awasigogera.voicecalculator\nVersion: 1.0 (1)\n"
        f"APK bytes: {apk.stat().st_size}\nSHA-256: {apk_hash}\n{abi}\n\n{text}"
    )
if env.get("QUALITY_SUITE") == "full" and (
    result("corpus") != "PASS" or env.get("GUIDES") != "true"
):
    raise SystemExit("Full acceptance blocked or failed. Independent build and reports are retained.")
