# Development checkpoints

Each phase ends with evidence, updated documentation and an explicit handoff. See [requirements](REQUIREMENTS.md) for acceptance criteria.

1. **Project foundation and feasibility** — establish the toolchain, policy matrix, permission and device probes, audio, foreground service and media tests. Review calling feasibility first among V1 risks. Deliver debug APK and record unknowns.
2. **Core UI and permission management** — design onboarding, denials, lifecycle and revocation flows, accessible navigation and local preferences. Retain the diagnostic surface for development.
3. **Audio and microphone engine** — qualify wired, Bluetooth and fallback paths, interruption, audio focus, battery, screen-off operation and timeouts on real hardware.
4. **Offline voice intelligence** — benchmark wake words, English, Tamil and Tanglish locally, then build parser, registry, duplicate suppression and feedback.
5. **Native phone call management** — complete dialer eligibility, Telecom and recovery tests before requesting role. Gate each command on live calls. Characterize microphone limits.
6. **Third-party call management** — qualify each provider and version independently. Enable only verified integration paths.
7. **Music and media management** — user preference, Spotify, state-aware session selection, inactive playback and volume.
8. **Device control and launcher** — aliases, locking, safe launch rules and explicit consent.
9. **Riding mode and voice verification** — manual opt-in, short commands, optional speaker verification and stationary safety tests.
10. **Integration, security audit and production release** — regression across supported APIs, offline audit, signed personal release and rollback guide.
