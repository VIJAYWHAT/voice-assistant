# Module 02 checkpoint · 18 December 2026

**Implemented** and **Build verified** for FRIDAY 0.2.0 (code 2). **Device verified** for in-place upgrade, launch, selected UI behaviors, synthetic inference and controlled cancellation. **Pending device testing** for actual spoken accuracy and microphone hardware. Module 03 has not started.

## Baseline

Started from clean main at 7aeba2e, including the Module 01 review fixes. Re-read project instructions, architecture, policy, Kotlin, Gradle, tests and the review. Rebuilt 0.1.0 offline and explicitly reran the JVM task. Baseline 14/14, lint clean, no INTERNET in merged applications or APK. Baseline APK 33,348,157 bytes. The older 33,233,705-byte entry below predates the review. The reviewed version is the comparison baseline. No dependency downgrades or upgrades. The existing FGS start, main-thread updates, cancellation and blocked-channel protections are retained. Added a resumed-activity check before service startup. Loss of while-in-use eligibility immediately after checking remains a residual OS risk.

## Changes and evidence

- **Implemented** — five Compose destinations, private settings, centralized permission controls, visible Stop, mutually exclusive mic access, local segment recognition, typed and recognized previews, on-demand model check, ARM64 JNI and build helper. Voice Lab is foreground-only. No voice execution. The original 14 policy tests and three diagnostic UI tests are retained, with navigation adjusted for the new screens.
- **Build verified** — ran `.\gradlew.bat assembleDebug assembleDebugAndroidTest testDebugUnitTest :app:processReleaseMainManifest lintDebug --offline --continue`. Final suite build successful. [31 JVM tests](../app/build/reports/tests/testDebugUnitTest/index.html) passed (17 lab and 14 policy). [Lint](../app/build/reports/lint-results-debug.html) reported zero errors and one ChromeOS x86-64 ABI warning. ARM64 is intentional. NDK 28.2.13676358 and CMake 3.22.1 compile whisper.cpp 1.9.6. Gradle, Kotlin, AGP, Android SDK and JDK remain as below.
- **Privacy** — reviewed debug, test and release merged manifests plus aapt2 packaged permissions. No INTERNET. No added sensitive permissions, analytics or tracking. Backup and extraction restrictions retained. APK contains the verified model, ARM64 library and MIT notices. Only the test APK has synthetic PCM. No ADB permission changes, role changes, calls or real mic activation. Settings are persisted separately from transcripts.
- **Device verified** — Motorola edge 60 pro, API 37, arm64-v8a. Installed over com.friday.assistant with adb -d install -r. Existing grants for microphone, notifications and Bluetooth retained. AndroidJUnitRunner returned OK (11 tests) in 44.962 s. Includes activity recreation with a restored preference, manual text preview, controlled UI results, a test input through the real engine, clip zeroing and cancellation. Only the test package was removed. Final cold launch 1,464 ms, one observation.
- **Recognition risk** — [synthetic inference evidence](VOICE_LAB_TEST_RESULTS.md). Only 1/9 distinct prompts produced the intended preview. This is an evaluation build. Do not use for call or device decisions.
- **Artifact** — [debug APK](../app/build/outputs/apk/debug/app-debug.apk) 67,602,985 bytes. v2 signature verified and zipalign 16 KiB check passed. SHA-256 593D83E9032E670A11EDFE6AF2C89548DCFE8758C386442D2F99C13F58F1D507.

## Remaining and next

Run the [stationary manual checks](TEST_PLAN.md) with consent for English, Tamil and Tanglish, phone input, Bluetooth and fallback, channel blocking, screen-off service, revocation, offline mode and Spotify. API 35 and 36 have no device coverage. Native call control remains **Unsupported** until the qualified dialer in Module 04. Proceed to Module 03 for audio lifecycle work when requested. Keep voice execution disabled until independent tests support it.

---

# Module 01 checkpoint · 18 December 2026

**Implemented** for the foundation scope. **Build verified** for the debug APK. **Device verified** for installation, launch and three dashboard tests. This is a development build. No later module has been started.

## Environment

The initial workspace contained only a Git repository on main with no commits or pending files. No global Gradle executable was found. Used a locally cached distribution to generate the wrapper. No local Android virtual device was listed. USB ADB initially showed no target, then detected the authorized Motorola. No device serial is stored here.

| Tool | Observed or selected |
|---|---|
| Windows / JDK | Windows host, Microsoft OpenJDK 21.0.10, JVM 17 bytecode |
| SDK | D:\Program_Files\Sdk. Platforms 28 through 36 and 37.0 originally present. Build Tools include 35.0.0, 36.0.0, 37.0.0. |
| SDK change | Added Google platform 37.1 revision 1 for Compose, verified archive SHA-1 62aeba1ec09c2b1fdf888e79549daf678fa0d75f against the repository index and registered local package metadata from that index. A redundant installer attempt was stopped. An unused android-37.1-2 installer marker may remain. |
| Build | Gradle 9.7.1, AGP 9.5.3, Kotlin/Compose plugin 2.5.0, BOM 2026.12.00. Compile 37.1, target 37, min 35. |
| ADB | Platform Tools 34.0.5, USB target motorola edge 60 pro, Android 17, API 37, full SDK 37.0. |

## Evidence

The initial 37.0 build failed AAR metadata validation. Platform 37.1 resolved it. Lint identified a local Windows path escape, a Bluetooth constant type and an invalid optional transfer section. Corrected all three and reran the build. The final local command used cached dependencies.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest assembleDebugAndroidTest :app:processReleaseMainManifest lintDebug --offline --continue
adb -d install -r app\build\outputs\apk\debug\app-debug.apk
adb -d install -r -t app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb -d shell am instrument -w com.friday.assistant.test/androidx.test.runner.AndroidJUnitRunner
adb -d shell am start -W -n com.friday.assistant/.MainActivity
```

| Check | Observation |
|---|---|
| Debug app and test APKs | Build verified. Final Gradle run successful, 88 tasks. No production signing or release distribution. |
| Policy and capability tests | 14 passed, 0 failures, 0 errors, 0 skipped. [Local report](../app/build/reports/tests/testDebugUnitTest/index.html) |
| Debug lint | No issues found. [Local report](../app/build/reports/lint-results-debug.html) |
| Instrumentation | Device verified. AndroidJUnitRunner returned OK (3 tests) in 2.976 seconds on the final build. Idle launch, permission-based button states, Android version and Media tab checked. Removed only the temporary test package afterward. |
| Launch | Device verified. Successful cold launch after the final run, 636 ms reported by am start -W. A single observation, not a benchmark. The debug app remains installed. |
| Privacy | No INTERNET in either merged app manifest or packaged APK. Both merged manifests disable backup. Reviewed source, runtime dependency groups, permission set, non-exported services, audio buffer disposal and Git exclusions. No analytics, sensitive logging, hidden API, root, credentials or raw recording storage found. No runtime permission or role was granted by ADB. |
| Artifact | [Debug APK](../app/build/outputs/apk/debug/app-debug.apk), 33,233,705 bytes. apksigner verified v2. SHA-256 989F6911035AFCD7E6D524905E75B5CE3EAA4617D6324D90006261D654FF5DDE. Rebuilding can change the digest. |

## Module 01 review · 18 December 2026

A security and architecture review of the committed Module 01 code (commit 7464124) against the requirements. No Module 02 work. Evidence levels are kept apart below.

**Code verified** (source reading only):

| Finding | Severity | Status |
|---|---|---|
| MicService called stopSelf before startForeground when notifications were blocked. After startForegroundService, Android crashes an app whose service stops before calling startForeground. | High: crash | Fixed. Live access is rechecked in MicService.start. startForeground runs before the notification check, and again for a duplicate start. |
| A capture update written from the IO thread could land after onDestroy, leaving `running = true`. The UI would then show Stop and hide the Start buttons until the process restarts. | Medium: stuck UI | Fixed. Updates are posted to the service's main scope, which onDestroy cancels. |
| The capture job's finally block called stopSelf even after cancellation by onDestroy | Low | Fixed. Only called when not cancelled. |
| Allow notifications re-requested an already-granted permission when only the app or channel was blocked, so it did nothing | Medium: denial handling | Fixed. It now opens the app's notification settings. |
| The UI said "Tests continue with the screen off" with no device evidence | Accuracy | Fixed. The UI now says this is unverified. |
| Native call control read "Not tested" although it is blocked by design | Accuracy | Fixed. It now reads Unsupported, with a dialer note (now Module 04). |
| A startForeground SecurityException (for example, the while-in-use state lost between tap and start) can still end in Android's startForeground crash | Residual | Platform behavior. The window is narrowed by the prechecks. Record it if it is ever observed. |
| Media dispatch and session reads make binder calls on the main thread | Low | Not changed. No observed ANR. Revisit in Module 07. |

Reviewed with no defect found: the policy gate (fails closed on unknown lock, permission, capability or condition), AudioRecord release and communication-device clearing in nested finally blocks, the Bluetooth fallback logic, the non-exported services, backup and extraction rules, and the absence of hidden APIs, root, logging and persistence.

**Build verified** (host, `--offline`, cached dependencies):

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest :app:processReleaseMainManifest --offline --continue
```

| Check | Result |
|---|---|
| Gradle | BUILD SUCCESSFUL. 88 tasks. Baseline before the fixes also succeeded. |
| Unit tests | 14 run, 0 failures, 0 errors, 0 skipped |
| Lint (debug) | 0 issues |
| Merged manifests (debug, release, androidTest) and aapt2 on the APK | No INTERNET. Permissions: RECORD_AUDIO, BLUETOOTH_CONNECT, MODIFY_AUDIO_SETTINGS, POST_NOTIFICATIONS, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MICROPHONE and AndroidX's app-scoped DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. allowBackup false. Exported: MainActivity (launcher) and ProfileInstallReceiver (guarded by DUMP). |
| Debug APK | app/build/outputs/apk/debug/app-debug.apk, 33,348,157 bytes. apksigner verifies v2. SHA-256 bd8cba5c440d42494139595301d5a93e03128e0674aebc88d0f9c1965e0031b6. minSdk 35, targetSdk 37. |

**Device verified** (with the user's approval, Motorola edge 60 pro, Android 17, API 37, over USB ADB):

| Check | Result |
|---|---|
| Install of the rebuilt debug APK and test APK | Success for both, using `adb -d install -r`, without uninstalling first, so existing grants were kept |
| Instrumentation (`am instrument -w com.friday.assistant.test/androidx.test.runner.AndroidJUnitRunner`) | OK, 3 tests in 2.982 s. Includes the new Native call control: Unsupported assertion. Microphone, notification and Bluetooth permissions were already granted by the user on the primary user, so the enabled-button path was the one exercised. No grants were changed by ADB. |
| Launch (`am start -W`) | Status ok, WARM launch, TotalTime 479 ms. One observation, not a benchmark. |
| Crash buffer | No FRIDAY entries |
| Cleanup | Removed only the test package. The debug app remains installed. |

Not device verified: the fixed start and stop paths when used by hand (TEST_PLAN steps 4, 5, 9, 12, 18 and 21–25), any actual capture, Bluetooth, screen-off, calls, media and offline checks.

## Remaining work at the end of Module 01 (historical)

- **Pending device testing** — [manual checklist](TEST_PLAN.md) for consented microphone use, Bluetooth input and fallback, music coexistence, screen-off and lock, notifications, interruptions, revocation, Spotify transport and offline operation. API 35 and 36 coverage remains open. No grant or actual capture was needed for the automated tests.
- **Blocked** — live native call control until Module 04 has a complete and qualified dialer. No third-party call action verified. See [feasibility](FEASIBILITY_REPORT.md) and [compatibility](DEVICE_COMPATIBILITY.md).
- **Unsupported** — unlocking, bypassing Android security, conversation recording and generic screen automation. No substitute is planned.
- **At that checkpoint** — Module 02 was next. See the updated project status above. Prioritize denials, special-access guidance, revocation, reliable stop affordances and accessibility. Keep the stationary call and audio experiments open before committing to voice-control behavior.
