# On-device speech model evaluation

Status on 11 December 2026: candidates researched, production model unselected. The standard source wires an unavailable engine through `SpeechRecognitionEngine` and `SpeechRecognitionRepository`. The microphone path checks model readiness before requesting permission. The text review path accepts manual transcript entry. Device runs, recognition measurements, and model downloads are still pending.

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
