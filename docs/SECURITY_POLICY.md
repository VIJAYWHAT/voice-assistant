# Security and privacy

The authoritative [matrix](PERMISSION_MATRIX.md) applies before every command. The diagnostic media buttons use the same final gate. Launch, mic test and special access navigation require local interaction in the normal unlocked UI. There is no lock-screen activity, unlock path, autonomous dialer or remote entry point for commands.

- Model permission, platform support, current call or media state and lock state independently. A historical Passed result grants no authority. A conditional classification cannot be dispatched. Require current positive evidence. Revalidate immediately before dispatch and handle failure without retrying side effects.
- Never access protected content or change assistant settings while locked. A future locked launch requires an explicitly approved public surface, system permission to display it and evidence no private content will appear. Reject uncertainty. No PIN, biometric, overlay, accessibility automation or keyguard bypass.
- Use ordinary microphone input only. Stop for non-normal audio mode, Android silencing, access loss or read failure. No telephony audio sources, call audio, user audio on disk, stored transcripts, network permission, tracking or sensitive logs. OS mode detection is best effort. End tests before a conversation.
- Only the private settings allowlist and permission prompt history persist. Backup disabled via allowBackup and fullBackupContent. API 31+ extraction rules exclude root, file, database, shared preferences, external and device-protected domains from cloud and Android device transfer. There is no iOS application or cross-platform transfer registration. OEM transfer handling still needs testing.
- Notification access is broad. Default filter is empty, no notification contents are queried or handled. Session package, playback state, action bits and token remain in memory. Revoke special access when finished. Media dispatch may cause the selected external player to use its own network.
- No root, hidden APIs, permission grants by shell, role automation or signing credentials. Protect the debug APK and trust only your own development host. Revoke USB debugging authorization if no longer needed.

## Voice Lab

The lab has no device execution path. Final text and typed analysis live only in memory. No transcript enters saved state, logs or diagnostic exports. The window requests FLAG_SECURE. Explicit Copy Text places a sensitive clip on the system clipboard. Clipboard and keyboard behavior are outside the app. Clear Text clears FRIDAY state only. No automatic reading of clipboard content. The native build is CPU-only, receives only this clip and has logging suppressed. User speech is never used in automated tests.

## Review on each change

Run tests and lint. Inspect debug and release merged manifests plus final APK permissions, exported components and backup rules. Review the resolved runtime dependency tree, audio cleanup, service denial paths and diagnostic strings. Check Git for credentials, personal artifacts and recordings. Block any V1 build with INTERNET or tracking. Repeat the [device checklist](TEST_PLAN.md) after security-sensitive changes.
