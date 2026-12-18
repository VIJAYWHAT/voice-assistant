# FRIDAY · 0.1.0

**Fully Responsive Intelligent Digital Assistant for You**  
Your device. Your voice. Your control.

This personal Android project is at **Module 01 — Project Foundation and Technical Feasibility**. It is a diagnostic application for Android 15 and newer. The eventual goal is offline voice control. No API key, subscription, root or backend is needed.

- **Audio** measures live input, shows routing and tests a user-started microphone foreground service with a Stop control.
- **Device** shows device, lock, role and admin state. FRIDAY cannot replace the dialer or assistant in this version.
- **Media** can discover media sessions and send selected playback requests after optional listener approval.

Wake phrases, speech recognition, voice commands, calling, production settings, persistent listening, app launching, device locking and riding mode are future work. See [actual test results](docs/PROGRESS.md), [device compatibility](docs/DEVICE_COMPATIBILITY.md) and the [feasibility report](docs/FEASIBILITY_REPORT.md).

## Set up on Windows

1. Install [Android Studio](https://developer.android.com/studio) with Android SDK and Platform Tools. Use a current stable release supporting Android Gradle Plugin 9.5.3. In **Tools → SDK Manager** enable Show Package Details. Install Android SDK Platform 37.1, Build Tools 37.0.0 and Platform Tools. Gradle may also install its default Build Tools version. Accept the SDK licenses in Android Studio.
2. Use JDK 21 for Gradle. Set JAVA_HOME to the JDK directory and add its bin directory to PATH. Select the same JDK in Settings → Build, Execution, Deployment → Build Tools → Gradle. Kotlin targets JVM 17. No global Gradle install is needed.
3. Choose **File → Open** and select the folder containing settings.gradle.kts. Choose **Sync Project with Gradle Files** and let dependencies download. Android Studio normally writes local.properties with the SDK path. For a manual setup use a single line such as `sdk.dir=D\:/Program_Files/Sdk` adjusted for your machine. Keep this file private.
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

The device should show as **device** and installation should report **Success**. You can also launch FRIDAY from the app drawer. Open **Device → Refresh** to compare the OS reading.

## Try it safely

While stationary, open **Audio** and scroll to **Test access**. Grant microphone and notifications individually if desired. Tap **Start phone mic test**. Make a neutral sound, check the meter and input type, then tap **Stop test**. To test OnePlus Nord Buds 4, connect them in Android, allow Bluetooth, refresh and select **Test Bluetooth mic**. Verify the actual route. Headset playback does not confirm headset input.

Only grant **Media → Listener settings** if comfortable with broad Android notification access. Play music in Spotify and tap Refresh. Verify the package, select a supported action and check playback. Revoke access after testing. FRIDAY does not read unrelated notification content. A player can use its own internet connection.

Follow the [20-step guide](docs/TEST_PLAN.md) for lock, screen-off, fallback, interruption, permission revocation, calls and offline checks. Do not test while riding or record conversations. Dialer and assistant changes are unnecessary. To undo a manual change go to Settings → Apps → Default apps → Phone app or Digital assistant app and select your original app.

## Troubleshooting

- **No phone or unauthorized** — unlock, reconnect, approve USB debugging, change cable or port and check the Motorola USB driver. If several targets are present, specify the intended device or disconnect the others.
- **SDK missing or AAR metadata failure** — check local.properties, install platform 37.1 rather than only 37.0 and repeat sync. A clean build requires internet for dependencies.
- **Install failure** — confirm API 35 or later, storage and signing key. Do not uninstall an existing app with valuable data to fix a signature mismatch.
- **Disabled mic buttons** — check both app permissions, the microphone privacy toggle and notification channel. Reopen from the foreground. If Android killed the process, restart the test manually. If Stop is unavailable, use Android’s active apps controls or force-stop FRIDAY.
- **Silent mic or unexpected route** — end competing calls or recording, check headset call audio, stop, reconnect and try again. Android and OEM policies can interrupt background input.
- **No sessions** — verify listener approval, start playback and Refresh. Sideloading restrictions, absent sessions and unsupported actions are valid outcomes. Never bypass Android restrictions.

## Privacy and development

No INTERNET permission, analytics, cloud backup, recording storage, sensitive logging or automatic grants. Audio levels and summary flags live in memory only. Android can revoke permission or stop a service. This debug build is intended for personal development. See the [access matrix](docs/PERMISSION_MATRIX.md) and [security policy](docs/SECURITY_POLICY.md).

For Codex or Claude Code, open this repository, read [AGENTS.md](AGENTS.md), [progress](docs/PROGRESS.md) and [decisions](docs/DECISIONS.md), then explicitly request the next module from the [plan](docs/DEVELOPMENT_PLAN.md). Preserve the [specification](docs/REQUIREMENTS.md). Run the automated and manual checks relevant to each change. Stop at each module boundary.
