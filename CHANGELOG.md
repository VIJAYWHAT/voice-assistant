# Changelog

## Unreleased · 2026-12-18 · Module 01 review

- Fixed a possible crash: a mic test whose notification check failed stopped the service before it called startForeground. The start helper now rechecks live access before starting, and the service answers every start, duplicates included, with startForeground before it stops.
- Fixed a race that could leave the dashboard showing a running test, with no Start buttons, after the service had stopped. Capture status is now published on the main thread and cancelled with the service.
- A cancelled capture job no longer calls stopSelf, so it cannot stop a test that was restarted quickly.
- Allow notifications now opens the app's notification settings when the permission is granted but notifications or the channel are blocked. The runtime dialog cannot fix that state.
- The dashboard no longer says tests continue with the screen off. That claim is unverified. Native call control now reads Unsupported (blocked until Module 05), not Not tested.
- Instrumentation test extended to check the native call control reading. Passed on Motorola Edge 60 Pro (Android 17), 3 of 3. Manual microphone and regression checks remain pending.

## 0.1.0 · 2026-12-18 · Module 01

- Created the Kotlin/Compose project, Gradle wrapper, version catalog, debug APK and unsigned release configuration.
- Added a local diagnostic dashboard, explicit permission controls, Bluetooth and system capability checks, an in-memory microphone foreground test and manual media-session controls.
- Added a pure Kotlin policy gate, 14 JVM tests and three Compose instrumentation tests.
- Recorded the V1 specification, architecture, permission boundaries, feasibility decisions, device observations and test plan.
- Verified installation, launch, permission gating and dashboard navigation on Motorola Edge 60 Pro running Android 17. Live microphone, headset, media and call tests remain open.
