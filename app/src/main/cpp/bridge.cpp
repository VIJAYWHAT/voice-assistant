#include <android/asset_manager_jni.h>
#include <jni.h>
#include <atomic>
#include <memory>
#include <string>
#include <vector>
#include <string.h>
#include "whisper.h"

namespace {
struct Engine {
    whisper_context *ctx = nullptr;
    std::atomic<bool> cancelled{false};
    ~Engine() { if (ctx) whisper_free(ctx); }
};
bool aborted(void *user) {
    return static_cast<Engine *>(user)->cancelled.load();
}
void discard(ggml_log_level, const char *, void *) {}
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_friday_assistant_speech_NativeWhisper_open(JNIEnv *env, jobject, jobject assets) {
    try {
        whisper_log_set(discard, nullptr);
        ggml_log_set(discard, nullptr);
        auto *manager = AAssetManager_fromJava(env, assets);
        if (!manager) return 0;
        std::unique_ptr<AAsset, decltype(&AAsset_close)> model(
            AAssetManager_open(manager, "ggml-tiny-q5_1.bin", AASSET_MODE_BUFFER), AAsset_close);
        if (!model || AAsset_getLength64(model.get()) != 32152673) return 0;
        const void *buffer = AAsset_getBuffer(model.get());
        if (!buffer) return 0;
        auto result = std::make_unique<Engine>();
        auto params = whisper_context_default_params();
        params.use_gpu = false;
        result->ctx = whisper_init_from_buffer_with_params(
            const_cast<void *>(buffer), AAsset_getLength64(model.get()), params);
        if (!result->ctx || !whisper_is_multilingual(result->ctx)) return 0;
        return reinterpret_cast<jlong>(result.release());
    } catch (const std::bad_alloc &) { return -1; }
    catch (...) { return 0; }
}

extern "C" JNIEXPORT void JNICALL
Java_com_friday_assistant_speech_NativeWhisper_abort(JNIEnv *, jobject, jlong handle) {
    reinterpret_cast<Engine *>(handle)->cancelled.store(true);
}

extern "C" JNIEXPORT void JNICALL
Java_com_friday_assistant_speech_NativeWhisper_close(JNIEnv *, jobject, jlong handle) {
    delete reinterpret_cast<Engine *>(handle);
}

// A UTF-8 byte array avoids JNI Modified UTF-8 conversions on multilingual output.
extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_friday_assistant_speech_NativeWhisper_decode(JNIEnv *env, jobject, jlong handle,
                                                     jfloatArray samples, jint count, jint language) {
    try {
        auto *engine = reinterpret_cast<Engine *>(handle);
        if (count <= 0 || count > 16000 * 30 || count > env->GetArrayLength(samples)) return nullptr;
        auto p = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
        p.language = language == 1 ? "en" : language == 2 ? "ta" : "auto";
        p.translate = false;
        p.n_threads = 3;
        p.no_context = true;
        p.no_timestamps = true;
        p.print_realtime = p.print_progress = p.print_special = p.print_timestamps = false;
        p.suppress_nst = true;
        p.temperature_inc = 0;
        p.abort_callback = aborted;
        p.abort_callback_user_data = engine;
        std::vector<float> pcm(count);
        env->GetFloatArrayRegion(samples, 0, count, pcm.data());
        if (env->ExceptionCheck()) return nullptr;
        const int code = whisper_full(engine->ctx, p, pcm.data(), count);
        memset_explicit(pcm.data(), 0, pcm.size() * sizeof(float));
        if (code != 0 || aborted(engine)) return nullptr;
        const auto lang = whisper_lang_str(whisper_full_lang_id(engine->ctx));
        std::string result = lang ? lang : "";
        result += '\n';
        for (int i = 0; i < whisper_full_n_segments(engine->ctx); ++i)
            result += whisper_full_get_segment_text(engine->ctx, i);
        auto out = env->NewByteArray(static_cast<jsize>(result.size()));
        if (out) env->SetByteArrayRegion(out, 0, static_cast<jsize>(result.size()),
                                       reinterpret_cast<const jbyte *>(result.data()));
        return out;
    } catch (const std::bad_alloc &) {
        env->ThrowNew(env->FindClass("java/lang/OutOfMemoryError"), "Decoder memory unavailable");
        return nullptr;
    } catch (...) { return nullptr; }
}
