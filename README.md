# Voice Calculator — بول کر حساب

A local-first Android bill calculator for Pakistani Urdu and Hindi. The Kotlin and Compose source on `main` implements manual bill creation, decimal calculations, Room history, transcript-to-item review, and PDF, print, share, CSV, and XLSX. Urdu uses RTL layout and Hindi uses LTR.

**Current Section 25 coding estimate:** 83/85 weighted points (98% rounded, 2% remaining), excluding mobile acceptance. Both real Shruti packs remain bundled and checksum-verified. The Kotlin source now supports provisional local text during capture via bounded prefix decoding. The required licensed, pronunciation-reviewed tutorial recordings remain pending. Automated emulator results and physical-phone acceptance are tracked separately. See the [source tracker](MASTER_COMMAND.md#256-source-milestone) and [device checklist](docs/device-checklist.md).

## Android build configuration

| Setting | Value |
|---|---|
| Android Gradle Plugin / Gradle / JDK | 9.1.1 / 9.3.1 / 17 |
| Kotlin / Compose compiler plugin | AGP built-in Kotlin 2.2.10 / plugin 2.2.10 |
| Compose BOM / Room / KSP | 2025.10.01 / 2.8.4 / 2.3.4 |
| Android SDK | Minimum 24, compile and target 37 |
| Application ID and version | `com.awasigogera.voicecalculator`, version code 1, name 1.0 |

Private Play Console registrations still need an owner-side check before a release. The source-only repository includes the Gradle Kotlin DSL configuration. The GitHub quality gate installs the pinned Gradle distribution. A local build uses Gradle 9.3.1.

Version references: [AGP](https://developer.android.com/build/releases/agp-9-1-0-release-notes), [Android 17 SDK](https://developer.android.com/about/versions/17/setup-sdk), [Compose compiler](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler), [Compose BOM](https://maven.google.com/web/index.html#androidx.compose:compose-bom:2025.10.01), [Room](https://developer.android.com/jetpack/androidx/releases/room), [KSP](https://developer.android.com/build/migrate-to-ksp).

## Bill and export behavior

- Add an item manually, or speak or type multiple items and review each proposed row before confirming selected rows. A row needs a name, positive quantity, unit, nonnegative price, and explicit price mode. Quantity accepts up to six fractional digits and monetary inputs up to two.
- Per-unit prices are multiplied by quantity. Each line is rounded to the currency's two decimal places with `HALF_UP` before summing. A fixed discount cannot exceed the subtotal. Received money determines whether the bill is outstanding, exact, or needs change. Totals are decimal values throughout.
- Saving allocates a permanent bill number, such as `VC-000001`. Room replaces a bill and its rows in one transaction, preserving its number and creation date and guarding against stale edits. Search covers bill number, creation date, item names, and customer. Room checkpoints the unsaved draft and pending review workspace separately from saved history.
- PDF and printing use the same layout. Storage Access Framework writes a file to the chosen location. The Android Sharesheet receives a read-only content URI for an app-cache copy. CSV uses UTF-8 and quotes text. XLSX uses standard Office Open XML parts and numeric cells up to 15 significant digits. Longer exact decimals are stored as text to avoid spreadsheet precision loss.

## Documentation

- [Master command, approved visual design, and progress tracker](MASTER_COMMAND.md)
- [Offline speech candidates, licenses, sizes, and checksums](docs/speech-models.md)
- [Device verification checklist and sample phrases](docs/device-checklist.md)
- [Source privacy audit and storage behavior](docs/privacy.md)
- [Room schema and migration strategy](docs/database.md)

The repository is public. No license for this application's source has been selected. Section 27 authorizes standard debug APK delivery and automated testing.


## Section 19 source audit

Shop-phrase review now covers Urdu and Hindi fractional quantities, mixed scripts, malformed groupings, extra amounts and mismatched rate units. Domain validation also guards manual and saved rows. Test cases are source-only. The weighted estimate is unchanged.


The Android source-set configuration selects the bundled engine when the verified inputs are present, with a manual fallback for a source-only checkout. It uses the [built-in Kotlin DSL](https://developer.android.com/build/migrate-to-built-in-kotlin). Print layout and writing run on a serial worker. CSV records have five fields and XLSX preserves literal escape sequences. Room restart, rollback and conflict checks have instrumentation test source in [androidTest](app/src/androidTest/). Runtime results remain pending.


## Continuous billing

Speak or type a short multi-item utterance. Check each transcript segment, resolve ambiguous prices and select the rows to post. Another recording appends a separate session. Edit a pending phrase, insert a newline to split, or merge the next row. Each batch confirmation previews the subtotal and supports undo. The offline engine captures up to 15 seconds per utterance. It can display provisional text during capture, then decodes the complete clip for review. Continue a longer bill with another utterance.

Gram/kilogram and mL/litre rate denominators support exact conversion. Full line prices are authoritative. Percent discounts round half-up once on the subtotal. Settings provide shop details and history backup/restore. Home offers optional recent/favorite suggestions. History shows daily totals by currency. Text, PDF, CSV and XLSX are available for export or sharing.

Historical Section 20 weights: A 100%, B 100%, C 100%, D 100%, E 60%, F 90%, G 100%, H 90%, I 0%. Parser field accuracy, device lifecycle, restores and release privacy verification await device evidence.

## Section 21 voice review source milestone

A local first-use Urdu/Hindi guide is shown and can be reopened on the voice screen. The editor previews both totals for ambiguous prices. The offline engine tries the two installed language packs sequentially on the same audio. The user chooses the transcript before editing or accepting rows. Differences in quantities, units, or prices are highlighted. The alternate model decodes the final utterance. See Sections 24 and 25 for asset and source evidence.

## Section 22 spoken tutorial source

First launch attempts to narrate the fixed Urdu/Hindi tutorial using an already-installed non-network Android TTS voice. Replay and stop controls are available; the guide shows a separate sample bill of PKR 600 and falls back to text if audio is unavailable. Interactive practice is isolated from real bills. Bundled recordings and device validation remain pending. See MASTER_COMMAND.md section 22.

### Guided practice and batch review follow-up

The guide can open a separate practice session using microphone input when the local engine can record, or typed/sample text otherwise. Editable candidate fields and explicit confirmation compare the two demo items and PKR 600 against the expected result; no real bill is changed. Currency-ended complete clauses can be reviewed separately even without line breaks; uncertain boundaries stay editable as a whole. Repeated recording appends instead of replacing prior text. Bundled narration remains pending. Provisional recognition is implemented in source and awaits device verification. Tests remain source-only.

Batch review now permits explicit multi-row selection with separate unit/line-price choices, a selected monetary total, and snapshot-guarded application. Settings also opens the guide. The four-item fixtures and practice workflow require authorized runtime testing. See section 22.7 for current estimates.

The narrator now prefers optional packaged Urdu/Hindi fixed audio resources, then uses installed non-network TTS or readable text. No narration audio files are present. See [tutorial audio requirements](docs/tutorial-audio.md).

## Bundled speech inputs

The models occupy 53,891,294 bytes for Urdu and 53,319,232 bytes for Hindi before Android packaging. The official runtime input adds 49,441,341 bytes to the checkout. The eventual installed size needs measurement. The app can choose either bundled pack without internet, and manual billing remains available if speech cannot start. The file-level hashes and retrieval command are in the [model documentation](docs/speech-models.md#section-24-bundled-models).


## Debug APK and automated tests

Section 27 authorizes the debug APK and emulator checks. See the [Android quality gate](docs/android-quality-gate.md) for scope, artifact verification, test results and remaining evidence. Download the APK ZIP and test report ZIP from the relevant [Actions run](https://github.com/basittv17-creat/Voice-Calculator/actions/workflows/android-quality-gate.yml).

[Section 27 run history and test evidence](docs/android-qa-section-27.md).

The latest verified [debug APK ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49004697311/artifacts/16628964922) was installed by SHA-256 in the API 35 emulator. The run passed 30 JVM and nine Android tests. See the [quality ZIP](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49004697311/artifacts/16629986591) for evidence and restrictions. The artifacts expire on 19 December 2026.

## Section 29

[Voice-first design, verified APK and test report](docs/voice-qa-section-29.md). Real spoken grocery billing and physical phone acceptance remain open.
