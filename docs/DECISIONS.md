# Decision record

| Decision | Reason and alternatives | Revisit when |
|---|---|---|
| Single app with domain, audio and platform packages | Enables isolated JVM policy testing without empty modules, Hilt or storage scaffolding | Multiple engines or independent build boundaries justify splitting |
| Compile 37.1, target 37, minimum 35 | Installed 37.0 failed AndroidX Compose 1.13.1 metadata checks. Added stable 37.1 build platform. Reducing the Compose version was unnecessary. No 37.1 runtime dependency intended. | Check API 35/36 and OEM behavior |
| AGP built-in Kotlin plus Compose compiler, Gradle wrapper and catalog | Reproducible versions. No separate Android Kotlin plugin or global Gradle needed. | Toolchain upgrades |
| Conditional policy classifications resolve to explicit decisions | No truthy fallback, implicit opt-in or permission inferred from a successful test | New conditions require new tests |
| One visible, user-started FGS for both mic tests | Same lifecycle across screen transitions. Require notification visibility even where the OS permits silent drawer operation. Avoid persistent or boot-start listening. | Physical test restrictions and teardown results |
| Prefer communication routing and verify actual capture route | Bluetooth playback is insufficient. Avoid legacy SCO calls, audio-mode ownership or telephony input. | Check Buds 4, wired and OEM fallback |
| No call role or control registration | An incomplete replacement could disrupt phone or emergency behavior. Legacy call shortcuts do not solve the role and concurrency requirements. | Module 04 compliant dialer and locked UI qualification |
| Empty notification listener for media | Avoid privileged access, notification parsing and external API keys. Manual controls bind one current token. | Provider-specific actions must receive separate review |
| Module 02 supersedes the initial model deferral | The owner moved recognition earlier and prioritized the native dialer for Module 04. Module 05 now owns wake detection and execution. | [Roadmap](DEVELOPMENT_PLAN.md) |
| Whisper Tiny Q5_1 via whisper.cpp | Single 32.15 MB verified model, local PCM, ARM64 CPU and language selection. Platform service capabilities vary. sherpa-onnx remains a candidate for later streaming. | Real bilingual accuracy, memory, power and latency |
| Bundle at build time | No storage picker, private copies or runtime network. Cost is larger APK and an update to change models. | Evaluate optional verified import only if multiple models become necessary |
| Foreground-only Voice Lab | No service required for short manual clips. Existing diagnostic foreground service remains independent and now shares a non-waiting input lock. | Module 03 |
| SharedPreferences with StateFlow | Small fixed settings allowlist, no new persistence dependency. DataStore would suit a larger asynchronous store. | Multi-process access or migration needs |
| Closed command grammar | Exact aliases and a known app list reject ambiguous tails. False negatives are preferable to unsafe guesses. No executors receive previews. | Add independently tested phrases after field trials |

Open questions include whether a normal app can reliably use the earbud input with music, whether lock and power policies interrupt capture, which providers publish usable call actions and whether any permitted voice path remains during an active call. These are release risks, not completed features.
