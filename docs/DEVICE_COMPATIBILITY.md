# Device and call capability registry

**Device verified** via USB ADB on 18 December 2026. Motorola edge 60 pro, Android 17, API 37, full SDK 37.0. No serial retained. No API 35/36 device checked. OnePlus Nord Buds 4 is the intended headset. Pairing and input routing are **Pending device testing**.

The app inventory below is limited to the named packages queried on that device. Installed means a package path was found. It conveys no evidence about calls, accounts, notification actions, media playback or role grants.

| Provider / package observation | Telecom / incoming detection | Answer | Reject | Disconnect | Locked | Mic during call | Access to evaluate | Verification |
|---|---|---|---|---|---|---|---|---|
| Native SIM | Managed ringing Call via InCallService expected | API exists | API exists | Active Call API | System UI required | Contention expected | ROLE_DIALER and complete service | Blocked in Module 01 |
| WhatsApp / com.whatsapp present | Unknown | Unknown | Unknown | Unknown | Unknown | Unknown | Provider integration or documented actions | Pending device testing |
| Telegram / org.telegram.messenger present | Conditional ConnectionService path in upstream source | Unknown | Unknown | Unknown | Unknown | Unknown | Verify build, call exposure and actions | Pending device testing |
| Signal / org.thoughtcrime.securesms unconfirmed | Unknown | Unknown | Unknown | Unknown | Unknown | Unknown | Verify provider integration first | Pending device testing |
| Google Meet / com.google.android.apps.tachyon present | Unknown | Unknown | Unknown | Unknown | Unknown | Unknown | Verify meeting versus call flow | Pending device testing |
| Teams / com.microsoft.teams present | Unknown | Unknown | Unknown | Unknown | Unknown | Unknown | Verify account policy and provider support | Pending device testing |
| Other apps | Unknown | Unknown | Unknown | Unknown | Unknown | Unknown | Explicit per-provider review | Pending device testing |

**Module 02** upgraded the existing app over USB. ARM64 whisper.cpp processed synthetic fixtures on this device. [Recognition results](VOICE_LAB_TEST_RESULTS.md) cover model inference only. The native dialer checkpoint is now Module 04. No microphone, call or Spotify control was triggered by the automated suite.

No generic third-party call API is assumed. Validate incoming versus ongoing notification categories, documented PendingIntent actions, cancellation and authentication independently with consent in Module 06. Require Telecom visibility or an approved provider contract. Listener access alone is insufficient. The present media listener ignores notification content. Never classify buttons by display text or screen coordinates.

Spotify (com.spotify.music) is present. Session publication, state, advertised transport actions, lock behavior and playback from an inactive app are **Pending device testing**. See the [feasibility sources](FEASIBILITY_REPORT.md) and [manual protocol](TEST_PLAN.md).
