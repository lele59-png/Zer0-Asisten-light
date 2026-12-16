package com.zer0.smartvoice.voice

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

class VoiceFeedbackManager(
    context: Context,
    private val onSpeakingStateChanged: (Boolean) -> Unit,
    private val onLanguagesChecked: (msReady: Boolean, enReady: Boolean) -> Unit = { _, _ -> }
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var isReady = false
    private val toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 75)
    }.getOrNull()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.setSpeechRate(1.03f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    onSpeakingStateChanged(true)
                }

                override fun onDone(utteranceId: String?) {
                    onSpeakingStateChanged(false)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onSpeakingStateChanged(false)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    onSpeakingStateChanged(false)
                }
            })
            checkAvailableLanguages()
        }
    }

    fun checkAvailableLanguages() {
        if (!isReady) return
        val engine = tts ?: return
        val msCode = runCatching { engine.isLanguageAvailable(Locale("ms", "MY")) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val enCode = runCatching { engine.isLanguageAvailable(Locale.US) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        val msOk = msCode >= TextToSpeech.LANG_AVAILABLE
        val enOk = enCode >= TextToSpeech.LANG_AVAILABLE
        onLanguagesChecked(msOk, enOk)
    }

    fun playWakeChime() {
        runCatching {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 160)
        }
    }

    fun playCommandSuccessBeep() {
        runCatching {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
        }
    }

    fun speak(message: String, isMalay: Boolean) {
        if (!isReady || message.isBlank()) {
            onSpeakingStateChanged(false)
            return
        }
        val targetLocale = if (isMalay) Locale("ms", "MY") else Locale.US
        val langResult = tts?.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.US)
        }

        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        onSpeakingStateChanged(true)
        val result = tts?.speak(message, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result == TextToSpeech.ERROR) {
            onSpeakingStateChanged(false)
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }
}
