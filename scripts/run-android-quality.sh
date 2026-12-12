#!/usr/bin/env bash
# Run only after owner authorizes the temporary debug build in the workflow.
set -euo pipefail
mkdir -p quality-reports
export ANDROID_SERIAL=emulator-5554
avd=voice-calculator-ci
echo no | avdmanager create avd --force --name "$avd" \
  --package "system-images;android-35;google_apis;x86_64" --device pixel_5
emulator -avd "$avd" -port 5554 -no-window -no-snapshot -no-boot-anim \
  -gpu swiftshader_indirect -camera-front none -camera-back none \
  >quality-reports/emulator.log 2>&1 &
emulator_pid=$!
cleanup() {
  adb logcat -d -t 3000 >quality-reports/logcat.txt 2>&1 || true
  adb shell getprop >quality-reports/device-properties.txt 2>&1 || true
  adb emu kill >/dev/null 2>&1 || true
  kill "$emulator_pid" >/dev/null 2>&1 || true
}
trap cleanup EXIT
timeout 240 adb wait-for-device
booted=0
for attempt in $(seq 1 120); do
  if [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]; then
    booted=1
    break
  fi
  sleep 2
done
test "$booted" = 1 || { echo "::error::Emulator failed to boot"; exit 1; }
adb shell input keyevent 82
for setting in window_animation_scale transition_animation_scale animator_duration_scale; do
  adb shell settings put global "$setting" 0
done
# An x86_64 Google APIs image may translate ARM64. Never pass native tests on an unsupported ABI.
abis="$(adb shell getprop ro.product.cpu.abilist | tr -d '\r')"
echo "Guest ABIs: $abis" | tee quality-reports/abi.txt
if [[ ",$abis," != *,arm64-v8a,* ]]; then
  echo "::error::Guest does not advertise arm64-v8a; bundled app cannot be honestly certified here"
  exit 1
fi
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
test "$(adb shell settings get global airplane_mode_on | tr -d '\r')" = 1
test "$(adb shell settings get global wifi_on | tr -d '\r')" = 0
classes=com.awasigogera.voicecalculator.RoomHistoryTest,com.awasigogera.voicecalculator.VoiceWorkflowInstrumentedTest,com.awasigogera.voicecalculator.UiOfflineSmokeTest
if [[ "$QUALITY_SUITE" == full ]]; then
  classes="$classes,com.awasigogera.voicecalculator.OfflineSpeechFixtureTest"
fi
gradle --no-daemon --stacktrace :app:connectedDebugAndroidTest \
  "-Pandroid.testInstrumentationRunnerArguments.class=$classes" \
  -Pandroid.testInstrumentationRunnerArguments.ciOffline=true
# Do not accept an empty/skipped instrumentation suite as a successful gate.
python3 -B - "$QUALITY_SUITE" <<'PY'
import pathlib, sys, xml.etree.ElementTree as ET
expected = {"RoomHistoryTest", "VoiceWorkflowInstrumentedTest", "UiOfflineSmokeTest"}
if sys.argv[1] == "full":
    expected.add("OfflineSpeechFixtureTest")
seen = set()
for p in pathlib.Path("app/build/outputs/androidTest-results").rglob("*.xml"):
    for case in ET.parse(p).getroot().iter("testcase"):
        name = case.get("classname", "").rsplit(".", 1)[-1]
        if name in expected:
            if any(case.find(tag) is not None for tag in ("failure", "error", "skipped")):
                raise SystemExit("Required test failed/skipped: " + name)
            seen.add(name)
if seen != expected:
    raise SystemExit("Missing required test classes: " + str(expected - seen))
print("Required instrumentation classes executed: " + ", ".join(sorted(seen)))
PY
