# Fixed offline tutorial narration assets (Section 22)

The source prefers a packaged recording in the selected language. If absent or playback fails, it offers the existing installed non-network TTS path. If neither works, the fixed tutorial remains readable. Playback is foreground-only and stops on dismissal, pause or destruction.

Required future assets (not present in this commit):

- `app/src/main/res/raw/guide_ur_pk.mp3` — Pakistani Urdu, exact Section 22.1 script.
- `app/src/main/res/raw/guide_hi_in.mp3` — Hindi, exact Section 22.1 equivalent.

Before adding either file, record its actual generator/voice or licensed narrator, permission for commercial redistribution, license/source link, file size, duration, SHA-256, and native-speaker pronunciation approval. Use a clear friendly voice; no impersonation or private recordings. Prefer a compact mono file with intelligible speech. Do not commit unverified or mispronounced audio. No model binaries, external speech service, or runtime download is involved in this playback path.

This environment exposed only a Hindi eSpeak voice, not a suitable Pakistani Urdu voice or a verified natural bilingual narration generator. No audio recording was synthesized or added. The bundled playback branch is source-only and untested. Verify both packaged resources, first launch, replay, stop, error fallback, language switch, airplane mode and microphone isolation after separate build authorization.

After uninterrupted installed-voice playback the app requests local file synthesis of the fixed script. Only completed, size-bounded output is renamed to fixed-v1-{language tag}.wav in noBackupFilesDir. On subsequent guide openings the order is packaged resource, saved lesson, installed offline voice, then readable text. An interrupted save or unsupported engine can leave no reusable audio. Increment the file version when changing the lesson. This cache cannot supply first-run audio on phones without a compatible voice or bundled recording.

First-use auto-play attempts are tracked separately for Urdu and Hindi until acknowledgement. An explicit retry button discards the unaccepted recognition result and starts a fresh microphone request, preserving previously accepted text and pending rows.

## Section 25 playback and remaining asset gate

Playback now requests transient Android audio focus, stops on focus loss and relinquishes focus on completion, dismissal, pause and failures. A denied focus request leaves the script visible and offers replay. The guide is excluded during microphone permission, preparation, capture and processing. An interrupted TTS callback cannot publish a cached recording.

No bundled recording of either script was added. The available publisher MMS Hindi and Urdu checkpoints are CC BY-NC 4.0 and were therefore excluded from the commercial distribution path. No other exact-script audio with verified redistribution permission and native-speaker review for both languages was available here. The blocker is an approved recording or a commercially usable generator plus native pronunciation review. Installed non-network TTS, previously cached fixed lessons and readable text remain available according to the device. A new installation without a local voice still needs the approved bundled recordings for audible first use.

## Section 27 generation attempt

AI4Bharat's published Indic Parler-TTS model lists Urdu and Hindi and declares Apache-2.0 for the model. The publisher's free demo was paused and its API returned HTTP 503 during this session. The model card alone did not establish commercial redistribution rights for the exact recordings or native-speaker pronunciation approval. No private text or voice was sent and no generated audio was bundled. The authorized APK and independent tests do not require these two files.

Publisher: https://huggingface.co/ai4bharat/indic-parler-tts
Demo: https://huggingface.co/spaces/ai4bharat/indic-parler-tts
