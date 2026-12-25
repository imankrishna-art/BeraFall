#include <jni.h>
#include <android/log.h>
#include <atomic>
#include <cstring>
#include <string>
#include <vector>

#ifdef BERAFALL_HAS_LLAMA
#include "llama.h"
#endif

#ifdef BERAFALL_HAS_MTMD
#include "mtmd.h"
#include "mtmd-helper.h"
#endif

#define LOG_TAG "BeraFallLlama"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Real JNI bridge for BeraFall (dev.ankanbera.berafall) — ANKAN BERA / ANKAN CORPORATION.
// Links llama.cpp (libllama.so) and mtmd (libmtmd.so) when built with -DBERAFALL_ENABLE_LLAMA=ON.

struct BeraFallSession {
#ifdef BERAFALL_HAS_LLAMA
    llama_model* model = nullptr;
    llama_context* ctx = nullptr;
    const llama_vocab* vocab = nullptr;
#endif
#ifdef BERAFALL_HAS_MTMD
    mtmd_context* mtmd = nullptr;
#endif
    int nThreads = 4;
    std::atomic<bool> cancelRequested{false};
};

#ifdef BERAFALL_HAS_LLAMA
static bool abort_cb(void* userData) {
    auto* session = static_cast<BeraFallSession*>(userData);
    return session != nullptr && session->cancelRequested.load(std::memory_order_relaxed);
}

static std::string token_to_string(const llama_vocab* vocab, llama_token token) {
    char buf[256];
    int n = llama_token_to_piece(vocab, token, buf, sizeof(buf), 0, true);
    if (n < 0) return "";
    return std::string(buf, static_cast<size_t>(n));
}
#endif

extern "C" {

JNIEXPORT jboolean JNICALL
Java_dev_ankanbera_berafall_engine_llm_LlamaCppBridge_nativeIsAvailable(
        JNIEnv* /* env */,
        jobject /* thiz */) {
#ifdef BERAFALL_HAS_LLAMA
    return JNI_TRUE;
#else
    return JNI_FALSE;
#endif
}

JNIEXPORT jlong JNICALL
Java_dev_ankanbera_berafall_engine_llm_LlamaCppBridge_nativeLoadModel(
        JNIEnv* env,
        jobject /* thiz */,
        jstring modelPath,
        jstring mmprojPath,
        jint contextSize,
        jint threads) {
#ifndef BERAFALL_HAS_LLAMA
    (void) env; (void) modelPath; (void) mmprojPath; (void) contextSize; (void) threads;
    LOGE("llama.cpp is not linked. Run scripts/setup_llama_cpp.sh and build with -DBERAFALL_ENABLE_LLAMA=ON");
    return 0L;
#else
    const char* modelC = env->GetStringUTFChars(modelPath, nullptr);
    const char* mmprojC = mmprojPath ? env->GetStringUTFChars(mmprojPath, nullptr) : nullptr;

    llama_backend_init();

    auto* session = new BeraFallSession();
    session->nThreads = threads > 0 ? threads : 4;

    llama_model_params mparams = llama_model_default_params();
    session->model = llama_model_load_from_file(modelC, mparams);
    if (!session->model) {
        LOGE("Failed to load model: %s", modelC);
        if (mmprojC) env->ReleaseStringUTFChars(mmprojPath, mmprojC);
        env->ReleaseStringUTFChars(modelPath, modelC);
        delete session;
        return 0L;
    }

    session->vocab = llama_model_get_vocab(session->model);

    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = static_cast<uint32_t>(contextSize > 512 ? contextSize : 4096);
    cparams.n_batch = 512;
    cparams.n_threads = session->nThreads;
    cparams.n_threads_batch = session->nThreads;

    session->ctx = llama_init_from_model(session->model, cparams);
    if (!session->ctx) {
        LOGE("Failed to initialize llama context");
        llama_model_free(session->model);
        if (mmprojC) env->ReleaseStringUTFChars(mmprojPath, mmprojC);
        env->ReleaseStringUTFChars(modelPath, modelC);
        delete session;
        return 0L;
    }
    llama_set_abort_callback(session->ctx, abort_cb, session);

#ifdef BERAFALL_HAS_MTMD
    if (mmprojC && std::strlen(mmprojC) > 0) {
        mtmd_context_params mtmdParams = mtmd_context_params_default();
        mtmdParams.use_gpu = false;
        mtmdParams.n_threads = session->nThreads;
        session->mtmd = mtmd_init_from_file(mmprojC, session->model, mtmdParams);
        if (!session->mtmd) {
            LOGE("Failed to initialize mtmd vision projector: %s", mmprojC);
        } else {
            LOGI("mtmd vision initialized (support_vision=%d)", mtmd_support_vision(session->mtmd) ? 1 : 0);
        }
    }
#endif

    LOGI("Loaded model=%s ctx=%d threads=%d", modelC, contextSize, session->nThreads);
    if (mmprojC) env->ReleaseStringUTFChars(mmprojPath, mmprojC);
    env->ReleaseStringUTFChars(modelPath, modelC);
    return reinterpret_cast<jlong>(session);
#endif
}

JNIEXPORT jstring JNICALL
Java_dev_ankanbera_berafall_engine_llm_LlamaCppBridge_nativeGenerate(
        JNIEnv* env,
        jobject /* thiz */,
        jlong handle,
        jstring prompt,
        jbyteArray jpegBytesOrNull,
        jstring gbnfGrammarOrNull) {
#ifndef BERAFALL_HAS_LLAMA
    (void) handle; (void) prompt; (void) jpegBytesOrNull; (void) gbnfGrammarOrNull;
    return env->NewStringUTF("{\"action\":\"handover\",\"reason\":\"llama_cpp_not_linked\"}");
#else
    auto* session = reinterpret_cast<BeraFallSession*>(handle);
    if (!session || !session->ctx || !session->vocab) {
        return env->NewStringUTF("{\"action\":\"handover\",\"reason\":\"session_not_ready\"}");
    }

    session->cancelRequested.store(false, std::memory_order_relaxed);
    llama_memory_clear(llama_get_memory(session->ctx), true);

    const char* promptC = env->GetStringUTFChars(prompt, nullptr);
    std::string promptStr(promptC ? promptC : "");
    env->ReleaseStringUTFChars(prompt, promptC);

    llama_pos nPast = 0;
    bool usedMtmd = false;

#ifdef BERAFALL_HAS_MTMD
    if (jpegBytesOrNull && session->mtmd && mtmd_support_vision(session->mtmd)) {
        jsize imgLen = env->GetArrayLength(jpegBytesOrNull);
        if (imgLen > 0) {
            std::vector<unsigned char> imgBuf(static_cast<size_t>(imgLen));
            env->GetByteArrayRegion(
                jpegBytesOrNull, 0, imgLen, reinterpret_cast<jbyte*>(imgBuf.data()));

            mtmd_helper_init_opt opt = mtmd_helper_init_opt_default();
            mtmd_helper_bitmap_wrapper wrap = mtmd_helper_bitmap_init_from_buf(
                session->mtmd, imgBuf.data(), imgBuf.size(), false, opt);

            if (wrap.bitmap) {
                std::string markedPrompt = std::string(mtmd_default_marker()) + "\n" + promptStr;
                mtmd_input_text inputText{};
                inputText.text = markedPrompt.c_str();
                inputText.text_len = markedPrompt.size();
                inputText.add_special = true;
                inputText.parse_special = true;

                const mtmd_bitmap* bitmaps[] = { wrap.bitmap };
                mtmd_input_chunks* chunks = mtmd_input_chunks_init();
                if (mtmd_tokenize(session->mtmd, chunks, &inputText, bitmaps, 1) == 0) {
                    llama_pos newNPast = 0;
                    if (mtmd_helper_eval_chunks(session->mtmd, session->ctx, chunks,
                                                0, 0, 512, true, &newNPast) == 0) {
                        nPast = newNPast;
                        usedMtmd = true;
                    }
                }
                mtmd_input_chunks_free(chunks);
                mtmd_bitmap_free(wrap.bitmap);
            }
        }
    }
#endif

    if (!usedMtmd) {
        std::vector<llama_token> tokens(promptStr.size() + 32);
        int nTokens = llama_tokenize(
            session->vocab, promptStr.c_str(), static_cast<int32_t>(promptStr.size()),
            tokens.data(), static_cast<int32_t>(tokens.size()), true, true);
        if (nTokens < 0) {
            tokens.resize(static_cast<size_t>(-nTokens));
            nTokens = llama_tokenize(
                session->vocab, promptStr.c_str(), static_cast<int32_t>(promptStr.size()),
                tokens.data(), static_cast<int32_t>(tokens.size()), true, true);
        }
        if (nTokens <= 0) {
            return env->NewStringUTF("{\"action\":\"done\",\"message\":\"Empty prompt\"}");
        }
        tokens.resize(static_cast<size_t>(nTokens));
        llama_batch batch = llama_batch_get_one(tokens.data(), static_cast<int32_t>(tokens.size()));
        if (llama_decode(session->ctx, batch) != 0) {
            return env->NewStringUTF("{\"action\":\"handover\",\"reason\":\"decode_failed\"}");
        }
        nPast = nTokens;
    }

    auto sparams = llama_sampler_chain_default_params();
    llama_sampler* sampler = llama_sampler_chain_init(sparams);
    if (gbnfGrammarOrNull) {
        const char* grammarC = env->GetStringUTFChars(gbnfGrammarOrNull, nullptr);
        if (grammarC && std::strlen(grammarC) > 0) {
            llama_sampler_chain_add(sampler, llama_sampler_init_grammar(session->vocab, grammarC, "root"));
        }
        env->ReleaseStringUTFChars(gbnfGrammarOrNull, grammarC);
    }
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(0.2f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(42));

    std::string output;
    const int maxNewTokens = 192;
    for (int i = 0; i < maxNewTokens; ++i) {
        if (session->cancelRequested.load(std::memory_order_relaxed)) break;
        llama_token next = llama_sampler_sample(sampler, session->ctx, -1);
        llama_sampler_accept(sampler, next);
        if (llama_vocab_is_eog(session->vocab, next)) break;
        output += token_to_string(session->vocab, next);

        llama_batch step = llama_batch_get_one(&next, 1);
        if (llama_decode(session->ctx, step) != 0) break;
        nPast += 1;
    }

    llama_sampler_free(sampler);
    if (output.empty()) {
        return env->NewStringUTF("{\"action\":\"done\",\"message\":\"কাজ থামানো হয়েছে\"}");
    }
    return env->NewStringUTF(output.c_str());
#endif
}

JNIEXPORT void JNICALL
Java_dev_ankanbera_berafall_engine_llm_LlamaCppBridge_nativeCancel(
        JNIEnv* /* env */,
        jobject /* thiz */,
        jlong handle) {
    auto* session = reinterpret_cast<BeraFallSession*>(handle);
    if (session) {
        session->cancelRequested.store(true, std::memory_order_relaxed);
    }
}

JNIEXPORT void JNICALL
Java_dev_ankanbera_berafall_engine_llm_LlamaCppBridge_nativeUnload(
        JNIEnv* /* env */,
        jobject /* thiz */,
        jlong handle) {
    auto* session = reinterpret_cast<BeraFallSession*>(handle);
    if (!session) return;
#ifdef BERAFALL_HAS_MTMD
    if (session->mtmd) mtmd_free(session->mtmd);
#endif
#ifdef BERAFALL_HAS_LLAMA
    if (session->ctx) llama_free(session->ctx);
    if (session->model) llama_model_free(session->model);
#endif
    delete session;
}

} // extern "C"
