# Privacy and data flow in the current source

This is the implementation audit for the source milestone. A release privacy policy and Play Data safety declaration require review of the merged manifest, resolved dependencies, observed runtime behavior, and any later speech delivery implementation.

| Data or capability | Behavior implemented in source |
|---|---|
| Bills and preferences | Room stores rows, totals, settings, optional customer name, notes, and the original text of items accepted from transcript review. The app declares backup exclusions for this data and disables app backup |
| Microphone | The manifest declares optional microphone hardware and `RECORD_AUDIO`. A permission prompt can follow an explicit voice action only when the engine reports a ready local model. The default engine stays unavailable. The opt-in debug engine processes short PCM buffers in memory, releases AudioRecord on cancellation, and saves no audio |
| Speech and account services | The debug evaluation option uses local checksum-pinned files and sherpa-onnx. There is no in-app download. Application source does not request `INTERNET` or implement cloud speech, user accounts, ads, analytics, or remote telemetry |
| Export and print | Android's Storage Access Framework handles a user-selected export path. Print jobs go to Android's selected print service. Sharesheet copies are inside a dedicated cache directory exposed via a read-only, temporary FileProvider URI grant |
| Retention | Deleting a bill deletes its Room rows and associated phrases. App-created share-cache directories older than one day are cleaned on a later share. Files deliberately exported, printed, or passed to a recipient remain subject to that destination's handling |

Before release, inspect the permission and provider declarations after dependency resolution. Exercise offline startup, model absence, permission denial and revocation, activity stop, SAF cancellation, Sharesheet grants, and device backup/transfer behavior. Repeat the audit when a production model or new data flow is introduced.

The private Room workspace also holds unfinished text, review rows, favorites and optional shop details. Local backup and restore use user-selected document URIs. A backup contains readable saved bills, including original phrases. Text sharing sends receipt text to the destination the user selects. No microphone audio is included.

## Tutorial narration

The source uses the installed Android TTS service for fixed, non-personal tutorial text only, selecting a matching language voice marked non-network and not marked missing data. It does not pass user bills or transcripts, request INTERNET, download voices, or record tutorial audio. Playback stops on dismissal/background. A system engine is a separate service; verify its actual offline behavior before release. Text fallback is available without TTS. Guide acknowledgement and first autoplay attempt are kept in app-local preferences.

Fixed bundled tutorial narration, if added later, is played from app resources without passing any bill or transcript to playback. The existing installed non-network TTS fallback receives only the fixed tutorial script. No bundled audio is present in this source milestone.

Only the fixed script is passed to installed offline TTS and may be stored in private no-backup storage for replay. Clearing app data removes it. Practice text stays separate from the durable bill workspace.
