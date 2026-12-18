# Working on FRIDAY

Read docs/REQUIREMENTS.md, docs/PROGRESS.md, docs/DECISIONS.md and the relevant policy and test documents before editing. Preserve user changes. Work on the requested module only. Stop at its checkpoint. Confirm requirement changes explicitly and record decisions, alternatives and evidence.

- Keep V1 offline. Check the merged manifests and dependencies for network access and tracking. Keep keys and machine paths out of Git.
- Prefer public Android APIs, Kotlin, Compose and small testable components. Keep policy pure. Recheck current state, authority and capability immediately before an action. Unknowns fail closed. Never unlock, circumvent security or expose private data.
- No raw audio storage, sensitive logs, call recording, private notification inspection, hidden APIs, root or automated phone actions. Never change roles automatically or register a partial dialer. ADB permission changes need specific prior manual approval. Keep tests stationary and use a consenting helper for calls.
- Run gradlew.bat testDebugUnitTest lintDebug assembleDebug and inspect the resulting APK. Use connectedDebugAndroidTest only on a suitable authorized target. Never report a device pass based on documentation or host tests.
- Maintain README, CHANGELOG and docs, especially progress, blockers, test evidence, dependencies and the next module. Share these rules with Claude Code.
