# Development checkpoints

Each phase ends with evidence, updated documentation and an explicit handoff. See [requirements](REQUIREMENTS.md) for acceptance criteria.

1. **Project foundation and feasibility** — establish the toolchain, policy matrix, permission and device probes, audio, foreground service and media tests. Review calling feasibility first among V1 risks. Deliver debug APK and record unknowns.
2. **Core UI, permission management and offline speech recognition lab** — five screens, private preferences, foreground speech segments, model verification and command previews.
3. **Audio and background listening engine** — qualify Bluetooth and fallback, interruption, audio focus, battery, screen-off behavior and foreground service safety.
4. **Native call management and dialer integration** — prioritize mandatory call control. Complete dialer eligibility, Telecom UI, recovery and emergency safeguards before requesting a role. Characterize call audio contention.
5. **Wake-word detection, voice intelligence and command execution** — benchmark multilingual accuracy, then add the registry, policy gates, duplicate suppression and feedback.
6. **Third-party call management** — qualify each provider and version independently. Enable only verified integration paths.
7. **Music and media management** — user preference, Spotify, state-aware session selection, inactive playback and volume.
8. **Device control and launcher** — aliases, locking, safe launch rules and explicit consent.
9. **Riding mode and voice verification** — manual opt-in, short commands, optional speaker verification and stationary safety tests.
10. **Integration, security audit and production release** — regression across supported APIs, offline audit, signed personal release and rollback guide.
