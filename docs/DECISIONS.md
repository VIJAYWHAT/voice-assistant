# Decision record

| Decision | Reason and alternatives | Revisit when |
|---|---|---|
| Single app with domain, audio and platform packages | Enables isolated JVM policy testing without empty modules, Hilt or storage scaffolding | Multiple engines or independent build boundaries justify splitting |
| Compile 37.1, target 37, minimum 35 | Installed 37.0 failed AndroidX Compose 1.13.1 metadata checks. Added stable 37.1 build platform. Reducing the Compose version was unnecessary. No 37.1 runtime dependency intended. | Check API 35/36 and OEM behavior |
| AGP built-in Kotlin plus Compose compiler, Gradle wrapper and catalog | Reproducible versions. No separate Android Kotlin plugin or global Gradle needed. | Toolchain upgrades |
| Conditional policy classifications resolve to explicit decisions | No truthy fallback, implicit opt-in or permission inferred from a successful test | New conditions require new tests |
| One visible, user-started FGS for both mic tests | Same lifecycle across screen transitions. Require notification visibility even where the OS permits silent drawer operation. Avoid persistent or boot-start listening. | Physical test restrictions and teardown results |
| Prefer communication routing and verify actual capture route | Bluetooth playback is insufficient. Avoid legacy SCO calls, audio-mode ownership or telephony input. | Check Buds 4, wired and OEM fallback |
| No call role or control registration | An incomplete replacement could disrupt phone or emergency behavior. Legacy call shortcuts do not solve the role and concurrency requirements. | Module 05 compliant dialer and locked UI qualification |
| Empty notification listener for media | Avoid privileged access, notification parsing and external API keys. Manual controls bind one current token. | Provider-specific actions must receive separate review |
| No offline engine bundled | Model cost, multilingual accuracy and licensing need measurement. No cloud fallback. | Module 04 benchmarks |

Open questions include whether a normal app can reliably use the earbud input with music, whether lock and power policies interrupt capture, which providers publish usable call actions and whether any permitted voice path remains during an active call. These are release risks, not completed features.
