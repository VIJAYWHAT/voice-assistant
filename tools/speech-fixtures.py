"""Generate non-personal, CC0 synthetic inputs for instrumentation only.
Use Python 3.12 with espeakng-loader==0.2.4. No audio device or network.
"""
import audioop
import ctypes as c
from pathlib import Path
import espeakng_loader as loader

lib = loader.load_library()
rate = lib.espeak_Initialize(2, 0, str(Path(loader.get_data_path()).parent).encode(), 0)
assert rate > 0
out = Path(__file__).resolve().parents[1] / "app/src/androidTest/assets"
out.mkdir(parents=True, exist_ok=True)
frames = bytearray()

@c.CFUNCTYPE(c.c_int, c.c_void_p, c.c_int, c.c_void_p)
def collect(data, count, events):
    if data and count:
        frames.extend(c.string_at(data, count * 2))
    return 0

lib.espeak_SetSynthCallback(collect)
lib.espeak_SetParameter(1, 145, 0)
for name, voice, text in [
    ("english", "en-us", "Hey Friday, play music."),
    ("tamil", "ta", "அடுத்த பாடல்."),
    ("tanglish", "ta", "வால்யூம் இன்க்ரீஸ் பண்ணு."),
    ("play", "en-us", "Play music."),
    ("answer", "en-us", "Answer the call."),
    ("next", "en-us", "Next song."),
    ("volume", "en-us", "Volume up."),
    ("paattu", "ta", "பாட்டு போடு."),
    ("mixed", "ta", "கால் எடு."),
]:
    frames.clear()
    assert lib.espeak_SetVoiceByName(voice.encode()) == 0
    raw = text.encode() + b"\0"
    assert lib.espeak_Synth(raw, len(raw), 0, 1, 0, 1, None, None) == 0
    assert lib.espeak_Synchronize() == 0 and frames
    pcm, _ = audioop.ratecv(frames, 2, 1, rate, 16000, None)
    (out / (name + ".pcm")).write_bytes(bytes(6400) + pcm + bytes(12800))
lib.espeak_Terminate()
