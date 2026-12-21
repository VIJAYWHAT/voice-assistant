# Command registry

## Module 02 preview

Typed and decoded text enter domain/CommandPreview.kt. It matches complete phrases after NFC, removal of invisible zero-width characters, case, punctuation and whitespace normalization and removal of one optional Hey Friday or Hi Friday prefix. Original text is unchanged. Tamil-script and Romanized aliases are independent. Unknown, negated and conflicting phrases return UNKNOWN. A small application allowlist bounds OPEN_APP extraction. No package lookup or execution occurs.

| Preview family | Examples |
|---|---|
| ANSWER_CALL, REJECT_CALL, END_CALL | Call edu, அழைப்பை நிராகரி, cut the call |
| PLAY_MUSIC, PAUSE_MUSIC, RESUME_MUSIC | Paattu podu, pause music, resume music |
| NEXT_TRACK, PREVIOUS_TRACK | அடுத்த பாடல், previous track |
| VOLUME_UP, VOLUME_DOWN | Volume increase pannu, volume kammi pannu |
| OPEN_APP, LOCK_DEVICE | WhatsApp open pannu, lock my phone |
| UNKNOWN | Do not answer the call, play music and lock phone |

## Execution policy

The preview enum is independent of domain/Policy.kt. Only manual Diagnostics controls can reach real media transport. The following table describes existing actions and future prerequisites.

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
