package com.friday.assistant.domain

import java.text.Normalizer
import java.util.Locale

enum class PreviewIntent {
    ANSWER_CALL, REJECT_CALL, END_CALL, PLAY_MUSIC, PAUSE_MUSIC, RESUME_MUSIC,
    NEXT_TRACK, PREVIOUS_TRACK, VOLUME_UP, VOLUME_DOWN, OPEN_APP, LOCK_DEVICE, UNKNOWN
}

data class Preview(val normalized: String, val intent: PreviewIntent, val application: String? = null)

// Entire-phrase matching only. No Android context, command router or executor.
object CommandPreview {
    private val aliases = buildMap {
        fun add(intent: PreviewIntent, vararg names: String) = names.forEach { put(it, intent) }
        add(PreviewIntent.ANSWER_CALL, "answer", "answer the call", "answer call", "attend the call",
            "attend call", "pick up", "அழைப்பை எடு", "கால் எடு", "call edu", "call ah attend pannu")
        add(PreviewIntent.REJECT_CALL, "reject call", "reject the call", "decline the call",
            "அழைப்பை நிராகரி", "call reject pannu", "call ah reject pannu")
        add(PreviewIntent.END_CALL, "hang up", "end call", "end the call", "cut the call", "cut call",
            "அழைப்பை முடி", "call ah cut pannu")
        add(PreviewIntent.PLAY_MUSIC, "play music", "play a song", "play the music", "play song",
            "பாடலை போடு", "பாட்டு போடு", "paattu podu", "pattu podu")
        add(PreviewIntent.PAUSE_MUSIC, "pause", "pause music", "pause the music", "paattu pause pannu",
            "பாடலை நிறுத்து")
        add(PreviewIntent.RESUME_MUSIC, "resume", "resume music", "resume the music",
            "பாடலை தொடரு", "paattu resume pannu")
        add(PreviewIntent.NEXT_TRACK, "next song", "next track", "skip song", "அடுத்த பாடல்",
            "அடுத்த பாட்டு போடு", "next song podu", "adutha paattu podu")
        add(PreviewIntent.PREVIOUS_TRACK, "previous song", "previous track", "முந்தைய பாடல்", "previous song podu")
        add(PreviewIntent.VOLUME_UP, "increase volume", "volume up", "turn up the volume",
            "சத்தத்தை அதிகரி", "volume increase pannu")
        add(PreviewIntent.VOLUME_DOWN, "decrease volume", "volume down", "turn down the volume",
            "சத்தத்தை குறை", "volume kammi pannu")
        add(PreviewIntent.LOCK_DEVICE, "lock my phone", "lock phone", "lock the device",
            "phone ah lock pannu", "போனை பூட்டு")
    }

    private val apps = listOf("WhatsApp", "Spotify", "Signal", "Telegram", "Google Meet",
        "Microsoft Teams", "YouTube", "Camera", "Chrome", "Google Maps", "Maps").associateBy { it.lowercase(Locale.ROOT) }

    fun analyze(original: String): Preview {
        // Invisible joiners can appear in Tamil text. They carry no command meaning here.
        val normalized = Normalizer.normalize(original, Normalizer.Form.NFC)
            .replace(Regex("[\\u200B-\\u200D\\u2060\\uFEFF]"), "")
            .lowercase(Locale.ROOT).replace(Regex("[.,!?।:;，。]+"), " ")
            .replace(Regex("[\\s\\p{Z}]+"), " ").trim()
            .replaceFirst(Regex("^(hey|hi) friday( |$)"), "")
        val target = when {
            normalized.startsWith("open ") -> apps[normalized.removePrefix("open ")]
            normalized.endsWith(" open pannu") -> apps[normalized.removeSuffix(" open pannu")]
            normalized == "வாட்ஸ்அப் திற" -> "WhatsApp"
            else -> null
        }
        return if (target != null) Preview(normalized, PreviewIntent.OPEN_APP, target)
        else Preview(normalized, aliases[normalized] ?: PreviewIntent.UNKNOWN)
    }
}
