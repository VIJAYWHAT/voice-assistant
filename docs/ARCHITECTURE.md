# Architecture

FRIDAY 0.1.0 has one Gradle module, `:app`. Split by responsibility first. Extract modules only as their boundaries become useful.

| Location under com.friday.assistant | Responsibility |
|---|---|
| MainActivity, Dashboard | Activity Result permission dialogs, system settings intents and Compose views. No service starts on launch. |
| DashboardModel | MVVM state via StateFlow. Reads a fresh snapshot on resume and Refresh. Cancels obsolete refreshes. |
| platform/Diagnostics | Diagnostics interface and Android adapter for roles, lock, profile, input and permission checks. Hardware IDs here are ephemeral audio port numbers. |
| platform/MediaProbe | Empty listener for system authorization, session discovery, token-specific action checks and transport. |
| audio/MicService, Capture | User-started microphone foreground service. Main-thread lifecycle, cancellable IO worker, nonblocking PCM reads, routing and in-memory meter. |
| domain/Policy | Pure Kotlin state and decisions. Both rule classification and final gate are independently testable. |

Audio is mono 16 kHz PCM16 in a short reusable buffer. The meter uses square-root scaled peak amplitude. Only summary state survives Stop, in process memory. A new test clears it. No storage, credentials, database, DI framework or model is needed here. Notification access, role status and media lists are point-in-time readings. Refresh after changing external state. Input routing during a test comes from the active recorder.

## Future boundaries

Audio input → wake detector → offline recognizer → normalization and local intent parser → registry/router → policy → capability revalidation → narrow Android executor → feedback. Pass typed intents only. Re-read state at dispatch, fail closed on races and suppress repeats. Keep recognition independent of platform executors.

Standby permits manual starts, normal will run a lightweight wake detector with recognition on demand, and riding mode will be explicitly armed while stationary. All three share the policy gate. Add DataStore for durable preferences in a later phase, Room only for approved structured data. Any future AI provider must be separately approved, isolated from phone control and receive no implicit device context.
