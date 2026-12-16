package com.zer0.smartvoice.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.speech.tts.TextToSpeech

object VoicePackHelper {

    /**
     * Opens the Android system screen to install/download offline speech recognition
     * and voice data packs (ms-MY / en-US). Uses a safe fallback chain across
     * Stock Android, Pixel, Samsung, Xiaomi/HyperOS, Oppo/Realme, and Vivo ROMs.
     */
    fun openOfflineSpeechPackInstaller(context: Context, localeTag: String): Boolean {
        val candidates = listOf(
            // Google Speech Services offline language pack download activity
            Intent().setComponent(
                ComponentName(
                    "com.google.android.tts",
                    "com.google.android.apps.speech.tts.googletts.settings.OfflineSpeechSettingsActivity"
                )
            ),
            // Legacy Google App offline speech pack installer
            Intent().setComponent(
                ComponentName(
                    "com.google.android.googlequicksearchbox",
                    "com.google.android.voicesearch.greco3.languagepack.InstallActivity"
                )
            ),
            // Android standard Voice Input settings (leads to Speech Services -> Offline speech recognition)
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            // Google/Android TTS voice data installer (downloads ms-MY / en-US voices)
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                putExtra("language", localeTag)
            },
            // Android TTS settings
            Intent("com.android.settings.TTS_SETTINGS"),
            // General Language & Input settings
            Intent(Settings.ACTION_LOCALE_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )

        return launchFirstAvailable(context, candidates)
    }

    /**
     * Opens the Android TextToSpeech voice data installer so the user can install
     * Bahasa Melayu (ms-MY) or English (en-US) TTS voices.
     */
    fun openTtsVoiceDataInstaller(context: Context): Boolean {
        val candidates = listOf(
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        return launchFirstAvailable(context, candidates)
    }

    private fun launchFirstAvailable(context: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }
}
