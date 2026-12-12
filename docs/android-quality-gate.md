# Android APK and emulator quality gate

Section 26 introduced a reports-only test plan. Section 27 authorizes an installable debug APK and the associated automated checks. Source completion remains 83/85 (98% rounded). Runtime evidence belongs to each Actions run and is reported separately.

## Run and downloads

Open [Android APK and emulator quality gate](https://github.com/basittv17-creat/Voice-Calculator/actions/workflows/android-quality-gate.yml), choose **Run workflow** on `main`, and check the explicit debug-build authorization box. `core` runs available tests. `full` requires the approved speech corpus and guide recordings but still builds the APK and runs independent checks when those inputs are absent. The Section 27 runs used a temporary main-only launch marker. The workflow now runs only on explicit dispatch with the authorization input enabled.

The APK ZIP contains `Voice-Calculator-debug.apk`, `SHA256SUMS.txt`, and `BUILD-INFO.txt`. It expires after seven days. The separate quality ZIP contains JUnit, lint, emulator, ADB instrumentation, and APK verification evidence as available. A valid APK remains downloadable if an independent test fails. Read its testing status before installing. Compare the extracted APK with `sha256sum -c SHA256SUMS.txt` where available.

The job uses GitHub's standard public Ubuntu 22.04 runner, JDK 17, Gradle 9.3.1 with the published SHA-256, and the SDK package `platforms;android-37.0`. Build Tools 36.0.0 provides APK verification utilities. `:app:assembleDebug` builds the normal app with both model packs. The gate verifies the Android debug signature, package/version, APK ZIP CRCs, manifest network permission absence, JNI libraries, all ten packaged model hashes, and notice bytes. It uploads the verified APK before emulator startup so runner failure cannot erase it. It installs that exact app APK and checks the installed SHA-256 inside the emulator before tests. The separate test APK stays on the runner.

## Test groups and limitations

| Group | Coverage |
|---|---|
| JVM unit tests and Android lint | Existing parser, bill arithmetic, review, exports and voice state cases. Lint runs independently of unit failures. |
| Offline core emulator | API 35, airplane mode and Wi-Fi off. Actual launch, Urdu to Hindi tutorial UI, AudioRecord frames, Room reopening/rollback, and both scripted billing workflows. Scripted voice workflows use a fake speech engine to exercise the state machine. |
| Native smoke | Real packaged Sherpa runtime opens both Urdu and Hindi weights and decodes one second of in-memory silence. The report records the emulator ABI. Silence establishes native execution only. |
| Reviewed speech corpus | Real model output matched against licensed bilingual audio and exact grocery fields, when the independent fixture manifest is present and valid. |
| Bundled tutorial playback | Blocked while the approved recordings are missing. Text and installed local TTS fallback remain in the source. |

An x86_64 emulator can execute the upstream x86_64 Sherpa libraries. Native x86_64 or translated ARM tests do not establish physical ARM64 acceptance. Acoustic accuracy, actual mic-to-transcript latency and speaker pronunciation need real approved recordings or representative hardware. The report retains PASS, FAIL, BLOCKED and NOT RUN separately.

## Fixture format and coverage targets

Place approved, consented non-personal test-only WAVs in app/src/androidTest/assets/speech-fixtures/, with cases.json array (at least four recordings per language for initial gate; expand to representative speakers, accents, numbers, noise, pauses, code-switching). WAV: canonical 44-byte PCM header, 16 kHz signed 16-bit mono, 0.1–15 seconds. Each object has language ("ur"/"hi"), file, sha256, license, source, review, reference (actual spoken phrase), expectedTotal (decimal string) and rows. Each row has names (array of approved alternate recognized name strings), quantity (decimal string), unit (e.g. KG), mode (LINE_TOTAL/PER_UNIT), price and lineTotal (decimal strings). Examples to record: rice/flour 600 full price; four kg 100 full price; four kg 400 using 100/kg; tomato/sugar 600; fractions and mixed script. Use explicit price-mode wording for the direct inference gate. No fake WAVs, synthetic tones or generated text called real speech. Record consent/redistribution rights and native pronunciation review before committing. Never include customer recordings. Separate fixture audio from app assets and measure exact-field accuracy, word error rate, false acceptance, latency and failure cases on a larger held-out corpus before claiming quality percentages.

Remaining tests to expand: full real production mic-to-final UI with deterministic host audio injection or approved ARM64 hardware; true microphone permission denial/revocation and background interruptions; multiple device API levels and screen sizes; full UI bill creation, save/edit/history, export and SAF/print/share; process death, restore/migration, storage and low RAM, accessibility, offline audio guide audible playback and accent/noise corpus. Existing source fixtures cover parts of these but do not certify actual behavior. No arbitrary percentage of possible bugs is inferable from test pass rate. Report executed/failed/skipped/missing tests and known gaps separately. Keep final physical-device smoke tests on at least a representative ARM64 phone before Play submission; emulator cannot prove all microphones, vendors, memory pressure, thermal behavior or Play install behavior.

## Sources

- https://docs.github.com/en/actions/reference/runners/github-hosted-runners
- https://developer.android.com/studio/run/emulator-commandline
- https://developer.android.com/studio/run/emulator-extended-controls
- https://github.com/ReactiveCircus/android-emulator-runner/issues/458 (reported API35 ABI translation, not a guarantee)
- https://gradle.org/release-checksums/
