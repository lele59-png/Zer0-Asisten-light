package com.zer0.smartvoice.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.zer0.smartvoice.model.MicStatus
import com.zer0.smartvoice.model.VoiceLanguage

class OfflineSpeechManager(
    context: Context,
    private val onMicStatusChanged: (MicStatus) -> Unit,
    private val onRmsChanged: (Float) -> Unit,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit,
    private val onErrorMessage: (String) -> Unit,
    private val onMissingOfflinePack: (String) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private var isListeningRequested = false
    private var isWakeWordEnabled = true
    private var allowBackgroundListening = false
    private var preferOfflineSpeech = true
    private var customWakeWord: String = VoiceCommandParser.DEFAULT_WAKE_WORD
    private var isAppInForeground = true
    private var isTtsSpeaking = false
    private var isInCommandWindow = false
    private var selectedLanguage: VoiceLanguage = VoiceLanguage.AUTO
    private var activeLocaleTag: String = VoiceLanguage.AUTO.localeTag
    private var fallbackAttempted = false

    private val commandWindowTimeoutRunnable = Runnable {
        val canListenNow = isAppInForeground || allowBackgroundListening
        if (isInCommandWindow && isListeningRequested && canListenNow && isWakeWordEnabled) {
            isInCommandWindow = false
            onMicStatusChanged(MicStatus.WAITING_WAKE_WORD)
            restartRecognition(delayMs = 150L)
        }
    }

    private val restartRunnable = Runnable {
        startRecognizerInternal()
    }

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun setCustomWakeWord(phrase: String) {
        val trimmed = phrase.trim()
        customWakeWord = trimmed.ifEmpty { VoiceCommandParser.DEFAULT_WAKE_WORD }
    }

    fun setLanguage(language: VoiceLanguage) {
        selectedLanguage = language
        activeLocaleTag = language.localeTag
        fallbackAttempted = false
        val canListenNow = isAppInForeground || allowBackgroundListening
        if (isListeningRequested && canListenNow && !isTtsSpeaking) {
            restartRecognition(delayMs = 120L)
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        isWakeWordEnabled = enabled
        if (!enabled) {
            mainHandler.removeCallbacks(commandWindowTimeoutRunnable)
        }
        val canListenNow = isAppInForeground || allowBackgroundListening
        if (isListeningRequested && canListenNow && !isTtsSpeaking) {
            isInCommandWindow = !enabled
            restartRecognition(delayMs = 120L)
        }
    }

    fun setBackgroundListeningEnabled(enabled: Boolean) {
        allowBackgroundListening = enabled
        if (!enabled && !isAppInForeground && isListeningRequested) {
            onAppBackgrounded()
        } else if (enabled && !isAppInForeground && isListeningRequested && !isTtsSpeaking) {
            restartRecognition(delayMs = 180L)
        }
    }

    fun setPreferOffline(enabled: Boolean) {
        preferOfflineSpeech = enabled
        fallbackAttempted = false
        val canListenNow = isAppInForeground || allowBackgroundListening
        if (isListeningRequested && canListenNow && !isTtsSpeaking) {
            restartRecognition(delayMs = 120L)
        }
    }

    fun startListening(directCommandMode: Boolean = false) {
        if (!hasAudioPermission()) {
            onMicStatusChanged(MicStatus.ERROR)
            onErrorMessage("Kebenaran mikrofon diperlukan / Microphone permission required.")
            return
        }
        if (!isSpeechRecognitionAvailable()) {
            onMicStatusChanged(MicStatus.ERROR)
            onErrorMessage("Perkhidmatan pengecaman suara tidak tersedia / Speech recognition service unavailable.")
            return
        }

        isListeningRequested = true
        isInCommandWindow = directCommandMode || !isWakeWordEnabled
        fallbackAttempted = false

        if (isInCommandWindow && isWakeWordEnabled) {
            scheduleCommandTimeout()
        }

        val canListenNow = isAppInForeground || allowBackgroundListening
        if (canListenNow && !isTtsSpeaking) {
            restartRecognition(delayMs = 60L)
        }
    }

    fun stopListening() {
        isListeningRequested = false
        isInCommandWindow = false
        mainHandler.removeCallbacks(commandWindowTimeoutRunnable)
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.post {
            destroyRecognizer()
            onRmsChanged(0f)
            onMicStatusChanged(MicStatus.STOPPED)
        }
    }

    fun enterCommandWindow() {
        if (!isListeningRequested) return
        isInCommandWindow = true
        scheduleCommandTimeout()
        val canListenNow = isAppInForeground || allowBackgroundListening
        if (canListenNow && !isTtsSpeaking) {
            onMicStatusChanged(MicStatus.LISTENING_COMMAND)
            restartRecognition(delayMs = 180L)
        }
    }

    fun exitCommandWindowToWakeWord() {
        mainHandler.removeCallbacks(commandWindowTimeoutRunnable)
        isInCommandWindow = !isWakeWordEnabled
        val canListenNow = isAppInForeground || allowBackgroundListening
        if (isListeningRequested && canListenNow && !isTtsSpeaking) {
            onMicStatusChanged(
                if (isInCommandWindow) MicStatus.LISTENING_COMMAND else MicStatus.WAITING_WAKE_WORD
            )
            restartRecognition(delayMs = 200L)
        }
    }

    fun onTtsSpeakingChanged(speaking: Boolean) {
        isTtsSpeaking = speaking
        val canListenNow = isAppInForeground || allowBackgroundListening
        mainHandler.post {
            if (speaking) {
                mainHandler.removeCallbacks(restartRunnable)
                destroyRecognizer()
                onRmsChanged(0f)
                onMicStatusChanged(MicStatus.SPEAKING_TTS)
            } else if (isListeningRequested && canListenNow) {
                restartRecognition(delayMs = 220L)
            } else if (!isListeningRequested) {
                onMicStatusChanged(MicStatus.STOPPED)
            }
        }
    }

    fun onAppForegrounded() {
        isAppInForeground = true
        if (isListeningRequested && !isTtsSpeaking) {
            restartRecognition(delayMs = 250L)
        } else if (!isListeningRequested) {
            onMicStatusChanged(MicStatus.STOPPED)
        }
    }

    fun onAppBackgrounded() {
        isAppInForeground = false
        if (allowBackgroundListening && isListeningRequested) {
            if (!isTtsSpeaking) {
                restartRecognition(delayMs = 180L)
            }
            return
        }
        mainHandler.removeCallbacks(commandWindowTimeoutRunnable)
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.post {
            destroyRecognizer()
            onRmsChanged(0f)
            if (isListeningRequested) {
                onMicStatusChanged(MicStatus.PAUSED_BACKGROUND)
            } else {
                onMicStatusChanged(MicStatus.STOPPED)
            }
        }
    }

    private fun scheduleCommandTimeout() {
        mainHandler.removeCallbacks(commandWindowTimeoutRunnable)
        mainHandler.postDelayed(commandWindowTimeoutRunnable, 8500L)
    }

    private fun restartRecognition(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun startRecognizerInternal() {
        val canListenNow = isAppInForeground || allowBackgroundListening
        if (!isListeningRequested || !canListenNow || isTtsSpeaking) return
        if (!hasAudioPermission() || !isSpeechRecognitionAvailable()) return

        destroyRecognizer()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                val targetState = if (isInCommandWindow || !isWakeWordEnabled) {
                    MicStatus.LISTENING_COMMAND
                } else {
                    MicStatus.WAITING_WAKE_WORD
                }
                onMicStatusChanged(targetState)
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                this@OfflineSpeechManager.onRmsChanged(normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                onRmsChanged(0f)
            }

            override fun onError(error: Int) {
                onRmsChanged(0f)
                val canListenNow = isAppInForeground || allowBackgroundListening
                if (!isListeningRequested || !canListenNow || isTtsSpeaking) return

                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        restartRecognition(delayMs = 180L)
                    }

                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        restartRecognition(delayMs = 450L)
                    }

                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                    SpeechRecognizer.ERROR_SERVER -> {
                        if (!preferOfflineSpeech) {
                            preferOfflineSpeech = true
                            onErrorMessage("Tiada internet — bertukar automatik ke pengecaman suara offline.")
                            restartRecognition(delayMs = 250L)
                        } else {
                            onMissingOfflinePack(activeLocaleTag)
                            onErrorMessage("Tiada sambungan internet. Pasang pek suara offline ($activeLocaleTag) dalam Tetapan.")
                            stopListening()
                        }
                    }

                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                        if (!fallbackAttempted && selectedLanguage == VoiceLanguage.AUTO) {
                            fallbackAttempted = true
                            activeLocaleTag = if (activeLocaleTag == "ms-MY") "en-US" else "ms-MY"
                            restartRecognition(delayMs = 200L)
                        } else {
                            onMissingOfflinePack(activeLocaleTag)
                            onErrorMessage("Pek suara offline ($activeLocaleTag) belum dipasang pada peranti.")
                            stopListening()
                        }
                    }

                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        onErrorMessage("Kebenaran mikrofon ditolak / Microphone permission denied.")
                        stopListening()
                    }

                    SpeechRecognizer.ERROR_AUDIO -> {
                        onErrorMessage("Mikrofon sedang digunakan oleh aplikasi lain.")
                        restartRecognition(delayMs = 900L)
                    }

                    else -> {
                        restartRecognition(delayMs = 500L)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                onRmsChanged(0f)
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val best = matches.firstOrNull { VoiceCommandParser.containsWakeWord(it, customWakeWord) }
                    ?: matches.firstOrNull()
                    ?: ""
                val canListenNow = isAppInForeground || allowBackgroundListening
                if (best.isNotBlank()) {
                    onFinalTranscript(best)
                } else if (isListeningRequested && canListenNow && !isTtsSpeaking) {
                    restartRecognition(delayMs = 180L)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val partial = matches.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    onPartialTranscript(partial)
                    // Fast wake-word trigger on partial transcript when in standby
                    if (!isInCommandWindow && isWakeWordEnabled && VoiceCommandParser.containsWakeWord(partial, customWakeWord)) {
                        val remainder = VoiceCommandParser.stripWakeWord(partial, customWakeWord)
                        if (remainder.isBlank()) {
                            onMicStatusChanged(MicStatus.LISTENING_COMMAND)
                        }
                    }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLocaleTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, activeLocaleTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOfflineSpeech)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
        }

        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            onMicStatusChanged(MicStatus.ERROR)
            onErrorMessage("Gagal memulakan pengecaman suara: ${it.localizedMessage ?: "Unknown"}")
        }
    }

    private fun destroyRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun release() {
        isListeningRequested = false
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.post { destroyRecognizer() }
    }
}
