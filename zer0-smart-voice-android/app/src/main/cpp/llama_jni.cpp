#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>
#include <cstring>

#include "llama.h"

#define LOG_TAG "Zer0LlamaJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

struct LlamaEngineHandle {
    llama_model* model = nullptr;
    llama_context* ctx = nullptr;
};

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_zer0_smartvoice_llm_LlamaNativeBridge_nativeLoadModel(
    JNIEnv* env,
    jobject /* thiz */,
    jstring jModelPath,
    jint nThreads
) {
    const char* modelPath = env->GetStringUTFChars(jModelPath, nullptr);
    if (!modelPath) return 0L;

    llama_backend_init();

    llama_model_params modelParams = llama_model_default_params();
    modelParams.n_gpu_layers = 0;

    llama_model* model = llama_model_load_from_file(modelPath, modelParams);
    env->ReleaseStringUTFChars(jModelPath, modelPath);

    if (!model) {
        LOGE("Failed to load GGUF model");
        return 0L;
    }

    llama_context_params ctxParams = llama_context_default_params();
    ctxParams.n_ctx = 512;
    ctxParams.n_batch = 256;
    ctxParams.n_threads = nThreads > 0 ? nThreads : 4;
    ctxParams.n_threads_batch = ctxParams.n_threads;

    llama_context* ctx = llama_init_from_model(model, ctxParams);
    if (!ctx) {
        LOGE("Failed to create llama_context");
        llama_model_free(model);
        return 0L;
    }

    auto* handle = new LlamaEngineHandle();
    handle->model = model;
    handle->ctx = ctx;
    LOGI("Loaded llama.cpp model successfully");
    return reinterpret_cast<jlong>(handle);
}

JNIEXPORT jstring JNICALL
Java_com_zer0_smartvoice_llm_LlamaNativeBridge_nativeInferCommand(
    JNIEnv* env,
    jobject /* thiz */,
    jlong jHandle,
    jstring jPrompt,
    jint maxTokens
) {
    if (jHandle == 0L) return env->NewStringUTF("");
    auto* handle = reinterpret_cast<LlamaEngineHandle*>(jHandle);
    if (!handle->model || !handle->ctx) return env->NewStringUTF("");

    const char* promptCStr = env->GetStringUTFChars(jPrompt, nullptr);
    if (!promptCStr) return env->NewStringUTF("");
    std::string prompt(promptCStr);
    env->ReleaseStringUTFChars(jPrompt, promptCStr);

    const llama_vocab* vocab = llama_model_get_vocab(handle->model);

    // Tokenize prompt
    int nPromptTokens = -llama_tokenize(
        vocab,
        prompt.c_str(),
        static_cast<int32_t>(prompt.size()),
        nullptr,
        0,
        true,
        true
    );
    if (nPromptTokens <= 0) {
        return env->NewStringUTF("");
    }

    std::vector<llama_token> tokens(static_cast<size_t>(nPromptTokens));
    if (llama_tokenize(
            vocab,
            prompt.c_str(),
            static_cast<int32_t>(prompt.size()),
            tokens.data(),
            nPromptTokens,
            true,
            true
        ) < 0) {
        return env->NewStringUTF("");
    }

    // Clear KV cache before each short command inference
    llama_kv_cache_clear(handle->ctx);

    llama_batch batch = llama_batch_get_one(tokens.data(), static_cast<int32_t>(tokens.size()));
    if (llama_decode(handle->ctx, batch) != 0) {
        LOGE("llama_decode failed on prompt");
        return env->NewStringUTF("");
    }

    auto sparams = llama_sampler_chain_default_params();
    llama_sampler* sampler = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(sampler, llama_sampler_init_greedy());

    std::string output;
    const int limit = maxTokens > 0 ? maxTokens : 16;

    for (int i = 0; i < limit; ++i) {
        llama_token newToken = llama_sampler_sample(sampler, handle->ctx, -1);
        if (llama_vocab_is_eog(vocab, newToken)) {
            break;
        }

        char pieceBuf[128];
        int pieceLen = llama_token_to_piece(vocab, newToken, pieceBuf, sizeof(pieceBuf), 0, false);
        if (pieceLen > 0) {
            output.append(pieceBuf, static_cast<size_t>(pieceLen));
            if (output.find('\n') != std::string::npos) {
                break;
            }
        }

        llama_batch nextBatch = llama_batch_get_one(&newToken, 1);
        if (llama_decode(handle->ctx, nextBatch) != 0) {
            break;
        }
    }

    llama_sampler_free(sampler);
    return env->NewStringUTF(output.c_str());
}

JNIEXPORT void JNICALL
Java_com_zer0_smartvoice_llm_LlamaNativeBridge_nativeRelease(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jlong jHandle
) {
    if (jHandle == 0L) return;
    auto* handle = reinterpret_cast<LlamaEngineHandle*>(jHandle);
    if (handle->ctx) {
        llama_free(handle->ctx);
        handle->ctx = nullptr;
    }
    if (handle->model) {
        llama_model_free(handle->model);
        handle->model = nullptr;
    }
    delete handle;
    llama_backend_free();
}

} // extern "C"
