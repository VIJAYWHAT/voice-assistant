# FRIDAY physical and automated test guide

Run while stationary. For calls use a consenting helper, a normal non-emergency number and the existing calling app. Do not record conversations. Stop immediately if sound routing, call handling or privacy is affected. A permission prompt is never an instruction to grant every access.

## Automated checks

From PowerShell in the repository with a trusted, unlocked test device attached, run the following before manual testing. Use the explicit runner below to preserve the main installation and grants. Connect one authorized USB target.

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
adb devices -l
adb -d install -r app\build\outputs\apk\debug\app-debug.apk
adb -d install -r -t app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
adb -d shell am instrument -w com.friday.assistant.test/androidx.test.runner.AndroidJUnitRunner
```

Do not use `gradlew connectedDebugAndroidTest` on the main device. It uninstalls the app after the run, which erases its preferences and grants.

Fake-engine tests (LabPresentationTest, the three fake LabPipelineTest cases, DashboardTest) check state and UI only. Real inference is limited to OfflineInferenceTest and realModelProcessesBoundedSegmentAndClearsIt, both on synthetic fixtures. Neither group opens the microphone or proves human-speech accuracy.

Local tests check the matrix, unknown states and capability handling. Instrumentation checks startup, idle status, device API and media navigation without granting permissions. Do not run during a live mic test. For an installed app, an alternative is to install the test APK and run the runner manually as described in [progress](PROGRESS.md).

## Module 01 regression checklist in the new navigation

Record each step separately. Leave unobserved cases **Pending device testing**. A running service alone does not prove usable microphone input.

1. **Install.** Build as above. Run `adb -d install -r .\app\build\outputs\apk\debug\app-debug.apk`. Expect Success. If a signature mismatch appears, stop and check the existing install before removing anything.
2. **Launch.** Open FRIDAY or run `adb -d shell am start -W -n com.friday.assistant/.MainActivity`. Expect Home with no automatic prompts. Open Tests for Audio, Device and Media.
3. **Check the OS.** Device → Refresh. Compare with Settings → About phone and `adb -d shell getprop ro.build.version.release` and `adb -d shell getprop ro.build.version.sdk`. Record model, version and API only.
4. **Grant minimum access.** Access → Allow Microphone → While using the app. Allow notifications separately so Stop remains visible. If denied, check that capture cannot start. Use App settings for repeated denials or a disabled channel.
5. **Phone input.** Disconnect headsets, enable Android mic privacy access and tap Start phone mic test. Speak a neutral sound, then pause. Expect a varying meter, Phone mic route, running timer and notification. Passed means at least one nonzero sample. Tap Stop test. Confirm the notification and system mic indicator for FRIDAY disappear.
6. **Connect earbuds.** Pair OnePlus Nord Buds 4 using system Bluetooth settings. Enable their call audio profile if offered. Allow Nearby devices in FRIDAY, then Refresh. Check headset profile and available inputs. A media output alone is insufficient.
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
19. **Restore defaults.** Settings → Apps → Default apps → Phone app and Digital assistant app. Re-select the original choices if changed manually. FRIDAY 0.2.0 should never appear as a replacement. Check the system phone UI with an ordinary call if needed.
20. **Report.** Record app version, model, API, test number, locked/screen state, route type, access granted or denied, expected result, observed outcome, duration and reproducible steps. Exclude serials, phone numbers, names, notification text, recordings, transcripts, screenshots of private UI and bulk logcat. Stop capture and revoke unused special access.

## Regression checks after the Module 01 review

These cover the start and stop paths changed in the review. Each is **Pending device testing**.

21. **Blocked channel.** With notifications allowed, open Android's notification settings for FRIDAY and turn off the Microphone test channel, or all FRIDAY notifications. Refresh. Under Access use Channel settings or the notification settings shortcut. A blocked channel must not cause a redundant permission prompt. Start buttons stay disabled. FRIDAY must not crash.
22. **Rapid start.** Double-tap Start phone mic test. Expect one notification and one running test, with no crash.
23. **Rapid stop and restart.** Stop a test, then start a new one within a second or two. The new test must keep running, and the dashboard must match the notification.
24. **Stale state.** After each Stop, including Stop from the notification and failures such as putting the earbuds away, the dashboard must show Stopped and the Start buttons again, without a relaunch.
25. **Wording.** Device → Call diagnostics shows Native call control: Unsupported. The Audio note does not claim screen-off continuity.

The extended instrumentation test also checks item 25. Run it with the commands under Automated checks.

A failure report should specify whether the issue reproduces after a clean start. Label missing hardware or unverified effects separately from reproducible failures. Repeat the smoke suite on API 35 and 36 before release.

## Module 02 manual acceptance

**Pending device testing** unless the exact observation is in [progress](PROGRESS.md). Use only consenting speakers, stationary, with no call active. Do not save private utterances. For recognition comparisons use the fixed public example prompts below and note outcome categories only. Re-run regression items 4–12, 16, 18 and 21–25 after every service change.

1. Upgrade with adb -d install -r as above. Do not uninstall the main app. Confirm existing grants remain.
2. Open FRIDAY. Verify v0.2.0.
3. Visit Home, Voice Lab, Access (Permissions), Tests (Diagnostics), Settings. Check Back, rotation and larger font settings.
4. Compare Home grants, input state, model readiness and idle status against Android. No automatic recording.
5. Change the recording limit and language. Close the app fully, open it again and verify both values.
6. Restore the preferred defaults. Future modes must not start listening or execute any action.
7. Open Voice Lab. Confirm any missing grant is explained. Grant microphone in Access only if desired.
8. Verify SHA-256 and tap Test model loading. Confirm a load time with no mic use.
9. Set Phone under Recognition settings. Disconnect other inputs. Start Listening while visible. Check route and meter.
10. Say “Play music.” Tap Stop and Process. Expect the microphone to stop before processing.
11. Compare final text and preview with the prompt. Report unmatched results without correcting the text.
12. Repeat with “Hey Friday, play music.” Let the recording limit finish it.
13. Compare the preview to PLAY_MUSIC. Confirm the player remains unchanged.
14. Select Tamil and say “அடுத்த பாடல்” and “பாட்டு போடு”. Compare Tamil script and intent.
15. Select Auto and repeat “Call edu” and “Volume increase pannu”. Check detected language, script and preview. Repeat with Tamil selected.
16. Record prompt ID, input route, language setting, recognition duration, script, matched yes/no and errors. Keep personal text and audio out of reports.
17. Pair OnePlus Nord Buds 4 in Android. Grant Nearby devices if desired.
18. Select Bluetooth. Verify SCO or LE input in the active route before speaking. A connected profile alone is inconclusive.
19. Repeat the same short and long prompts and compare against the phone test.
20. Disconnect during a recording with fallback enabled. Reconnect and repeat with fallback disabled.
21. Confirm a real route change or a visible interruption. Ensure no phone-only result is marked as headset input.
22. Repeat ten sessions. Check responsiveness, temperature, duration, memory and release of the mic indicator. A second diagnostic capture must not compete.
23. Cancel during listening and processing. Confirm no stale transcript or error replaces Cancelled, and that Clear Text during processing returns to Idle. Tap Start immediately after a cancel and expect either a new session or the message that the previous session is still stopping. Navigate between tabs while recording, then leave the activity and verify cancellation.
24. Revoke microphone access while active. Check safe termination and permission status after reopening. Repeat for Bluetooth and for a blocked diagnostic notification channel.
25. Enable airplane mode, disable Wi-Fi and repeat phone recognition. Restore radios afterward.
26. Type or paste “Open WhatsApp”. Tap Analyze Text. Expect OPEN_APP and WhatsApp.
27. Try “Do not answer the call”, “play music and lock phone” and random text. Expect UNKNOWN.
28. Verify Voice Lab never changes calls, media, lock state or other applications. Only manual Diagnostics transport controls can request playback.
29. Clear Text or use Settings → Clear Voice Lab session. Check both typed and captured text disappear. Copy Text uses Android’s external clipboard, which must be cleared separately.
30. Create another neutral result, end the process and relaunch. Verify no sentence or recording is restored and preferences remain. Use the privacy-safe failure format from step 20 above.
