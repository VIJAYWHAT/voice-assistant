# FRIDAY feasibility report · Modules 01 and 02

**Scope.** Public platform contracts below give engineering expectations. For observed results see [progress](PROGRESS.md) and the [device registry](DEVICE_COMPATIBILITY.md). The release target remains 1.0.0. No phone-control voice path is verified. The first sections describe the retained Module 01 probes. Module 02 selection and evidence follows below.

## Highest priority — native calls

**Blocked** for real control in this module. The safe diagnostic is a read-only check of ROLE_DIALER availability and ownership plus unit-tested policy. No call objects, phone permissions, call UI, role requests or actions are registered. The current dialer remains responsible.

- [Default phone app](https://developer.android.com/develop/connectivity/telecom/dialer-app) and [InCallService](https://developer.android.com/reference/android/telecom/InCallService). For a phone replacement on this API range, implement ACTION_DIAL with and without tel data, a working keypad, a system-bindable InCallService guarded by BIND_INCALL_SERVICE, incoming and ongoing UI for all managed calls, reliable binding, notifications and recovery. Only then offer a user-initiated role request through [RoleManager](https://developer.android.com/reference/android/app/role/RoleManager) (API 29+). A role being available says nothing about this build qualifying.
- [Telecom Call](https://developer.android.com/reference/android/telecom/Call). Module 04 should track onCallAdded, removal and state callbacks. Immediately recheck details.state, target identity and role. Require a single STATE_RINGING target before answer(videoState) or reject(REJECT_REASON_DECLINED), and a verified supported STATE_ACTIVE target before disconnect(). Confirm changes by callback. Block stale, ambiguous, emergency or unresolved targets. No automatic actions.
- [Call notifications](https://developer.android.com/develop/ui/views/notifications/call-style) (API 31+) and [full-screen restrictions](https://developer.android.com/about/versions/14/behavior-changes-14#secure-fsi). Use the supported incoming-call surface, verify eligibility on Android 14+, and test locked, unlocked, DND and denied full-screen access. No keyguard dismissal. Preserve the preloaded emergency dialer and use TelecomManager.placeCall for a future default dialer. Never place an emergency test call. Restore the old phone app in Settings → Apps → Default apps → Phone app.
- [Input sharing](https://developer.android.com/media/platform/sharing-audio-input). Since Android 10 ordinary clients can get silence while higher-priority capture wins. Calls have priority. The dialer role alone does not establish simultaneous speech input. FRIDAY rejects non-normal modes and stops on silencing. No privileged call audio, output capture, phone-state inspection or voice uplink/downlink sources. A mode check cannot prove call identity. Voice disconnect during ongoing calls remains a high-risk open requirement.

## Third-party calling

[Core-Telecom](https://developer.android.com/develop/connectivity/telecom/voip-app/telecom) lets providers integrate calls. It does not make every self-managed call controllable by another app. [CallStyle](https://developer.android.com/develop/ui/views/notifications/call-style) can supply answer, decline or hang-up PendingIntents. Publication, visibility and allowed invocation depend on the provider, OS and current state. Do not infer support from a notification or localized label.

[Telegram upstream](https://github.com/DrKLO/Telegram/blob/master/TMessagesProj/src/main/java/org/telegram/messenger/voip/VoIPService.java) contains ConnectionService handling. Its use and controllability on this build remain unknown. The [Signal app manifest](https://github.com/signalapp/Signal-Android/blob/main/app/src/main/AndroidManifest.xml) alone cannot establish merged behavior. No verified consumer control contract for WhatsApp, Meet or Teams was established. See the [per-provider registry](DEVICE_COMPATIBILITY.md). No private APIs, notification scraping or UI tapping.

## Microphone and routing

**Implemented**, **Pending device testing**. [AudioRecord](https://developer.android.com/reference/android/media/AudioRecord) supplies level samples and current routing during capture. API 36+ can return multiple routes. API 35 uses the single route. [AudioRecordingConfiguration](https://developer.android.com/reference/android/media/AudioRecordingConfiguration#isClientSilenced()) can expose silencing (API 29+). A nonzero sample proves neither intelligibility nor device identity.

[Bluetooth communication routing](https://developer.android.com/develop/connectivity/bluetooth/ble-audio/audio-manager) and [AudioManager](https://developer.android.com/reference/android/media/AudioManager) support communication device selection from API 31. Prefer available SCO or LE headset devices, also request the matching input, observe the route and release selection on exit. Requests may be ignored for ordinary mic capture. A declined or lost route may use another input. Request built-in fallback after a previously observed route disappears or after 30 seconds without confirmation. A dead recorder stops and requires explicit retry. Check ongoing media effects and latency on the actual earbuds. There is no focus-stealing playback or persistent routing mode.

[Foreground service types](https://developer.android.com/develop/background-work/services/fgs/service-types#microphone) require the microphone type, RECORD_AUDIO and, for target 34+, the specific foreground permission. Start only through a visible user action. No background launch exemptions assumed. [Notification permission](https://developer.android.com/develop/ui/views/notifications/notification-permission) is a runtime grant from API 33. FRIDAY additionally requires visible notifications and requests immediate display. Android can kill the process, restrict capture or allow a notification to be dismissed. Inspect the in-app Stop control and Android active apps in recovery tests.

**Foreground-service start contract (review finding, code verified).** After [startForegroundService](https://developer.android.com/reference/android/content/Context#startForegroundService(android.content.Intent)), the service must call startForeground. If the service stops first, or startForeground throws, Android treats it as a contract violation and crashes the app. FRIDAY now rechecks microphone, notification and, for the Bluetooth test, Bluetooth access before starting the service. The service calls startForeground before any other check, including for a duplicate start. A residual risk remains if while-in-use microphone eligibility is lost between the tap and startForeground. Screen-off and locked capture on Android 15+ are expected to continue for a user-started microphone FGS, but this is **Pending device testing**. OEM power policies may still interrupt it.

[VoiceInteractionService](https://developer.android.com/reference/android/service/voice/VoiceInteractionService) is a future system-selected assistant entry point. A complete service, metadata and session UI would need eligibility testing and explicit user selection. Do not rely on it for background capture exemptions, hotword hardware or in-call access. Restore the old assistant through Default apps → Digital assistant app.

## Media and privacy

[MediaSessionManager](https://developer.android.com/reference/android/media/session/MediaSessionManager#getActiveSessions(android.content.ComponentName)) accepts an enabled notification listener for active sessions. [NotificationListenerService](https://developer.android.com/reference/android/service/notification/NotificationListenerService) provides an empty default filter from API 31. No notification body, metadata or title is used. [PlaybackState](https://developer.android.com/reference/android/media/session/PlaybackState) action bits gate manual play, resume, pause and skip requests. Refresh to check resulting playback. Spotify needs no developer key for Android session transport. With no session there is no supported generic start guarantee. Android may restrict listener access for sideloaded packages.

[Backup rules](https://developer.android.com/identity/data/autobackup) distinguish cloud and transfer paths on API 31+. Cloud and Android device transfers are excluded. FRIDAY has no matching iOS app and does not opt into API 36.1 cross-platform migration. Only local preferences and permission prompt history persist. No runtime network permission. See [permissions](PERMISSION_MATRIX.md).

## Original engine shortlist (Module 01)

Compare [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) (Apache 2.0 runtime, Android offline speech and keyword spotting) with [whisper.cpp](https://github.com/ggml-org/whisper.cpp) (MIT) using quantized multilingual [Whisper](https://github.com/openai/whisper) tiny/base candidates on demand. Start with a lightweight keyword spotter and measure false wakes, English/Tamil/Tanglish intent accuracy, peak RAM, cold start, real-time factor, heat and screen-off power. Verify each model’s license separately. At the first checkpoint no model had been downloaded or benchmarked.

## Dependency review

Versions are pinned in [the catalog](../gradle/libs.versions.toml). AGP 9.5.3 uses built-in Kotlin with the Compose compiler plugin 2.5.0. Gradle 9.7.1 distribution checksum is pinned. Review [minor SDK configuration](https://developer.android.com/build/gradle-build-overview) when upgrading.

| Family | Purpose | License |
|---|---|---|
| Gradle, Android Gradle Plugin, Kotlin compiler and Compose plugin | Build and compilation only | Apache 2.0 |
| Kotlin stdlib and Kotlinx coroutines Android | Runtime, worker cancellation and Flow | Apache 2.0 |
| AndroidX Compose BOM, Material 3, Activity Compose, Lifecycle runtime and ViewModel Compose | Version alignment, UI, activity and lifecycle | Apache 2.0 |
| AndroidX Test runner, JUnit extension, Compose UI test | Instrumentation only | Apache 2.0 |
| JUnit 4.13.2 | Local test framework | EPL 1.0 |
| Transitive AndroidX support, Guava listenablefuture, JetBrains annotations, JSpecify and Kotlinx | Framework, concurrency and annotations | Apache 2.0 |

Inspect `.\gradlew.bat :app:dependencies --configuration debugRuntimeClasspath` on upgrades. No analytics, advertising, tracking or remote crash SDK identified. No cloud SDK, API key or backend. Module 02 adds the native engine and local weights below.

## Module 02 selection and evidence

The comparison uses [sherpa-onnx Android and architecture support](https://github.com/k2-fsa/sherpa-onnx), its [Whisper integration](https://k2-fsa.github.io/sherpa/onnx/pretrained_models/whisper/index.html), [whisper.cpp](https://github.com/ggml-org/whisper.cpp), the [Whisper model card](https://github.com/openai/whisper), [Tamil language token](https://github.com/openai/whisper/blob/main/whisper/tokenizer.py), Android [SpeechRecognizer](https://developer.android.com/reference/android/speech/SpeechRecognizer) and [RecognizerIntent](https://developer.android.com/reference/android/speech/RecognizerIntent) documentation. Only the selected candidate was integrated and measured.

| Criterion | sherpa-onnx | whisper.cpp 1.9.6 | Android on-device service |
|---|---|---|---|
| Android 15+ / ARM64 | Android bindings and native runtime. Verify each AAR against this toolchain | CMake and NDK built locally for arm64-v8a. No Kotlin dependency change | Framework on-device methods from API 31. Availability varies by provider |
| English, Tamil, mixed speech | Model-specific. Multilingual Whisper via exported encoder and decoder is a candidate | Multilingual Tiny, en / ta / segment language detection. Mixed accuracy uncertain | Language models and switching depend on installed provider. No verified Tamil or mixed path here |
| Input / latency | Streaming available with other models. Whisper uses segments | One 16 kHz segment, greedy CPU decode. [Measured results](VOICE_LAB_TEST_RESULTS.md) | Provider may offer partial callbacks. Injected audio from API 33 depends on implementation |
| Size / memory | ONNX runtime, tokens and model pair. No APK or RAM estimate without a selected export | 32,152,673 bytes model plus one native library. Upstream unquantized Tiny memory estimate is not a device measurement | Framework has little APK overhead. Model storage and process memory are external and unknown |
| CPU, heat, battery | Depends on model and runtime. No benchmark | Three threads only during processing. No continuous inference. See fixture CPU and thermal observations. Battery unmeasured | Scheduling, latency and power are service-controlled and unmeasured |
| Maintenance, integration and cost | [Active upstream releases](https://github.com/k2-fsa/sherpa-onnx/releases). Apache 2.0 runtime, model licenses separate. No required hosted API | [Pinned upstream release](https://github.com/ggml-org/whisper.cpp/releases/tag/v1.9.6). JNI maintenance, [MIT runtime](https://github.com/ggml-org/whisper.cpp/blob/v1.9.6/LICENSE) and [MIT weights](https://github.com/openai/whisper/blob/main/LICENSE), no runtime fee | Maintained by Android and provider. No app API key. Provider terms vary |
| Offline guarantee | Local when all assets bundled | Local CPU, verified bundled weights, no network permission | Default recognizer can use servers. Offline preference alone is insufficient. No platform service invoked |

Selected whisper.cpp for deterministic local audio ownership, cancellation and a compact single multilingual model. The native implementation uses no networking, server target or external provider. The app verifies the model before native parsing and has no import surface. The APK packages MIT notices. ARM64 is intentional for the target device. No x86 or ChromeOS support was tested. The portable scripts and exact hashes are in [model setup](MODEL_SETUP.md).

The diagnostic service now checks a resumed Activity, live grants and busy ownership before foreground startup. It still promotes immediately, including duplicate starts. There remains a narrow OS eligibility race. See [foreground launch rules](https://developer.android.com/develop/background-work/services/fgs/launch) and [troubleshooting](https://developer.android.com/develop/background-work/services/fgs/troubleshooting). The separate foreground-only lab cancels capture on activity stop. Android interruption and Bluetooth behavior still need consented tests.

## Module 02 review · 21 December 2026

**Code and build verified.** Recognition is local: whisper.cpp 1.9.6 built from the pinned source, CPU-only (`use_gpu = false`), weights read from the APK asset buffer after a SHA-256 check. The packaged libfriday.so imports no socket, DNS or Android logging functions. An unused upstream fopen import remains. No SpeechRecognizer, RecognizerIntent or other platform/cloud recognizer is invoked. The runtime classpath is AndroidX, Kotlin and coroutines only. Licenses: whisper.cpp MIT, Whisper weights MIT, both packaged under assets/licenses. eSpeak NG (GPL-3.0-or-later) is a development tool for test fixtures only and is not in either APK's runtime code.

Limits confirmed by reading the engine: one segment per session, no partial results, no confidence value, detected language only in Auto mode. Forced English or Tamil is a hint, not a detection. Tanglish is not a Whisper language. Auto produced English or Japanese labels for the two synthetic mixed prompts, and Latin Tanglish aliases rarely match Whisper output. Each session loads and frees a fresh context. Load took 65–80 ms and post-decode process PSS was about 210–234 MiB on the Motorola in this run (thermal status 1). Repeated real microphone sessions, a leak test and battery remain unmeasured.

The review fixed a Voice Lab cancellation race and two minor issues. See [progress](PROGRESS.md#module-02-review--21-december-2026). Bluetooth capture still uses the MIC source with a requested communication device. Whether the earbud microphone is actually used is a Module 03 qualification item.
