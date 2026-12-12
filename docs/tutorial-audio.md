# Fixed offline tutorial narration assets (Section 22)

The source prefers a packaged recording in the selected language. If absent or playback fails, it offers the existing installed non-network TTS path. If neither works, the fixed tutorial remains readable. Playback is foreground-only and stops on dismissal, pause or destruction.

Required future assets (not present in this commit):

- `app/src/main/res/raw/guide_ur_pk.mp3` — Pakistani Urdu, exact Section 22.1 script.
- `app/src/main/res/raw/guide_hi_in.mp3` — Hindi, exact Section 22.1 equivalent.

Before adding either file, record its actual generator/voice or licensed narrator, permission for commercial redistribution, license/source link, file size, duration, SHA-256, and native-speaker pronunciation approval. Use a clear friendly voice; no impersonation or private recordings. Prefer a compact mono file with intelligible speech. Do not commit unverified or mispronounced audio. No model binaries, external speech service, or runtime download is involved in this playback path.

This environment exposed only a Hindi eSpeak voice, not a suitable Pakistani Urdu voice or a verified natural bilingual narration generator. No audio recording was synthesized or added. The bundled playback branch is source-only and untested. Verify both packaged resources, first launch, replay, stop, error fallback, language switch, airplane mode and microphone isolation after separate build authorization.

After uninterrupted installed-voice playback the app requests local file synthesis of the fixed script. Only completed, size-bounded output is renamed to fixed-v1-{language tag}.wav in noBackupFilesDir. On subsequent guide openings the order is packaged resource, saved lesson, installed offline voice, then readable text. An interrupted save or unsupported engine can leave no reusable audio. Increment the file version when changing the lesson. This cache cannot supply first-run audio on phones without a compatible voice or bundled recording.

First-use auto-play attempts are tracked separately for Urdu and Hindi until acknowledgement. An explicit retry button discards the unaccepted recognition result and starts a fresh microphone request, preserving previously accepted text and pending rows.
