# On-device speech model evaluation

Historical status on 11 December 2026 (see Section 24 below for current delivery): candidates researched, production model unselected. The standard source wires an unavailable engine through `SpeechRecognitionEngine` and `SpeechRecognitionRepository`. The microphone path checks model readiness before requesting permission. The text review path accepts manual transcript entry. Device runs, recognition measurements, and model downloads are still pending.

## Candidate comparison

| Candidate | License and commercial use | Size and Android route | Published evidence and limitations |
|---|---|---|---|
| Shruti Urdu and Hindi, native Cactus runtime | Both model cards list Apache-2.0. Commercial distribution is permitted under the license terms. Preserve copyright, license, and applicable NOTICE material for the pinned runtime and weights | 29,740,557-byte Urdu file and 29,546,527-byte Hindi file. The publisher documents a C library route for Android integration. Screen JNI, ABI coverage, runtime license/notice, and telemetry at the pinned revision | Perso-Arabic Urdu and Devanagari Hindi with Latin-script English. The Urdu publisher reports 64 MB memory on a Galaxy F62 and a higher error rate than IndicConformer on native-script and read Urdu. The Hindi publisher reports roughly 80 MB for its native-engine example and a quality trade-off between Hinglish and plain Hindi |
| Shruti sherpa-onnx packs | Shruti weights list Apache-2.0. Confirm the actual pack, runtime, and all notices before redistribution | Approximately 53 MB per language according to the publisher. Android sample uses sherpa-onnx. Upstream reports higher memory and latency than its native runtime in a Hindi comparison. Local Android processing is supported by the sherpa-onnx runtime | Publisher reports a Hindi parity regression for at least one evaluation set. The Android pack detects language within the selected model and has constraints for long input. Evaluate accuracy and memory on target phones |
| AI4Bharat IndicConformer Urdu and Hindi | Both public model cards say MIT. Access to files is gated. Review the gate and exact redistribution terms before selecting any conversion | The reference checkpoints use approximately 120M-parameter encoders and NeMo. No official lightweight Android build was established in this review. In the publisher comparisons, the specific Hindi FP32 and Urdu comparison variants were 482 MB and 137.7 MB, respectively | Useful baseline for native-script speech. Larger size and conversion burden are significant for this app. Validate any exact mobile build and benchmark it on the same samples |

These are upstream observations for their particular variants and test sets. No measurements were taken by Voice Calculator. Sources: [Shruti Android and packaging notes](https://github.com/udgamlabs/shruti), [Urdu evaluation](https://udgamlabs.com/models/shruti/urdu), [Hindi evaluation and native model card](https://huggingface.co/udgamlabs/Shruti), [sherpa-onnx Android documentation](https://k2-fsa.github.io/sherpa/onnx/android/index.html), [IndicConformer Urdu](https://huggingface.co/ai4bharat/indicconformer_stt_ur_hybrid_ctc_rnnt_large), [IndicConformer Hindi](https://huggingface.co/ai4bharat/indicconformer_stt_hi_hybrid_ctc_rnnt_large).

## Reference-only native weight metadata

The SHA-256 values below are the upstream Git LFS object IDs listed by the public Hugging Face metadata API. No weight file was fetched or hashed locally. Recheck the license and compare actual bytes against the pinned digest before using a weight file.

| Source and file revision | File | Bytes | License | SHA-256 |
|---|---|---:|---|---|
| [Udgam Labs Urdu, file revision b945a038](https://huggingface.co/udgamlabs/shruti-urdu/tree/b945a038cf664f4e9f3cc5320dd91e5dcae000ab) | `shruti-urdu.cact` | 29,740,557 | Apache-2.0 | `b5aaecd79cad932f24b1ab36ba61973d010bb8b14c1e8ee45ae9ad66955b4e8a` |
| [Udgam Labs Hindi, file revision 98e30849](https://huggingface.co/udgamlabs/Shruti/tree/98e3084974a3db7fea42062009b18effc33ec5c5) | `shruti.cact` | 29,546,527 | Apache-2.0 | `b189e954aaed4a9fd41acbad3ac05e486381e96325b22a4c695b9ea5153d7065` |

## Integration and delivery decision

Start the device comparison with the official Shruti native weights and the sherpa-onnx Android route. Evaluate the gated IndicConformer variants only if licensing and packaging permit it. Use the [device checklist](device-checklist.md) and record exact field accuracy, language/script retention, timing, memory, supported architectures, and permission lifecycle before approval. Production integration requires an engine that keeps all PCM capture and inference on the device and releases recording immediately on cancellation.

Bundling avoids first-use connectivity after installation, at the cost of around 59 MB for both native weights, plus the runtime, before package compression. An opt-in install keeps the app smaller and needs an initial download or a local-file source. A production delivery mechanism is undecided until model validation and approval. For any approved download, show license, version, file size, disk-space check, progress and pause/cancel/retry controls. Validate a pinned checksum before atomically installing in private storage. Reopening the basic bill features must work in airplane mode with model files absent.


## Local Android evaluation source

The debug evaluation path uses the [publisher’s Android sample API](https://github.com/udgamlabs/shruti/tree/main/onnx/samples/android) and [sherpa-onnx v2.0.1](https://github.com/k2-fsa/sherpa-onnx/releases/tag/v2.0.1) Moonshine on a 64-bit ARM process. The runtime and [model pack revision 77a3b4cd](https://huggingface.co/udgamlabs/Shruti-ONNX/tree/77a3b4cdb7e3c80e7ba4dc814853c8474788df97) declare Apache-2.0. This permits commercial use subject to its conditions. Retain the license, upstream [NOTICE](https://huggingface.co/udgamlabs/Shruti-ONNX/blob/77a3b4cdb7e3c80e7ba4dc814853c8474788df97/NOTICE), change notices and audit the runtime’s bundled components before distribution.

For a future authorized device evaluation, place the publisher release file `sherpa-onnx-2.0.1.aar` under ignored `app/local-speech/`. Its expected SHA-256 is `a8d09d1d32f3eb8520482c6d3d43fae674681c5b050385967c70a3c2c9bf0ee7` from the sample dependency script. Map the pinned revision’s `hi/sherpa-onnx/` and `ur/sherpa-onnx/` into `app/local-speech/assets/models/hi/` and `app/local-speech/assets/models/ur/`. The [ten file names, byte counts and expected hashes](../app/speech-files.sha256) come from the upstream [manifest](https://huggingface.co/udgamlabs/Shruti-ONNX/blob/77a3b4cdb7e3c80e7ba4dc814853c8474788df97/MANIFEST.json). The two packs add about 107 MB before packaging plus the runtime. No files were downloaded for inference or executed.

The optional Gradle property `evaluateSpeech=true` enables local file validation and bundled assets. Leave it unset outside a private debug evaluation. The debug engine captures 16 kHz mono PCM in memory for one phrase, stops after sustained quiet or 15 seconds and decodes on a worker thread. The energy threshold needs shop-noise calibration. Cancellation discards late inference results. Native decoding can finish before cleanup. A model pack can switch between its own language and English. No production delivery strategy is approved or model performance verified.

### Section 20 evaluation update

For a single language evaluation, set the offline Gradle property `speechLanguages=ur` or `speechLanguages=hi` together with `evaluateSpeech=true`. Provide exactly that pack in the ignored assets directory. The default evaluation configuration still accepts both. No download, pack removal, automatic eviction or cloud fallback is implemented. Uninstalling or clearing app data removes private local data. The short foreground session can finish early for review, be cancelled, or append another utterance. No confidence score is generated.

The upstream [Shruti Android example revision](https://github.com/udgamlabs/shruti/tree/9969ca3502e18786367831f36d0bc0698e09560c/onnx/samples/android) is the pack/runtime comparison reference. The official [Whisper multilingual tiny reference](https://github.com/openai/whisper/blob/86098128c0b4f24f0e2aa2994de830614b474227/whisper/__init__.py) lists tiny.pt, SHA-256 `65147644a518d12f04e32d6f3b26facc3f8dd46e5390956a9424a650c0ce22b9`. Its upstream code and weights use the MIT license. This Python checkpoint does not establish an Android package, conversion checksum, ABI footprint or memory result. The IndicConformer gates and exact Android conversion also remain unresolved. Neither is a distributed dependency. No production engine selection, quality or thermal measurements are claimed.

## Dual-language comparison source

The optional evaluation engine now attempts the other installed language pack on the same PCM buffer after primary decoding, sequentially. The UI exposes the alternate text for explicit selection, not automatic merging or confidence ranking. The standard engine remains unavailable; streaming partials, semantic disagreement checks, model acquisition and device performance remain pending. The publisher describes one language plus English per model: https://udgamlabs.com/models/shruti/urdu and https://udgamlabs.com/models/shruti/hindi . Measure dual latency and RAM before production activation.

## Section 24 bundled models

The exact files in [asset commit 803cfc7](https://github.com/basittv17-creat/Voice-Calculator/commit/803cfc7d514b53f78890ea8bdacba25c73abd787) are unmodified publisher inputs. A Git fetch from GitHub retrieved the actual bytes. The import on 12 December 2026 and the fetched checkout both passed size and SHA-256 checks. Every binary fits in an ordinary Git blob. No Git LFS pointer or post-install download is required.

| Input | Publisher revision and license | Bytes | Repository path |
|---|---|---:|---|
| Urdu Shruti ONNX | Udgam Labs revision [77a3b4cd](https://huggingface.co/udgamlabs/Shruti-ONX/tree/77a3b4cdb7e3c80e7ba4dc814853c8474788df97/ur/sherpa-onnx), Apache-2.0 | 53,891,294 | `app/offline-speech/assets/models/ur/` |
| Hindi Shruti ONNX | Udgam Labs revision [77a3b4cd](https://huggingface.co/udgamlabs/Shruti-ONX/tree/77a3b4cdb7e3c80e7ba4dc814853c8474788df97/hi/sherpa-onnx), Apache-2.0 | 53,319,232 | `app/offline-speech/assets/models/hi/` |
| Android sherpa-onnx runtime | k2-fsa [v2.0.1](https://github.com/k2-fsa/sherpa-onnx/releases/tag/v2.0.1), Apache-2.0 with ONNX Runtime 1.28.2 and its upstream third-party notices | 49,441,341 | `app/offline-speech/sherpa-onnx-2.0.1.aar` |

Apache-2.0 permits redistribution and commercial use subject to its conditions. The upstream model NOTICE and licenses are retained in `app/offline-speech/assets/speech-notices/`. This folder also includes ONNX Runtime's MIT license and third-party notices. The supplied runtime has Android minSdk 21 and contains arm64-v8a, armeabi-v7a, x86 and x86_64 libraries. This app enables voice only in a 64-bit ARM process. Native runtime compatibility and memory use on supported phones still need direct testing.

The [model file manifest](../app/speech-files.sha256) lists SHA-256 and byte counts for all ten files. It was compared against the [publisher manifest](https://huggingface.co/udgamlabs/Shruti-ONX/blob/77a3b4cdb7e3c80e7ba4dc814853c8474788df97/MANIFEST.json). The direct model downloads are individual files, so there is no separate model archive. The official AAR is a ZIP container, SHA-256 `a8d09d1d32f3eb8520482c6d3d43fae674681c5b050385967c70a3c2c9bf0ee7` per the release metadata. The [import script](../scripts/import-offline-speech.py) records URLs, byte counts and digests for the runtime and notices. To validate a fetched checkout without any build or inference, run `python3 -B scripts/import-offline-speech.py --verify-only` from the repository root.

| Language | License reviewed | Downloaded and SHA-256 matched | Actual bytes retrieved from main | Normal engine wired | Initialization, accuracy and airplane mode |
|---|---|---|---|---|---|
| Urdu | Yes | Five files | Verified | Source | Pending authorized build and phone evidence |
| Hindi | Yes | Five files | Verified | Source | Pending authorized build and phone evidence |

Normal app configuration verifies both packs and includes ONNX files uncompressed as Android assets. The engine checks ABI and asset presence, opens the selected recognizer off the UI thread, starts bounded microphone capture after successful initialization, and releases it before processing the alternate language. Android's low-memory signal prevents new model initialization. Missing assets or unsupported devices leave manual billing and typed transcript review available. A loaded state is recorded only after successful creation of a recognizer on that device. There is no runtime network fetch, file eviction or staging in private storage for bundled inputs.

The publisher documents utterance-end decoding for these ONNX graphs. The app shows the captured transcript after processing and supports successive utterances. Streaming partials and Pakistani Urdu/Hindi recognition quality remain unverified. The publisher's Hindi evaluation describes a native-script regression on one test set. Treat that as a comparison result on that corpus and measure grocery item fields on the target phone.

## Section 25 provisional text during recording

Both pinned model packs and the runtime are unchanged. The publisher's Moonshine graphs do not expose a native streaming decoder. The app uses the selected language's already-open local recognizer for up to two provisional passes over voice-bearing audio prefixes, due at around 2 and 5 seconds and capped at 8 seconds of captured samples per prefix. Capture proceeds on an I/O worker. At most one preview decode runs at a time, with no queue and no second model loaded for previews. If capture ends early, a preview fails or native inference is slow, a preview may be skipped. The final clip stays bounded at 15 seconds. Stop/cancel suppresses provisional updates, and pending native work joins before final decode or release. Audio buffers are cleared on completion or cancellation.

The preview belongs to the listening state and stays separate from the editable, accepted transcript. Final recognition uses the complete clip and can be compared against the other language's result sequentially. The UI flags differences in corresponding parsed rows, including names or script, units, quantities, currency, amounts and price mode. Names that differ by script still require human confirmation. Neither preview nor final text posts bill items automatically.

This is incremental local recognition in source. It does not expose token-by-token streaming. Phone measurements must establish partial-output availability, inference latency, microphone responsiveness, memory and numeric accuracy on both languages.
