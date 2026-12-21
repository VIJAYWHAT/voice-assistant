# FRIDAY | V1 specification and module acceptance criteria

Source of truth supplied by the project owner. Sections retain the original numbering. See [progress](PROGRESS.md) for implementation status.

## 2. Project overview

Application name: FRIDAY

Full name: Fully Responsive Intelligent Digital Assistant for You

Tagline: Your device. Your voice. Your control.

Application ID: com.friday.assistant

Initial version: 0.1.0

Final V1 target: 1.0.0

Platform: Android only.

Minimum supported Android version: Android 15 (API 35).

Primary testing device: Motorola Edge 60 Pro.

User-reported device OS: Android 17. Verify the actual Android version and API level using device information when available.

Primary Bluetooth earbuds: OnePlus Nord Buds 4.

The application is for personal use and will be installed through APK sideloading. Google Play distribution is not required.

The application must not require root access.

ADB-assisted permissions may be considered only when supported, necessary, explicitly documented, and manually approved by the user.

## 3. Long-term application objective

Build a privacy-first, offline Android voice assistant capable of controlling supported device functions through natural voice commands.

The application must be modular, maintainable, extensible, and suitable for future integration with optional online AI services.

V1 must operate without an external AI API, backend server, cloud database, or internet permission.

Future online AI integration must remain separate from the offline phone-control functionality.

## 4. Final V1 functional requirements

### Voice assistant

- Default assistant name: FRIDAY.
- Default wake phrases: Hey Friday and Hi Friday.
- Support offline wake-word detection.
- Support offline speech recognition.
- English is the primary language.
- Tamil and Tanglish are additional languages.
- Support multiple natural phrases for each command.
- Use a local rule-based command-understanding engine.
- Provide a short beep after wake-word detection by default.
- Make audio feedback configurable.
- Support optional offline text-to-speech.
- Support optional offline speaker verification.
- Support configurable listening timeouts.
- Prevent accidental and repeated command execution.
- Never require an online LLM for basic phone controls.

### Audio and microphone

- Prefer the connected Bluetooth headset microphone.
- Fall back to the phone microphone when Bluetooth is unavailable.
- Handle Bluetooth connection and disconnection automatically.
- Support background and screen-off listening where Android permits.
- Respect Android audio focus and microphone concurrency restrictions.
- Detect microphone unavailability and report it accurately.
- Do not record telephone conversations.
- Do not permanently store raw microphone audio.

### Phone call management

- Detect supported incoming calls.
- Answer incoming calls.
- Reject incoming calls.
- Disconnect ongoing calls where supported.
- Support locked and unlocked device states.
- Support configurable wake-word-required and direct-command modes during incoming calls.
- Support becoming the default phone application if required.
- Provide a basic compliant dialer and necessary call interfaces.
- Preserve normal telephone functionality and emergency dialing behavior.
- Investigate microphone availability during ongoing calls.

Voice-controlled call management is a mandatory V1 objective and must receive priority during technical feasibility testing.

### Third-party calling applications

Investigate and support calling applications such as WhatsApp, Telegram, Signal, Google Meet, Microsoft Teams, and other compatible applications.

Use supported Android Telecom integration, documented notification actions, and official platform mechanisms where available.

Do not assume that all calling applications expose answer, reject, or disconnect functionality.

Maintain a per-application capability registry.

Report unsupported actions honestly.

Do not implement brittle coordinate-based screen tapping, private API hooks, hidden APIs, or lock-screen bypasses.

### Music and media controls

- Spotify is the default preferred music application.
- Allow users to select another installed music application.
- Detect available media sessions.
- Play music.
- Pause music.
- Resume paused music.
- Play the next track.
- Play the previous track.
- Increase volume.
- Decrease volume.
- Support playback control while the device is locked.
- Attempt to start playback from an inactive music application only through supported mechanisms.
- Respect the selected music application and current media state.
- Do not require a Spotify developer API key for basic Android media-session controls.

### Device controls

- Open installed applications using voice commands.
- Support application name aliases.
- Lock the device using supported Android mechanisms.
- Never unlock the device.
- Never bypass PIN, password, biometric authentication, or Android lock-screen security.
- Never expose protected application content while the device is locked.
- Allow conditional locked-screen application launching only when supported by Android and permitted by the security policy.

## 5. Operating modes

Implement the architecture to support three future operating modes.

### Standby mode

Continuous listening is disabled. The assistant can be manually activated.

### Normal mode

Default operating mode.

Balance battery consumption and responsiveness using lightweight wake-word detection and on-demand speech recognition.

### Riding mode

Manually activated by the user before travelling.

Prioritize continuous listening where Android permits, Bluetooth microphone input, phone microphone fallback, short voice commands, call controls, music controls, and minimal audio feedback.

Avoid requiring screen interaction during riding.

Riding mode must never bypass Android security restrictions.

Full operating-mode implementation belongs to later modules.

## 6. Security and permission matrix

The following table defines the intended application-level authorization policy.

| Voice action | Unlocked | Locked |
|---|---|---|
| Answer incoming call | Allowed | Allowed |
| Reject incoming call | Allowed | Allowed |
| End ongoing call | Conditional | Conditional |
| Play music from inactive app | Allowed | Allowed |
| Pause playing music | Allowed | Allowed |
| Resume paused music | Allowed | Allowed |
| Next/previous song | Allowed | Allowed |
| Volume while music playing | Allowed | Allowed |
| Volume while music paused | Allowed | Conditional |
| Open other applications | Allowed | Conditional |
| Lock device | Allowed | Blocked |
| Unlock device | Blocked | Blocked |
| Change assistant settings | Allowed | Blocked |
| Access private information | Blocked | Blocked |

Allowed means the application security policy permits an attempt, not that Android guarantees successful execution.

Conditional actions must have explicit capability and state checks.

Additional rules:

- Locked-screen volume adjustment while music is paused must be disabled by default.
- Answer and reject commands require a verified incoming call.
- Disconnect commands require a verified active call.
- Locked-screen application launching must not bypass authentication or expose protected content.
- All unknown commands and unresolved security conditions must fail safely.
- Device state must be checked immediately before executing a command.
- All future command handlers must pass through a centralized security policy engine.

## 7. Privacy and security requirements

Privacy is a mandatory architectural requirement.

- Do not include INTERNET permission in the V1 application manifest or merged manifest.
- Do not use analytics, advertising, tracking, or remote crash reporting SDKs.
- Do not transmit personal data.
- Do not upload voice recordings or transcripts.
- Do not permanently store raw microphone audio.
- Do not record telephone conversations.
- Do not request unnecessary permissions.
- Do not access messages, contacts, photographs, files, location, or other private information unless a separately approved future feature explicitly requires it.
- Do not use root access.
- Do not use hidden Android APIs.
- Do not bypass Android security mechanisms.
- Use official Android APIs and documented integration mechanisms.
- Use local application-private storage.
- Disable cloud backup of sensitive application data and verify applicable Android backup and data-extraction rules.
- Keep diagnostic logs free from phone numbers, contact names, message content, raw transcripts, and other sensitive information.
- Provide a visible microphone-listening status.
- Provide an immediate stop-listening control.
- Request permissions only when required.
- Explain the purpose of every sensitive permission.
- Gracefully handle permission denial and revocation.

Build-time internet access for Gradle dependencies or approved model acquisition is acceptable. Runtime internet access for FRIDAY V1 is not acceptable.

Future online AI integrations must be separately approved and must not automatically receive private device data.

## 8. Technology stack

Use native Android development.

Preferred technologies:

- Kotlin.
- Jetpack Compose.
- Material 3.
- Gradle Kotlin DSL.
- Gradle Version Catalog.
- Modular Clean Architecture.
- MVVM.
- Kotlin Coroutines and Flow.
- Hilt for dependency injection when justified.
- Jetpack DataStore for local preferences.
- Room only when persistent structured data is required.
- Android Telecom and InCallService for supported call management.
- Android MediaSession and MediaController for supported media controls.
- AudioManager and AudioRecord for audio management.
- DevicePolicyManager for supported device locking.
- Foreground services for microphone processing where permitted.
- JUnit and Compose UI testing.

Evaluate sherpa-onnx and suitable multilingual Whisper-based implementations for future offline voice recognition.

Do not integrate heavyweight speech-recognition models in Module 01.

Use compatible stable dependency versions verified against the available Android SDK, JDK, Gradle, Android Gradle Plugin, and Kotlin toolchain.

Do not invent dependency versions or Android APIs.

Set minSdk to API 35. Select a supported compileSdk and targetSdk appropriate for the available stable toolchain. Document the selected versions and any limitations regarding Android 17 testing.

Prefer free and open-source dependencies with suitable licenses.

## 9. Architecture requirements

Use a modular architecture with clear separation of responsibilities.

Planned layers:

- Application and UI layer.
- Audio engine.
- Offline voice engine.
- Command normalization and intent recognition.
- Command registry and router.
- Centralized security policy engine.
- Android capability detection.
- Feature-specific command executors.
- Local settings and storage.
- Optional future AI provider interfaces.

Voice recognition must never directly execute device actions.

All future voice commands must follow this flow:

Audio input → Wake-word detection → Speech recognition → Command parsing → Security validation → Capability validation → Feature executor → Result feedback.

Use interfaces for platform-dependent components.

Separate pure business logic from Android framework integrations so that security and command rules can be unit tested.

Avoid unnecessary abstractions, premature optimization, and excessive empty Gradle modules.

Create modules progressively as functionality is implemented.

## 10. Complete development roadmap

The project will be developed in the following sequence:

1. Project Foundation and Technical Feasibility.
2. Core UI, Permission Management and Offline Speech Recognition Lab.
3. Audio and Background Listening Engine.
4. Native Call Management and Dialer Integration.
5. Wake-word Detection, Voice Intelligence and Command Execution.
6. Third-Party Call Management.
7. Music and Media Management.
8. Device Control and Application Launcher.
9. Riding Mode and Optional Voice Verification.
10. Integration, Security Audit, and Production Release.

## 11. Module 02 scope · 0.2.0

The owner moved initial multilingual recognition to Module 02 and native calls to Module 04. This sequence supersedes the original roadmap. See [development plan](DEVELOPMENT_PLAN.md).

- Preserve Module 01 diagnostics, review fixes, grants and centralized security. Provide Home, Voice Lab, Permissions, Diagnostics and Settings, accessible navigation, current state and immediate Stop.
- Store only private preferences and permission prompt history. Future preferences do not activate functionality. No transcript or audio persistence.
- Bundle verified multilingual offline speech, share microphone ownership, bound clips and run inference off the UI thread. Provide phone and headset selection, cancellation and honest routing, state and latency reporting.
- Display original output. Evaluate English, Tamil and mixed speech separately. Typed and spoken previews must reject unknown, negated and conflicting commands and never invoke actions.
- Verify the existing APK upgrade, ARM64 packaging, privacy, build, lint, unit and device tests. Separate fixture evidence from manual microphone results. Stop before Module 03.

## 12. Historical implementation scope — Module 01

Implement only Project Foundation and Technical Feasibility.

### Task A: Environment inspection

Inspect the current workspace and determine:

- Existing project files.
- Git repository status.
- Installed JDK.
- Android SDK availability.
- Gradle availability.
- Supported Android SDK platforms.
- ADB availability.
- Connected Android devices, if any.
- Available build and testing capabilities.

If required tools are unavailable, document the exact missing prerequisites and provide installation instructions.

Do not claim successful builds or device tests that have not actually been performed.

### Task B: Project initialization

Create a buildable native Kotlin Android application.

Configure:

- Gradle wrapper.
- Kotlin DSL build files.
- Version catalog.
- Application ID.
- Minimum SDK.
- Compatible compile and target SDK versions.
- Debug build configuration.
- Initial release configuration without committed signing secrets.
- Git ignore rules.
- Basic unit and instrumentation test configuration.

Initialize Git if appropriate.

Preserve existing user files and uncommitted changes.

### Task C: Initial application architecture

Create the minimum necessary project structure for:

- Application entry point.
- Shared models.
- Capability detection.
- Permission handling.
- Security policy contracts.
- Diagnostic UI.
- Android platform adapters.
- Local settings if required.

Do not create large amounts of unused placeholder code.

Implement a pure Kotlin representation of command authorization decisions:

- Allowed.
- Blocked.
- Conditional.

Represent relevant device states, call states, media states, permissions, and capability availability.

Implement and unit test the foundational security rules defined in the permission matrix.

Conditional rules must fail safely when required information is unavailable.

### Task D: Diagnostic dashboard

Create a simple futuristic dark-theme diagnostic dashboard using Jetpack Compose and Material 3.

Suggested colors:

- Background: #080F19.
- Surface: #102330.
- Primary accent: #22D3EE.
- Primary text: #E2E8F0.
- Secondary text: #94A3B8.

The interface should display:

- Application name and version.
- Device manufacturer and model.
- Android version and API level.
- Microphone permission status.
- Bluetooth permission status.
- Connected audio input devices where available.
- Active audio input route when observable.
- Notification listener access status.
- Default dialer role status.
- Default assistant role status.
- Device administrator status.
- Current lock state when observable.
- Media session availability.
- Foreground service status.
- Diagnostic test results.

Use clear capability states:

- Available.
- Permission required.
- Role required.
- Unsupported.
- Not tested.
- Passed.
- Failed.

Do not show simulated data as real device information.

Do not implement the complete production dashboard or settings UI yet.

### Task E: Permission feasibility

Investigate and implement only the permissions needed for the Module 01 diagnostic features.

Evaluate the applicable requirements for:

- RECORD_AUDIO.
- BLUETOOTH_CONNECT.
- POST_NOTIFICATIONS.
- FOREGROUND_SERVICE.
- FOREGROUND_SERVICE_MICROPHONE.
- Notification listener service authorization.
- Default dialer role.
- Default digital assistant role.
- Device administrator authorization.

Add other permissions only when justified by an implemented diagnostic capability.

Do not request all permissions automatically.

Provide user-initiated controls to request or open the relevant authorization settings.

Clearly explain that Android roles and special access permissions cannot necessarily be granted through normal runtime permission dialogs.

Do not automatically change the default dialer or assistant application.

### Task F: Microphone and Bluetooth feasibility

Implement a minimal diagnostic audio-capture prototype using supported Android APIs.

Provide:

- Start microphone test.
- Stop microphone test.
- Available input device information.
- Active input route information when available.
- Audio capture status.
- Simple real-time audio-level indication.
- Error and interruption reporting.

Process audio in memory only.

Do not save or transmit recordings.

Investigate supported Bluetooth microphone routing for OnePlus Nord Buds 4 and other compatible headsets.

Test or document how to test:

- Phone microphone capture.
- Bluetooth microphone capture.
- Bluetooth disconnection and fallback.
- Microphone access during music playback.
- Screen-locked capture.
- Screen-off capture.
- Microphone interruption during incoming and ongoing calls.

Do not assume that a connected Bluetooth output device guarantees Bluetooth microphone input.

### Task G: Background listening feasibility

Implement a minimal user-started microphone foreground-service prototype where supported.

Include:

- Correct service declaration and foreground service type.
- Visible foreground notification.
- Explicit start and stop controls.
- Safe service lifecycle handling.
- Microphone resource cleanup.
- Handling of permission revocation.
- Error reporting when background restrictions prevent operation.

Investigate the default digital assistant role and VoiceInteractionService as possible future approaches.

Do not implement continuous wake-word recognition yet.

Do not attempt to bypass background microphone restrictions.

### Task H: Native call-control feasibility

This is a high-priority feasibility task.

Review official Android Telecom documentation and supported APIs for:

- Default dialer role eligibility.
- InCallService.
- Incoming-call state.
- Answering calls.
- Rejecting calls.
- Disconnecting active calls.
- Lock-screen call behavior.
- Microphone availability during ongoing calls.
- Emergency dialing requirements.

Implement the smallest safe, testable call-control prototype.

If the prototype requires becoming the default dialer, provide the required basic dialer and compliant incoming/ongoing call handling before requesting the role.

Do not register an incomplete dialer that could interfere with normal telephone functionality.

Provide user-initiated diagnostic call actions only when an appropriate call exists.

Do not automatically answer, reject, disconnect, or place calls.

Document how the user can restore the original default dialer.

If full role eligibility cannot safely be completed in this module, document the blocker and isolate the remaining work for Module 04. Do not pretend that call control has been verified.

### Task I: Third-party call feasibility

Investigate whether supported calling applications expose:

- Android Telecom call integration.
- Incoming-call notifications.
- Documented answer/reject notification actions.
- Ongoing-call controls.
- Other official integration mechanisms.

Create a compatibility table for:

- Native SIM calls.
- WhatsApp.
- Telegram.
- Signal.
- Google Meet.
- Microsoft Teams.
- Other calling applications.

Record incoming-call detection, answer, reject, disconnect, lock-screen support, microphone access, required permissions, and verification status.

Do not implement unsupported generic call-control workarounds.

Mark applications as untested when they are not installed or cannot be verified.

Full third-party call implementation belongs to Module 06.

### Task J: Media-control feasibility

Implement a minimal media-session diagnostic using supported Android APIs.

Provide:

- Notification listener authorization status.
- Available media-session detection.
- Media application package identification.
- Playback-state detection.
- Supported media-action information.

If safe and available, provide user-initiated play, pause, next, and previous diagnostic actions.

Investigate Spotify compatibility without requiring an external API key.

Do not implement the complete music-control feature yet.

Do not read or retain unrelated notification content.

### Task K: Security and dependency verification

Verify:

- No INTERNET permission in the merged application manifest.
- No analytics or tracking dependencies.
- No unnecessary sensitive permissions.
- No root-dependent functionality.
- No hidden Android APIs.
- No raw audio persistence.
- No sensitive diagnostic logging.
- No committed credentials or signing keys.
- No unauthorized lock-screen bypasses.

Document the licenses and purposes of introduced dependencies.

Use official Android documentation for technical feasibility decisions. Record source URLs and relevant API-level restrictions in FEASIBILITY_REPORT.md.

Clearly distinguish documentation-based expectations from observed device-test results.

## 13. Testing requirements

Create unit tests for the initial security policy and capability-state handling.

At minimum, test:

- Answering is blocked when no incoming call exists.
- Rejecting is blocked when no incoming call exists.
- Disconnecting is blocked when no active call exists.
- Device unlocking is always blocked.
- Private information access is always blocked.
- Settings changes are blocked while locked.
- Locked-screen application launching requires explicit supported conditions.
- Locked-screen paused-media volume adjustment is blocked by default.
- Unknown commands fail safely.
- Missing permissions prevent execution.
- Unsupported capabilities prevent execution.
- Conditional actions fail safely when state is unknown.

Create basic application launch and diagnostic-screen tests where the environment permits.

Run the applicable Gradle build, unit test, and lint commands.

Attempt instrumentation tests only if an appropriate emulator or physical device is available.

Do not fabricate test results.
