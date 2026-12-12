# Section 27 Android build and test evidence

Source completion remains 83/85 weighted points (98% rounded). Debug build, emulator results and physical-device acceptance are separate measurements.

## Reproduction and verification

The gate uses a standard GitHub-hosted Ubuntu runner, JDK 17, Gradle 9.3.1 with its published SHA-256, Android SDK 37.0, Build Tools 36.0.0 and the repository's normal debug configuration. The app ID is `com.awasigogera.voicecalculator`, version 1.0 (1), minSdk 24 and targetSdk 37. Debug APKs use the ordinary Android debug key. The package contains both pinned models, the sherpa-onnx runtime, notices and native libraries for arm64-v8a, armeabi-v7a, x86 and x86_64. Packaged model files are checked by SHA-256 against the source manifest. The APK is also checked for its debug certificate, the declared application ID and the absence of INTERNET permission. A verified APK is uploaded before emulator boot. Its test status at upload is in BUILD-INFO.txt. Later instrumentation evidence belongs to the same run and records the installed APK SHA-256 when installation succeeds.

## Run history

| Run | Revision | Evidence |
|---|---|---|
| [48952692287](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48952692287) | `576807f` | The compile SDK package path was unavailable. No build or device checks executed. |
| [48952812220](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48952812220) | `daf78ef` | Official SDK package `android-37.0` installed. KSP's generated source registration was incompatible with AGP built-in Kotlin. |
| [48953012702](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48953012702) | `ce76730` | Debug APK, JVM tests, lint and instrumentation compilation passed. The Ubuntu 24.04 emulator step stopped making progress and the 40-minute job deadline cancelled it. Only its [quality report](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48953012702/artifacts/16608683920) was uploaded. |
| [48954134306](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48954134306) | `6abbfbb` | The default Python 3.10 runner lacked `hashlib.file_digest`. The next run implemented the same streamed SHA-256 with Python 3.10 compatibility. |
| [48954211856](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48954211856) | `0e38bbb` | Verified APK ZIP delivered. JVM tests and lint passed. The Android test APK failed compilation in the new Room migration fixture, so this run did not install or test the APK in an emulator. The test cleanup was corrected in the next run. |
| [48954851348](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48954851348) | `bad4bed` | App and test APK compilation completed, all 30 JVM tests and lint passed, the offline API 35 emulator booted and both APKs installed. The guest advertised x86_64 and arm64-v8a and selected x86_64 for the app. The ADB file transfer stopped before hash comparison and no instrumented case executed in this run. |
| [48955649388](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48955649388) | `461732b` | Installed APK SHA-256 matched the delivered ZIP. Five of six core cases passed and both real native silence checks passed on x86_64. The UI test's active-window lookup did not find the Urdu tutorial dialog. The next run uses Compose semantics across windows and an independent PCM test. |
| [48956459401](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48956459401) | `856e1a7` | The signed APK, 30 JVM tests, lint, and exact installed-APK hash passed. Five of seven core cases and both native cases passed. The guide and independent PCM tests stopped before their primary assertions because they expected the internal Wi-Fi setting to equal 0, while Android returned 2, the airplane-mode Wi-Fi override. The gate now reasserts airplane mode, disables Wi-Fi and mobile data, and waits for the Wi-Fi service to report the radio disabled before each suite. The [run 8 quality ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48956459401/artifacts/16609064092) records both failures. |
| [49003843460](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49003843460) | `105c7e7` | APK integrity, 30 JVM tests, lint, and Android test APK compilation passed. The guest did not meet the pre-install offline state gate. Logcat showed guest user unlock and a non-metered network becoming available during the offline setup window. The next run waits for unlock, disables the airplane-mode Wi-Fi override, checks for no default network, and records the individual observations. |
| [49004697311](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49004697311) | `420b844` | **Success.** The exact delivered APK was installed and verified by SHA-256. All 30 JVM tests, seven Android core tests and two Android native model tests passed without failures or skips. Android lint passed. |

The [verified run 5 APK ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48954211856/artifacts/16607823302) was downloaded and opened. It contained exactly the APK, SHA256SUMS.txt and BUILD-INFO.txt. Independent hashing matched the reported APK SHA-256 `61fa1e90d616d0c8009af1b6fd51b248ba43e2b96a2d20f2f3ccd8cf5653e8e5` and size of 244,705,095 bytes. The ZIP expires on 19 December 2026. See the [run 5 reports ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48954211856/artifacts/16608172466).

The [verified run 6 APK ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48954851348/artifacts/16608508560) contained an independently verified 244,705,095-byte APK with SHA-256 `e3a44ceb40b67c4d4b81dd12909892751627d140a8f6618ed7ce1d3539211f45`. The [run 6 quality ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48954851348/artifacts/16609166010) contains the boot, ABI, permission, JUnit, lint and packaging evidence. Both expire on 19 December 2026.

## Executed host test counts

Run 5 JUnit XML records 30 passes, zero failures and zero skips. Android lint completed with no errors, 17 warnings and one hint. Warnings include available dependency updates and Compose, resource lookup and KTX suggestions. They were retained as findings rather than hidden or used to justify broad dependency upgrades.

| JVM test class | Passed |
|---|---:|
| BatchReviewTest | 7 |
| BatchTest | 5 |
| BillParserTest | 7 |
| BillingTest | 4 |
| OwnerVoiceBillTest | 3 |
| SpreadsheetWriterTest | 2 |
| VoicePreviewTest | 2 |

An independent Linux x86_64 smoke check downloaded the official sherpa-onnx 2.0.1 CPU CLI, verified its archive SHA-256 and decoded one second of generated silence locally against each of the exact project packs. Both initializations and decode calls succeeded and returned empty text. This does not establish Android microphone capture, native Android execution or spoken-word accuracy.

## Exact Android results from run 7

The [APK ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48955649388/artifacts/16607974910) contained a 244,705,095-byte APK. SHA-256 `5adaaf599dec04292a7b9c3119b88299d6b0c2eab4b8b9804172a45d795b7598` matched both the downloaded APK and the emulator's installed base APK. Airplane mode and Wi-Fi settings were verified before installing and testing. The runner installed the app and the separate test APK. The guest reported x86_64 and arm64-v8a, and the installed package's primary ABI was x86_64. Results are from Android API 35. The [run 7 quality ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/48955649388/artifacts/16609660134) contains the raw instrumentation and logcat evidence.

| Android test class | Passed | Failed | Evidence |
|---|---:|---:|---|
| RoomHistoryTest | 2 | 0 | Version 1 migration plus reopen, rollback, history and revision checks |
| VoiceWorkflowInstrumentedTest | 2 | 0 | Scripted Urdu and Hindi permission states, provisional and final review, PKR 600, cancellation and undo |
| UiOfflineSmokeTest | 0 | 1 | Main activity launched, but the active-window selector missed the Urdu dialog and the PCM assertion was never reached |
| ManualBillExportTest | 1 | 0 | Manual edit, duplicate/remove, backup restore and PDF/CSV/XLSX/text share output |
| NativeSpeechSmokeTest | 2 | 0 | Real Sherpa JNI and both pinned models initialized and decoded silence on Android |


## Successful final run

The [installable debug APK ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49004697311/artifacts/16628964922) and [complete quality ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49004697311/artifacts/16629986591) are available through 19 December 2026. The run built commit [420b844](https://github.com/basittv17-creat/Voice-Calculator/commit/420b844e29d5ffc212686f80e7997e9d54826f93). The APK is 244,705,095 bytes. The emulator reported the same installed APK SHA-256 as the build.

```text
51de216334106f0788ba52331fd6ab8c527e6d8447385e68240d4c0e35baeeb8
```

The runner waited for Android user unlock before setting and checking offline state. The actual observations showed the default network changing twice before disappearing. Before both instrumentation suites the guest showed airplane mode enabled, mobile data off, the Wi-Fi radio disabled and no active default network. The app ran on API 35 with x86_64 as its primary ABI.

| Required test group | Passed | Failed | Skipped |
|---|---:|---:|---:|
| JVM regression tests | 30 | 0 | 0 |
| RoomHistoryTest | 2 | 0 | 0 |
| VoiceWorkflowInstrumentedTest | 2 | 0 | 0 |
| UiOfflineSmokeTest | 2 | 0 | 0 |
| ManualBillExportTest | 1 | 0 | 0 |
| NativeSpeechSmokeTest | 2 | 0 | 0 |
| **Total** | **39** | **0** | **0** |

The UI tests passed the first-launch Urdu to Hindi guide switch and independent AudioRecord start, PCM read and stop. The scripted voice workflow verified both language paths, provisional and final review, PKR 600, permission states, cancellation and undo. Room verified migration, persisted history and rollback. The manual workflow verified CRUD, backup restore and exported PDF, CSV, XLSX and text. Native tests loaded each bundled model through Sherpa JNI and decoded silence inside Android. Android lint reported zero errors, 18 warnings and one hint. The quality ZIP contains the original logs and reports.

The workflow is manual again. The temporary push trigger has been removed. Both model packs, their checksums and notices are unchanged.

## Remaining evidence

No approved bilingual spoken grocery fixtures or pronunciation-reviewed tutorial recordings were available. The reviewed acoustic corpus and packaged guide checks remain blocked. Installed offline TTS and the fixed text remain the guide fallback. No physical ARM64 smartphone, real spoken microphone-to-bill chain, production signing, AAB or Play publication was exercised.
