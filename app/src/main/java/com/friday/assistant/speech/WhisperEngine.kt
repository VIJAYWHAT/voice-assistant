package com.friday.assistant.speech

import android.content.res.AssetManager
import android.os.Build
import com.friday.assistant.domain.Language
import java.io.FileNotFoundException
import java.io.IOException
import java.security.MessageDigest

internal object NativeWhisper {
    init { System.loadLibrary("friday") }
    external fun open(assets: AssetManager): Long
    external fun decode(handle: Long, samples: FloatArray, count: Int, language: Int): ByteArray?
    external fun abort(handle: Long)
    external fun close(handle: Long)
}

class WhisperEngine(private val assets: AssetManager) : SpeechRecognitionEngine {
    companion object {
        const val FILE = "ggml-tiny-q5_1.bin"
        const val SHA = "818710568da3ca15689e31a743197b520007872ff9576237bda97bd1b469c3d7"
        const val SIZE = 32152673L
    }
    @Volatile private var verified = false
    override fun check(): Model {
        if ("arm64-v8a" !in Build.SUPPORTED_ABIS) return Model.UNSUPPORTED
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val chunk = ByteArray(65536)
            var size = 0L
            assets.open(FILE).use { stream ->
                while (true) {
                    val count = stream.read(chunk)
                    if (count < 0) break
                    digest.update(chunk, 0, count)
                    size += count
                }
            }
            verified = size == SIZE && digest.digest().joinToString("") { "%02x".format(it) } == SHA
            if (verified) Model.READY else Model.CORRUPT
        } catch (_: FileNotFoundException) { Model.MISSING }
        catch (_: IOException) { Model.FAILED }
    }

    override fun open(): SpeechSession {
        if (!verified && check() != Model.READY) throw RecognitionFailure("Reinstall a verified model APK")
        val handle = NativeWhisper.open(assets)
        if (handle == -1L) throw RecognitionFailure("Insufficient memory to load model")
        if (handle == 0L) throw RecognitionFailure("Model loading failed. Check memory and reinstall if needed.")
        return object : SpeechSession {
            private var closed = false
            // One worker owns decode and close. The UI may only signal abort.
            override fun decode(samples: FloatArray, count: Int, language: Language): Transcript {
                check(!closed)
                val raw = NativeWhisper.decode(handle, samples, count, language.code)
                    ?: throw RecognitionFailure("Recognition failed or interrupted")
                val value = raw.decodeToString()
                raw.fill(0)
                val text = value.substringAfter('\n', "")
                if (text.isBlank()) throw RecognitionFailure("No speech detected. Try again.")
                return Transcript(text, if (language == Language.AUTO)
                    value.substringBefore('\n').ifBlank { null } else null)
            }
            @Synchronized override fun abort() { if (!closed) NativeWhisper.abort(handle) }
            @Synchronized override fun close() {
                if (!closed) NativeWhisper.close(handle)
                closed = true
            }
        }
    }
}
