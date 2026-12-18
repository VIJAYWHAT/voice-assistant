# Command registry

These are typed actions in domain/Policy.kt. There is no speech parser yet. The table defines future prerequisites and current reachability.

| Actions | Required evidence in addition to permission and capability | Module 01 |
|---|---|---|
| ANSWER, REJECT | Exactly one verified ringing target | Policy tests only |
| END | Verified active target and positive disconnect support | Policy tests only |
| PLAY | Inactive playback with a supported start path | Manual stopped session only |
| PAUSE, RESUME | Playing or paused respectively | Manual session |
| NEXT, PREVIOUS | Playing or paused and matching action bit | Manual session |
| VOLUME | Playing, or paused with lock safeguards | Policy tests only |
| OPEN_APP | Resolved target plus locked launch checks when needed | Policy tests only |
| LOCK, SETTINGS | Unlocked | Policy tests only |
| UNLOCK, PRIVATE_DATA, UNKNOWN | Always blocked | No executor |

The media adapter identifies the selected session by token and package, then checks live state and advertised action. A stopped session is distinct from an app with no session. No package is launched. A sent request is not proof of playback.

When adding commands, register local phrases, language variants, required capabilities, applicable modes, deduplication window, executor and privacy-safe feedback. Test every state and failure path first. Never route free text directly to an Android API.
