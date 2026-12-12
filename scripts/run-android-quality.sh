#!/usr/bin/env bash
# Run only after owner authorizes the temporary debug build in the workflow.
set -Eeuo pipefail
trap 'echo "::error::Device verification stopped at script line $LINENO."' ERR
mkdir -p quality-reports
export ANDROID_SERIAL=emulator-5554
avd=voice-calculator-ci
echo no | avdmanager create avd --force --name "$avd" \
  --package "system-images;android-35;google_apis;x86_64" --device pixel_5
emulator -avd "$avd" -port 5554 -no-window -no-snapshot -no-boot-anim \
  -gpu swiftshader_indirect -accel on -cores 2 -memory 2048 -camera-front none -camera-back none \
  >quality-reports/emulator.log 2>&1 &
emulator_pid=$!
cleanup() {
  timeout 15 adb logcat -d -t 3000 >quality-reports/logcat.txt 2>&1 || true
  timeout 10 adb shell getprop >quality-reports/device-properties.txt 2>&1 || true
  timeout 5 adb emu kill >/dev/null 2>&1 || true
  kill "$emulator_pid" >/dev/null 2>&1 || true
}
trap cleanup EXIT
echo "Waiting for Android emulator ADB transport (120-second deadline)"
if ! timeout 120 adb wait-for-device; then
  echo "::error::Emulator ADB transport unavailable"
  tail -80 quality-reports/emulator.log
  exit 1
fi
booted=0
for attempt in $(seq 1 60); do
  if [[ "$(timeout 5 adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]; then
    booted=1
    break
  fi
  sleep 2
done
test "$booted" = 1 || { echo "::error::Emulator failed to boot"; tail -80 quality-reports/emulator.log; exit 1; }
echo "Emulator boot complete"
adb shell input keyevent 82
for setting in window_animation_scale transition_animation_scale animator_duration_scale; do
  adb shell settings put global "$setting" 0
done
# An x86_64 Google APIs image may translate ARM64. Never pass native tests on an unsupported ABI.
abis="$(adb shell getprop ro.product.cpu.abilist | tr -d '\r')"
echo "Guest ABIs: $abis" | tee quality-reports/abi.txt
verify_emulator_offline() {
  adb shell cmd connectivity airplane-mode enable
  adb shell svc wifi disable
  adb shell svc data disable
  for attempt in $(seq 1 20); do
    local state
    state="$(adb shell cmd wifi status | tr -d '\r')"
    if grep -Fxq 'Wifi is disabled' <<<"$state" &&
       [[ "$(adb shell settings get global airplane_mode_on | tr -d '\r')" == 1 ]] &&
       [[ "$(adb shell settings get global mobile_data | tr -d '\r')" == 0 ]]; then
      printf 'Airplane mode enabled, mobile data disabled, %s\n' "$state" |
        tee -a quality-reports/offline-state.txt
      return 0
    fi
    sleep 1
  done
  echo "::error::Emulator did not settle into the required offline state"
  return 1
}
verify_emulator_offline

app=com.awasigogera.voicecalculator
apk=apk-delivery/Voice-Calculator-debug.apk
test_apk=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
timeout 90 adb install "$apk"
timeout 45 adb install -t "$test_apk"
adb shell dumpsys package "$app" | grep -E '(primaryCpuAbi|secondaryCpuAbi)' > quality-reports/installed-abi.txt
installed="$(adb shell pm path "$app" | tr -d '\r' | sed -n 's/^package://p')"
# Hash Android's installed base APK in the guest instead of pulling a 245 MB copy over ADB.
[[ -n "$installed" && "$installed" != *$'\n'* ]]
read -r expected_hash _ <apk-delivery/SHA256SUMS.txt
installed_hash="$(timeout 60 adb shell sha256sum "$installed" | tr -d '\r')"
read -r actual_hash _ <<<"$installed_hash"
printf '%s  %s\n' "$actual_hash" "$installed" | tee quality-reports/installed-apk-sha256.txt
if [[ "$actual_hash" != "$expected_hash" ]]; then
  echo "::error::Installed APK SHA-256 differs from the delivered APK."
  exit 1
fi
echo "Installed APK SHA-256 matches delivered artifact"
adb shell df -k /data >quality-reports/device-storage.txt

run_tests() {
  local stage=$1 cases=$2 expected=$3
  local report="quality-reports/$stage-instrumentation.txt"
  verify_emulator_offline || return 1
  echo "Running $stage instrumentation ($expected tests)"
  if timeout 240 adb shell am instrument -w -r -e ciOffline true -e class "$cases" \
       "$app.test/androidx.test.runner.AndroidJUnitRunner" >"$report" 2>&1 &&
     tr -d '\r' <"$report" | grep -Exq "OK \($expected tests?\)" &&
     ! grep -Eq "FAILURES|INSTRUMENTATION_FAILED|INSTRUMENTATION_STATUS_CODE: -(1|2|3|4)" "$report"; then
    printf 'PASS\n' >"quality-reports/$stage.status"
  else
    printf 'FAIL\n' >"quality-reports/$stage.status"
    tail -70 "$report"
    return 1
  fi
}

failed=0
run_tests core "$app.RoomHistoryTest,$app.VoiceWorkflowInstrumentedTest,$app.UiOfflineSmokeTest,$app.ManualBillExportTest" 7 || failed=1
run_tests native "$app.NativeSpeechSmokeTest" 2 || failed=1
if [[ "${APPROVED_FIXTURES:-}" == true ]]; then
  run_tests corpus "$app.OfflineSpeechFixtureTest" 1 || failed=1
else
  printf 'BLOCKED (no verified speech fixtures)\n' >quality-reports/corpus.status
fi
if [[ "${PACKAGED_GUIDES:-}" == true ]]; then
  run_tests guides "$app.PackagedGuidePlaybackTest" 2 || failed=1
else
  printf 'BLOCKED (no verified packaged recordings)\n' >quality-reports/guides.status
fi
exit "$failed"
