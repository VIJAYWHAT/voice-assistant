# Authorization and Android access

[Section 6 of the specification](REQUIREMENTS.md#6-security-and-permission-matrix) is the canonical voice matrix. See [policy](SECURITY_POLICY.md) and [command mapping](COMMAND_REGISTRY.md). Allowed always requires live platform support. A denied, unsupported or unresolved requirement stops dispatch.

| Access | Why it exists | User action and denial behavior |
|---|---|---|
| RECORD_AUDIO | Read mic levels only while a test runs | Audio → Allow microphone. Denial disables starts. |
| POST_NOTIFICATIONS | Visible foreground test and stop button | Audio → Allow notifications. FRIDAY requires a usable channel even though Android can run a service with drawer alerts denied. Re-enable via App settings if blocked. |
| BLUETOOTH_CONNECT | Headset and LE Audio connection state | Audio → Allow Bluetooth (Nearby devices). Optional. Denial leaves the phone test available. No scanning or pairing permission. |
| MODIFY_AUDIO_SETTINGS | Request and clear a communication device for the Bluetooth test | Normal install permission. Does not imply successful routing. |
| FOREGROUND_SERVICE and FOREGROUND_SERVICE_MICROPHONE | User-started microphone service | Normal install permissions. Requires visible start, microphone approval and type declaration. No boot receiver. |
| Notification listener | Inspect active media sessions | Media → Listener settings. Android special access. Denial leaves media unavailable. The OS may restrict sideloaded apps. Respect restrictions. |
| Default dialer / assistant | Detect role availability and whether held | Device → Default apps for review. No role requested. No call or assistant service registration. |
| Device admin | Detect this package among active admins | Device → Security settings for review. No admin receiver, activation request or locking in Module 01. |

BIND_NOTIFICATION_LISTENER_SERVICE is a system binding guard on a non-exported service. It is not requested by FRIDAY. AndroidX adds an app-scoped signature permission for internal receivers. No phone-state, contacts, call-log, storage, location, network, privileged media or audio-output capture permission is requested. Denied prompts may stop appearing. Use App settings to review them. Revocation can kill the process, which clears transient results.
