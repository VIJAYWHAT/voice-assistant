# Module 01 test guide

Run while stationary. For calls use a consenting helper, a normal non-emergency number and the existing calling app. Do not record conversations. Stop immediately if sound routing, call handling or privacy is affected. A permission prompt is never an instruction to grant every access.

## Automated checks

From PowerShell in the repository with a trusted, unlocked test device attached, run the following before manual testing. The connected Gradle task can uninstall the debug app and clear its grants. Reinstall it afterward. Use a dedicated target if several devices are attached.

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
adb devices -l
.\gradlew.bat connectedDebugAndroidTest
```

Local tests check the matrix, unknown states and capability handling. Instrumentation checks startup, idle status, device API and media navigation without granting permissions. Do not run during a live mic test. For an installed app, an alternative is to install the test APK and run the runner manually as described in [progress](PROGRESS.md).

## Physical checklist

Record each step separately. Leave unobserved cases **Pending device testing**. A running service alone does not prove usable microphone input.

1. **Install.** Build as above. Run `adb -d install -r .\app\build\outputs\apk\debug\app-debug.apk`. Expect Success. If a signature mismatch appears, stop and check the existing install before removing anything.
2. **Launch.** Open FRIDAY or run `adb -d shell am start -W -n com.friday.assistant/.MainActivity`. Expect Audio, Device and Media tabs, idle microphone and no automatic prompts.
3. **Check the OS.** Device → Refresh. Compare with Settings → About phone and `adb -d shell getprop ro.build.version.release` and `adb -d shell getprop ro.build.version.sdk`. Record model, version and API only.
4. **Grant minimum access.** Audio → Test access → Allow microphone → While using the app. Allow notifications separately so Stop remains visible. If denied, check that capture cannot start. Use App settings for repeated denials or a disabled channel.
5. **Phone input.** Disconnect headsets, enable Android mic privacy access and tap Start phone mic test. Speak a neutral sound, then pause. Expect a varying meter, Phone mic route, running timer and notification. Passed means at least one nonzero sample. Tap Stop test. Confirm the notification and system mic indicator for FRIDAY disappear.
6. **Connect earbuds.** Pair OnePlus Nord Buds 4 using system Bluetooth settings. Enable their call audio profile if offered. Allow Bluetooth in FRIDAY, then Refresh. Check headset profile and available inputs. A media output alone is insufficient.
7. **Check earbud input.** Tap Test Bluetooth mic. Wait up to 30 seconds. Look for Bluetooth SCO or Bluetooth LE under Active input, then compare speaking close to the earbuds and near the phone at a distance. Record the actual route, audible side effects and level response. Report a phone route as fallback, never a Bluetooth pass.
8. **Disconnect during capture.** Put both earbuds in their case. Watch for Phone mic and a responsive meter. An interruption, silence or unknown route is a separate outcome. Stop and start the phone test if necessary. Reconnect and restart the Bluetooth test to reselect.
9. **Foreground service.** From visible FRIDAY start a new phone test. Inspect the ongoing notification and Stop action. Press Home, wait 30 seconds, reopen via notification. Expect advancing time and fresh levels. Also repeat during low-volume music and note ducking or routing changes.
10. **Lock and screen off.** Start while unlocked. Press power, wait for secure lock, then leave the screen off for 60 seconds. Make short neutral sounds away from conversations. Repeat with the lock screen awake if possible. Do not disable security.
11. **Verify continuity.** Unlock normally. Inspect duration, fresh levels, Locked signal and Noninteractive signal. These flags mean positive samples were observed in those states, not uninterrupted recording. Missing flags, stopped process or unknown input require retest. Record battery saver state. Repeat with earbuds.
12. **Verify Stop.** Stop through the notification once, and from the app on a second run. Confirm idle status, no new samples, no FRIDAY microphone use and normal headset routing. Test subsequent restart.
13. **Native incoming.** Check Device → Default dialer. Leave the original selected. While stationary, ask a helper to ring the phone unlocked and locked. Observe the system call UI. If running a neutral mic test, note any interruption at ringing and stop before answering. Reject or answer only in the phone app. FRIDAY call actions must be absent.
14. **Ongoing call.** With consent, during a silent test call check whether a start is refused for communication mode. Do not speak during this check. Stop immediately if capture starts. End in the normal dialer and confirm a fresh test works afterward. Never infer voice disconnect support from this check.
15. **Other providers.** Repeat the stationary ring and hang-up checks for each installed app in [compatibility](DEVICE_COMPATIBILITY.md). Observe only available button types, lock behavior and interruption. Do not capture notifications, identities or message contents. Visible actions alone do not verify FRIDAY access.
16. **Spotify.** Media → Listener settings → explicitly select FRIDAY if comfortable with Android’s broad access. Respect restricted-settings warnings. Play a track in Spotify and Refresh. Expect com.spotify.music if it publishes a session. Try Pause, Refresh, Resume, Next and Previous where advertised. Verify the player after each. Repeat paused and closed. Check another player for session isolation. Revoke listener access afterward.
17. **Offline.** Outside calls, enable airplane mode, disable Wi-Fi, and retest launch, Device and phone mic. Re-enable Bluetooth separately if desired. Use downloaded media for an offline player check. Restore original radios.
18. **Revocation.** Revoke microphone in App info during a test. Check capture ends, possibly by system process termination. Relaunch, verify disabled starts and restore only desired permissions. Repeat for notifications, Bluetooth and listener access. No automatic restart is expected.
19. **Restore defaults.** Settings → Apps → Default apps → Phone app and Digital assistant app. Re-select the original choices if changed manually. FRIDAY 0.1.0 should never appear as a replacement. Check the system phone UI with an ordinary call if needed.
20. **Report.** Record app version, model, API, test number, locked/screen state, route type, access granted or denied, expected result, observed outcome, duration and reproducible steps. Exclude serials, phone numbers, names, notification text, recordings, transcripts, screenshots of private UI and bulk logcat. Stop capture and revoke unused special access.

## Regression checks after the Module 01 review

These cover the start and stop paths changed in the review. Each is **Pending device testing**.

21. **Blocked channel.** With notifications allowed, open Android's notification settings for FRIDAY and turn off the Microphone test channel, or all FRIDAY notifications. Refresh. Allow notifications should open FRIDAY's notification settings, not a dialog. Start buttons stay disabled. FRIDAY must not crash.
22. **Rapid start.** Double-tap Start phone mic test. Expect one notification and one running test, with no crash.
23. **Rapid stop and restart.** Stop a test, then start a new one within a second or two. The new test must keep running, and the dashboard must match the notification.
24. **Stale state.** After each Stop, including Stop from the notification and failures such as putting the earbuds away, the dashboard must show Stopped and the Start buttons again, without a relaunch.
25. **Wording.** Device → Call diagnostics shows Native call control: Unsupported. The Audio note does not claim screen-off continuity.

The extended instrumentation test also checks item 25. Run it with the commands under Automated checks.

A failure report should specify whether the issue reproduces after a clean start. Label missing hardware or unverified effects separately from reproducible failures. Repeat the smoke suite on API 35 and 36 before release.
