# FRIDAY · 0.2.0

**Fully Responsive Intelligent Digital Assistant for You**  
Your device. Your voice. Your control.

FRIDAY is at **Module 02 — Core UI, Permission Management and Offline Speech Recognition Lab**. This ARM64 build supports Android 15 and newer. The eventual goal is offline voice control. No API key, subscription, root or backend is needed.

- **Home** shows current readiness and links to the other screens.
- **Voice Lab** turns a short recording into text offline. Both typed and spoken phrases can be previewed. No preview executes an action.
- **Access** opens Permissions. Grant only what you use.
- **Tests** opens Diagnostics. Audio, Device and Media preserve the manual tests. Only manual media buttons send actual transport requests.
- **Settings** saves local preferences. Future features are labeled and inactive.

See [speech behavior](docs/SPEECH_RECOGNITION.md), [model setup](docs/MODEL_SETUP.md) and [measured accuracy](docs/VOICE_LAB_TEST_RESULTS.md).

Wake detection, voice execution, calling, persistent listening, app launching, device locking and riding mode are future work. See [actual test results](docs/PROGRESS.md), [device compatibility](docs/DEVICE_COMPATIBILITY.md) and the [feasibility report](docs/FEASIBILITY_REPORT.md).

## Set up on Windows

1. Install [Android Studio](https://developer.android.com/studio) with Android SDK and Platform Tools. Use a current stable release supporting Android Gradle Plugin 9.5.3. In **Tools → SDK Manager** enable Show Package Details. Install Android SDK Platform 37.1, Build Tools 37.0.0 and Platform Tools. Gradle may also install its default Build Tools version. Accept the SDK licenses in Android Studio.
2. Use JDK 21 for Gradle. Set JAVA_HOME to the JDK directory and add its bin directory to PATH. Select the same JDK in Settings → Build, Execution, Deployment → Build Tools → Gradle. Kotlin targets JVM 17. No global Gradle install is needed.
3. In SDK Tools install NDK 28.2.13676358 and CMake 3.22.1. From the repository in PowerShell run `.\tools\prepare-speech.ps1` before sync to verify and unpack the pinned source and 32.15 MB model. Choose **File → Open** and select the folder containing settings.gradle.kts. Choose **Sync Project with Gradle Files** and let dependencies download. Android Studio normally writes local.properties with the SDK path. For a manual setup use a single line such as `sdk.dir=D\:/Program_Files/Sdk` adjusted for your machine. Keep this file private.
4. Add your SDK’s platform-tools directory to PATH. Open PowerShell in the project root. Verify the tools and build.

```powershell
java -version
adb version
.\gradlew.bat --version
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

The debug APK is [app/build/outputs/apk/debug/app-debug.apk](app/build/outputs/apk/debug/app-debug.apk). It uses the local debug signing key. Release signing is intentionally unconfigured. The application ID is com.friday.assistant. Minimum API 35, target API 37, compile SDK 37.1. The project uses Gradle Kotlin DSL, built-in Kotlin, Compose Material 3, MVVM, coroutines, StateFlow and JUnit. Versions are in [the catalog](gradle/libs.versions.toml).

## Connect and install

On the phone open Settings → About phone, tap Build number seven times and authenticate. Find Developer options, enable USB debugging, use a data cable, select File transfer if necessary and approve the computer’s RSA prompt. Use only a trusted computer. With one USB phone attached, run the following.

```powershell
adb devices -l
adb -d shell getprop ro.build.version.release
adb -d shell getprop ro.build.version.sdk
adb -d install -r .\app\build\outputs\apk\debug\app-debug.apk
adb -d shell am start -W -n com.friday.assistant/.MainActivity
```

The device should show as **device** and installation should report **Success**. You can also launch FRIDAY from the app drawer. Open **Tests → Device** and Refresh to compare the OS reading.

## Try it safely

While stationary, open **Access** and allow Microphone. In **Voice Lab** select language and source under Recognition settings. Tap **Start Listening**, say “Play music”, then tap **Stop and Process**. Read the original text and preview separately. Try typed analysis with “Call edu” or “Do not answer the call”. Stop listening cancels a clip. Clear Text clears the lab. Output may be inaccurate, especially Tamil and mixed speech.

For a separate background test allow Notifications and open **Tests → Audio**. Tap **Start phone mic test**. Make a neutral sound, check the meter and input type, then tap **Stop test**. To test OnePlus Nord Buds 4, connect them in Android, allow Nearby devices, refresh and select **Test Bluetooth mic**. Verify the actual route. Headset playback does not confirm headset input.

Only grant **Tests → Media → Listener settings** if comfortable with broad Android notification access. Play music in Spotify and tap Refresh. Verify the package, select a supported action and check playback. Revoke access after testing. FRIDAY does not read unrelated notification content. A player can use its own internet connection.

Follow the [physical test guide](docs/TEST_PLAN.md) for lock, screen-off, fallback, interruption, permission revocation, calls and offline checks. Do not test while riding or record conversations. Dialer and assistant changes are unnecessary. To undo a manual change go to Settings → Apps → Default apps → Phone app or Digital assistant app and select your original app.

## Troubleshooting

- **No phone or unauthorized** — unlock, reconnect, approve USB debugging, change cable or port and check the Motorola USB driver. If several targets are present, specify the intended device or disconnect the others.
- **SDK missing or AAR metadata failure** — check local.properties, install platform 37.1 rather than only 37.0 and repeat sync. A clean build requires internet for dependencies.
- **Install failure** — confirm API 35 or later, storage and signing key. Do not uninstall an existing app with valuable data to fix a signature mismatch.
- **Disabled diagnostic mic buttons** — check both app permissions, the microphone privacy toggle and notification channel. Reopen from the foreground. If Android killed the process, restart the test manually. If Stop is unavailable, use Android’s active apps controls or force-stop FRIDAY.
- **Silent mic or unexpected route** — end competing calls or recording, check headset call audio, stop, reconnect and try again. Android and OEM policies can interrupt background input.
- **No sessions** — verify listener approval, start playback and Refresh. Sideloading restrictions, absent sessions and unsupported actions are valid outcomes. Never bypass Android restrictions.

## Privacy and development

No INTERNET permission, analytics, cloud backup, recording storage, sensitive logging or automatic grants. Audio, current text and summary flags live in memory only. Copy Text sends text to Android’s clipboard on request. The app stores an allowlist of settings and permission prompt history. Android can revoke permission or stop a service. This debug build is intended for personal development. See the [access matrix](docs/PERMISSION_MATRIX.md) and [security policy](docs/SECURITY_POLICY.md).

For Codex or Claude Code, open this repository, read [AGENTS.md](AGENTS.md), [progress](docs/PROGRESS.md) and [decisions](docs/DECISIONS.md), then explicitly request the next module from the [plan](docs/DEVELOPMENT_PLAN.md). Preserve the [specification](docs/REQUIREMENTS.md). Run the automated and manual checks relevant to each change. Stop at each module boundary.
