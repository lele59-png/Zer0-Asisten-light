#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>

#include "llama.h"

#define LOG_TAG "Zer0LlamaJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

struct LlamaEngineHandle {
    llama_model* model = nullptr;
    int threads = 4;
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

    auto* handle = new LlamaEngineHandle();
    handle->model = model;
    handle->threads = nThreads > 0 ? nThreads : 4;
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
    if (!handle->model) return env->NewStringUTF("");

    const char* promptCStr = env->GetStringUTFChars(jPrompt, nullptr);
    if (!promptCStr) return env->NewStringUTF("");
    std::string prompt(promptCStr);
    env->ReleaseStringUTFChars(jPrompt, promptCStr);

    const llama_vocab* vocab = llama_model_get_vocab(handle->model);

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

    llama_context_params ctxParams = llama_context_default_params();
    ctxParams.n_ctx = 384;
    ctxParams.n_batch = 256;
    ctxParams.n_threads = handle->threads;
    ctxParams.n_threads_batch = handle->threads;

    llama_context* ctx = llama_init_from_model(handle->model, ctxParams);
    if (!ctx) {
        LOGE("Failed to create llama_context");
        return env->NewStringUTF("");
    }

    llama_batch batch = llama_batch_get_one(tokens.data(), static_cast<int32_t>(tokens.size()));
    if (llama_decode(ctx, batch) != 0) {
        LOGE("llama_decode failed on prompt");
        llama_free(ctx);
        return env->NewStringUTF("");
    }

    auto sparams = llama_sampler_chain_default_params();
    llama_sampler* sampler = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(sampler, llama_sampler_init_greedy());

    std::string output;
    const int limit = maxTokens > 0 ? maxTokens : 16;

    for (int i = 0; i < limit; ++i) {
        llama_token newToken = llama_sampler_sample(sampler, ctx, -1);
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
        if (llama_decode(ctx, nextBatch) != 0) {
            break;
        }
    }

    llama_sampler_free(sampler);
    llama_free(ctx);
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
    if (handle->model) {
        llama_model_free(handle->model);
        handle->model = nullptr;
    }
    delete handle;
    llama_backend_free();
}

} // extern "C"
