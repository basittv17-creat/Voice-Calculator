# VOICE CALCULATOR — MASTER COMMAND & PROJECT SPECIFICATION

**Repository:** basittv17-creat/Voice-Calculator  
**Default branch:** main  
**Visibility:** Public  
**Project name:** Voice Calculator — بول کر حساب  
**Document status:** Authoritative project brief for every future coding session

---

## 1. MASTER INSTRUCTION — READ THIS FIRST

You are the coding agent responsible for building the Android application described in this document.

Before changing anything:

1. Open and inspect the complete repository on the main branch.
2. Read this entire MASTER_COMMAND.md. Also read README.md and any existing project notes.
3. Check the current git status, current branch, latest commit, existing files, package/namespace declarations, and Gradle configuration if present.
4. Treat this document as the approved source of truth. Do not ask the user to repeat requirements already recorded here.
5. The user communicates in Pakistani Urdu. Give progress reports and explanations in Pakistani Urdu, not Hindi-style Urdu. Technical names and code may remain in English.
6. Work in small, coherent source-code changes. Keep the repository organized and push completed source changes to the main branch.
7. Do not claim a feature is complete unless its source implementation is present and reviewed. Do not claim offline speech recognition works until it has been demonstrated without internet on an actual Android device.

### ABSOLUTE CURRENT-SCOPE RESTRICTIONS

The current task is source-code creation and GitHub source push only.

- DO NOT run an Android build.
- DO NOT run Gradle tasks that compile, assemble, package, install, or generate artifacts.
- DO NOT generate APK, AAB, AAR, bundle, universal APK, debug APK, release APK, or signed/unsigned packages.
- DO NOT upload build artifacts to GitHub Releases or elsewhere.
- DO NOT create or request a signing keystore, passwords, upload key, or Play App Signing credentials.
- DO NOT trigger a GitHub Actions workflow that builds an APK/AAB.
- DO NOT say that the app has been built or tested if no build/test was run.
- Do not run tests that require compilation as a workaround for the no-build rule. Static review and source inspection are allowed.
- Continue coding and pushing source files only. When source work is complete, report that build, installation, and on-device verification remain pending.

If a tool or workflow starts a build automatically, stop it before artifacts are produced and explain what happened.

---

## 2. PRODUCT PURPOSE

Create a simple, reliable Android voice calculator and bill maker for Pakistani shopkeepers, small businesses, households, and general users.

A user should be able to speak naturally in Urdu or Hindi, have the spoken items converted into editable bill rows, calculate the total, record discount and payment, save the bill locally, and export or share it.

The app must also remain useful without voice input: users must be able to add and edit every item manually.

The app is not a cloud chatbot, accounting service, payment gateway, or mandatory online POS. It is a local-first calculator and bill book.

## 3. NON-NEGOTIABLE PRODUCT PRINCIPLES

1. Urdu and Hindi are first-class languages. Support Urdu script for Pakistani Urdu and Devanagari for Hindi. Provide a clear language selector; do not silently change language.
2. Core arithmetic, manual item entry, bill editing, totals, and saved bill history must work offline.
3. Speech recognition must use an on-device model. Never send microphone audio to a cloud API or third-party server.
4. No mandatory account, login, Firebase, user registration, paid API, subscription, or server dependency.
5. Do not add ads, analytics, tracking, or remote configuration unless the user explicitly approves them later.
6. The user owns their bill data. Store it locally and provide export options.
7. Accuracy and honest uncertainty are more important than pretending every voice command was understood.
8. Every voice-created row must be editable before the bill is finalized.
9. The application must never silently guess whether a spoken amount means a per-unit price or a complete line price.
10. Keep the UI native and light. Use Kotlin and Jetpack Compose; do not add decorative PNG/JPG assets to implement the app interface.

---

## 4. PLATFORM AND TECHNICAL DIRECTION

Preferred implementation:

- Native Android application.
- Kotlin as the primary programming language.
- Jetpack Compose with Material 3 for the UI.
- Gradle Kotlin DSL.
- Room over SQLite for persistent local data.
- Android Storage Access Framework for user-controlled exports and file destinations.
- Android Print Framework for printing.
- Android Sharesheet / ACTION_SEND for sharing.
- BigDecimal or safe scaled-integer arithmetic for money. Never use Float or Double for currency calculations.
- Coroutines and Flow for asynchronous work and observable local data.
- Keep the code modular and understandable; do not over-engineer or add unnecessary dependencies.

Choose dependency versions that are mutually compatible with the installed Android Gradle Plugin, Kotlin, Compose compiler/plugin, and current stable Android SDK at implementation time. Verify official compatibility documentation before changing versions. Do not blindly copy old version numbers from examples.

Use a sensible minimum Android API level that supports the agreed audience (initial proposal: minSdk 24), but verify all chosen libraries support it. Set target/compile SDK according to the currently available stable tooling and the Google Play target API requirement when preparing a release. Release compliance is a later task, not part of the present no-build scope.

### Application ID / namespace

Use a unique application ID and never reuse the package ID of Voting Poster Maker or any other existing app. A possible namespace to check is:

    com.awasigogera.voicecalculator

This is only a proposed value. Before treating it as final, check that it does not conflict with an existing app or prior Play Console registration. Once a release is published, do not casually change the application ID.

Initial version values may be versionCode 1 and versionName 1.0. Do not automatically increment versions on every source push. Change release version numbers only when explicitly preparing a release.

---

## 5. APPLICATION SCREENS AND USER EXPERIENCE

Build the following screens in Compose. Use the approved visual direction: clean off-white surfaces, deep teal/green header and primary controls, mint highlights, readable dark text, rounded cards, generous touch targets, and clear totals. Support right-to-left layout for Urdu and left-to-right layout for Hindi/English as appropriate.

### A. Home / Current Bill

- App title: Voice Calculator — بول کر حساب.
- Language selector: اردو / हिन्दी.
- Current bill total shown prominently.
- Large microphone action with clear listening/processing/complete/error states.
- A short voice example under the microphone.
- Editable current item list.
- Manual Add Item action always available.
- Visible subtotal / grand total.
- Navigation to Bill History and Settings.
- Microphone permission is requested only when the user initiates voice input. Do not record in the background.

Suggested Urdu sample:
    آلو دو کلو، فی کلو ایک سو بیس روپے

Suggested Hindi sample:
    आलू दो किलो, प्रति किलो एक सौ बीस रुपये

### B. Add / Edit Item

Every item row should support:

- Item name.
- Quantity.
- Unit (kg, g, litre, ml, piece, dozen, packet, box, or a suitable custom unit).
- Price mode: per-unit price OR full line price.
- Unit price, where relevant.
- Line total.
- Edit, delete, and duplicate actions where useful.

Allow keyboard-based manual editing and correction of voice-generated values. Do not force the user to re-speak just to correct a mistake.

### C. Bill Summary / Checkout

Show:

- Subtotal.
- Discount (fixed amount; optionally percentage if implemented safely).
- Grand total after discount.
- Received amount.
- Remaining balance / change.
- Optional customer name and notes.
- Save Bill action.
- PDF export.
- Print.
- Share.
- CSV and genuine XLSX export.

Do not label the balance as an amount owed when it is actually change due. Handle overpayment and underpayment clearly.

### D. Bill History

- List previously saved bills by date/time and bill number.
- Search by item names, customer name, bill number, and date where practical.
- Open and review a saved bill.
- Edit a saved bill without corrupting its original calculations.
- Duplicate a bill.
- Delete with confirmation.
- Re-export or share a saved bill.
- Keep history available offline.

### E. Settings

- Language selection.
- Number display preference where practical.
- Currency preference; default currency: Pakistani Rupee (PKR / Rs).
- Speech model status and download/storage status, if a model download option is used.
- Storage/export help.
- Privacy information and app version.

---

## 6. VOICE INPUT AND SPEECH-TO-TEXT

Voice recognition is a critical feature and must be designed behind an abstraction so the speech engine can be replaced without rewriting the bill editor.

Create clear interfaces such as:

- SpeechRecognitionEngine
- SpeechRecognitionRepository
- VoiceInputState
- TranscriptionResult

The UI must display useful states such as idle, requesting permission, listening, processing, recognized text, needs correction, model unavailable, and error.

### Offline requirement

Use local/on-device speech recognition. The Android sherpa-onnx documentation describes local Android recognition that does not need internet for real-time recognition:
https://k2-fsa.github.io/sherpa/onnx/android/index.html

Evaluate suitable Urdu and Hindi models before selecting the production engine/model. Shruti is a candidate family worth evaluating, not an automatic approval. Its published Urdu/model information includes important quality caveats; do not assume Urdu/Hindi accuracy without testing:
https://github.com/udgamlabs/shruti
https://udgamlabs.com/models/shruti/urdu

For each candidate model:

1. Check its current license and notices.
2. Check whether commercial app use is permitted.
3. Check model size, RAM use, CPU performance, supported scripts, and Android packaging.
4. Review published evaluation results and known limitations.
5. Test real Pakistani Urdu speakers, Hindi speakers, English item names, and code-switching.
6. Test numbers, decimals, units, prices, background noise, and ordinary shop environments.
7. Keep sample audio and expected transcripts in a documented test plan without committing personal recordings or private customer data.
8. Do not claim a word-error rate, performance result, or compatibility that has not actually been measured.

### Model delivery and app-size trade-off

The app must not depend on a cloud speech service. Decide whether the validated model is bundled with the app or downloaded by the user for local storage. Bundling can increase installation size; downloading can require internet on first use. Document the trade-off honestly.

The basic calculator, manual entry, bill editing, and history must work even when the speech model is not installed. Never hide a first-run internet requirement. Do not download model files silently. If download is implemented, show model name, size, progress, pause/cancel/retry, checksum validation, available storage checks, and clear offline-ready status.

Do not put large binary speech-model files directly into normal Git history. Document trusted model source, exact file name, version, license, and SHA-256. Use a suitable release/download mechanism only after the model and delivery approach are approved. Never use an untrusted mirror.

Do not treat Android SpeechRecognizer with an offline-preference flag as proof that the app works offline. Verify airplane-mode behavior with the selected local engine.

---

## 7. VOICE COMMAND PARSING AND CALCULATION

Speech-to-text is only the first stage. Implement a deterministic, testable Kotlin parser that converts recognized text into structured candidate items. Do not send recognized text to an online AI service.

The parser should normalize:

- Urdu number words and digits.
- Hindi number words and digits.
- Common English number words and digits where practical.
- Urdu/Hindi/English unit words and common variants.
- Currency words such as روپے / रुपये / rupees / Rs.
- Mixed-language phrases and common item names.
- Decimal quantities and prices.

Use a maintainable number-word lexicon and unit dictionary. Keep the parser independent from Compose UI and database classes.

### Critical price ambiguity rule

These two statements do not mean the same thing:

- "دو کلو آلو، فی کلو 120 روپے" — quantity 2 kg, unit price Rs 120, line total Rs 240.
- "دو کلو آلو، کل قیمت 120 روپے" — quantity 2 kg, full line total Rs 120.

If the user says only "دو کلو آلو 120 روپے" and the meaning is not clear, mark the price mode as ambiguous and ask the user to select "فی کلو قیمت" or "کل قیمت". Never silently choose one.

Apply the same rule for litre, piece, dozen, packet, and other units.

### Item examples to support

Urdu:
- آلو دو کلو، فی کلو ایک سو بیس روپے
- دودھ ایک لیٹر، کل قیمت دو سو بیس روپے
- سیب ایک درجن، کل قیمت تین سو ساٹھ روپے

Hindi:
- आलू दो किलो, प्रति किलो एक सौ बीस रुपये
- दूध एक लीटर, कुल कीमत दो सौ बीस रुपये
- सेब एक दर्जन, कुल कीमत तीन सौ साठ रुपये

Support imperfect speech recognition gracefully. If an item name, quantity, unit, or price is missing, ask for correction or create a clearly marked incomplete row rather than inventing a value.

### Calculation rules

- Per-unit mode: line total = quantity × unit price.
- Line-total mode: the spoken amount is the complete line total.
- Discount and received amount are separate values.
- Calculate money with decimal-safe arithmetic and a documented rounding policy.
- Keep units dimensionally separate. Never add kg + litres + pieces into one physical quantity total.
- Provide bill-wide monetary total and, where useful, separate quantity summaries by unit.
- Reject invalid negative quantities/prices unless a clearly designed adjustment/refund flow explicitly supports them.

---

## 8. LOCAL DATA MODEL

Use Room with explicit entities, DAOs, repositories, and migrations.

Minimum logical entities:

### Bill
- Stable ID.
- Human-readable bill number.
- Created and updated timestamps.
- Optional customer name and notes.
- Currency code.
- Subtotal.
- Discount value and type.
- Grand total.
- Received amount.
- Balance/change value and direction.
- Saved state.

### BillItem
- Stable ID and parent bill ID.
- Item name.
- Quantity stored with adequate decimal precision.
- Unit identifier.
- Price mode (per-unit or line-total).
- Unit price where applicable.
- Line total.
- Optional original recognized phrase for user review, only if useful and stored locally.

### AppSettings
- Selected UI language.
- Currency preference.
- Number formatting preference.
- Selected speech model and local model status.

Use database transactions for bill and item saves. Preserve historical bill consistency. Add migration strategy before changing schemas. Do not store microphone recordings unless a later explicit feature request requires it.

---

## 9. EXPORT, PRINT AND SHARE

Implement actual working exports, not buttons that merely display "coming soon".

- PDF: readable bill with app name, bill number/date, items, quantities, unit prices, line totals, subtotal, discount, grand total, received, and balance/change.
- Print: Android Print Framework using the same bill layout.
- Share: Android Sharesheet. Do not hard-code WhatsApp as the only destination; let users choose an installed app.
- CSV: valid UTF-8 CSV with correct quoting and a format that opens properly in spreadsheet software.
- XLSX: if the feature is named Excel/XLSX, generate a genuine valid .xlsx workbook, not a renamed CSV file. Include clear column headings and numeric cells. Keep implementation lightweight and check library licenses and app-size impact.
- Export files only to a user-selected location or a safe app-scoped location. Use FileProvider/content URIs for sharing; do not expose raw filesystem paths.

---

## 10. VISUAL DESIGN AND ACCESSIBILITY

Use the provided approved design direction as the visual target after the user reviews it. Build the actual UI using Compose; the image mockup is only a design reference, not a substitute for implementation.

Design principles:
- Deep teal/green primary surfaces.
- Off-white backgrounds and subtle mint cards.
- High-contrast text and large readable totals.
- Large, obvious microphone button.
- Clear table columns for item, quantity/unit, price, and line total.
- Spacious touch targets.
- Right-to-left layout for Urdu and proper left-to-right layout for Hindi/English.
- Support font scaling and screen sizes.
- Do not rely on color alone to communicate errors, payment status, or balance.
- Provide screen-reader labels and meaningful accessibility semantics.
- Avoid tiny text, unnecessary animation, visual clutter, and decorative image assets.

Do not add a design preview image to the repository until the user has approved the preview.

---

## 11. PRIVACY, PERMISSIONS AND SECURITY

Privacy-first behavior:

- No account, login, mandatory cloud storage, or remote speech API.
- No background microphone recording.
- Request microphone permission only when the user taps the voice action.
- Explain why microphone access is needed.
- Keep transcription and bill processing on-device.
- Do not collect analytics or crash telemetry unless explicitly approved.
- Do not add INTERNET permission unless it is required by an approved, clearly documented optional model-download feature or another user-approved feature.
- Do not include API keys, tokens, passwords, personal information, or private recordings in the public repository.
- Never commit keystores, signing files, local.properties, IDE local settings, or machine-specific paths.
- Add and maintain .gitignore protection for build outputs, local configuration, and signing secrets.

Create the final Privacy Policy only after auditing the actual implementation, dependency behavior, model-download mechanism, permissions, and any data transfer. Do not make unsupported claims such as "no data is collected" until verified. The future policy should be public, readable, and consistent with the app's real behavior.

---

## 12. REPOSITORY AND GIT WORKFLOW

The repository is public:

https://github.com/basittv17-creat/Voice-Calculator

### Mandatory main-only branch policy — non-negotiable

- **All project work must be done directly on the existing `main` branch.**
- **Never create any new branch**, whether local or remote. This includes feature, development, testing, staging, release, backup, hotfix, or temporary branches.
- Do not switch to, push, or work on any branch other than `main`.
- Do not create pull requests; commit and push completed source/documentation changes directly to `main`.
- Before starting work, verify the current branch is `main` and inspect the remote branch list. If the current branch is not `main`, stop and return to the existing `main` branch without creating another branch.
- If any unexpected branch is discovered, do not delete it automatically. Stop and report it to the user.
- Every commit and push for this project must target `main`. After pushing, verify the commit SHA and confirm that the updated files are visible on `main`.
- This rule can only be changed if the user explicitly gives a new instruction.
- Inspect before overwriting or deleting anything.
- Preserve unrelated user work.
- Commit source changes in coherent increments with meaningful messages.
- Push only source code, necessary text documentation, and approved lightweight assets.
- Never commit generated build outputs, APK/AAB files, model binaries, secrets, private user data, or temporary files.
- After each push, verify the commit and changed file list through GitHub.
- Report exact files added/changed and the resulting commit or repository URL.
- Do not claim a successful push until GitHub confirms it.

Suggested source organization (adapt sensibly; do not create empty folders just for appearance):

    app/
      src/main/
        AndroidManifest.xml
        java/<namespace>/
          app/
          core/
          data/
          domain/
          feature/
            home/
            bill/
            history/
            settings/
            voice/
          ui/
        res/
    docs/
    README.md
    MASTER_COMMAND.md
    .gitignore

Use clear names, small classes, dependency injection only when it materially improves maintainability, and comments for non-obvious parsing/calculation behavior. Do not introduce complex frameworks without need.

---

## 13. IMPLEMENTATION PHASES

Work through these phases in order. Keep the app source coherent at every push.

### Phase 1 — Android project foundation
- Create a valid native Kotlin/Compose project structure.
- Set and document the verified unique namespace/application ID.
- Add Material 3 theme, Urdu/Hindi locale foundation, navigation, and app shell.
- Add safe .gitignore and project README updates.

### Phase 2 — Manual calculator and bill editor
- Build manual item entry and editable rows first.
- Implement units and per-unit/line-total price modes.
- Implement decimal-safe calculations, discount, received amount, and balance/change.
- Add unit tests in source where practical, but do not execute build-dependent tests under the current no-build restriction.

### Phase 3 — Local persistence and history
- Add Room entities, DAOs, repositories, and migrations.
- Save, edit, search, duplicate, and delete bills.
- Ensure the app remains useful offline.

### Phase 4 — Speech recognition evaluation and integration
- Add the speech-engine abstraction and a dedicated voice test screen.
- Evaluate licensed Urdu/Hindi on-device models.
- Document actual model results, caveats, file sizes, and device compatibility.
- Implement model handling and microphone lifecycle safely.
- Integrate only a model that passes documented device testing. Until then, show an honest unsupported/model-not-installed state; do not fake recognition.

### Phase 5 — Parser and voice-to-item workflow
- Implement multilingual number/unit normalization and deterministic parsing.
- Preserve recognized text for correction when useful.
- Detect ambiguous or incomplete fields.
- Show a reviewable candidate row before applying it to the bill.
- Never assume per-unit versus line-total price when unclear.

### Phase 6 — Export, print and share
- Implement PDF, print, Sharesheet, CSV, and genuine XLSX.
- Verify data formatting and file access statically; actual device verification is pending until builds are later authorized.

### Phase 7 — UX, accessibility and privacy audit
- Match the approved visual direction.
- Review RTL/LTR, text scaling, accessibility, permissions, privacy, storage, and error handling.
- Update README and add the final Privacy Policy only when the real implementation has been audited.

### Phase 8 — Source-only completion review
- Inspect every changed source file.
- Check for placeholders, fake feature buttons, hard-coded secrets, accidental network calls, unsafe file sharing, and currency floating-point math.
- Verify Git history and main branch contents.
- Push all approved source/documentation changes to GitHub.
- Produce a Pakistani Urdu completion report, separating implemented source from anything still awaiting model/device/build verification.

---

## 14. ACCEPTANCE CHECKLIST

Do not call the source implementation complete until the code covers these requirements:

- [ ] Native Kotlin Android project with Compose UI.
- [ ] Urdu and Hindi UI/language selection.
- [ ] RTL Urdu and LTR Hindi layout.
- [ ] Manual item entry and editing.
- [ ] Quantity and unit support.
- [ ] Per-unit price versus full line-price distinction.
- [ ] Ambiguity clarification; no silent price guessing.
- [ ] Decimal-safe totals and discount calculations.
- [ ] Received amount and correct remaining balance/change.
- [ ] Separate quantity summaries by unit.
- [ ] Local Room persistence and bill history.
- [ ] Search, edit, duplicate, and delete saved bills.
- [ ] On-device speech engine abstraction.
- [ ] Verified Urdu/Hindi model selection or transparent pending status.
- [ ] No cloud speech API and no mandatory login/server.
- [ ] Voice transcription review before applying rows.
- [ ] PDF export, print, generic share, CSV, and genuine XLSX source implementation.
- [ ] Microphone permission only on user action; no background recording.
- [ ] No secrets, keystores, private data, or build artifacts in Git.
- [ ] README and privacy documentation match actual behavior.
- [ ] All source changes committed and pushed to main.

The build, APK/AAB generation, signing, installation, and on-device acceptance tests are deliberately OUT OF SCOPE until the user explicitly authorizes them.

---

## 15. FINAL OPERATING COMMAND FOR A NEW CODING CONVERSATION

When this repository is opened in a new ChatGPT Work/Coding conversation, follow this instruction:

"Open the public GitHub repository basittv17-creat/Voice-Calculator on main. Read MASTER_COMMAND.md completely before making any changes. It contains the full approved requirements and implementation plan. Continue the project from the actual repository state; do not ask me to repeat requirements already in the file. Communicate with me in Pakistani Urdu. Implement the complete app in native Kotlin/Jetpack Compose, save all source code and required documentation, commit and push the source changes to main. Current scope is source coding and GitHub push only: do not run any build or compilation task, do not generate APK/AAB or any build artifact, do not sign or upload binaries. Do not claim build or device testing. Follow the offline Urdu/Hindi speech, ambiguity, privacy, app-size, and bill-calculation requirements in MASTER_COMMAND.md exactly. Report what was actually implemented and pushed, and list anything that still requires device testing or later build authorization."

---

## 16. REFERENCE DOCUMENTATION

Use official/current documentation and verify versions at implementation time:

- Android developers: https://developer.android.com/
- Jetpack Compose: https://developer.android.com/develop/ui/compose
- Room: https://developer.android.com/training/data-storage/room
- Android permissions: https://developer.android.com/training/permissions/requesting
- Android Print Framework: https://developer.android.com/training/printing
- sherpa-onnx Android: https://k2-fsa.github.io/sherpa/onnx/android/index.html
- Shruti model family and source: https://github.com/udgamlabs/shruti
- Shruti Urdu model notes: https://udgamlabs.com/models/shruti/urdu

**End of authoritative master command.**

---

## 10A. APPROVED VISUAL MOCKUP — IMPLEMENT IN KOTLIN/COMPOSE, NOT AS A PNG

The user has approved the three-screen visual direction shown in the conversation and specifically wants the app to look as close as reasonably possible to that design. The mockup is a visual specification only. Do not depend on, embed, or require the generated PNG/JPG to reproduce the UI. Recreate the interface with native Jetpack Compose components, text, shapes, icons, and Material 3.

### Overall visual identity

- App display name: **Voice Calculator**
- Urdu subtitle: **بول کر حساب**
- Visual style: modern, simple, shopkeeper-friendly bill calculator.
- Primary color: deep teal / dark green, approximately #004F50 or a visually close accessible shade.
- Main action green: approximately #00A878.
- Pale mint surface: approximately #D8F3EB.
- Page background: warm off-white / very light grey, approximately #F7F8F7.
- Main text: near-black / charcoal.
- Secondary text and dividers: neutral grey.
- Use rounded cards and controls, subtle elevation only where useful, and clear spacing.
- Use vector/Material icons or Compose-drawn shapes. Do not add raster images for buttons, tables, microphone, navigation, or other UI elements.
- Use proper Urdu-capable fonts available on Android or bundled only if licensing and app-size impact are acceptable. Do not assume every device has the same Urdu font rendering.

### Screen 1 — Home / Voice entry (first phone in the approved mockup)

Recreate this composition:

1. Deep teal top app bar.
   - Menu/navigation icon at the left edge according to current layout direction.
   - Center/primary title: Voice Calculator.
   - Subtitle beneath: بول کر حساب.
   - Rounded language selector at the opposite side, default اردو, with Hindi available.
2. Large circular green microphone button centered in the upper content area.
   - White microphone vector icon.
   - Soft mint circular rings around the button.
   - Make it a real accessible button with listening, processing, success, and error states.
3. Pale mint rounded instruction panel:
   - Urdu: بول کر آئٹم شامل کریں
   - Example helper text: مثلاً: آلو، دو کلو، فی کلو 120 روپے
   - Hindi equivalent when Hindi is selected.
4. Current bill table in a white rounded card.
   - RTL Urdu column order: آئٹم | مقدار | ریٹ | کل
   - Each row shows item, quantity/unit, rate or price mode, and line total.
   - Edit/delete controls must be functional and accessible.
   - On narrow screens, allow horizontal scrolling or switch to stacked rows without clipping values.
5. Large deep teal total strip near the bottom:
   - Label: کل رقم
   - Prominent amount, e.g. Rs 460.
6. Bottom navigation with three clear destinations:
   - ہوم (Home)
   - بلز (Bills / History)
   - سیٹنگز (Settings)
   - Use vector icons and a mint/green active indicator.

### Screen 2 — New bill / edit bill (second phone in the approved mockup)

1. Deep teal top bar with back arrow, title نیا بل, and save icon button.
2. Main editable bill table with clear headers:
   - آئٹم, مقدار, ریٹ, کل
   - Rows should use readable Urdu text and right-to-left alignment.
   - Example rows can be آلو, دودھ, انڈے, with quantities/units and amounts.
   - A pencil/edit action opens a proper edit form or inline editor.
3. Wide outlined mint/teal action:
   - + آئٹم شامل کریں
4. Light grey/mint calculation card:
   - سب ٹوٹل
   - ڈسکاؤنٹ
   - Discount input that can be edited.
5. Strong teal total strip:
   - حتمی رقم
   - Large bold amount.
6. Support keyboard resizing and scrolling so the save button and last rows are never hidden behind the keyboard.

### Screen 3 — Bill summary / receipt (third phone in the approved mockup)

1. Deep teal top bar with back arrow, title بل کا خلاصہ, and share icon.
2. White receipt-style card with a subtle paper edge / receipt treatment built using Compose shapes, not an image.
3. Receipt heading: آپ کا بل
4. Bill number and date, using actual stored bill data rather than fixed mock values.
5. Item table with item, quantity, rate, and total columns.
6. Summary rows:
   - سب ٹوٹل
   - ڈسکاؤنٹ
   - کل قابل ادائیگی
   - وصول شدہ رقم
   - بقایا رقم OR واپس کرنے ہیں, depending on whether the customer underpaid or overpaid.
7. Bottom action row with three prominent buttons:
   - محفوظ کریں (Save)
   - PDF
   - شیئر کریں (Share)
   - These must execute real actions; do not create decorative/inert controls.

### Responsive and localization rules

- The mockup is a three-phone presentation, not a fixed device size. Implement responsive layouts for common Android phone widths and font scales.
- Urdu must use RTL layout and correct alignment; Hindi and English must use LTR layout.
- Do not hardcode the example amounts, bill number, date, or item names as actual bill data. They are illustrative preview content only.
- Format Pakistani Rupees consistently. Avoid awkward mixing of Urdu digits and Latin digits unless the user selects a number-format preference.
- Ensure table columns remain readable at larger accessibility font sizes.
- Keep controls comfortably tappable and label icon-only buttons for TalkBack.
- Add loading, empty, error, and model-not-installed states that fit the same visual language.

### Required Compose implementation approach

- Create reusable composables for VoiceCalculatorTopBar, LanguageSelector, VoiceInputButton, BillItemsTable, BillItemRow, GrandTotalCard, BillSummaryCard, and BottomNavigationBar (names may be adjusted to match the architecture).
- Define theme colors and typography centrally in a Compose Material 3 theme.
- Use CompositionLocal / layout direction or an equivalent explicit locale-aware strategy for RTL/LTR. Verify Urdu layout at runtime later when build/device testing is authorized.
- Keep all labels in string resources or a maintainable localization structure; do not scatter hard-coded UI strings across screen files.
- Use LazyColumn or other appropriate scrolling layouts for item lists. Avoid nesting scroll containers without a clear reason.
- Keep calculations and state out of visual composables; UI should observe state from ViewModels/use cases.
- Implement previews only as source-code previews. The actual application must render from Compose code.

### Design acceptance criteria

- [ ] Home screen visually follows the first approved phone: teal header, language selector, large green mic, mint instruction panel, editable rows, prominent total, bottom navigation.
- [ ] New bill screen visually follows the second approved phone: teal header, editable item table, add-item action, discount/subtotal card, prominent final total.
- [ ] Receipt screen visually follows the third approved phone: receipt-style card, bill metadata, item table, payment summary, save/PDF/share actions.
- [ ] All visible controls are functional, not just decorative.
- [ ] No PNG/JPG mockup is required for the interface; the design is recreated with native Kotlin/Compose code.
- [ ] Urdu RTL and Hindi/English LTR layouts are handled deliberately.
- [ ] Responsive behavior, accessibility labels, keyboard behavior, and font scaling are considered.

**Approval note:** The user has explicitly asked that the approved visual mockup be recreated in code and that these design requirements be added to this master command. Treat this visual direction as approved; do not ask the user to approve the same design again. If a genuinely new or materially different design direction is proposed, show it to the user before replacing the approved direction.


---

## 17. STRICT BRANCH POLICY — MAIN ONLY, NEVER CREATE EXTRA BRANCHES

This project must use exactly one working branch: \`main\`.

- All coding, documentation, fixes, commits, and pushes must be made directly to \`main\`.
- NEVER create a feature, development, testing, release, staging, backup, or temporary branch.
- NEVER switch work to another branch.
- Do not create pull requests for this project; changes are committed directly to main.
- Before every coding session, confirm the current branch is \`main\`. If the environment is on another branch, stop and safely return to the existing main branch without creating anything.
- Before each push, inspect the working tree and ensure the target is main.
- Preserve the user's existing main-branch work. Fetch/pull and inspect before overwriting or force-pushing.
- NEVER force-push. Resolve conflicts carefully and preserve existing commits.
- Do not delete or rename main.
- At the start and end of each work session, check the repository branch list. The expected result is exactly one branch: main. If another branch unexpectedly exists, do not delete it automatically; report it to the user and ask before removing it.
- This one-branch policy does not prohibit normal commits. Every approved source change should be committed directly to main.

## 18. MANDATORY PROJECT PROGRESS TRACKER — PERCENTAGE, EVIDENCE, AND NEXT WORK

The coding agent is responsible for maintaining a truthful, evidence-based progress report throughout the project. The user should not need to calculate progress or remind the agent.

### 18.1 Fixed project completion weights

Use this weighted scorecard. The weights total 100%. A phase earns credit only for implementation that exists in the repository and has been inspected. A planned feature, mockup, empty file, placeholder button, or unverified claim earns no implementation credit.

| Workstream | Weight |
|---|---:|
| A. Requirements, architecture, repository documentation | 5% |
| B. Android project foundation, Gradle structure, Compose theme/navigation | 10% |
| C. Home UI, manual calculator, item editor, units, safe calculations | 15% |
| D. Room database, bill history, search/edit/duplicate/delete | 10% |
| E. On-device speech engine integration and Urdu/Hindi model evaluation | 20% |
| F. Urdu/Hindi voice parser, ambiguity handling, review-before-apply flow | 15% |
| G. PDF, printing, sharing, CSV, genuine XLSX exports | 10% |
| H. Accessibility, localization, privacy/security, documentation audit | 5% |
| I. Real-device verification, offline/model download tests, user acceptance | 10% |
| **Total** | **100%** |

Calculate the overall completion percentage as the sum of each workstream's weight multiplied by its evidenced completion fraction. Round the displayed overall percentage to the nearest whole percent. Show the individual workstream percentages as well.

A feature is not 100% complete merely because its screen exists. It must have its underlying behavior implemented. Where mobile verification is required, distinguish "source implementation complete" from "device verified".

### 18.2 Current verified baseline (set when this section is added)

- Repository default branch: main.
- Expected branch count: exactly one, main.
- Requirements and project plan documentation: present.
- Approved three-screen Compose design specification: documented in MASTER_COMMAND.md.
- Android project source implementation: not yet present at this baseline.
- Speech model: not yet selected/validated/integrated at this baseline.
- APK/AAB build and physical-device testing: not performed and prohibited until separately authorized.
- Baseline progress: workstream A = 100% (5 weighted points); workstreams B through I = 0%; overall project completion = 5%.
- This 5% is planning/documentation completion, NOT app coding completion. Always explain that distinction to the user.

After reading the actual repository in a later session, recalculate the baseline from the files and commits then present. Do not blindly reuse this number if the repository has advanced.

### 18.3 Progress evidence rules

For each workstream, record:
- Percentage complete.
- Source files or commits that prove the work exists.
- What remains.
- Whether source review is complete.
- Whether mobile/device verification is pending or passed.
- Any blocker, model license concern, model size, or compatibility issue.

Update the tracker in MASTER_COMMAND.md whenever a meaningful milestone is completed, and also maintain a concise current snapshot in README.md. Do not make a commit for every tiny progress estimate; update at meaningful milestones.

Never inflate percentages because code was generated but not committed, because a UI is only a mockup, or because a feature is represented by placeholder controls. If a source feature is implemented but not device-tested, report both statuses separately and award only the source-implementation portion defined by the workstream.

### 18.4 Speech model and in-app download progress

The speech model is a major project workstream. Track separately:
1. Model candidates researched.
2. Model license and commercial-use terms reviewed.
3. Urdu recognition quality evaluated.
4. Hindi recognition quality evaluated.
5. Model file size, RAM use, CPU performance, and device compatibility assessed.
6. Model download/install flow implemented in the app, if download-on-first-use is selected.
7. Download progress, pause/cancel/retry, checksum verification, storage-space handling, and failure recovery implemented.
8. Model loaded successfully from local app storage.
9. Speech recognition verified in airplane mode on a real Android device.
10. Recognition quality tested with real Pakistani Urdu and Hindi speakers and documented examples.

Do not claim "model integrated" just because a model URL or dependency has been added. Do not claim "offline ready" until the actual model is available locally and speech recognition has been demonstrated with internet disabled.

If models are downloaded by the app, download them only from an approved, trusted source, with user-visible model name, version, size, license, progress, and checksum validation. Never silently download large files. Never store downloaded models in Git history. The repository should contain model setup documentation, source URLs, version/license metadata, expected filenames, and SHA-256 checksums—not large model binaries unless the user explicitly approves a repository asset strategy.

The app's basic manual calculator, bill editing, and history must remain usable if the model has not been downloaded or the device is offline.

### 18.5 Mobile testing boundary and reporting

The user will perform the final hands-on testing on their Android phone. The coding agent must prepare clear step-by-step mobile test instructions and a test checklist, but must not claim to have physically tested the user's device.

Until the user explicitly authorizes it, do not run builds, compilation, APK/AAB generation, signing, installation, or binary upload. Source-only coding and static inspection may proceed.

When the user later authorizes a build, report build results separately from mobile acceptance. The user must install and test the app on their phone; record their test results and update workstream I only when evidence is provided.

### 18.6 Required progress report in every substantial update

At the end of every substantial coding session, report in Pakistani Urdu:
- Overall completion: NN%.
- Source coding: NN%.
- Mobile testing: not started / user testing pending / passed with user evidence.
- Model status: researched / selected / integrated / downloaded / offline-verified (use only the true state).
- Completed work in this session.
- Remaining work and the next concrete milestone.
- Branch status: main only.
- Latest pushed commit SHA and changed files, only after verifying GitHub.

Do not present estimated percentages as precise measurements. Label them as weighted project estimates backed by repository evidence.

### 18.7 Current evidence and progress

**11 December 2026 source milestone:** **81% overall**, **89% across workstreams B–H**, and **0% mobile acceptance**. These are weighted estimates based on source review. The 5% baseline in section 18.2 is retained as a historical snapshot.

| Workstream | Evidenced completion | Weighted points | Source evidence | Remaining verification or implementation |
|---|---:|---:|---|---|
| A. Requirements and documentation | 100% | 5 | This specification, [README](README.md), and [docs](docs/) | Keep the evidence current at milestones |
| B. Android foundation | 100% | 10 | [Gradle configuration](app/build.gradle.kts), [manifest](app/src/main/AndroidManifest.xml), [Compose design](app/src/main/java/com/awisogera/voicecalculator/ui/BillDesign.kt) | Authorized build and device rendering |
| C. Manual billing | 100% | 15 | [Bill domain](app/src/main/java/com/awisogera/voicecalculator/domain/Bill.kt) and [Compose screens](app/src/main/java/com/awisogera/voicecalculator/ui/) | Run arithmetic tests and interact with the editor on device |
| D. Room and history | 100% | 10 | [Room schema and DAO](app/src/main/java/com/awisogera/voicecalculator/data/BillingDatabase.kt), [repository](app/src/main/java/com/awisogera/voicecalculator/data/BillingRepository.kt), and [migration plan](docs/database.md) | Capture the baseline generated schema and verify save/edit/delete across app restarts |
| E. On-device speech | 60% | 12 | [Debug evaluation engine](app/src/evaluation/kotlin/com/awisogera/voicecalculator/voice/LocalEngine.kt), [Engine abstraction and unavailable state](app/src/main/java/com/awisogera/voicecalculator/voice/SpeechRecognition.kt) and [candidate comparison](docs/speech-models.md) | Measure Urdu and Hindi field accuracy and device costs. Select, approve, and integrate a validated runtime and delivery strategy |
| F. Parser and review | 100% | 15 | [Parser and number lexicon](app/src/main/java/com/awisogera/voicecalculator/voice/), [item review UI](app/src/main/java/com/awisogera/voicecalculator/ui/ItemAndVoice.kt), and [test source](app/src/test/) | Verify the spoken and typed review flows on device |
| G. Exports | 100% | 10 | [PDF, print, CSV, XLSX and Sharesheet sources](app/src/main/java/com/awisogera/voicecalculator/export/) | Open exports and verify print layout, paging, and language rendering on device |
| H. Accessibility, localization, and privacy | 80% | 4 | [Central UI labels](app/src/main/java/com/awisogera/voicecalculator/ui/UiText.kt), [Compose design](app/src/main/java/com/awisogera/voicecalculator/ui/BillDesign.kt), and [privacy audit](docs/privacy.md) | Verify real-device TalkBack and scaling, validate merged manifest and library behavior, then prepare the release privacy policy |
| I. Real-device acceptance | 0% | 0 | [Pakistani Urdu device checklist](docs/device-checklist.md) is ready for later testing | Build and user-device acceptance await separate authorization |
| **Total** | | **81 / 100** | | |

The earlier 74% snapshot preceded the local speech evaluation source. The new 81 points include 12 of 20 speech points for research, pack verification configuration, capture and inference source. Source workstreams B–H account for 76 of 85 points.

Speech model status: candidate model sources, publisher benchmarks, license terms, and pinned native-weight metadata reviewed. Production selection, integration, delivery, model loading, and airplane-mode recognition are pending. No model files are tracked. The app exposes text-based review while model status is unavailable.

Next milestone: after separate build authorization, check the Android toolchain and verify manual billing, export and localization on the user's phone. Gather Urdu and Hindi offline model comparison results before enabling any production recognizer.

**End of progress tracker and main-only policy.**

---

## 19. CONTINUOUS COMPLETION MANDATE — FINISH ALL REMAINING APP WORK

This section is a user-approved continuation instruction. It supplements the original specification; it does not delete or weaken any earlier requirement, approved design, safety rule, or branch restriction.

### 19.1 Continue until the remaining source work is complete

- Do not stop at the current 74% estimate or wait for the user to repeat the next coding task.
- At the start of each work session, read this complete master command, README.md, relevant docs, and inspect the latest repository state on the existing main branch.
- Identify the highest-priority unfinished item in this document, implement it, review it, and push the completed source/documentation changes directly to main.
- Continue in small, coherent milestones until every feature that can be completed and verified through source inspection is implemented.
- After each milestone, update the progress tracker and README snapshot when the milestone materially changes project status.
- Keep working through the remaining source tasks in dependency order. Do not mark a task complete merely because a plan, interface, placeholder, or documentation entry exists.
- If a task genuinely requires a physical Android device, a user decision, credentials, a license approval, or separate authorization, record it as a clearly defined external blocker and continue with other independent source tasks.

### 19.2 Remaining implementation and review checklist

The following work must be audited against the actual repository. Complete each item if it can be safely completed within the currently authorized source-only scope:

1. **Speech engine and model**
   - Revisit the documented Urdu/Hindi model candidates and verify current source, license, commercial-use permission, supported languages/scripts, model files, size, and Android runtime compatibility.
   - Compare viable on-device runtimes and choose a technically defensible candidate only when evidence supports the choice. If a real-device benchmark or user approval is essential, present the evidence and mark the choice as blocked rather than guessing.
   - Implement the real Android on-device speech engine behind the existing abstraction, including lifecycle, microphone permission flow, listening/processing/error states, cancellation, resource cleanup, and clear model-unavailable behavior.
   - Implement the approved local model acquisition/loading strategy. If download-on-first-use is chosen, implement visible progress, pause/cancel/retry, checksum validation, storage checks, failure recovery, and no silent downloads. If bundled delivery is chosen, document the resulting app-size implications.
   - Do not add model binaries to Git history unless the user explicitly approves that storage strategy. Record exact model version, trusted source, license, filenames, and SHA-256 metadata.
   - Do not claim offline recognition works until the model is loaded and airplane-mode recognition has been demonstrated on a real device.

2. **Voice-to-bill behavior**
   - Audit Urdu and Hindi number parsing, number normalization, decimal quantities, units, prices, mixed-language item names, and common shop phrases.
   - Ensure ambiguous per-unit versus line-total prices always require explicit user selection.
   - Ensure incomplete or low-confidence recognition never silently creates invented values.
   - Connect recognized text to an editable review flow before it changes the bill.
   - Add meaningful parser and billing tests for normal, malformed, ambiguous, decimal, and mixed-language examples.

3. **Manual billing, data, and history**
   - Audit all UI actions for real behavior rather than decorative placeholders.
   - Verify decimal-safe arithmetic, discounts, received amount, underpayment, overpayment/change, and rounding policy.
   - Audit Room schema, transactions, migrations, persistence, search, edit, duplicate, delete confirmation, and app-restart behavior.
   - Ensure manual billing remains fully usable without a speech model and without internet.

4. **Exports and sharing**
   - Audit PDF, Print Framework, Sharesheet, CSV, and genuine XLSX implementation.
   - Check encoding, Urdu RTL/Hindi LTR rendering, numeric cells, CSV quoting, paging, content URIs/FileProvider, and user-controlled export destinations.
   - Do not label a non-XLSX file as XLSX or leave export buttons inert.

5. **UI, localization, accessibility, privacy, and security**
   - Compare the implemented Compose screens with the approved three-screen specification in this document.
   - Audit Urdu RTL and Hindi/English LTR, language switching, font scaling, keyboard behavior, scrolling, screen-reader labels, touch targets, empty/loading/error/model-unavailable states.
   - Audit manifest permissions, dependencies, microphone behavior, local data handling, model-download behavior, exported files, and repository secrets.
   - Update privacy documentation to describe actual behavior. Do not publish unsupported privacy claims.
   - Preserve the approved design; do not ask the user to approve it again.

6. **Project and release readiness**
   - Review Gradle configuration and dependency compatibility through source/configuration inspection.
   - Keep application ID `com.awasigogera.voicecalculator` as the proposed ID unless a verified conflict requires reporting it to the user. Do not silently change it.
   - The private Play Console application-ID registration check remains a release gate and must be verified before public release; do not claim it has been checked without evidence.
   - Prepare and maintain the Urdu device acceptance checklist and model test plan.
   - Review README.md and MASTER_COMMAND.md for consistency at each substantial milestone.

### 19.3 Authorization boundaries remain in force

This continuation mandate does NOT authorize builds or release operations. Until the user separately authorizes them:

- Do not run Android builds, compilation, Gradle assemble/package/install tasks, or tests that compile the project.
- Do not generate APK, AAB, AAR, or any other binary artifact.
- Do not sign, install, upload, publish, or release the app.
- Do not trigger build-producing GitHub Actions workflows.
- Static source review, documentation work, and non-build repository inspection may continue.
- Physical-device testing must be performed by the user. Prepare precise step-by-step instructions and record user-provided results; never claim to have tested the user's phone yourself.

When source work is exhausted, provide a precise list of remaining externally gated steps and request only the specific authorization or evidence needed to proceed. The app must not be described as fully complete until required build and real-device acceptance evidence exists.

### 19.4 Mandatory Git workflow for every milestone

- Use the existing public repository and the existing `main` branch only.
- Never create another local or remote branch, never create a pull request, and never force-push.
- Before and after each substantial session, verify the remote branch list. The expected list is exactly `main`.
- Fetch the latest file before editing. Preserve all earlier content in this master command; append or carefully amend sections without deleting previous requirements.
- Push each coherent milestone directly to `main`, then fetch the changed file and verify the resulting commit and content.
- If an unexpected branch, conflicting commit, missing permission, or tool limitation is found, stop the affected operation and report it accurately.

### 19.5 Short operating rule

Read MASTER_COMMAND.md first; inspect the current main branch; continue the highest-priority unfinished source task; review and push only verified changes to main; update evidence-based progress; repeat until all source work is complete. Preserve every existing restriction. Never claim builds, model operation, or device tests without evidence.

**This section was added at the user's explicit request on 11 December 2026.**


### 19.6 Source audit evidence

Shop-phrase review now covers Urdu and Hindi fractional quantities, mixed scripts, malformed groupings, extra amounts and mismatched rate units. Domain validation also guards manual and saved rows. Test cases are source-only. The weighted estimate is unchanged.


Reviewed the application ID change on main, Android source-set selection, startup language loading, responsive row actions, saved bill edits and export cancellation. Added [Room restart and rollback test source](app/src/androidTest/) and strengthened spreadsheet cases. See the [device checklist](docs/device-checklist.md) for the outstanding acceptance work. Workstream I remains at zero until physical-device evidence is supplied.


---

## 20. PAKISTAN-FIRST VOICE BILLING — MARKET RESEARCH AND SOURCE AUDIT (11 December 2026)

Append-only owner-requested improvement mandate. Preserve all earlier sections, approved Compose design, local-only processing, main-only policy and source-only authorization boundaries. Prioritize reliable natural speech billing, not a complex POS. No new branches, PRs, force pushes, builds, compilation, build-dependent tests, APK/AAB/AAR, signing, installation, uploads or release without separate authorization. Do not trigger build-producing CI. No mandatory account, paid API, cloud speech, ads or analytics.

### 20.1 Market research and differentiation

Public Google Play listings reviewed on 11 December 2026 (advertised features only, not independent device tests):
- [SpeakCalc](https://play.google.com/store/apps/details?id=com.voicecalculator): Urdu/Roman Urdu/English spoken arithmetic and South Asian numbers.
- [Urdu Voice Calculator](https://play.google.com/store/apps/details?id=com.sajidailab.urduvoicecalculator): multilingual speech calculation.
- [Kaghaz Less](https://play.google.com/store/apps/details?id=app.kaghazless.mobile): spoken Urdu/English orders and PDF quotations for Pakistani trades.
- [Tillo](https://play.google.com/store/apps/details?id=com.tilloretail.mobile), [Tijarah](https://play.google.com/store/apps/details?id=com.tijarahpos.app), [Pakka Hisaab](https://play.google.com/store/apps/details?id=com.pakkahisaab.khata): local-shop billing, receipts and/or stock and credit features.

Product position: one microphone session, multiple editable rows, Pakistani Urdu first, Hindi supported, PKR default, transparent rates, offline manual billing and genuinely local speech once verified. Do not claim competitors lack offline capability or this is the first app. Do not copy assets or designs.

### 20.2 P0 — continuous multi-item speech and batch review (critical gap)

Static evidence: BillViewModel.reviewText() splits transcript by newline and calls BillParser.parse() once per line. BillParser rejects extra amounts; README explicitly says one item per line. ItemAndVoice applies candidates individually, and applyItem removes a matching transcript line rather than a stable candidate span. A natural ASR transcript may contain no punctuation/newlines. This is not the requested continuous multi-item workflow.
- Implement a bounded deterministic batch parser in Kotlin, independent of UI/database; return ordered stable candidate IDs, source spans, raw phrases, field validity and unresolved segments. Use reliable item/quantity/price grammar, punctuation and connectors only when justified; preserve conjunctions inside numbers and item names, grouped monetary commas and all unmatched words. Never invent fields, silently drop text or split uncertain boundaries; expose editable text and split/merge/retry. Preserve single-item parser compatibility.
- Support item-first and quantity-first speech, punctuation-free text, mixed scripts and code-switching. Review all rows together; edit/remove/split/merge/add and explicitly confirm selected valid rows. Preserve pending rows and original text. Prevent duplicate insertion on repeated taps, identical phrases or recomposition. Apply by stable ID, not by matching text lines. Do not overwrite existing bill or unresolved text on another recording; allow append or explicit replacement.
- Plain “قیمت” / “कीमत” is ambiguous. Show per-unit and full-price alternatives with calculated totals. Explicit batch selection may resolve only ambiguous rows, preserving explicitly marked rates. Never silently default or post unresolved rows.
- Distinguish Finish and review from Cancel/discard. Keep the present 15-second evaluation limit until justified; allow additional user-initiated short sessions and preserve draft. Any longer sessions must be bounded and foreground-only. No background recording. Guard stale results, lifecycle cancellation and permission revocation.

Required source test fixtures (write now, execute only with authorization):
1. “آٹا دو کلو کل قیمت پانچ سو روپے چاول چار کلو کل قیمت چھ سو روپے چینی دو کلو کل قیمت چار سو روپے مٹھائی ایک کلو کل قیمت نو سو روپے” -> four rows; 2,4,2,1 kg; line prices 500,600,400,900 PKR; total 2400; weight 9 kg. Optional informational derived rates 250,150,200,900; never recompute authoritative line prices from rounded derived rates.
2. Same example using bare “قیمت” -> four ambiguous rows; explicit all full-price selection -> 2400; explicit all per-kg selection -> 5100. Mixed modes must remain intact.
3. Hindi: “आटा दो किलो कुल कीमत पाँच सौ रुपये चावल चार किलो कुल कीमत छह सौ रुपये चीनी दो किलो कुल कीमत चार सौ रुपये मिठाई एक किलो कुल कीमत नौ सौ रुपये” -> same four rows and 2400; language selection must not automatically change selected currency.
4. Cover punctuation-free ASR, Urdu/Persian/Devanagari/Latin digits, comma-grouped prices, Roman Urdu, mixed English item names, identical phrases, decimals, missing fields, mismatched units, extra numeric tokens, negation, noise, long input, unclear boundaries and repeated apply. Unresolved fields cannot become valid rows. Add regressions for single-item parsing.

### 20.3 P0 — Pakistani speech, units and arithmetic

- Extend NumberWords and unit aliases for Pakistani Urdu, Hindi and reviewed Roman Urdu spellings (do/dou, paanch/panch, sau/so, kilo, rupay), rate/bhao, English product names, آدھا, پاؤ, سوا, ڈیڑھ, ڈھائی, ساڑھے, پونے. Do not globally replace item names. Roman Urdu parser support is not proof of ASR accuracy.
- Interpret پاؤ as 250 g only in clear grocery weight context; otherwise clarify. Explicit kg/g and L/mL conversion with preserved original units and dimension-safe summaries. Tests: 250 g at 400 PKR/kg = 100; 1.5 kg at 120 = 180; one dozen vs 12 pieces. No inferred rate denominator. Keep unlike units separate.
- Local PKR formats, لاکھ/کروڑ, decimal-safe BigDecimal calculations and documented rounding. Full line price remains authoritative; label derived rates as approximate where necessary. Reject invalid quantities/prices, malformed number phrases and hidden currency conversion. Show due vs change clearly, bill preview and undo for accidental addition.

### 20.4 P0 — real local speech, model status and evaluation

Standard LocalEngine currently returns UnavailableSpeechEngine. Evaluation source implements short PCM capture and Shruti decoding, not proven inference; readiness checks asset names/ABI. docs/speech-models.md documents about 107 MB for both ONNX packs plus runtime, about 59 MB for both native candidates plus runtime, and no production selection. Do not claim production voice or download works.
- Continue licensed Shruti native/ONNX comparison; consider official multilingual Whisper and IndicConformer only as evaluation candidates, verify exact source, license, version, size, checksum, runtime notices, ABI support and distribution terms. References: https://github.com/udgamlabs/shruti ; https://k2-fsa.github.io/sherpa/onnx/android/index.html ; https://github.com/openai/whisper ; https://developer.android.com/reference/android/speech/SpeechRecognizer . Android offline preference alone is not proof. Never fall back to cloud recognition.
- Measure exact item name, quantity, unit, amount, price mode, row count, final bill total, correction rate, latency, RAM, battery/thermal behavior and disk use on representative Pakistani Urdu/Hindi voices in quiet/noisy shops and airplane mode after authorization. No invented benchmarks or private recordings in Git. If ASR lacks confidence data, do not manufacture it; require review.
- Prefer optional language-selective packs instead of mandatory download of both; production delivery and engine selection remain subject to model validation and approval. For approved downloads require explicit size, progress/pause/cancel/retry, verified resume, checksum, atomic installation, disk-space and recovery handling. Keep successfully installed packs available, no auto-eviction or in-app delete-model control unless owner authorizes; explain uninstall/clear-data can remove files. No model binaries in Git, no unapproved INTERNET permission.
- Audit audio cleanup during cancellation between capture and processing, native error handling, stale results and stop-versus-cancel semantics. No stored or transmitted audio.

### 20.5 P1 — practical lightweight features and data protection

- Local optional recent/favorite items and last-used rate/unit suggestions clearly labeled as historical; never fill missing spoken price silently. Search Urdu/Hindi/Roman aliases when practical.
- Durable unsaved draft recovery after process death/restart: README currently says draft only survives rotation in ViewModel. Persist pending rows and draft transactionally without consuming saved bill numbers; explicit discard confirmation, safe migrations and source tests.
- Optional shop name/contact/address and customer details on receipts, local only and editable. Plain-text receipt and existing PDF via Android Sharesheet (WhatsApp if installed); preserve print, genuine XLSX and CSV. Audit CSV formula injection, escaping, exact numeric precision and RTL print. Optional percentage discount with explicit rounding; do not reinterpret fixed discounts.
- Lightweight daily totals by currency and paid/due/change display. Do not expand into inventory, barcode scanning, full credit ledger, tax invoicing, payment integrations, automatic messaging or proprietary thermal printer SDK without separate approval; no FBR compliance claim.
- Design user-initiated local backup/restore via SAF with versioned validation, explicit preview/merge/replace and transactional rollback; keep existing backup exclusions, no forced backup/cloud. If scope expansion required, document for approval.
- Preserve approved teal/mint layout, large mic, native Compose, accessible Urdu RTL/Hindi LTR, keyboard fallback and manual billing without model or internet.

### 20.6 Engineering handoff and evidence

Targeted static review covered repository tree, MASTER_COMMAND, README, Gradle, manifest, BillParser, NumberWords, BillViewModel, ItemAndVoice, Bill domain, Room database/repository, MainActivity, CalculatorUi actions, BillExports/BillPdf, standard/evaluation LocalEngine and speech/privacy docs. Not an exhaustive line-by-line review or executed test.
- Inspect remaining files and test source, resource references, namespace/package declarations versus physical paths (awisogera directory versus awasigogera package is not itself a Kotlin error), dependency and SDK compatibility. Preserve application ID and check private Play registration only with evidence.
- Reassess section 18 score with evidence; retain historical 81% overall/89% source snapshot, but do not carry 100% parser rating forward after finding the multi-item gap. Mobile acceptance remains 0% until actual evidence. Update README, device checklist and tracker.
- First implement P0 batch parser + batch review, safe price/unit semantics and session/draft handling; then complete independent speech-engine source work and P1. Record externally gated model selection/delivery and device tests, continue other authorized source tasks.
- Inspect latest main before each write, coordinate concurrent Work sessions, preserve earlier content, commit coherent source/docs changes directly to main, verify remote SHA and changed files, and report in Pakistani Urdu. Never claim a build, working production recognizer, or device test without evidence.

**End of Section 20.**


---

## 21. OWNER REQUIREMENT — DUAL LANGUAGE, LIVE TRANSCRIPT AND FIRST-USE TRAINING (11 December 2026)

Preserve all sections 1–20, main-only policy and source-only authorization. Both Urdu and Hindi models must be supported in the final app and may coexist locally; a user may install both. Do not require cloud speech. A model download or binary commit is not evidence of recognition quality. Store model binaries outside ordinary Git history (pinned trusted sources, version, license and SHA-256 in docs); the connected GitHub text tools cannot transfer these binaries. No build or device test without separate approval.

### 21.1 Accuracy first

Both models may transcribe the same PCM segment locally in a comparison mode, sequentially on constrained devices to limit peak memory. Urdu and Hindi are related spoken languages, but the Shruti models each support one language plus English, not a guaranteed combined Urdu-Hindi model. Compare parsed item names, quantities, units, amounts, price modes, row counts and totals; do not average numbers or merge token streams blindly, select a model solely because its output is parseable, or fabricate confidence. Display both results when materially different and require user selection/correction before applying. Handle missing/failed second pack honestly. Test Pakistani Urdu, Punjabi/Saraiki/Pashto-influenced Urdu, Hindi regional accents, English brand names, background noise, short and long pauses; never promise every accent or perfect accuracy. Benchmark exact numeric field accuracy, latency and memory in airplane mode before enabling production dual mode. References: https://udgamlabs.com/models/shruti/urdu and https://udgamlabs.com/models/shruti/hindi . Native weights are about 29.7 MB Urdu + 29.5 MB Hindi, excluding runtime; existing ONNX evaluation packs are larger.

### 21.2 Required live text experience

Open the editable transcript panel before recording and keep it visible. Prefer a tested on-device streaming engine; render partial hypothesis text as provisional, update as recognition arrives, and show final transcript clearly. If the engine only decodes after recording, explicitly label that limitation; never animate fake partial text. Preserve previous accepted rows and pending transcript, distinguish finish/review from cancel, and guard stale results. Provide correction via keyboard or re-record, original raw text, and clear per-item quantity, rate, price-mode and line-total preview before confirmation. No silent posting of ambiguous values. For “آٹا چار کلو سو روپے” show 4 kg, 100 PKR; ask if 100 is total or per kg. Total mode = 100; unit mode = 400. For “ٹماٹر ایک کلو قیمت چار سو روپے” show raw text and quantity 1 kg, price 400; ask about mode if unspecified, even when totals coincide. Include equivalent Hindi fixtures and low-confidence/noise/mixed-accent cases.

### 21.3 First-use guidance

On first app launch, show a short localized Urdu/Hindi walkthrough with concrete example phrases, full-price versus unit-price distinction, pauses, transcript verification and correction. Allow dismissal and reopening from voice screen, no microphone permission or model needed. Keep completion local. Add optional guided practice using text examples without modifying a real bill. For a future audio guide use bundled licensed narration or verified offline TTS only, user-controlled, no cloud TTS; show text when unavailable. Do not gate manual billing on tutorial or packs. No false live audio promise.

### 21.4 This source milestone

Added VoiceGuide.kt with persisted first-use acknowledgement and reopen action, wired CalculatorUi.kt; added explicit transcript heading, batch-independent ambiguous-price alternatives and optional second transcript selection in ItemAndVoice.kt. TranscriptionResult now supports an alternate text; evaluation LocalEngine sequentially decodes the same captured audio using the second installed language pack and retains primary on second failure; cancellation cleanup moved inside try/finally. This is an opt-in evaluation path, not production dual language recognition or semantic disagreement detector. BillParserTest.kt adds four-kilo/100 and tomato regression fixtures. No build, tests, binary transfer or device verification performed. Existing line-based parser, real streaming partials, dual comparison field-level checks, persistent draft and production model delivery remain for Work under Sections 20–21. Re-evaluate progress from evidence; do not inflate previous estimates. Verify both packs and accents on user device after authorization.

### 21.5 Parser follow-up

BillParser.kt now excludes a bare Urdu/Hindi/English price label immediately preceding the detected price from the item name while keeping its mode ambiguous. The tomato regression fixture verifies the item name as well as quantity and price. Source only; tests not executed.


---

## 22. OWNER REQUIREMENT — SPOKEN FIRST-LAUNCH TUTORIAL, REPLAY AND PRACTICE (11 December 2026)

Append-only: preserve all previous master instructions and existing app work. Owner specifically approves a friendly, intelligible spoken Urdu/Hindi tutorial on first launch, with Replay and Stop, visible matching example text and calculation. Prefer a small, licensed, bundled narration for guaranteed playback after installation even if no system voice exists; owner authorizes lightweight tutorial audio assets (not model binaries or generated app packages). AI-synthesized narration is acceptable if commercial redistribution rights, provenance, pronunciation, file size and license are checked. Never clone a real person's voice without permission. No cloud speech or paid API required in the app. If recording/download cannot be performed with available tools, disclose it; do not pretend an audio file exists.

### 22.1 Fixed tutorial script (Pakistani Urdu)
السلام علیکم! وائس کیلکولیٹر میں خوش آمدید۔ بل بنانے کے لیے مائیک کا بٹن دبائیں، اور اس طرح بولیں۔ ٹماٹر ایک کلو، کل قیمت چار سو روپے۔ چینی ایک کلو، کل قیمت دو سو روپے۔ اب اسکرین پر لکھے گئے الفاظ، مقدار اور قیمت چیک کریں۔ دونوں چیزوں کی کل قیمت چھ سو روپے ہے۔ اگر غلطی ہو تو متن درست کریں، یا دوبارہ بولیں۔ حساب درست ہونے کے بعد ہی بل میں شامل کریں۔

Hindi equivalent: नमस्कार! वॉइस कैलकुलेटर में आपका स्वागत है। बिल बनाने के लिए माइक का बटन दबाएँ और इस तरह बोलें। टमाटर एक किलो, कुल कीमत चार सौ रुपये। चीनी एक किलो, कुल कीमत दो सौ रुपये। अब स्क्रीन पर लिखे शब्द, मात्रा और कीमत जाँचें। दोनों चीज़ों की कुल कीमत छह सौ रुपये है। गलती हो तो पाठ सुधारें या फिर से बोलें। हिसाब सही होने के बाद ही बिल में जोड़ें।

Example: tomato 1 kg = PKR 400; sugar 1 kg = PKR 200; total 2 kg and PKR 600. Optional alternative sugar 2 kg at 200 per kg = 400; tomato plus that sugar = 800. Teach explicit full-price vs per-unit wording, never infer a mode from bare “قیمت”. Use Urdu script and Hindi script according to UI language. Tutorial data is a labeled demo, not a real bill, never saved automatically.

### 22.2 Implementation and acceptance
- First launch: show guide with optional automatic first playback when audio is available; visible replay and stop controls, skip/close, language matching and local acknowledgement. Allow re-opening from voice screen/settings. Do not request microphone permission or block manual billing for tutorial. Stop playback when dismissed or app leaves foreground; no background narration or simultaneous microphone capture.
- If licensed bundled narration is not yet available, use Android TextToSpeech only with installed voices marked non-network and not marked missing data, select matching Urdu/Hindi locale, never deliberately request online voice or auto-download. Fixed tutorial text only, never send private bills or recognized speech to a system TTS service. Actual engine behavior and offline audio require device verification. Show an honest textual fallback when unavailable; no fake audio or success. Official references: https://developer.android.com/reference/android/speech/tts/TextToSpeech and https://developer.android.com/reference/android/speech/tts/Voice .
- Add a guided practice session separate from real billing, with raw/partial transcript and editable candidate rows, repeat speech, explicit confirmation of quantity and price, and expected-vs-actual calculation. Keep prior pending text, never duplicate items, and never post tutorial rows automatically. Existing Sections 20–21 remain in force for real multi-item speech, dual models and streaming.
- Test first launch, audio absent, both languages, replay/stop, background/rotation, mic permission, offline mode, sample bill 600 PKR and correction/re-record. Test bundled narration pronunciation with native Pakistani Urdu/Hindi speaker before distribution.

### 22.3 Source milestone
Added VoiceGuideNarration.kt using installed non-network Android TTS voices for fixed sample text; first-launch auto-play attempt, replay and stop, lifecycle stop and shutdown, missing-voice fallback. VoiceGuide.kt displays tutorial sample bill, and ItemAndVoice.kt exposes replay guide (disabled during recording/processing/permission request). Manifest queries TTS services without adding INTERNET permission. Updated README, privacy notes and device checklist. No pre-recorded AI audio file has been generated or pushed; bundled verified narration and interactive voice practice remain outstanding, as do real-device tests. No build, package generation, signing, tests requiring compilation or upload. Main only, no new branches, no force push. Keep older instructions intact.

### 22.4 Guided practice and conservative batch source milestone

Added a separate in-memory practice transcript and editable candidate fields, explicit quantity/price-mode/amount confirmation, expected item and PKR 600 comparison, and a guide entry action. Practice cannot invoke the real item editor and does not modify the bill. The fixed spoken script is also displayed. Existing local TTS fallback remains; no bundled narration file exists. BatchReview conservatively splits complete currency-ended clauses (including punctuation-free sample phrases) and preserves uncertain lines. Real review removes the selected source range from an unchanged transcript snapshot rather than matching identical phrase text. Additional recordings append to the active transcript with a capacity check and stale-result guard. The alternate transcript remains visible for manual correction rather than replacing pending text. Source fixtures added; not executed. Remaining: bundled licensed narration, production models and delivery, true partial streaming, full batch selection/stable IDs and split/merge, durable draft recovery, full device acceptance. No build or signing. The old 81/89 estimates are historical; parser workstream is not complete.

### 22.5 Explicit batch selection and progress reassessment

Added batch candidate previews, explicit individual or all-ambiguous price-mode selection (does not change explicit rates), selection only of valid rows, and an atomic in-memory apply that revalidates the transcript snapshot and removes only selected ranges. Individual editing remains available. Confirmation is cleared for ambiguous rows when their interpretation changes. Settings can reopen the guide. Added Urdu/Hindi four-row fixtures for PKR 2400 full price, PKR 5100 per-unit price, nine kg, preservation of unselected rows, and explicit-mode protection. Source tests not executed. Boundaries without recognizable currency endings remain manual. Durable stable IDs across sessions, explicit split/merge, streaming, durable unsaved draft, production packs, bundled narration and device tests remain pending.

**Revised weighted estimate (source inspection, not execution):** A 100%, B 100%, C 100%, D 90% (unsaved draft recovery missing), E 60%, F 75% (partial multi-row workflow, parser limitations and untested fixtures), G 100%, H 80%, I 0%. Weighted total 76.25/100 (76% rounded); B–H 71.25/85 (84% rounded). This supersedes the historical 81%/89% estimate, rather than treating missing work as finished. No model/device readiness increase is claimed.

### 22.6 Bundled narration playback source

VoiceGuideNarration now prefers a selected-language fixed raw audio resource if present, with MediaPlayer lifecycle/replay/stop handling and fallback to installed non-network TTS. The exact expected resource names, provenance, redistribution license and native pronunciation review requirements are recorded in docs/tutorial-audio.md. No audio files are present: this environment did not have a suitable verified Pakistani Urdu/Hindi narration generator. Do not claim permanent audio playback until approved files are actually packaged and device-verified. No build, binary package or signing; revised estimates remain unchanged.

### 20.7 Source milestone and remaining evidence

Historical Section 19 estimate: 81% overall, 89% across source workstreams. Under the expanded requirements the current estimate is **80% overall** (80 of 100 points) and **88% across B–H** (75 of 85 points). A 100%, B 100%, C 100%, D 100%, E 60%, F 90%, G 100%, H 90%, I 0%. These are source-review estimates. No build, device acceptance or speech accuracy measurement was performed.

Evidence includes the Batch parser, stable-ID review workflow, repeat-apply guards, Room schema 2 and workspace checkpoints, locally selected evaluation packs, finish/cancel lifecycle, domain and batch fixtures, receipt changes and history backup. See README, docs/database.md, docs/speech-models.md and docs/device-checklist.md. Real Urdu/Hindi shop speech, platform compatibility, migration and backup behavior require actual execution. Production delivery and model selection await separate approval and device evidence.

### 22.7 Integrated source review

The Section 20.7 estimates above supersede 22.5 (80% overall, 88% B–H, device evidence 0%). The guide supports language selection, local replay, stop, and private reuse of successfully synthesized fixed lessons. Practice has its own transcript. Confirmation checks both item names, units, quantities, price types and amounts, even when a wrong answer totals PKR 600. Repeated dictation offers append or explicit replacement of input. Pending real rows and draft recovery are separate from practice. Section 21 evaluation results can be reviewed with parsed lines and totals before choosing a transcript.

Source fixtures cover both lesson languages, incorrect same-total answers and workspace reopening. No tests or builds ran. Approved recordings, production model assets, streaming recognition, acoustic quality and device acceptance remain outstanding. See docs/tutorial-audio.md and docs/device-checklist.md.

---

## 23. OWNER-APPROVED OFFLINE URDU/HINDI MODEL DOWNLOAD AND MAIN-BRANCH DELIVERY

This section is an owner-approved addition. Preserve every instruction and requirement in Sections 1–22 above; do not delete, rewrite, shorten, or replace the earlier master command. This section adds a concrete task for the remaining offline speech-model assets.

### 23.1 Required outcome — obtain and add both language models

- Continue the Voice Calculator project on the existing `main` branch only. Do not create another branch, pull request, or force-push.
- The owner explicitly authorizes the coding agent to research, select, download, validate, and add the required offline speech-model assets for **Pakistani Urdu and Hindi** to this repository's `main` branch, subject to the licensing, security, compatibility, and integrity checks below.
- Do not stop at documenting model URLs, adding dependencies, creating empty folders, or adding model-name placeholders. The task is to obtain the actual required model files and make them available to the app from local device storage/assets, with source code and setup documentation committed to `main`.
- Urdu and Hindi must both be supported. Prefer separate optional language packs so users can install/use either or both without being forced to download both when they do not need them.
- First audit the existing speech-model research, pinned candidate versions, expected filenames, checksums, native runtime, ABI requirements, and current evaluation implementation. Do not blindly reuse an outdated, incomplete, or incompatible candidate.

### 23.2 Model selection and verification — mandatory before committing

For each Urdu and Hindi model, verify and record:
1. Exact model/publisher name, version or immutable revision, original official download/source URL, and download date.
2. Supported language(s), script/accent evidence, model architecture, required runtime and Android ABI compatibility.
3. License and redistribution terms. Confirm that the model weights and all accompanying files may legally be redistributed in this public repository and used in a commercial Android application. If redistribution permission is unclear or prohibited, do not commit those weights; report the exact restriction and choose a legally redistributable alternative.
4. Exact required filenames and directory layout, total unpacked size, archive size, and storage requirements.
5. SHA-256 for every downloaded archive and every installed model file. Verify hashes after download and again after extraction/copy. Reject corrupt, truncated, substituted, or untrusted files.
6. Model/runtime notices and required attribution. Preserve license files and notices alongside the model documentation and repository assets.

Use official publisher/release sources only. Do not use random mirrors, scraped files, unknown cloud drives, or modified repackages. Do not invent a checksum, license, model version, or accuracy claim.

### 23.3 Put the actual model assets on main

- Add the real, verified Urdu and Hindi model assets to the repository on `main`, in a clearly documented app asset location that matches the Android source configuration. Keep language packs separated and make filenames match the engine's actual expectations.
- Prefer Git LFS for large model files when the repository and account have sufficient LFS quota and the LFS objects can be verified as uploaded and retrievable. The LFS pointer alone is not proof that the model binary is available; verify the actual LFS object and document its retrieval.
- If a model exceeds GitHub's ordinary file-size limits, do not try to force it into a normal Git blob. Use Git LFS or another repository-supported GitHub delivery mechanism that keeps the model asset explicitly associated with this project's `main` branch. If quota, permissions, or platform limits prevent the actual asset from being stored and retrieved, stop and report the precise blocker; do not claim the model was pushed.
- Never commit temporary archives, duplicate model copies, build outputs, APK/AAB files, secrets, credentials, or unrelated datasets. Keep only required runtime assets, model files, license/attribution notices, checksums, and concise setup documentation.
- Update the relevant model documentation, asset manifest, README, and progress tracker with the actual selected model names, versions, languages, licenses, file sizes, checksums, storage method, and exact repository paths.
- Commit source, documentation, and model-asset milestones directly to `main`. Verify the final `main` tree and confirm that each actual model file/LFS object can be retrieved. Do not report success based only on a commit containing pointers or URLs.

### 23.4 Connect the validated packs to the production Android speech engine

- After both language packs have been obtained and verified, complete the production on-device engine integration behind the existing speech abstraction. Do not leave the release app permanently wired to `UnavailableSpeechEngine` if a compatible, validated local engine can be integrated.
- Implement language-specific model discovery/loading, explicit model-ready/unavailable states, safe initialization and release, microphone permission/lifecycle handling, cancellation, error recovery, and memory/storage checks.
- If packs are downloaded after installation rather than bundled, show the user the selected language, model/version, download size, progress, pause/cancel/retry, checksum verification, sufficient-storage check, and clear offline-ready status. Never silently download large model files.
- If verified assets are bundled or loaded from app assets, ensure the runtime uses the exact committed directory/file layout. Explain app-size impact honestly.
- Keep manual billing, editing, history, and exports fully usable without either speech pack and without internet. Never send microphone audio, transcripts, or bills to a cloud speech service.
- Retain the explicit review/correction flow. Low-confidence, incomplete, or ambiguous recognition must never silently create invented item values.

### 23.5 Verification and honest completion reporting

- Static source inspection is not proof that a model loads or recognizes speech. Do not claim model integration, Urdu/Hindi recognition quality, or offline readiness solely because files exist in GitHub.
- After model assets and engine code are committed, request the separate authorization required for any build/compilation, model inference test, APK/AAB generation, signing, installation, or release. Existing restrictions on builds, generated packages, signing, installation, upload, and release remain in force unless the owner separately authorizes them.
- Once authorized, test both languages on a real supported Android device, including model loading, microphone permission, cancellation, background/rotation lifecycle, low-storage and corrupt-file failures, repeated dictation, Pakistani Urdu shop phrases, Hindi phrases, and airplane-mode recognition. Record the exact device, Android version, model revision, results, and limitations.
- Maintain separate statuses for: model researched; license cleared; model downloaded; checksum verified; model committed/retrievable on main; engine integrated in source; model loaded at runtime; Urdu device-tested; Hindi device-tested; and airplane-mode verified.
- Continue the remaining authorized source work after each milestone. Do not mark the app 100% complete until all required source implementation and the separately gated build/device acceptance evidence are complete.

### 23.6 Execution instruction

Read the entire master command from Section 1 through Section 23, inspect the latest repository state, then execute this model task in dependency order: audit candidates and licenses; select redistributable Urdu and Hindi packs; download and verify the actual files; add the actual assets to `main` using an appropriate supported large-file method; connect the packs to the production local speech engine; update documentation and evidence tracker; commit and verify every milestone on `main`. Preserve all prior owner restrictions. If any step cannot be completed with the available tools, state exactly what is blocked and what concrete access or authorization is required. Never substitute a plan or placeholder for the requested actual model files.


---

## 24. OFFLINE-FIRST VOICE-TO-BILL COMPLETION AND ASSET EXECUTION (12 December 2026)

Owner's latest instruction: complete the remaining work in this existing project. Read the ENTIRE MASTER_COMMAND.md (Sections 1–24), README, source, tests and docs, and reconcile older milestone statements against actual latest main. Preserve all prior content; this section clarifies delivery priorities, not a replacement specification. The actual product is a simple Pakistani Urdu/Hindi offline voice calculator that turns continuous spoken grocery items into a verified Excel-like bill, not an online POS. All source and authorized model asset milestones go directly to main only; no new branch, PR, force push or unrelated changes. No paid API, paid storage plan or other charge without separate approval.

### 24.1 Current evidence — review before writing

Repository tree and relevant source reviewed on 12 December 2026 at main commit d1b7164628a2c6b2052c2fdfb67cee735afa14fd. Sections 20–22 have advanced substantially. Existing Batch/ReviewRow and Compose batch review support multi-item text segmentation, stable IDs, explicit price-mode choices, select/apply, split/merge, undo, repeat dictation, practice, and Room workspace checkpoint source. BillDocument and SpreadsheetWriter implement five-column rows, localized labels, CSV and genuine XLSX; PDF and text sharing source is present. Do not rebuild these working source features unnecessarily; audit and fix them. No executed build or tests have been evidenced in this review.

Critical remaining facts:
- The tree contains app/speech-files.sha256 (ten expected model file hashes and sizes), but no actual ONNX/Cactus weights, native runtime AAR, LFS attributes or bundled tutorial MP3 files.
- app/build.gradle.kts currently selects an ignored app/local-speech/ directory and evaluation source only when evaluateSpeech=true. The standard LocalEngine returns UnavailableSpeechEngine; evaluation LocalEngine is additionally gated on BuildConfig.DEBUG and arm64/64-bit, with a 15-second bounded capture followed by batch decoding. SpeechRecognitionRepository reports EVALUATION or UNAVAILABLE, not production-ready. Real live partial recognition is not present in the current interface. File presence/ABI checks are not proof of successful model initialization.
- .gitignore excludes *.onnx, *.cact, *.aar and app/local-speech/. Explicitly reconcile only the selected approved asset paths with these rules; never remove broad safeguards or accidentally commit local files or generated artifacts.
- Existing latest recorded weighted estimate is 80% overall, 88% B–H source, 0% device acceptance (Sections 20.7 and 22.7). Treat as historical source-review evidence, not proof of running voice or a new estimate. Recalculate only after verified milestones.

### 24.2 P0: actually acquire both speech packs and make the normal app offline

Execute Section 23, not merely repeat a research plan. The owner explicitly authorizes actual redistributable model weights and required official runtime dependency assets on main. Download one language at a time if easier (Urdu then Hindi), or both together if supported, but complete both. This permission is for input model/runtime assets only, not generated AAR/APK/AAB or app builds/signing.

1. First use the already researched, pinned Shruti-ONNX/sherpa-onnx path as the practical candidate compatible with existing source, subject to rechecking official publisher provenance, licenses, runtime API/ABI compatibility and exact file hashes. Reference immutable publisher revision 77a3b4cdb7e3c80e7ba4dc814853c8474788df97 at https://huggingface.co/udgamlabs/Shruti-ONNX/tree/77a3b4cdb7e3c80e7ba4dc814853c8474788df97 and official runtime candidate https://github.com/k2-fsa/sherpa-onnx/releases/tag/v2.0.1 . Cross-check docs/speech-models.md and app/speech-files.sha256 against the actual publisher manifest; do not blindly trust old URLs or checksums. Expected existing manifest sizes are about 53.3 MB Hindi and 53.9 MB Urdu (about 107.2 MB combined, decimal MB, excluding runtime). The smaller native Cactus candidates are not interchangeable with the ONNX loader; do not download them as substitutes without a compatible reviewed engine.
2. Fetch actual binary bytes using an authorized binary-capable development environment with Git and network access. Verify exact filename, byte length and SHA-256 per file, runtime and license/NOTICE. Reject HTML error pages, pointer files masquerading as models, corrupt archives or unverified conversions. Use official sources only. No private data or unnecessary duplicate weights. If current tool is text-only, explicitly report that limitation; do not claim the files exist.
3. Store both verified packs in clearly separated, tracked main-branch asset directories that match the final source-set/loader. Use the exact five ONNX files per language if choosing the current candidate: preprocess.onnx, encode.onnx, uncached_decode.onnx, cached_decode.onnx, tokens.txt. Choose an appropriate normal Git or Git LFS delivery method after checking per-file size limits, available free quota, permissions and reproducibility; prefer LFS where supported, but verify real object upload and clean-checkout retrieval. Do not incur charges, disable safeguards globally, split binary files merely to bypass platform limits, commit fake pointers or put model assets on a new branch. Pin official runtime dependency or permitted exact runtime asset; retain upstream notices. Do not commit generated application binaries. Record all exact paths, hashes, sizes, source revisions and retrieval instructions in README, manifest and docs.
4. The owner now requires the final installed app to work without internet, including first-use voice and tutorial audio on supported devices. Prefer bundling both verified packs with the normal distribution (separate language directories, only load selected language when possible; comparison mode optional). Downloading model files during development is authorized, not a requirement for the end user to connect after installation. Optional language-pack install may be offered additionally, including offline local import if appropriate, but cannot be the only route for the complete offline distribution. No mandatory online activation, account, server, cloud speech or INTERNET permission for core use. Do not delete successfully installed packs from inside the app or auto-evict them. Preserve existing manual calculator functionality if a device is unsupported or model fails.
5. Implement production-intended local engine source and Gradle asset wiring, not just opt-in debug code. Remove debug-only restriction in the appropriate production-intended implementation only after reviewing runtime, licenses and compatibility; retain honest unverified runtime status pending separate authorization. Ensure verified model files are reachable in normal source configuration, exact loader paths match tracked assets, no hidden ignored local dependency, and supported ABIs are documented. Avoid silently marking voice ready before real successful initialization; separate asset verified, initialization pending, loaded and runtime error. Handle missing, corrupt, unsupported ABI, low memory/storage, cancellation, permission denial/revocation, repeated sessions and lifecycle safely. Keep bounded capture/foreground-only; use sequential dual-language comparison to control memory, show alternatives and require confirmation rather than averaging numbers. True streaming/partial text needs a supported streaming engine or defensible local incremental decoding; label provisional results and never fake live text. If the chosen runtime cannot support streaming safely, state limitation and continue other source work.
6. Maintain per-language evidence table: model/version, legal redistribution, downloaded actual bytes, verified hashes, committed real files or LFS retrievable, normal engine source wired, actual model initialization, Urdu/Hindi device accuracy, airplane-mode proof. A reference URL, debug source, checksum file, LFS pointer, or UI status alone earns no runtime credit. If blocked by permissions, quota, upstream unavailable, licensing or binary tooling, document exact blocker and continue independent source tasks. Never claim a successful binary push without verifying the actual object.

### 24.3 P0: end-to-end owner scenario and spreadsheet-style bill

The user's latest speech: “چاول ایک کلو قیمت دو سو روپے آٹا دو کلو قیمت چار سو روپے” (Hindi: “चावल एक किलो कीमत दो सौ रुपये आटा दो किलो कीमत चार सौ रुपये”). The app must open directly to the approved Home microphone; tap, capture locally, display raw transcript, identify two ordered items and correct quantities, preview editable rows, resolve ambiguous bare price, explicitly confirm, calculate, show Excel-like table, save/export/share if requested.

- Explicit full-price version (“چاول ایک کلو کل قیمت دو سو روپے آٹا دو کلو کل قیمت چار سو روپے” / “चावल एक किलो कुल कीमत दो सौ रुपये आटा दो किलो कुल कीमत चार सौ रुपये”) must produce rice 1 kg total 200, flour 2 kg total 400, grand total PKR 600, 3 kg total weight. Bare price version is ambiguous; after user explicitly selects full line prices the total is 600. If user explicitly chooses per kg, rice 1 × 200 + flour 2 × 400 = 1000; quantities must stay 1 and 2. Do not silently assume either mode. A one-kilo item can have the same monetary result in both modes but the interpretation still matters.
- Home/current bill and receipt show readable item, quantity, unit, price or rate (label explicit mode), line amount and grand total. For full-price rows display authoritative total, do not recompute using a rounded derived rate. Keep local PKR default, RTL Urdu and LTR Hindi, accessible phone widths, and visible transcript/correction/re-record. Manual fallback always works. Do not add accounting complexity.
- Audit current Batch segmentation, NumberWords, ReviewRow validation, ViewModel pending sessions and workspace persistence. Ensure no words silently dropped, incomplete or conflicting lines remain reviewable, no duplicate apply, exact field confirmation, safe long-input limits, append vs replace, retry, split/merge, undo, draft recovery, valid quantities and currency. Existing source tests do not establish runtime correctness. Review legacy BatchReview versus active Batch path for divergent rate-denominator behavior, avoid regressions and duplicate logic.
- Audit BillDocument/SpreadsheetWriter/receipt UI so on-screen and PDF/CSV/XLSX use the same authoritative totals and quantities; labels distinguish full price/rate and denominator (e.g. 250 g at PKR 400/kg = 100). Keep genuine XLSX with numeric cells where exact, safe escaped text, Urdu/Hindi Unicode, readable widths and clear grand total. Test the new two-item scenario in both scripts and ambiguous modes, alongside four-item, decimal, mixed-script and repeat scenarios. Add regression test source for exact row names, units, quantities, price mode and sum; add export fixtures for the same two-item bill and review no double count. Write tests but do not execute compilation under current authorization.

### 24.4 P1: finish remaining authorized work without repeating completed source

- Complete Sections 20–22 remaining gaps: true local partial transcript where supported, semantic dual-result disagreement/selection, accent/number error handling, user-visible model statuses, real bundled fixed Urdu and Hindi narration (guide_ur_pk.mp3 and guide_hi_in.mp3, license, checksums, native pronunciation review), replay/stop, practice isolated from real bill. Existing guide playback and local TTS cache are fallback, not proof of first-run offline audio. If audio generation unavailable, document exact blocker. No paid/cloud dependency or fake audio.
- Inspect all source files and configuration against current README/docs, including Room migration and workspace atomicity, data recovery, history/backup, optional recent/favorite and shop details, export integrity, privacy and accessibility. Preserve existing design, namespace/application ID and main history. Fix verified source defects only, avoid unnecessary rewriting. Keep device checklist and tracker current. Release-only or device-gated work stays explicitly pending.
- Once source and actual authorized assets are ready, report exact commits, files, byte sizes, verified hashes, per-language statuses and blockers. Update the evidence-weighted tracker and README rather than guessing percentages. **Do not run Gradle/build/compile, inference execution requiring separate approval, APK/AAB generation, signing, installation, Play upload, release, or build-producing CI without separate owner authorization.** Downloading/checking model input files and static source review are permitted now. Final actual runtime and first-use airplane-mode acceptance are separate gates requiring owner's explicit build authorization and device evidence.

### 24.5 Work execution order

Read latest main; check branches and concurrent work; first acquire and verify real Urdu and Hindi assets one by one or together; commit actual permitted assets and runtime configuration to main; wire normal offline engine source; complete remaining voice-to-bill and export regression source; complete approved tutorial audio and remaining authorized source tasks; update README/docs/progress; verify remote main and actual asset retrieval after each milestone. Do not stop after writing another plan, claim success without evidence, or wait for repeated instructions when independent authorized work is possible. If tool limitations block binary work, specify the required binary-capable Git access and continue source work. No new branches; no force push; preserve all earlier sections.

**End of Section 24.**

### 24.6 Verified asset delivery and standard engine source

On 12 December 2026 the upstream Shruti-ONNX manifest at revision 77a3b4c was matched against all ten pinned entries. Real Urdu (53,891,294 bytes) and Hindi (53,319,232 bytes) files and the official sherpa-onnx v2.0.1 AAR (49,441,341 bytes) are present on main in 803cfc7d514b53f78890ea8bdacba25c73abd787. The asset-only import used the repository's GitHub runner for an authenticated push. A separate Git fetch retrieved the real files and verified size and SHA-256 for all assets and notices. See docs/speech-models.md for paths, sources and per-language evidence.

The normal app source selects the verified bundled files on 64-bit ARM Android. The Home mic starts local model preparation before capture, and settings distinguish packaged assets, successful runtime initialization when observed, errors and unavailable models. Foreground capture ends before sequential comparison, and the user selects and checks the text. Manual billing and typed review continue when speech is unavailable. Section 24.3 rice/flour fixtures cover both scripts, explicit and ambiguous prices, duplicate application and CSV/XLSX output. They have not been executed.

Current weighted source estimate: A 100%, B 100%, C 100%, D 100%, E 80%, F 90%, G 100%, H 90%, I 0%. The increased E score is for verified retrieval and normal engine wiring, yielding **84% overall**, **93% across B–H** and **0% device acceptance**. Live streaming needs a compatible streaming model. Bundled tutorial recordings still need licensed, native-reviewed audio in both languages. First-run airplane-mode recognition and audio, build and device acceptance remain unverified.


---

## 25. FINAL SOURCE COMPLETION MANDATE — REMAINING 7% CODING ONLY (12 December 2026)

Owner instruction: complete the existing app's remaining authorized coding and required offline input assets on main before starting any build or mobile verification. Preserve every prior section (1–24 including all subsections), existing design, application ID, working features, model assets, commits and history. No new branch, pull request, force push, paid service or unnecessary scope expansion. Read this entire master command, latest main, README, relevant docs and all source/test files before changing anything. Coordinate with any concurrent coding work and recheck the latest main before each commit.

### 25.1 Separate source completion from build and device acceptance

The owner wants coding progress reported separately from mobile testing. The prior source-reviewed baseline at main 09c4e6e88e62a906fd447ee6a1c36df2d01758d1 is B–H 79/85 weighted points = 92.94%, rounded 93% complete and 7% remaining. A–H, including requirements/documentation, is 84/90 = 93.33%, also rounded 93%. The original historical all-project score of 84/100 included the separately gated device workstream I; preserve it as historical, not the headline source score. Do not delete testing requirements or count them as incomplete coding. Source remaining weighted points: E 4, F 1.5, H 0.5 (6 points out of 85 for B–H). Existing A/B/C/D/G were rated 100% at source-review level only; audit and correct verified defects without unnecessary rewrites. Use actual evidence and revise ratings if additional defects are found; never award 100% merely because all tasks were attempted. Keep device acceptance separate and unclaimed until explicitly authorized. Source completion means implementation, assets, configuration, test source and documentation inspected, not a successfully built or tested app.

### 25.2 Finish E — on-device speech and required offline assets

- Both actual Shruti Urdu/Hindi ONNX packs (ten files), sherpa-onnx v2.0.1 AAR and upstream notices are already in main; normal app source bundles them. Do not redownload or duplicate them without a concrete integrity/compatibility reason. Review exact file hashes, official licenses, paths and supported ABI, Gradle source selection and release configuration. Preserve the verified assets, build-time integrity checks and manual fallback. No paid cloud API, user account or mandatory internet. No in-app model removal or automatic eviction.
- Review existing OfflineRecognizer session, local initialization, state transitions, finish/cancel, permission changes, audio focus and microphone isolation, stale result rejection, background/rotation and cleanup, error handling, low-memory and unsupported-device behavior. Native resources must release, audio must not persist or leave device, UI must remain responsive; do not claim successful runtime initialization from static inspection. Audit failure handling for both primary and secondary models, do not hide disagreement or silently fabricate a fallback transcript.
- Implement real on-device partial transcription when supported by a compatible local engine or safe incremental utterance decoding. Current Shruti/Moonshine code uses OfflineRecognizer and bounded 15-second capture, not native streaming. Do not repeatedly decode unbounded audio or relabel final text as live. Review upstream APIs and choose a technically sound approach with bounded latency/memory and cancellable work; display clearly provisional partials separately from final transcript; preserve previous confirmed rows and session generations, never auto-post partials. Keep explicit finish/review and repeated utterances. If genuine streaming cannot be safely supported with the selected model, report the precise incompatibility and remaining source gap rather than pretending it is complete; retain working bounded utterance decoding. Any alternative model must meet Section 23 verification, redistribution, size and compatibility rules, retain both languages and avoid unnecessary model duplication. Do not introduce new paid dependencies.
- Complete actual fixed Urdu and Hindi tutorial recordings in app/src/main/res/raw/guide_ur_pk.mp3 and guide_hi_in.mp3 (or appropriately documented equivalent resources). Follow exact Section 22.1 script, native-speaker pronunciation review, lawful commercial redistribution, provenance, real duration, size, SHA-256 and license notices. Prefer clear compact recordings bundled at installation; no cloud service needed at runtime, no voice impersonation. Existing MediaPlayer/cache/offline TTS/text fallback source is present but there are no bundled MP3 files at this baseline. Do not claim permanent first-run audio unless actual valid files are committed. If suitable free licensed audio cannot be obtained in this environment, explicitly report the blocker and leave it pending. Ensure first-use autoplay, replay, stop, language switch, lifecycle cleanup, permission independence, and no simultaneous tutorial audio and mic capture. Preserve manual fallback and isolated practice.
- Add source-level fixtures for session state, stale callbacks, partial versus final transcript, language selection, failure recovery and narration resource selection where feasible without compiling or executing tests.

### 25.3 Finish F — accurate Urdu/Hindi voice-to-bill source

- Audit active Batch/ReviewRow and legacy BatchReview, BillParser and NumberWords, BillViewModel, pending row editor and confirmation. Keep one consistent interpretation of explicit unit rates, full prices, rate denominators and mixed currencies. Review both model outputs field by field (name, quantity, unit, price, price mode, row count and total), expose actual disagreements and user choice; never average or silently select numeric fields. Unknown/ambiguous values remain editable; no silent row creation. Do not treat language model confidence or exact script matching as proof of recognition accuracy.
- Preserve raw transcript and accepted rows through append, replace, retry, editing, split/merge, undo, restart, repeated identical phrases and double-confirm. Ensure stable IDs, raw source span handling and no data loss or duplicate posting. Check limit handling and invalid numbers, mixed English/Roman Urdu, Urdu/Persian/Devanagari/Latin digits, Punjabi-influenced Urdu expressions, local fractions and currency. Source fixtures are not proof of actual accent recognition.
- Required regression source in both languages: rice 1 kg full price 200 + flour 2 kg full price 400 = PKR 600, weight 3 kg; same bare prices require explicit selection, per-unit mode = PKR 1000; flour 4 kg at full price 100 versus per kg 100 gives 100 versus 400, quantity remains 4; tomato 1 kg total 400 + sugar 1 kg total 200 = 600; four-row examples in Section 20; 250 g at 400/kg = 100. Assert names, units, quantities, mode, currency, totals and no duplicate rows. Preserve explicit price semantics and exact decimal arithmetic. Extend only missing test source, no execution under current authorization.
- Audit on-screen Excel-like table and real XLSX/CSV/PDF/text export consistency, rate/total labels, Unicode/RTL/LTR, proper text escaping, formula injection guards, numeric precision, sharing/print and local data. Do not rewrite existing reliable exports; correct evidence-based issues and record regression fixtures. Keep the app simple.

### 25.4 Finish H and final source audit

- Review all remaining Kotlin/Compose files, Gradle/dependency declarations, manifest, namespace, resources, localization, accessibility, small-screen/large-font behavior and error states. Check API signatures, imports, nullability, lifecycle and static source consistency without compiling. Review Room migration, checkpoint/save atomicity, backup validation and transaction rollback; retain existing history and personal-data protection. Review source for permission minimality, no INTERNET requirement, no secret or private data, no unsafe file imports, and no unjustified background work. Do not claim Play policy compliance or runtime safety from source alone.
- Keep README, docs/speech-models.md, docs/tutorial-audio.md, docs/database.md, docs/privacy.md, docs/device-checklist.md and master tracker consistent with real files and final source status. Preserve historical documentation and distinguish fixed, pending, blocked and separately gated tasks. Add clear reproduction instructions and known limitations. Retain approved teal/mint interface, Urdu/Hindi, PKR, local manual fallback, bill history and existing exports.
- Perform a final source-only cross-file review and check main tree, exact actual asset paths, licenses, hashes and required source files. Inspect existing test source and add missing regression cases. Do not run Gradle, compile, model inference, build-producing CI, APK/AAB generation, signing, installation, emulator/mobile tests, Play upload or publication under this instruction. Do not change any user settings or app signing configuration. Owner will separately authorize the build phase only after coding review.

### 25.5 Final source completion report and stop boundary

Execute independent permitted tasks without waiting for further instructions. Commit coherent verified source/asset milestones to main, never a new branch or PR. Use safe normal pushes, preserve concurrent work, verify remote commit and file changes after each push. No fake placeholders or percentage-only updates. If a task cannot be completed due to binary tooling, license, missing compatible streaming support, audio quality or other real dependency, document the exact blocker and finish all other allowed work; do not call blocked required work complete.

Report in Pakistani Urdu: B–H coding percentage completed and remaining (weighted points /85, excluding mobile testing), each E/F/H subtask and evidence, Urdu/Hindi model-file availability, tutorial recordings status, true partial transcription status, exact main commit links, changed files and unresolved blockers. Update the tracker in a new append-only milestone. Only mark coding 100% if the required source and approved offline assets are actually complete, including any still-required owner features, with no known unimplemented required source tasks. Clearly mark all runtime, build and mobile checks as separate future phase, not part of the coding denominator. When all authorized source work is done, stop before build and report readiness or blockers for owner review. Never initiate the next phase without explicit owner authorization.

**End of Section 25.**

### 25.6 Source milestone

Section 25 source estimate is **83/85 weighted points across B–H (98% rounded complete, 2% remaining)**. B/C/D/F/G/H are rated 100% at source-review level and E is 90%, with 2 weighted points reserved for the outstanding required offline narration assets. Section 25.1's 79/85 baseline and Section 24's all-project estimate remain historical. Device acceptance is separate at 0% and has no effect on this coding denominator.

- E: Both original five-file model packs, runtime and notices were checked against their pinned sizes and SHA-256 and remain unchanged. Up to two bounded local prefix decodes can show actual provisional text during capture. There is no native token streaming in the selected model. Only one native decode runs at a time, and normal final decode uses the complete recording. Preview callbacks are scoped to the current listening session and cannot change editable text, pending rows or the bill. Guide audio focus, replay, stop and interruption cleanup were reviewed and hardened. Both required bundled recordings remain absent because commercially redistributable exact-script recordings and native pronunciation approval were unavailable. See docs/tutorial-audio.md.
- F: Active Batch is now the single review parser. It preserves rate denominators, explicit price modes and mixed-currency barriers, and marks differing parsed rows between model outputs. Added regression source for four kilos at 100 in both modes, ambiguous versus explicit price, currency, denominator, partial versus final state and guide resource selection. Existing rice/flour, tomato/sugar, four-row and spreadsheet fixtures remain.
- H: Source audit covered microphone isolation, foreground lifecycle, offline permissions, private workspace, Room migration/save transaction, CSV/XLSX/PDF paths, localization and documentation. The workspace never contains provisional text. No app permissions, application ID, signing or database schema changed.

Static checks and asset hashes are recorded separately from execution. No build, compiled test, model inference, emulator or phone test was run.


---

## 26. OWNER-REQUESTED GITHUB EMULATOR AND QUALITY GATE (12 December 2026)

Preserve Sections 1–25, existing source, model assets, main-only history and source completion measurement. Owner requests automated GitHub Android quality assurance to reduce repeated physical testing. Add test infrastructure now; do not initiate a build, compiled tests, emulator, inference or temporary APK creation until separate owner authorization. No push-triggered builds or scheduled tests yet. Once authorized, the manual quality gate may create temporary standard debug/test APKs only inside the runner for instrumentation, never release signing, publication or uploaded app packages. No paid runner or paid service. Keep reports separate from source percentages.

Added .github/workflows/android-quality-gate.yml with explicit dispatch authorization, pinned Gradle checksum, model asset verification, unit tests, lint, API35 Google APIs emulator, offline state and required instrumented tests with report artifacts; scripts/run-android-quality.sh, scripts/verify-speech-test-fixtures.py, and three instrumented test sources. Core checks real Android launch, Urdu/Hindi guide UI and OS AudioRecord frames, Room history, deterministic voice-state lifecycle and correct 600 PKR review/undo in both languages. Full suite additionally requires actual approved test-only speech WAVs and both packaged guide recordings, runs real pinned model inference and checks exact recognized item fields and totals. Missing files/ABI/failing or missing tests must fail rather than masquerade as passes. API35 x86_64 ARM translation is a candidate and must be demonstrated; no claim of actual ARM64 hardware coverage.

Follow docs/android-quality-gate.md for authorization, coverage and explicit gaps. Expand real mic-to-UI, acoustic datasets (consented/licensed, distinct speakers/accents/noise, numeric exactness), UI regression, offline playback, lifecycle, resource/ABI and multi-device coverage as evidence allows. Keep all artifacts reports-only, no private customer audio, no production mock injection. Do not promise 1–2% bugs or 98–99% defect-free solely from test pass rate. Require all known critical tests to pass, track executed/failed/skipped and coverage, preserve final physical ARM64 acceptance gate. Keep Section 25 source estimate separate; tutorial MP3s and reviewed fixture corpus are not yet supplied. No test run or Build performed by this infrastructure commit.

**End of Section 26.**


---

## 27. OWNER AUTHORIZATION — COMPLETE QUALITY SYSTEM, BUILD APK ONLY, TEST AND DELIVER ZIP ARTIFACT (12 December 2026)

### 27.1 Scope, precedence and baseline

Read MASTER_COMMAND.md from start to end (all Sections 1–27), latest main tree, README, source/test files, existing workflows and relevant docs. Preserve all historical sections, source, application ID, approved UI, user data protections, both original Urdu/Hindi model packs, runtime, notices, hashes and prior commits. Use only main; no additional branches, PRs, force pushes, destructive changes or paid services. Check remote head before each push and preserve concurrent work.

The owner now explicitly authorizes the APK-only build and automated testing phase, including Gradle compilation, unit/lint/instrumentation tests, offline model inference, emulator boot and installation of temporary debug APKs/test APKs, troubleshooting and reruns on GitHub Actions, and delivery of an installable debug APK in a downloadable ZIP Actions artifact. This narrow authorization supersedes the earlier no-build/no-APK/no-test and reports-only artifact restrictions in Sections 23–26 for this phase. Use the standard Android debug key solely for installability; no custom/release signing, release credentials, AAB/bundle task, Play Store upload, release creation, publication or paid runner. AAB remains a separate future phase requiring explicit authorization. Do not commit APKs, ZIPs, keys, generated build outputs or caches to Git. Do not change signing settings or weaken integrity checks to get a green run. Latest Section 25.6 coding baseline is 83/85 (98% rounded), excluding mobile tests; both packaged tutorial recordings are missing. Section 26 infrastructure exists but has not been executed. This authorization is not evidence of a successful build.

### 27.2 Optional guide audio — attempt without blocking the APK

Make a bounded practical attempt to obtain or generate the two exact-script recordings in Section 22.1 (Pakistani Urdu and Hindi) using free, lawful AI text-to-speech or openly licensed recordings, no private voice cloning or paid account/API. Candidate for investigation, not preapproved: https://huggingface.co/ai4bharat/indic-parler-tts (supports Urdu and Hindi; verify model version, upstream conditions, generated-output commercial redistribution permission, voice provenance, pronunciation suitability and resource availability independently). A model-code license alone is not proof of generated-audio rights. Only send the public fixed tutorial script to any authorized online service, never user recordings or account data. Prefer offline/local generation if practical; do not bundle a new large TTS model simply to play a fixed guide. Use compact real audio, record source, actual bytes, duration, SHA-256, license/attribution, and native-speaker pronunciation review; commit authorized verified resources at app/src/main/res/raw/guide_ur_pk.mp3 and guide_hi_in.mp3 (or documented supported equivalents). Preserve playback, local TTS/cache and text fallback.

If usable free licensed output and pronunciation approval cannot be obtained, leave the recordings pending and proceed with APK, core testing and other independently runnable tests immediately. Do not fake audio or mark the remaining 2% complete simply because the owner allows deferral. Report source completion using original evidence-based denominator and separately state deferred requirement. Do not let missing tutorial MP3s prevent independent real ASR fixture tests when approved fixtures exist. Likewise missing speech test fixtures must not stop core APK build/test. A missing optional asset is NOT a passed test.

### 27.3 Complete and harden the GitHub quality workflows before executing

Review and correct .github/workflows/android-quality-gate.yml, scripts/run-android-quality.sh, scripts/verify-speech-test-fixtures.py, existing and new test sources, app Gradle configuration and docs/android-quality-gate.md. Complete actual runnable CI rather than just write another plan. Verify published pinned dependency/action versions, Gradle 9.3.1 checksum, SDK/API availability, emulator tools, native ABI and KVM compatibility and runner permissions. Use free standard GitHub-hosted runners within available included quota. If the proposed x86_64 API35 Google APIs image does not support ARM64 translation or fails native execution, investigate a compatible free ARM64 or translated runner/device arrangement; don't present x86 mock recognition as ARM64 native inference. Preserve production engine and both real packs. If hardware is unavailable, still build APK and execute independent host/unit/lint checks, record emulator/native tests BLOCKED, and do not claim full quality acceptance. No fabricated outputs or skip-to-green.

Separate (a) APK build and model integrity; (b) JVM unit tests/lint; (c) emulator core UI/DB/AudioRecord/permission/offline tests; (d) actual Urdu/Hindi ASR corpus inference; (e) tutorial audio/playback coverage. Independent stages must continue when possible even if other stages fail or optional assets are unavailable, but a final quality summary must honestly mark each PASS/FAIL/BLOCKED/NOT RUN. Maintain distinct overall quality status; missing essential tests cannot count as pass. Prefer test-specific fixtures with genuine approved public or consented audio, not personal customer recordings. Keep test WAVs out of production assets. Build the normal bundled production-intended source configuration as a debug APK, not an evaluation-only or mock app. Update README and docs to reflect Section 27 authorization and artifact policy without deleting historical restrictions. Keep workflow read-only except any separately scoped existing authorized source-import workflow; no automated arbitrary self-edit/push loop.

Implement and execute the broadest feasible coverage:
- Check both model packs, notices, runtime SHA-256, exact expected files, AndroidManifest offline permissions, package ID, ABI, version, APK ZIP integrity, native libraries and all ten packaged model files. Verify packaged model content matches original hashes. Use standard debug signature verification (apksigner), no release key.
- All existing parser, decimal, batch, currency, discount, payment, quantity/unit, rate denominator, review, provisional/final, state-machine, XLSX/CSV and storage test sources; add missing regression cases. Verify 600 PKR (rice 1 kg full price 200, flour 2 kg full price 400), 1000 PKR after explicit per-kg selection, 3 kg total; other owner examples, fractions, mixed scripts, malformed input, ambiguity, duplicates, undo, persistence.
- Actual Android app launch and navigation, first-use guide, Urdu RTL/Hindi LTR, font/scaling, manual item create/edit/delete/duplicate, voice entry, text correction, review/select/confirm, save/history/reopen/restore, export/share/print and genuine XLSX/PDF/CSV where feasible; Room restart/rollback/migration, process/rotation/background and storage behavior. Add instrumentation cases for missing critical paths, not merely assertions on mock screens.
- Permission grant/denial, actual AudioRecord start/read/stop/cancel and repeated sessions, lifecycle and interruption, real mic-to-transcript-to-review-to-bill where feasible via emulator input or approved deterministic audio injection; never call a silence or fake-engine smoke test real speech accuracy. Test real model initialization and inference separately using approved Urdu and Hindi WAV fixtures, reference transcript and exact item names/quantity/unit/mode/price/total. Expand fixture corpus to representative speakers, accents, numbers, pauses/noise and negative cases; report word error rate and exact-field accuracy on executed corpus only. Native streaming is not implemented; verify bounded provisional prefix text separately from final recognition. If real mic injection, fixtures or ABI unavailable, document precisely which paths remain untested.
- Verify airplane mode, Wi-Fi/mobile data disabled, no cloud speech/network dependency, selected-language model readiness, manual fallback and guide replay/stop; if packaged narration unavailable, verify text/local TTS fallback only and mark packaged playback BLOCKED. Keep physical ARM64 smoke/Play submission acceptance separate. No guarantee of 98–99% bug-free based on code coverage or a green run.

### 27.4 APK-only build, run, diagnose, fix and retest

After workflow/source improvements are pushed to main, actually start authorized GitHub Actions workflow on the latest main SHA with explicit authorization input. Use workflow_dispatch where supported; if the connector cannot dispatch, use an authorized GitHub interface or a narrowly scoped one-time main workflow trigger for this approved execution only, without enabling indefinite builds on every push or consuming paid minutes. Do not claim dispatch or completion unless GitHub reports it. If no authorized dispatch route exists, report the exact limitation, leave workflow runnable, give the owner the exact Actions Run workflow link/input values and continue permitted independent work. Monitor actual run/job logs via GitHub, inspect real errors, make justified minimal fixes in source/workflow on main and rerun in a bounded sequence within free limits. Record all attempts, successful/failed jobs, test counts and precise unresolved blockers. Do not simply rerun identical deterministic failures indefinitely. Never disable failed tests, substitute fake data, drop voice models or downgrade functional requirements for a passing status. AAB generation, bundleRelease/bundleDebug, Play publication and release signing remain forbidden.

Use :app:assembleDebug for the owner-installable APK; connected instrumentation may generate separate test APK internally, which must not be delivered as the owner app. Ensure tested APK and delivered APK have the same commit and actual SHA-256 (verify against installed/tested app where feasible; if a rebuild changes bytes identify it and retest). Report whether APK was only built, core-tested, or full-tested. A failed/blocked test must not erase a valid build result; allow owner diagnostic APK download clearly labeled NOT FULLY TESTED/FAILED as applicable, not as final certified release. Do not deliver an invalid APK.

### 27.5 Downloadable APK ZIP artifact and final evidence

Use GitHub Actions upload-artifact (supported pinned version) to publish a distinctly named downloadable artifact such as Voice-Calculator-APK-<short SHA>-<run id>. GitHub's artifact download is a ZIP; place exactly the installable app-debug.apk (or Voice-Calculator-debug.apk), SHA256SUMS.txt and a small BUILD-INFO.txt inside the artifact so the downloaded ZIP directly contains the APK without unnecessary nested ZIP. Build info: commit SHA, run URL/id, build type, version/application ID, supported ABI, APK bytes/MB, hash, testing status and explicit limitations including deferred audio. Upload test reports as a separate named ZIP artifact with unit/lint/instrumentation reports, emulator logs, sanitized failure evidence and quality summary, even on failures when available. No AAB, test APK, secrets, private data or release credentials in artifacts. Use modest retention (e.g. 7 days for APK, 3–7 days for reports) and verify real artifact existence, nonzero sizes, expiration and run download page. No APK or ZIP committed to main. Use exact artifact/run links, do not invent an artifact download URL or promise a future result.

Final report in Pakistani Urdu: main commits and changed files; source percentage separate from testing; audio obtained or deferred and why; actual build result, installed APK size and hash, artifact name and working GitHub Actions run/download links; all test classes/counts and pass/fail/blocked/not-run status; native Urdu/Hindi recognition evidence separately from fake/state tests; remaining issues and next steps. Do not call this 100% complete or release-ready if required work remains unverified. Stop after APK delivery and authorized testing/fixes, await separate explicit AAB/release authorization.

**End of Section 27.**

### 27.6 Verified debug APK and final automated evidence

GitHub Actions run [49004697311](https://github.com/basittv17-creat/Voice-Calculator/actions/runs/49004697311) passed at source commit `420b844e29d5ffc212686f80e7997e9d54826f93`. The exact delivered debug APK was installed on an API 35 x86_64 emulator and matched SHA-256 `51de216334106f0788ba52331fd6ab8c527e6d8447385e68240d4c0e35baeeb8`. Actual offline readiness was observed before both suites, with airplane mode enabled, Wi-Fi disabled, mobile data off and no default network.

All 30 JVM and nine Android tests passed with zero failed or skipped cases. Android lint passed with zero errors. Android evidence includes first-use language switching, actual PCM capture, Room migration and history, manual bill, backup and exports, scripted voice review and both real native model silence decodes. See [Section 27 test evidence](docs/android-qa-section-27.md) for the complete run chronology, test counts, artifact links and remaining limits. Reviewed speech accuracy and packaged guide playback remain blocked by missing approved audio. Physical ARM64 acceptance remains untested. Source completion remains 83/85 weighted points. No paid runner, AAB, custom or release signing, or Play publication was used. The temporary push trigger was removed after the authorized runs.


---

## 28. OWNER-APPROVED LOSSLESS APK DOWNLOAD COMPRESSION (12 December 2026)

The owner wants a smaller downloadable ZIP containing exactly one original installable APK, with no additional files in that ZIP. This is packaging only. Preserve all prior sections, app code, features, both model packs, runtime, APK signature and verified test evidence. No APK-internal repacking, model compression/conversion, ABI removal, rebuild merely for ZIP compression, re-signing, AAB, release or publication. Keep the original successful artifact intact. Section 28 supersedes only Section 27.5's APK ZIP content policy: SHA256SUMS.txt and BUILD-INFO.txt belong in the separate quality report artifact, not the APK ZIP. Use upload-artifact compression-level 9 and the exact APK file path, not the whole delivery directory. Compression is lossless and actual savings must be measured, not guessed.

For the already tested APK, .github/workflows/repack-tested-apk.yml retrieves the original successful run 49004697311 artifact, checks source commit 420b844e29d5ffc212686f80e7997e9d54826f93, APK size 244705095 and SHA-256 51de216334106f0788ba52331fd6ab8c527e6d8447385e68240d4c0e35baeeb8. It verifies a level-9 ZIP extraction round trip against the pinned original bytes before uploading the single unchanged APK. This is a packaging-only job with read permissions and standard hosted runner; no Gradle, no emulator, no source changes. The one-time push trigger is limited to that repack workflow file, with manual retry available while the original artifact exists. Normal APK quality workflow remains manually dispatched; future builds use the same one-file compression policy. No app code or model assets changed. Preserve previous quality artifacts and remaining physical/real speech/guide test limitations. Do not claim successful repack or size savings until actual run and artifact evidence exist.

**End of Section 28.**


---

## 29. OWNER-APPROVED VOICE-FIRST REDESIGN AND CRITICAL PHYSICAL-DEVICE FAILURE (13 December 2026)

### 29.1 Reopen acceptance; preserve actual history

The owner physically installed and tried the earlier APK and reports that pressing the recording button appears to start recording, but speaking produces no useful recognized text on screen and no bill. Treat this as a **critical functional blocker** in the actual product, not a cosmetic request. Record it as an owner-reported physical failure; exact phone model/Android version, selected language, permissions, audio samples and logcat are not supplied, so the precise root cause is not yet proven. Do not claim the app is usable or bug-free on the basis of Section 27.6. The 39 previous passing tests are historical evidence of the paths actually exercised, including simulated voice state and native silence decoding, not proof of real spoken Urdu/Hindi recognition. Keep the previous tested APK and all existing features, data, model assets, licensing, hashes, and main history intact. The prior 83/85 source estimate remains historical and must be reassessed against the new required behavior; physical acceptance is separate and currently FAILED for the reported voice path, not 0% untested. Do not invent a new percentage.

The owner approves the new teal/mint voice-first screenshot (original PNG Voice-Calculator-Design.png inside Voice-Calculator-Design.zip, 941 x 1672 pixels, SHA-256 a272dda48c7cb4282fc65aa04de59d88f93c795358047cbcfef5c9703dbf6174). The exact PNG is provided in the owner chat; it has not been uploaded to the repository by this text-only commit. The checked-in documentation schematic below recreates the approved structure in three stages and is sufficient for implementation without depending on inaccessible chat attachments. If the original PNG is available in Work, optionally add it under docs/design/ without changing it. Do not claim it is already in the repo. The approved screenshot is an illustration of the populated screen, not permission to display its sample text, listening badge and result before the user performs those actions. The screenshot's rupee symbol is illustrative; retain the app's existing PKR default and supported user-selected currencies.

![Voice-first approved layout — documentation schematic](docs/design/voice-first-layout.svg)

### 29.2 Implement the approved primary screen in real Compose code

On ordinary launch, the primary voice calculator screen is simple: teal app bar with Voice Calculator, a single large empty editable multiline transcript box near the top (placeholder may be short and clearly not recognized text), no sample grocery lines, prefilled instructions, default bill, model comparison panels, or clutter. Keep language/settings/history/manual bill/export/guide access through secondary screens or compact overflow; do not delete existing functions. First-use tutorial must not obstruct the microphone path or leak audio into recording; show optional/one-time secondary guidance, preserve replay and practice as separate features. Use Urdu RTL/Hindi LTR and accessible localized labels; large text, keyboard insets, safe areas and scroll behavior must not cover controls.

At the very bottom, above navigation/IME insets, a prominent circular teal mic button centered horizontally, smaller Stop on the left and Calculate on the right, matching the approved screenshot. On launch Stop and Calculate are inactive when there is nothing to stop/calculate. Mic starts recording in place with permission, no unnecessary screen switch, navigation, prefilled examples or tap to load sample. While actually preparing/processing, use honest, brief localized status if needed, not a false speech badge. Display a small green status under the text box: "مائیک سن رہا ہے…" / "माइक सुन रहा है…" **only when actual speech-like audio is detected in the live PCM input**, using a measured/smoothed activity signal; not merely on button press, permission granted or AudioRecord.RECORDSTATE_RECORDING. Clear badge during silence after a short debounce, on Stop, error, lifecycle cancellation or permission denial; never claim speech is recognized just from amplitude. Explain recoverable errors compactly if audio cannot be captured or recognized; do not silently do nothing.

As the user speaks, show genuine incremental recognized words in the SAME top transcript box automatically; keep the accepted prefix and provisional suffix distinguishable without a second cluttered transcript panel. Finalize the current segment automatically into this box on Stop, not behind a hidden "accept model text" click. Preserve user edits; separate immutable capture-session IDs and stable segments from editable text to avoid stale callbacks, duplicate words, overwriting earlier text or losing manual corrections. If editing during capture is unsafe, lock only the provisional region or clearly pause and enable editing on Stop. Mic can resume/append another phrase without deleting previous text. Stop ends capture promptly, flushes remaining recognized audio, finalizes text, releases resources, and never silently discards the phrase; a separate cancel/discard action may remain secondary. Calculate is enabled only with nonblank usable text and after the pending recording/finalization resolves. The user can correct text before Calculate. Show a concise confirmation prompt or clear Calculate action ("حساب کریں" / "कैल्कुलेट") after recording; do not automatically calculate or commit a bill merely because the microphone hears speech.

On Calculate, parse all actual edited words into a clean spreadsheet-like result sheet below the text or accessible bottom sheet, matching screenshot's teal header and mint total row. Item name, quantity with unit and price/line total in separate columns; show per-unit rate/rate denominator as an extra column/detail when applicable. Explicit ambiguous prices must ask the user whether total or per-unit, unresolved rows editable, no guessed numeric values or silent dropping. Show sum of compatible quantities and grand total; mixed units remain separate. Retain stable rows, edit/remove, undo, save, history, genuine XLSX/CSV/PDF and share/print as secondary features. No auto-duplicate on double Calculate or repeated save; recalculating same edited text replaces/reviews the same draft rather than re-appending. Preserve current data and migration compatibility.

### 29.3 Diagnose and repair actual speech path before claiming completion

Audit actual production app path MainActivity -> CalculatorUi/VoiceScreen -> BillViewModel -> SpeechRecognitionRepository -> LocalEngine -> AudioRecord -> native Sherpa ONNX -> incremental/final callbacks -> editable transcript -> Batch -> bill. Current main source reviewed at 4dc8cd93312be69c3c7ec26450ae36dc74473dd6 reveals hypotheses, not proven phone causes: LocalEngine currently marks supported using ARM64 advertised ABI and 64-bit process; native init is performed before capture; VoiceRecognition AudioRecord uses 16 kHz mono PCM16 nonblocking reads, fixed energy threshold 220 mean absolute sample units, eight voiced frames, automatic stop after about 1.2 s quiet or about 6 s no voiced frames and 15 s cap. Preview is only up to two bounded prefix decodes near 2 and 5 s and cancels/joins before final; final decode rejects blank and may throw, second model can add latency, generic ViewModel error obscures cause. UI shows provisional text in a separate panel and final recognized result requires manual acceptance before transcript; home examples can be mistaken for results. MainActivity onPause and session changes can cancel capture; verify lifecycle/permission dialog timing. These are evidence-based audit targets, not authorization to simply lower threshold indiscriminately, remove limits, disable tests, or fabricate data.

Instrument a privacy-preserving real capture/recognition diagnostic path: microphone permission and AppOps/global microphone privacy, foreground lifecycle and audio focus, actual available ABI and native library load, model/tokens configuration and sample rate, initialized vs recording vs PCM frames vs detected voice vs successful decode vs final text. Record only bounded metrics (frame counts, elapsed time, peak/RMS/noise floor, voiced frames, recorder error codes, stage failures, decode durations, actual model status) with no private audio or transcript in production logs. User-facing localized actionable messages for permission denied, mic blocked, no audio frames, no speech, empty transcript, model init/native error, memory pressure and timeout. Test actual input source VOICE_RECOGNITION and compatible MIC fallback on failure with permission and supported format, not simultaneous competing recorders. Use adaptive/noise-aware speech activity detection with validated thresholds/hysteresis and silence behavior, do not terminate a normal sentence too early; honor explicit Stop, support multi-item phrases and safe bounded segmentation, backpressure, cancellation/cleanup, repeated sessions and lifecycle without memory leaks. Do not claim amplitude means semantic recognition.

Validate correct use of both pinned real Shruti models and Sherpa runtime on the actual ABI (both original packs preserved). Profile initialization/inference latency, verify actual feature configuration, tokenizer, language routing and raw decoded text against approved known spoken fixtures. Prefer selected language primary; alternate comparison optional/secondary and must not block display of primary valid text or silently substitute wrong amounts. If the offline architecture is not native token streaming, implement honest useful incremental recognition through bounded voiced segments or compatible supported streaming approach, with stable prefix merging and reasonable latency; never render hardcoded example words as recognized. Measure and report real partial latency and final latency on available devices; if true responsive live text cannot be achieved with current model, report it explicitly and propose a verified free-compatible solution while preserving both original models and existing functionality. No cloud-dependent recognition or mandatory network. Do not add paid services, drop packs or alter signed production behavior to pass tests.

### 29.4 Mandatory regression and honest quality gate

Expand existing GitHub quality workflow and instrumentation to prove actual capture-to-transcript-to-bill path, not just independent AudioRecord silence, fake-engine state or direct silence decode. Keep all 39 prior tests or evidence-based equivalents. Add real consented/licensed non-personal Urdu and Hindi spoken grocery fixtures, actual waveform delivery through the same production recognition pipeline (a test-only PCM input seam may be used if clearly labelled and never bypasses decoding/parsing/UI, never part of production user behavior). Where supported, inject real prerecorded audio through emulator microphone and exercise actual UI controls; verify capture signal and real partial/final text, Stop, editing, Calculate, row count and exact totals. Distinguish direct PCM fixture injection, actual emulator mic input, and physical mic acceptance; no fake transcript or fabricated confidence. If no approved recordings or emulator input route available, document blocker, execute all independent tests, and never classify the critical real voice path as passed. Obtain lawful free recordings when practical. Do not require missing optional tutorial MP3s to block independent voice tests. Preserve existing speech asset hashes and both packs.

Required examples in each language, actual spoken where feasible, also typed/parser and UI fixtures:
- Urdu: "چاول ایک کلو کل قیمت دو سو روپے، آٹا دو کلو کل قیمت چار سو روپے" and Hindi: "चावल एक किलो कुल कीमत दो सौ रुपये, आटा दो किलो कुल कीमत चार सौ रुपये" -> two rows, rice 1 kg PKR 200, flour 2 kg PKR 400, total 3 kg PKR 600.
- Bare price wording -> explicit choice total PKR 600 or per kg PKR 1000. Explicit flour 4 kg total 100 vs 100/kg gives 100 vs 400. Mixed grams/kg rate conversion and tomato/sugar 600 regression, currency mismatch, invalid/ambiguous data. Include repeated sessions, corrections before Calculate, no duplication, empty/silence/noise input, quiet and normal speech, stop during preparation/recognition, cancellation, permission denial, microphone blocked, pause/resume, repeated tap, Android restart, rotation, Urdu RTL/Hindi LTR and small screen. Assert launch field blank and no fake sample, badge absent before actual audio/while silence/after stop, visible true partial during speaking, finalized editable text in same box, table absent until Calculate, correct totals and retained history/export.
- Verify exact APK installed hash, airplane mode and actual no default network, model assets/notice hashes, native tests, lint, all JVM/instrumented tests. Report test counts, failures/skips/blocked, real spoken fixture accuracy and latency separately from silence/mocks. Physical owner retest must include live normal speech both languages with airplane mode, Stop and Calculate; if unable to access phone ask owner for model/API and sanitized diagnostic details after delivering corrected build, do not certify it remotely. Source code changes alone do not prove this phone failure fixed.

### 29.5 Delivery and permissions

All changes only main, normal safe pushes with remote verification; preserve previous Sections 1–28 and source features. No new branches, no force, no paid service, no AAB, release signing or Play publishing. Current request is to append design/failure mandate and provide Work command; no build is run by this documentation commit. Work may perform the previously owner-authorized Section 27 APK-only debug build, compilation, emulator and bounded corrective retests for the redesign; use explicit manual workflow authorization. If a required action lacks authorization or tool capability report it. Do not waste quota rerunning deterministic failures. Keep reports and hashes in separate quality artifact. Owner reported the compressed ZIP failed extraction on phone and chose the original uncompressed ZIP; supersede Section 28's level-9 default for next owner delivery: provide an ordinary compression-level 0 APK-only ZIP artifact with the unchanged built APK inside, no extra files or nested ZIP; retain old artifact/evidence and optional compression workflow without treating compressed delivery as primary. Verify artifact contents and SHA-256 after round-trip and match installed tested APK. Make a fresh verified APK artifact only after source changes and appropriate tests; label build/test status and remaining actual speech blockers honestly. No claiming 100% complete until the critical function works on actual spoken input and owner physical acceptance is confirmed. Report Pakistani Urdu summary, commit links, diagnostic findings, changes, executed vs blocked tests, APK link and remaining steps.

**End of Section 29.**

### 29.6 Implementation and verification record

See [the Section 29 report](docs/voice-qa-section-29.md) for both attempts, diagnostic evidence, real human read-speech results, failed synthetic grocery probes and open physical acceptance. Run 49015718231 at 94d796f passed 44 executed tests and verified the stored APK-only ZIP. The passing results do not establish real spoken shopping accuracy or resolve the owner phone failure. No new completion percentage is assigned. The temporary main trigger has been retired.
