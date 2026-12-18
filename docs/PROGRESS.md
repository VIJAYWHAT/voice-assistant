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

## Remaining work

- **Pending device testing** — [manual checklist](TEST_PLAN.md) for consented microphone use, Bluetooth input and fallback, music coexistence, screen-off and lock, notifications, interruptions, revocation, Spotify transport and offline operation. API 35 and 36 coverage remains open. No grant or actual capture was needed for the automated tests.
- **Blocked** — live native call control until Module 05 has a complete and qualified dialer. No third-party call action verified. See [feasibility](FEASIBILITY_REPORT.md) and [compatibility](DEVICE_COMPATIBILITY.md).
- **Unsupported** — unlocking, bypassing Android security, conversation recording and generic screen automation. No substitute is planned.
- **Next** — Module 02, Core UI and Permission Management, can proceed when requested. Prioritize denials, special-access guidance, revocation, reliable stop affordances and accessibility. Keep the stationary call and audio experiments open before committing to voice-control behavior.
