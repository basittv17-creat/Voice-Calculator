# Voice-first redesign and device acceptance

The original owner phone failed to display usable text or make a bill. The previous 39 checks and earlier source estimate do not establish phone usability. The precise handset cause remains unknown. No model weights, tokens, notices or speech runtime were replaced.

## Findings and changes

- The old flow waited for a second inference, required an extra acceptance tap and exposed two short-lived previews. The main screen now captures in place, prioritizes the selected language, appends the final result, and locks edits while recording. The separate voice review screen keeps alternate-language comparison. Guide playback is optional through the question mark.
- The former fixed level rejected quieter audio. The 16 kHz PCM path now estimates frame RMS after removing DC, tracks background level and uses attack/release hysteresis. This is a signal heuristic and can still react to non-speech. It cannot establish word accuracy. VOICE_RECOGNITION falls back to MIC sequentially on initial failure, stall or all-zero input. Android permission, AppOps, mute and silencing are checked where available. VoicePCM logs numerical diagnostics, not audio or words.
- Live text uses repeated prefix inference with one outstanding preview. It is not token streaming. Stop requests capture completion and waits for native work before the final decode. Phrases are bounded at 25 seconds with a three-second quiet endpoint. Resume with the mic to append. If finalization fails following a preview, review the provisional words before using them.
- Calculate shows reviewed items with compatible quantities and totals. Edit the words and recalculate to replace the active review. An ambiguous price requires a choice. Confirm selected rows before using the bill editor, save and export. Previous drafts are restored. A new empty workspace has no demonstration data.
- The schematic in docs/design/voice-first-layout.svg guided the Compose screen. The original PNG was unavailable here.

## Recorded human speech and synthetic controls

The test-only assets are Google FLEURS general read speech, CC BY 4.0. See [attribution and conversion](../app/src/androidTest/assets/fleurs/NOTICE.txt). Neither these clips nor the PCM feeder is in the delivered user assets. The app always opens AudioRecord. Android fixture tests substitute only the sample source, exercise activity detection, the actual native model, partial and final display and parsing, then **replace** the unrelated speech with typed groceries. Their typed PKR 600 result does not measure spoken billing.

Separately, the desktop Sherpa ONNX 2.0.1 runner decoded the first four complete test WAVs by filename per language, converted to mono PCM16 at 16 kHz. The small sample is not a benchmark. Word edit distance uses the raw reference, NFC, lowercase, punctuation replaced by spaces, whitespace tokenization. Numeral and spelling differences count.

| Language | FLEURS test file IDs in order | Word edits / reference words | Desktop inference excluding initialization |
|---|---|---|---|
| Urdu | 10032188829272002643, 10095499047464363355, 10125021012985362908, 10333437275452354975 | 42/127 (33.1%) | 0.701–2.035 s |
| Hindi | 10011266027513218401, 10014385262415025488, 10015817292782645020, 10027305580492162464 | 23/105 (21.9%) | 0.693–1.469 s |

Synthetic grocery probes failed to reproduce the complete intended item and pricing words in both languages at 125, 145 and 165 words/minute with eSpeak NG 1.51. In one Urdu probe the model repeated the unit. Hindi confused flour with eight. These are desktop acoustic failures. No guessed substitutions have been hardcoded. Synthetic input cannot certify the physical mic or substitute for licensed human shopping phrases.

## Required physical retest

Use airplane mode on the affected phone with Wi-Fi off. Select the matching language and allow the microphone. Wait for recording readiness. Speak each Section 29 rice and flour example at normal volume and again quietly. Check for signal during speech only, changing text before Stop, then editable final text. Check the unedited words and amounts separately from manual corrections. Calculate twice and verify two rows, 3 kg and PKR 600. Repeat with ambiguous wording and check the total versus rate choice. Confirm rows, save, reopen and export. Repeat after rotation, backgrounding and denial/regrant. If anything fails, record phone model, Android version, language, visible status and only the relevant sanitized VoicePCM metrics. Do not share private speech or bill text.

## Run history

- [339a2bf / run 49014736245](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49014736245) passed debug assembly, asset integrity, all 32 JVM tests and lint. Installed APK hash matched. Instrumentation was blocked before execution because mobile_data remained 1 despite airplane mode, disabled Wi-Fi and no active default network. The next revision disables subscription data before airplane mode and clears the emulator global default. The offline assertions remain mandatory.
- [94d796f / run 49015718231](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49015718231) passed assembly, model and notice integrity, 32 JVM tests, 10 core instrumented tests and two native silence tests. No failed or skipped cases among 44 executed checks. Lint reported zero errors, 18 warnings and one hint. API 35 x86_64 showed airplane mode on, mobile data off, Wi-Fi disabled and no active default network before testing. The production mic path captured 84 frames, zero voiced, peak 8. No false speech badge was detected in that silence check.
- Two of the ten core tests fed the licensed human recordings through the PCM input. Each required a live partial, final recognition of a reference phrase fragment, an editable field, explicit calculation and no automatic bill from unrelated words. Urdu took 3091 ms from tap to activity, 1058 ms from activity to visible partial and 1532 ms from Stop to final state. Hindi took 2459, 1061 and 1745 ms respectively. These are single observations, not phone timing guarantees.
- The reviewed spoken grocery corpus and packaged narration were absent. No spoken words were routed through the emulator microphone. Physical phone capture, real acoustic grocery accuracy, device-specific microphone privacy and interruption behavior, small phone and rotation acceptance remain unverified. The critical physical failure is open pending owner retest.

[Download debug APK ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49015718231/artifacts/16633934865) · [Quality evidence ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49015718231/artifacts/16635115883)

Both downloaded archives matched the GitHub artifact digests. The APK ZIP contains only Voice-Calculator-debug.apk, ZIP method 0, stored and original size 244737863 bytes. Its SHA-256 matched the installed base APK and all ten packaged model files matched the source manifest after extraction.

- APK SHA-256 `90a34a94e34c4d3f71507dcd00a5e97bee60407eba4e605ce2d1da724e5735d6`
- ZIP SHA-256 `d64324a535fdd6b1545b0358d2a4cb2550a804198c2af3414ca375f44ae42e81`
