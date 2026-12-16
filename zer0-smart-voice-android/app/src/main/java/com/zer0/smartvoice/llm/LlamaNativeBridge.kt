package com.zer0.smartvoice.llm

object LlamaNativeBridge {
    private var libraryLoaded: Boolean = false

    init {
        libraryLoaded = runCatching {
            System.loadLibrary("zer0_llama")
            true
        }.getOrDefault(false)
    }

    fun isNativeLibraryAvailable(): Boolean = libraryLoaded

    external fun nativeLoadModel(modelPath: String, threads: Int): Long

    external fun nativeInferCommand(handle: Long, prompt: String, maxTokens: Int): String

    external fun nativeRelease(handle: Long)
}
