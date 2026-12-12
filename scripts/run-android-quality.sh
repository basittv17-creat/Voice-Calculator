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
adb shell wm dismiss-keyguard
unlocked=0
for attempt in $(seq 1 40); do
  user_state="$(timeout 5 adb shell am get-started-user-state 0 | tr -d '\r')"
  if [[ "$user_state" == *RUNNING_UNLOCKED* ]]; then
    unlocked=1
    break
  fi
  sleep 2
done
test "$unlocked" = 1 || { echo "::error::Android user did not unlock: $user_state"; exit 1; }
echo "Android user unlocked"
for setting in window_animation_scale transition_animation_scale animator_duration_scale; do
  adb shell settings put global "$setting" 0
done
# An x86_64 Google APIs image may translate ARM64. Never pass native tests on an unsupported ABI.
abis="$(adb shell getprop ro.product.cpu.abilist | tr -d '\r')"
echo "Guest ABIs: $abis" | tee quality-reports/abi.txt
verify_emulator_offline() {
  # This disposable emulator must not remember a Wi-Fi override in airplane mode.
  adb shell settings put global airplane_mode_radios cell,bluetooth,wifi,nfc,wimax
  adb shell settings put global airplane_mode_toggleable_radios bluetooth,nfc
  # Disable the subscription before airplane mode removes it. Also clear the global default.
  adb shell svc data disable
  adb shell settings put global mobile_data 0
  adb shell cmd connectivity airplane-mode enable
  adb shell cmd wifi set-wifi-enabled disabled
  adb shell settings put global mobile_data 0
  adb shell svc data disable
  for attempt in $(seq 1 30); do
    local wifi airplane data network
    wifi="$(timeout 10 adb shell cmd wifi status | tr -d '\r' | sed -n '1p')"
    airplane="$(adb shell settings get global airplane_mode_on | tr -d '\r')"
    data="$(adb shell settings get global mobile_data | tr -d '\r')"
    network="$(timeout 10 adb shell dumpsys connectivity | tr -d '\r' | sed -n '/Active default network:/p')"
    printf 'Offline check %s: airplane=%s mobile_data=%s wifi=%s default=%s\n' \
      "$attempt" "$airplane" "$data" "$wifi" "$network" >>quality-reports/offline-state.txt
    if [[ "$airplane" == 1 && "$wifi" == 'Wifi is disabled' &&
          "$network" == *'Active default network: none'* && ( "$data" == 0 || "$data" == null ) ]]; then
      tail -1 quality-reports/offline-state.txt
      return 0
    fi
    sleep 1
  done
  tail -5 quality-reports/offline-state.txt
  echo "::error::Emulator did not settle into the required offline state"
  return 1
}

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
run_tests core "$app.RoomHistoryTest,$app.VoiceWorkflowInstrumentedTest,$app.UiOfflineSmokeTest,$app.ManualBillExportTest,$app.SpokenPcmTest" 10 || failed=1
timeout 15 adb logcat -d -s VoicePCM:I VoiceFixture:I >quality-reports/voice-metrics.txt || failed=1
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
