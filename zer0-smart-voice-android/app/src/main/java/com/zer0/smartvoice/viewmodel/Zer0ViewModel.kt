package com.zer0.smartvoice.viewmodel

import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zer0.smartvoice.bluetooth.BluetoothSppManager
import com.zer0.smartvoice.llm.LlamaCommandEngine
import com.zer0.smartvoice.model.AccuracyReview
import com.zer0.smartvoice.model.AppThemeMode
import com.zer0.smartvoice.model.BluetoothDeviceInfo
import com.zer0.smartvoice.model.BluetoothStatus
import com.zer0.smartvoice.model.LlamaEngineStatus
import com.zer0.smartvoice.model.LogDirection
import com.zer0.smartvoice.model.LogEntry
import com.zer0.smartvoice.model.MicStatus
import com.zer0.smartvoice.model.ScheduleRule
import com.zer0.smartvoice.model.SmartDeviceId
import com.zer0.smartvoice.model.VoiceHistoryEntry
import com.zer0.smartvoice.model.VoiceLanguage
import com.zer0.smartvoice.voice.BackgroundVoiceService
import com.zer0.smartvoice.voice.OfflineSpeechManager
import com.zer0.smartvoice.voice.ParsedVoiceIntent
import com.zer0.smartvoice.voice.VoiceCommandParser
import com.zer0.smartvoice.voice.VoiceFeedbackManager
import com.zer0.smartvoice.voice.VoicePackHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class Zer0UiState(
    val themeMode: AppThemeMode = AppThemeMode.DARK_CRIMSON,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.AUTO,
    val wakeWordEnabled: Boolean = true,
    val backgroundListeningEnabled: Boolean = false,
    val customWakeWord: String = VoiceCommandParser.DEFAULT_WAKE_WORD,
    val ttsFeedbackEnabled: Boolean = true,
    val preferOfflineSpeech: Boolean = true,
    val missingVoicePackLocale: String? = null,
    val isTtsMalayReady: Boolean = false,
    val isTtsEnglishReady: Boolean = false,
    val autoReconnectEnabled: Boolean = true,
    val useLlamaNlu: Boolean = true,
    val llamaStatus: LlamaEngineStatus = LlamaEngineStatus.IDLE,
    val bluetoothStatus: BluetoothStatus = BluetoothStatus.DISCONNECTED,
    val reconnectAttempt: Int = 0,
    val maxReconnectAttempts: Int = BluetoothSppManager.MAX_RECONNECT_ATTEMPTS,
    val connectedDeviceName: String? = null,
    val connectedDeviceAddress: String? = null,
    val esp32ReadyBanner: String? = null,
    val pairedDevices: List<BluetoothDeviceInfo> = emptyList(),
    val micStatus: MicStatus = MicStatus.STOPPED,
    val isListeningActive: Boolean = false,
    val micRmsLevel: Float = 0f,
    val lastTranscript: String = "",
    val partialTranscript: String = "",
    val deviceStates: Map<SmartDeviceId, Boolean> = SmartDeviceId.entries.associateWith { false },
    val schedules: List<ScheduleRule> = emptyList(),
    val showAddScheduleDialog: Boolean = false,
    val currentTimeDisplay: String = "",
    val logs: List<LogEntry> = emptyList(),
    val voiceHistory: List<VoiceHistoryEntry> = emptyList(),
    val isChristmasPlaying: Boolean = false,
    val christmasAutoScheduleEnabled: Boolean = true,
    val statusMessage: String? = null,
    val showDevicePicker: Boolean = false
)

class Zer0ViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("zer0_smart_voice_prefs", Context.MODE_PRIVATE)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private var logCounter = 0L

    private var historyCounter = 0L

    private val initialTheme = runCatching {
        AppThemeMode.valueOf(prefs.getString("theme_mode", AppThemeMode.DARK_CRIMSON.name)!!)
    }.getOrDefault(AppThemeMode.DARK_CRIMSON)

    private val initialLang = runCatching {
        VoiceLanguage.valueOf(prefs.getString("voice_lang", VoiceLanguage.AUTO.name)!!)
    }.getOrDefault(VoiceLanguage.AUTO)

    private val initialWakeWord = prefs.getString(
        "custom_wake_word",
        VoiceCommandParser.DEFAULT_WAKE_WORD
    )?.trim().orEmpty().ifEmpty { VoiceCommandParser.DEFAULT_WAKE_WORD }

    private val _uiState = MutableStateFlow(
        Zer0UiState(
            themeMode = initialTheme,
            voiceLanguage = initialLang,
            wakeWordEnabled = prefs.getBoolean("wake_word_enabled", true),
            backgroundListeningEnabled = prefs.getBoolean("background_listening_enabled", false),
            customWakeWord = initialWakeWord,
            ttsFeedbackEnabled = prefs.getBoolean("tts_enabled", true),
            preferOfflineSpeech = prefs.getBoolean("prefer_offline_speech", true),
            autoReconnectEnabled = prefs.getBoolean("auto_reconnect_enabled", true),
            useLlamaNlu = prefs.getBoolean("use_llama_nlu", true),
            schedules = loadSchedulesFromPrefs(),
            currentTimeDisplay = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
            christmasAutoScheduleEnabled = prefs.getBoolean("christmas_auto_schedule_enabled", true)
        )
    )
    val uiState: StateFlow<Zer0UiState> = _uiState.asStateFlow()

    private val bluetoothManager: BluetoothSppManager
    private val ttsManager: VoiceFeedbackManager
    private val speechManager: OfflineSpeechManager
    private val llamaEngine = LlamaCommandEngine(application)

    private var waitingCommandAfterWake = false
    private var christmasJob: Job? = null

    init {
        bluetoothManager = BluetoothSppManager(
            context = application,
            onStatusChanged = { status, name, address ->
                _uiState.update { state ->
                    state.copy(
                        bluetoothStatus = status,
                        connectedDeviceName = name,
                        connectedDeviceAddress = address,
                        esp32ReadyBanner = if (status == BluetoothStatus.CONNECTED) state.esp32ReadyBanner else null
                    )
                }
                when (status) {
                    BluetoothStatus.CONNECTED -> {
                        if (!address.isNullOrBlank()) {
                            prefs.edit().putString("last_bt_address", address).apply()
                        }
                        appendLog(LogDirection.SYSTEM, "Disambungkan ke $name ($address)")
                        val isMalay = _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH
                        speakIfEnabled(
                            if (isMalay) "Bluetooth disambungkan ke $name" else "Bluetooth connected to $name",
                            isMalay
                        )
                    }
                    BluetoothStatus.DISCONNECTED -> {
                        appendLog(LogDirection.SYSTEM, "Bluetooth terputus")
                    }
                    BluetoothStatus.CONNECTING -> {
                        appendLog(LogDirection.SYSTEM, "Menyambung ke $name...")
                    }
                    BluetoothStatus.RECONNECTING -> {
                        val attempt = _uiState.value.reconnectAttempt
                        val max = _uiState.value.maxReconnectAttempts
                        appendLog(LogDirection.SYSTEM, "Cuba sambung semula ke $name ($attempt/$max)...")
                    }
                    BluetoothStatus.ERROR -> {
                        appendLog(LogDirection.SYSTEM, "Ralat sambungan Bluetooth")
                    }
                }
            },
            onReconnectProgress = { attempt, maxAttempts ->
                _uiState.update {
                    it.copy(reconnectAttempt = attempt, maxReconnectAttempts = maxAttempts)
                }
            },
            onLineReceived = { line ->
                handleEsp32Response(line)
            },
            onError = { message ->
                _uiState.update { it.copy(statusMessage = message) }
                appendLog(LogDirection.SYSTEM, message)
            }
        )
        bluetoothManager.setAutoReconnectEnabled(_uiState.value.autoReconnectEnabled)

        ttsManager = VoiceFeedbackManager(
            context = application,
            onSpeakingStateChanged = { isSpeaking ->
                speechManager.onTtsSpeakingChanged(isSpeaking)
            },
            onLanguagesChecked = { msReady, enReady ->
                _uiState.update {
                    it.copy(isTtsMalayReady = msReady, isTtsEnglishReady = enReady)
                }
            }
        )

        speechManager = OfflineSpeechManager(
            context = application,
            onMicStatusChanged = { status ->
                _uiState.update { it.copy(micStatus = status) }
            },
            onRmsChanged = { rms ->
                _uiState.update { it.copy(micRmsLevel = rms) }
            },
            onPartialTranscript = { partial ->
                _uiState.update { it.copy(partialTranscript = partial) }
            },
            onFinalTranscript = { transcript ->
                _uiState.update { it.copy(lastTranscript = transcript, partialTranscript = "") }
                handleVoiceTranscript(transcript)
            },
            onErrorMessage = { message ->
                _uiState.update { it.copy(statusMessage = message) }
                appendLog(LogDirection.SYSTEM, message)
            },
            onMissingOfflinePack = { localeTag ->
                _uiState.update { it.copy(missingVoicePackLocale = localeTag) }
            }
        )

        speechManager.setLanguage(initialLang)
        speechManager.setWakeWordEnabled(_uiState.value.wakeWordEnabled)
        speechManager.setBackgroundListeningEnabled(_uiState.value.backgroundListeningEnabled)
        speechManager.setPreferOffline(_uiState.value.preferOfflineSpeech)
        speechManager.setCustomWakeWord(initialWakeWord)
        refreshPairedDevices()
        appendLog(LogDirection.SYSTEM, "Zer0 Smart Voice bersedia · Wake word: $initialWakeWord")

        // Auto-connect to last ESP32 or paired Zer0-Voice on startup when enabled
        if (_uiState.value.autoReconnectEnabled &&
            bluetoothManager.hasRequiredPermissions() &&
            bluetoothManager.isBluetoothAvailableAndEnabled()
        ) {
            val savedAddress = prefs.getString("last_bt_address", null)
            if (!savedAddress.isNullOrBlank()) {
                bluetoothManager.connectToAddress(savedAddress, isReconnectAttempt = false)
            } else {
                bluetoothManager.connectToPreferredZer0Device()
            }
        }

        // Initialize bundled llama.cpp SmolLM2-135M GGUF model asynchronously
        viewModelScope.launch {
            _uiState.update { it.copy(llamaStatus = LlamaEngineStatus.LOADING) }
            val resultStatus = llamaEngine.initialize()
            _uiState.update { it.copy(llamaStatus = resultStatus) }
            appendLog(
                LogDirection.AI,
                when (resultStatus) {
                    LlamaEngineStatus.READY -> "llama.cpp (SmolLM2-135M Q4_K_M) sedia untuk arahan percakapan"
                    LlamaEngineStatus.UNAVAILABLE -> "Enjin NLU ringan aktif (model GGUF belum ditemui)"
                    else -> "Status AI: $resultStatus"
                }
            )
        }

        // Start automated clock ticker for scheduled ESP32 ON/OFF timers
        startScheduleTicker()
    }

    fun toggleTheme() {
        val next = when (_uiState.value.themeMode) {
            AppThemeMode.DARK_CRIMSON -> AppThemeMode.LIGHT_EMERALD
            AppThemeMode.LIGHT_EMERALD -> AppThemeMode.CHRISTMAS
            AppThemeMode.CHRISTMAS -> AppThemeMode.DARK_CRIMSON
        }
        setTheme(next)
    }

    fun setTheme(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setChristmasAutoScheduleEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("christmas_auto_schedule_enabled", enabled).apply()
        _uiState.update { it.copy(christmasAutoScheduleEnabled = enabled) }
        appendLog(
            LogDirection.SYSTEM,
            if (enabled) {
                "Jadual Tema Krismas automatik (25/12 00:00): ON"
            } else {
                "Jadual Tema Krismas automatik (25/12 00:00): OFF"
            }
        )
    }

    fun toggleChristmasMode() {
        val isMalay = _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH
        setChristmasMode(!_uiState.value.isChristmasPlaying, isMalay = isMalay, spokenFeedback = false)
    }

    fun setChristmasMode(active: Boolean, isMalay: Boolean = true, spokenFeedback: Boolean = true) {
        if (active) {
            setTheme(AppThemeMode.CHRISTMAS)
            startChristmasBuzzerAndLights()
            val sent = bluetoothManager.sendCommand("CHRISTMAS:ON")
            if (sent) {
                appendLog(LogDirection.TX, "CHRISTMAS:ON")
            } else {
                appendLog(LogDirection.SYSTEM, "Mod Krismas aktif pada aplikasi (buzzer & beat LED)")
            }
            if (spokenFeedback) {
                speakIfEnabled(
                    if (isMalay) "Selamat Hari Krismas! Memainkan lagu dan lampu Krismas" else "It's Christmas! Playing Christmas melody and lights",
                    isMalay
                )
            }
        } else {
            stopChristmasBuzzerAndLights()
            val sent = bluetoothManager.sendCommand("CHRISTMAS:OFF")
            if (sent) {
                appendLog(LogDirection.TX, "CHRISTMAS:OFF")
            } else {
                appendLog(LogDirection.SYSTEM, "Mod Krismas dihentikan")
            }
            if (spokenFeedback) {
                speakIfEnabled(
                    if (isMalay) "Lagu Krismas dihentikan" else "Christmas mode stopped",
                    isMalay
                )
            }
        }
    }

    private fun startChristmasBuzzerAndLights() {
        christmasJob?.cancel()
        _uiState.update { it.copy(isChristmasPlaying = true) }

        val notesHz = intArrayOf(
            659, 659, 659,
            659, 659, 659,
            659, 784, 523, 587, 659,
            698, 698, 698, 698,
            698, 659, 659, 659, 659,
            659, 587, 587, 659, 587, 784,
            0
        )
        val durationsMs = intArrayOf(
            240, 240, 480,
            240, 240, 480,
            240, 240, 320, 160, 640,
            240, 240, 320, 160,
            240, 240, 240, 120, 120,
            240, 240, 240, 240, 480, 560,
            450
        )
        val ledMasks = intArrayOf(
            0b001, 0b010, 0b111,
            0b100, 0b010, 0b111,
            0b001, 0b011, 0b110, 0b101, 0b111,
            0b010, 0b100, 0b001, 0b011,
            0b110, 0b101, 0b010, 0b001, 0b100,
            0b011, 0b110, 0b101, 0b010, 0b100, 0b111,
            0b000
        )

        christmasJob = viewModelScope.launch(Dispatchers.IO) {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 10)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                    .apply { play() }
            }.getOrNull()

            try {
                var idx = 0
                while (isActive) {
                    val freq = notesHz[idx]
                    val durMs = durationsMs[idx]
                    val mask = ledMasks[idx]

                    _uiState.update { state ->
                        val nextMap = state.deviceStates.toMutableMap()
                        nextMap[SmartDeviceId.LED1] = (mask and 0b001) != 0
                        nextMap[SmartDeviceId.LED2] = (mask and 0b010) != 0
                        nextMap[SmartDeviceId.LED3] = (mask and 0b100) != 0
                        state.copy(deviceStates = nextMap)
                    }

                    if (track != null) {
                        val samplesCount = (sampleRate * durMs) / 1000
                        val pcm = ShortArray(samplesCount)
                        if (freq > 0) {
                            val halfPeriod = sampleRate.toDouble() / (2.0 * freq)
                            for (s in 0 until samplesCount) {
                                val phase = ((s / halfPeriod).toInt() % 2 == 0)
                                val fade = if (s > samplesCount - 160) (samplesCount - s) / 160.0 else 1.0
                                pcm[s] = ((if (phase) 5200 else -5200) * fade).toInt().toShort()
                            }
                        }
                        runCatching { track.write(pcm, 0, pcm.size) }
                    } else {
                        delay(durMs.toLong())
                    }

                    _uiState.update { state ->
                        val nextMap = state.deviceStates.toMutableMap()
                        nextMap[SmartDeviceId.LED1] = false
                        nextMap[SmartDeviceId.LED2] = false
                        nextMap[SmartDeviceId.LED3] = false
                        state.copy(deviceStates = nextMap)
                    }
                    delay(55L)
                    idx = (idx + 1) % notesHz.size
                }
            } finally {
                runCatching {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    private fun stopChristmasBuzzerAndLights() {
        christmasJob?.cancel()
        christmasJob = null
        _uiState.update { state ->
            val nextMap = state.deviceStates.toMutableMap()
            nextMap[SmartDeviceId.LED1] = false
            nextMap[SmartDeviceId.LED2] = false
            nextMap[SmartDeviceId.LED3] = false
            state.copy(isChristmasPlaying = false, deviceStates = nextMap)
        }
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        prefs.edit().putString("voice_lang", language.name).apply()
        _uiState.update { it.copy(voiceLanguage = language) }
        speechManager.setLanguage(language)
        appendLog(LogDirection.SYSTEM, "Bahasa suara: ${language.label}")
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("wake_word_enabled", enabled).apply()
        waitingCommandAfterWake = false
        _uiState.update { it.copy(wakeWordEnabled = enabled) }
        speechManager.setWakeWordEnabled(enabled)
        val wakeLabel = _uiState.value.customWakeWord
        appendLog(
            LogDirection.SYSTEM,
            if (enabled) "Wake word '$wakeLabel' diaktifkan" else "Mod arahan terus tanpa wake word"
        )
    }

    fun setBackgroundListeningEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("background_listening_enabled", enabled).apply()
        _uiState.update { it.copy(backgroundListeningEnabled = enabled) }
        speechManager.setBackgroundListeningEnabled(enabled)
        syncBackgroundServiceState()
        appendLog(
            LogDirection.SYSTEM,
            if (enabled) {
                "Pemanggilan di latar belakang: ON (kekal aktif bila aplikasi ditutup)"
            } else {
                "Pemanggilan di latar belakang: OFF (dijeda bila aplikasi ditutup)"
            }
        )
    }

    fun updateCustomWakeWord(phrase: String) {
        val cleaned = phrase.trim().replace(Regex("""\s+"""), " ")
        val finalPhrase = cleaned.ifEmpty { VoiceCommandParser.DEFAULT_WAKE_WORD }
        prefs.edit().putString("custom_wake_word", finalPhrase).apply()
        waitingCommandAfterWake = false
        _uiState.update { it.copy(customWakeWord = finalPhrase) }
        speechManager.setCustomWakeWord(finalPhrase)
        syncBackgroundServiceState()
        appendLog(LogDirection.SYSTEM, "Wake word dikemas kini kepada: '$finalPhrase'")
    }

    fun resetWakeWordToDefault() {
        updateCustomWakeWord(VoiceCommandParser.DEFAULT_WAKE_WORD)
    }

    private fun syncBackgroundServiceState() {
        val app = getApplication<Application>()
        val st = _uiState.value
        if (st.backgroundListeningEnabled && st.isListeningActive) {
            runCatching { BackgroundVoiceService.start(app, st.customWakeWord) }
        } else {
            runCatching { BackgroundVoiceService.stop(app) }
        }
    }

    fun setTtsFeedbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("tts_enabled", enabled).apply()
        _uiState.update { it.copy(ttsFeedbackEnabled = enabled) }
    }

    fun setAutoReconnectEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("auto_reconnect_enabled", enabled).apply()
        _uiState.update { it.copy(autoReconnectEnabled = enabled) }
        bluetoothManager.setAutoReconnectEnabled(enabled)
        appendLog(
            LogDirection.SYSTEM,
            if (enabled) "Auto-Reconnect Bluetooth diaktifkan" else "Auto-Reconnect Bluetooth dimatikan"
        )
    }

    fun setPreferOfflineSpeech(enabled: Boolean) {
        prefs.edit().putBoolean("prefer_offline_speech", enabled).apply()
        _uiState.update { it.copy(preferOfflineSpeech = enabled, missingVoicePackLocale = null) }
        speechManager.setPreferOffline(enabled)
        appendLog(
            LogDirection.SYSTEM,
            if (enabled) "Mod pengecaman suara: Offline sahaja" else "Mod pengecaman suara: Hibrid (Automatik)"
        )
    }

    fun enableHybridAndListen() {
        setPreferOfflineSpeech(false)
        _uiState.update { it.copy(statusMessage = null, missingVoicePackLocale = null) }
        startListening(directCommand = false)
    }

    fun installVoicePack(localeTag: String) {
        val opened = VoicePackHelper.openOfflineSpeechPackInstaller(getApplication(), localeTag)
        val label = if (localeTag.startsWith("ms", ignoreCase = true)) "Bahasa Melayu (ms-MY)" else "English (en-US)"
        appendLog(
            LogDirection.SYSTEM,
            if (opened) {
                "Membuka pemasang pek suara $label..."
            } else {
                "Sila buka Tetapan Telefon > Pengiktirafan Suara untuk pasang pek $label."
            }
        )
    }

    fun installTtsVoiceData() {
        val opened = VoicePackHelper.openTtsVoiceDataInstaller(getApplication())
        appendLog(
            LogDirection.SYSTEM,
            if (opened) "Membuka pemasang data suara TTS (ms-MY / en-US)..." else "Tetapan TTS tidak ditemui."
        )
    }

    fun setUseLlamaNlu(enabled: Boolean) {
        prefs.edit().putBoolean("use_llama_nlu", enabled).apply()
        _uiState.update { it.copy(useLlamaNlu = enabled) }
        appendLog(
            LogDirection.AI,
            if (enabled) "llama.cpp NLU percakapan diaktifkan" else "llama.cpp NLU dimatikan (mod kata kunci sahaja)"
        )
    }

    fun cancelAutoReconnect() {
        bluetoothManager.cancelAutoReconnect()
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null, missingVoicePackLocale = null) }
    }

    fun refreshPairedDevices() {
        val devices = bluetoothManager.getPairedDevices()
        _uiState.update { it.copy(pairedDevices = devices) }
    }

    fun openDevicePicker() {
        refreshPairedDevices()
        _uiState.update { it.copy(showDevicePicker = true) }
    }

    fun closeDevicePicker() {
        _uiState.update { it.copy(showDevicePicker = false) }
    }

    fun connectToDevice(device: BluetoothDeviceInfo) {
        _uiState.update { it.copy(showDevicePicker = false, statusMessage = null) }
        bluetoothManager.connectToAddress(device.address)
    }

    fun quickConnectZer0() {
        refreshPairedDevices()
        if (!bluetoothManager.isBluetoothAvailableAndEnabled()) {
            _uiState.update { it.copy(statusMessage = "Sila hidupkan Bluetooth terlebih dahulu.") }
            return
        }
        val connected = bluetoothManager.connectToPreferredZer0Device()
        if (!connected) {
            _uiState.update {
                it.copy(
                    showDevicePicker = true,
                    statusMessage = "Peranti 'Zer0-Voice' tidak ditemui dalam senarai paired. Pilih peranti secara manual."
                )
            }
        }
    }

    fun disconnectBluetooth() {
        bluetoothManager.disconnect()
    }

    fun startListening(directCommand: Boolean = false) {
        waitingCommandAfterWake = directCommand || !_uiState.value.wakeWordEnabled
        _uiState.update { it.copy(isListeningActive = true, statusMessage = null) }
        speechManager.startListening(directCommandMode = directCommand)
        syncBackgroundServiceState()
        appendLog(
            LogDirection.SYSTEM,
            if (directCommand || !_uiState.value.wakeWordEnabled) {
                "Mikrofon aktif — sebut arahan sekarang"
            } else {
                "Mikrofon aktif — sebut '${_uiState.value.customWakeWord}' untuk mula"
            }
        )
    }

    fun stopListening() {
        waitingCommandAfterWake = false
        _uiState.update { it.copy(isListeningActive = false, partialTranscript = "") }
        speechManager.stopListening()
        syncBackgroundServiceState()
        appendLog(LogDirection.SYSTEM, "Mikrofon dihentikan")
    }

    fun toggleListening() {
        if (_uiState.value.isListeningActive) {
            stopListening()
        } else {
            startListening(directCommand = false)
        }
    }

    fun onAppForegrounded() {
        ttsManager.checkAvailableLanguages()
        speechManager.onAppForegrounded()
    }

    fun onAppBackgrounded() {
        waitingCommandAfterWake = false
        speechManager.onAppBackgrounded()
    }

    fun toggleDevice(device: SmartDeviceId) {
        val current = _uiState.value.deviceStates[device] ?: false
        setDeviceState(device, !current, spokenFeedback = false, isMalay = _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH)
    }

    fun setAllDevices(turnOn: Boolean) {
        val isMalay = _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH
        executeDeviceCommands(SmartDeviceId.entries.toList(), turnOn, isMalay, spokenFeedback = true)
    }

    fun sendPing() {
        sendRawCommand("PING")
    }

    fun sendStatusQuery() {
        sendRawCommand("STATUS")
    }

    fun sendRawCommand(command: String) {
        val clean = command.trim().uppercase(Locale.ROOT)
        if (clean.isEmpty()) return
        if (clean == "CHRISTMAS:ON") {
            val isMalay = _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH
            setChristmasMode(active = true, isMalay = isMalay, spokenFeedback = false)
            return
        }
        if (clean == "CHRISTMAS:OFF") {
            val isMalay = _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH
            setChristmasMode(active = false, isMalay = isMalay, spokenFeedback = false)
            return
        }
        val sent = bluetoothManager.sendCommand(clean)
        if (sent) {
            appendLog(LogDirection.TX, clean)
        } else {
            _uiState.update {
                it.copy(statusMessage = "Bluetooth belum disambungkan ke ESP32 Zer0-Voice.")
            }
            appendLog(LogDirection.SYSTEM, "TX gagal (tidak bersambung): $clean")
        }
    }

    fun openAddScheduleDialog() {
        _uiState.update { it.copy(showAddScheduleDialog = true) }
    }

    fun closeAddScheduleDialog() {
        _uiState.update { it.copy(showAddScheduleDialog = false) }
    }

    fun addSchedule(
        targetKey: String,
        turnOn: Boolean,
        hour: Int,
        minute: Int,
        repeatDaily: Boolean
    ) {
        val newRule = ScheduleRule(
            id = UUID.randomUUID().toString(),
            targetKey = targetKey.uppercase(Locale.ROOT),
            turnOn = turnOn,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            enabled = true,
            repeatDaily = repeatDaily
        )
        val updated = (_uiState.value.schedules + newRule)
            .sortedWith(compareBy<ScheduleRule> { it.hour }.thenBy { it.minute })
        saveSchedulesToPrefs(updated)
        _uiState.update { it.copy(schedules = updated, showAddScheduleDialog = false) }
        appendLog(
            LogDirection.SYSTEM,
            "Jadual ditambah: ${newRule.formattedTime} · ${newRule.targetDisplayName} -> ${if (newRule.turnOn) "ON" else "OFF"}"
        )
    }

    fun toggleScheduleEnabled(id: String) {
        val updated = _uiState.value.schedules.map { rule ->
            if (rule.id == id) rule.copy(enabled = !rule.enabled, lastTriggeredDateKey = "") else rule
        }
        saveSchedulesToPrefs(updated)
        _uiState.update { it.copy(schedules = updated) }
    }

    fun deleteSchedule(id: String) {
        val removed = _uiState.value.schedules.firstOrNull { it.id == id }
        val updated = _uiState.value.schedules.filterNot { it.id == id }
        saveSchedulesToPrefs(updated)
        _uiState.update { it.copy(schedules = updated) }
        if (removed != null) {
            appendLog(
                LogDirection.SYSTEM,
                "Jadual dipadam: ${removed.formattedTime} (${removed.targetDisplayName})"
            )
        }
    }

    private fun startScheduleTicker() {
        viewModelScope.launch {
            while (isActive) {
                evaluateDueSchedules()
                delay(4000L)
            }
        }
    }

    private fun evaluateDueSchedules() {
        val cal = Calendar.getInstance()
        val nowHour = cal.get(Calendar.HOUR_OF_DAY)
        val nowMinute = cal.get(Calendar.MINUTE)
        val timeText = "%02d:%02d".format(nowHour, nowMinute)
        val dateMinuteKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}-$timeText"

        if (_uiState.value.currentTimeDisplay != timeText) {
            _uiState.update { it.copy(currentTimeDisplay = timeText) }
        }

        // Jadual automatik Tema Krismas setiap 25 Disember pada jam 00:00
        val nowMonth = cal.get(Calendar.MONTH)
        val nowDay = cal.get(Calendar.DAY_OF_MONTH)
        val nowYear = cal.get(Calendar.YEAR)
        if (_uiState.value.christmasAutoScheduleEnabled &&
            nowMonth == Calendar.DECEMBER &&
            nowDay == 25 &&
            nowHour == 0 &&
            nowMinute == 0 &&
            prefs.getInt("last_christmas_year", -1) != nowYear
        ) {
            prefs.edit().putInt("last_christmas_year", nowYear).apply()
            val isMalay = _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH
            appendLog(LogDirection.SYSTEM, "25/12 00:00 — Tema Krismas & lagu buzzer LED diaktifkan automatik!")
            setChristmasMode(active = true, isMalay = isMalay, spokenFeedback = true)
        }

        val currentSchedules = _uiState.value.schedules
        if (currentSchedules.isEmpty()) return

        var changed = false
        val dueRules = mutableListOf<ScheduleRule>()
        val updated = currentSchedules.map { rule ->
            if (rule.enabled &&
                rule.hour == nowHour &&
                rule.minute == nowMinute &&
                rule.lastTriggeredDateKey != dateMinuteKey
            ) {
                changed = true
                dueRules.add(rule)
                rule.copy(
                    enabled = if (rule.repeatDaily) true else false,
                    lastTriggeredDateKey = dateMinuteKey
                )
            } else {
                rule
            }
        }

        if (changed) {
            saveSchedulesToPrefs(updated)
            _uiState.update { it.copy(schedules = updated) }
            val isMalay = _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH
            dueRules.forEach { rule ->
                val targets = if (rule.targetKey.equals("ALL", ignoreCase = true)) {
                    SmartDeviceId.entries.toList()
                } else {
                    listOfNotNull(SmartDeviceId.fromProtocolKey(rule.targetKey))
                }
                appendLog(
                    LogDirection.SYSTEM,
                    "Timer ${rule.formattedTime}: ${rule.targetDisplayName} -> ${if (rule.turnOn) "ON" else "OFF"}"
                )
                if (targets.isNotEmpty()) {
                    executeDeviceCommands(targets, rule.turnOn, isMalay, spokenFeedback = true)
                }
            }
        }
    }

    private fun loadSchedulesFromPrefs(): List<ScheduleRule> {
        val raw = prefs.getString("device_schedules_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        ScheduleRule(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            targetKey = obj.optString("targetKey", "LED1"),
                            turnOn = obj.optBoolean("turnOn", true),
                            hour = obj.optInt("hour", 7).coerceIn(0, 23),
                            minute = obj.optInt("minute", 0).coerceIn(0, 59),
                            enabled = obj.optBoolean("enabled", true),
                            repeatDaily = obj.optBoolean("repeatDaily", true),
                            lastTriggeredDateKey = obj.optString("lastTriggeredDateKey", "")
                        )
                    )
                }
            }.sortedWith(compareBy<ScheduleRule> { it.hour }.thenBy { it.minute })
        }.getOrDefault(emptyList())
    }

    private fun saveSchedulesToPrefs(list: List<ScheduleRule>) {
        val arr = JSONArray()
        list.forEach { rule ->
            arr.put(
                JSONObject().apply {
                    put("id", rule.id)
                    put("targetKey", rule.targetKey)
                    put("turnOn", rule.turnOn)
                    put("hour", rule.hour)
                    put("minute", rule.minute)
                    put("enabled", rule.enabled)
                    put("repeatDaily", rule.repeatDaily)
                    put("lastTriggeredDateKey", rule.lastTriggeredDateKey)
                }
            )
        }
        prefs.edit().putString("device_schedules_json", arr.toString()).apply()
    }

    fun setVoiceHistoryReview(id: Long, review: AccuracyReview) {
        _uiState.update { state ->
            state.copy(
                voiceHistory = state.voiceHistory.map {
                    if (it.id == id) it.copy(review = review) else it
                }
            )
        }
    }

    fun clearVoiceHistory() {
        _uiState.update { it.copy(voiceHistory = emptyList()) }
    }

    fun runVoiceBenchmarkSuite() {
        val wake = _uiState.value.customWakeWord
        val samples = listOf(
            "$wake hidupkan lampu satu",
            "$wake matikan geganti dua",
            "$wake turn on LED 2",
            "$wake gelap sangat bilik ni buka lampu pertama",
            "$wake panas lah hidupkan kipas kat relay satu",
            "$wake saya nak tidur tutup semua",
            "$wake it's Christmas",
            "$wake ping",
            "$wake mainkan muzik"
        )
        viewModelScope.launch {
            samples.forEach { sample ->
                val startNs = System.nanoTime()
                val (intent, inferredByLlama) = llamaEngine.interpretConversationalSpeech(
                    rawUtterance = sample,
                    preferMalay = true,
                    customWakeWord = wake,
                    useLlamaModel = _uiState.value.useLlamaNlu
                )
                val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                recordVoiceHistory(sample, wake, intent, inferredByLlama, latencyMs)
            }
            appendLog(LogDirection.SYSTEM, "Ujian sampel suara selesai (${samples.size} arahan)")
        }
    }

    private fun recordVoiceHistory(
        rawTranscript: String,
        customWakeWord: String,
        intent: ParsedVoiceIntent,
        inferredByLlama: Boolean,
        latencyMs: Long,
        noWakeIgnored: Boolean = false
    ) {
        val normalized = VoiceCommandParser.normalize(rawTranscript)
        val hasWake = VoiceCommandParser.containsWakeWord(rawTranscript, customWakeWord)
        val (engineLabel, resolvedCmd, isRec, isMalay) = when {
            noWakeIgnored -> Quad("Diabaikan (Tiada Wake Word)", "NO_WAKE_WORD", false, _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH)
            intent is ParsedVoiceIntent.WakeWordOnly -> Quad("Enjin Peraturan", "WAKE_ACK", true, _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH)
            intent is ParsedVoiceIntent.SystemCommand -> Quad(
                if (inferredByLlama) "llama.cpp AI NLU" else "Enjin Peraturan",
                intent.command,
                true,
                intent.isMalay
            )
            intent is ParsedVoiceIntent.ChristmasMode -> Quad(
                if (inferredByLlama) "llama.cpp AI NLU" else "Enjin Peraturan",
                if (intent.active) "CHRISTMAS:ON" else "CHRISTMAS:OFF",
                true,
                intent.isMalay
            )
            intent is ParsedVoiceIntent.DeviceControl -> {
                val act = if (intent.turnOn) "ON" else "OFF"
                val cmd = if (intent.targets.size == SmartDeviceId.entries.size) {
                    "ALL:$act"
                } else {
                    intent.targets.joinToString(", ") { "${it.protocolKey}:$act" }
                }
                Quad(
                    if (inferredByLlama) "llama.cpp AI NLU" else "Enjin Peraturan",
                    cmd,
                    true,
                    intent.isMalay
                )
            }
            else -> Quad(
                "Tidak Dikenali",
                "—",
                false,
                (intent as? ParsedVoiceIntent.Unrecognized)?.isMalay ?: true
            )
        }

        val entry = VoiceHistoryEntry(
            id = ++historyCounter,
            timestamp = timeFormat.format(Date()),
            rawTranscript = rawTranscript,
            normalizedText = normalized,
            wakeWordMatched = hasWake,
            engine = engineLabel,
            resolvedCommand = resolvedCmd,
            isRecognized = isRec,
            isMalay = isMalay,
            latencyMs = latencyMs
        )
        _uiState.update { state ->
            state.copy(voiceHistory = (listOf(entry) + state.voiceHistory).take(150))
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun handleVoiceTranscript(transcript: String) {
        appendLog(LogDirection.VOICE, "\"$transcript\"")
        val preferMalay = _uiState.value.voiceLanguage != VoiceLanguage.ENGLISH
        val customWake = _uiState.value.customWakeWord
        val wakeRequired = _uiState.value.wakeWordEnabled && !waitingCommandAfterWake
        val hasWake = VoiceCommandParser.containsWakeWord(transcript, customWake)

        if (wakeRequired && !hasWake) {
            recordVoiceHistory(
                rawTranscript = transcript,
                customWakeWord = customWake,
                intent = ParsedVoiceIntent.Unrecognized(transcript, preferMalay),
                inferredByLlama = false,
                latencyMs = 1L,
                noWakeIgnored = true
            )
            speechManager.exitCommandWindowToWakeWord()
            return
        }

        viewModelScope.launch {
            val startNs = System.nanoTime()
            val (intent, inferredByLlama) = llamaEngine.interpretConversationalSpeech(
                rawUtterance = transcript,
                preferMalay = preferMalay,
                customWakeWord = customWake,
                useLlamaModel = _uiState.value.useLlamaNlu
            )
            val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            recordVoiceHistory(transcript, customWake, intent, inferredByLlama, latencyMs)

            if (inferredByLlama) {
                appendLog(LogDirection.AI, "llama.cpp mengenal pasti arahan (${latencyMs}ms)")
            }

            when (intent) {
                is ParsedVoiceIntent.WakeWordOnly -> {
                    waitingCommandAfterWake = true
                    ttsManager.playWakeChime()
                    speechManager.enterCommandWindow()
                    val prompt = if (preferMalay) "Ya, saya dengar" else "Yes, listening"
                    speakIfEnabled(prompt, preferMalay)
                }

                is ParsedVoiceIntent.DeviceControl -> {
                    waitingCommandAfterWake = false
                    ttsManager.playCommandSuccessBeep()
                    executeDeviceCommands(
                        targets = intent.targets,
                        turnOn = intent.turnOn,
                        isMalay = intent.isMalay,
                        spokenFeedback = true
                    )
                    speechManager.exitCommandWindowToWakeWord()
                }

                is ParsedVoiceIntent.SystemCommand -> {
                    waitingCommandAfterWake = false
                    ttsManager.playCommandSuccessBeep()
                    val sent = bluetoothManager.sendCommand(intent.command)
                    if (sent) {
                        appendLog(LogDirection.TX, intent.command)
                        val msg = when (intent.command) {
                            "PING" -> if (intent.isMalay) "Menghantar ping ke ESP32" else "Sending ping to ESP32"
                            else -> if (intent.isMalay) "Menyemak status peranti" else "Checking device status"
                        }
                        speakIfEnabled(msg, intent.isMalay)
                    } else {
                        val err = if (intent.isMalay) "Bluetooth belum disambungkan" else "Bluetooth is not connected"
                        _uiState.update { it.copy(statusMessage = err) }
                        speakIfEnabled(err, intent.isMalay)
                    }
                    speechManager.exitCommandWindowToWakeWord()
                }

                is ParsedVoiceIntent.ChristmasMode -> {
                    waitingCommandAfterWake = false
                    ttsManager.playCommandSuccessBeep()
                    setChristmasMode(active = intent.active, isMalay = intent.isMalay, spokenFeedback = true)
                    speechManager.exitCommandWindowToWakeWord()
                }

                is ParsedVoiceIntent.Unrecognized -> {
                    waitingCommandAfterWake = false
                    val msg = if (intent.isMalay) {
                        "Maaf, arahan tidak difahami"
                    } else {
                        "Sorry, command not recognized"
                    }
                    speakIfEnabled(msg, intent.isMalay)
                    speechManager.exitCommandWindowToWakeWord()
                }
            }
        }
    }

    private fun setDeviceState(
        device: SmartDeviceId,
        turnOn: Boolean,
        spokenFeedback: Boolean,
        isMalay: Boolean
    ) {
        executeDeviceCommands(listOf(device), turnOn, isMalay, spokenFeedback)
    }

    private fun executeDeviceCommands(
        targets: List<SmartDeviceId>,
        turnOn: Boolean,
        isMalay: Boolean,
        spokenFeedback: Boolean
    ) {
        if (_uiState.value.bluetoothStatus != BluetoothStatus.CONNECTED) {
            val err = if (isMalay) {
                "Bluetooth belum disambungkan ke Zer0-Voice"
            } else {
                "Bluetooth is not connected to Zer0-Voice"
            }
            _uiState.update { it.copy(statusMessage = err) }
            if (spokenFeedback) speakIfEnabled(err, isMalay)
            return
        }

        val actionStr = if (turnOn) "ON" else "OFF"
        viewModelScope.launch {
            targets.forEachIndexed { idx, device ->
                val cmd = "${device.protocolKey}:$actionStr"
                if (bluetoothManager.sendCommand(cmd)) {
                    appendLog(LogDirection.TX, cmd)
                }
                if (idx < targets.lastIndex) {
                    delay(65L)
                }
            }
        }

        if (spokenFeedback) {
            val feedback = buildFeedbackPhrase(targets, turnOn, isMalay)
            speakIfEnabled(feedback, isMalay)
        }
    }

    private fun buildFeedbackPhrase(
        targets: List<SmartDeviceId>,
        turnOn: Boolean,
        isMalay: Boolean
    ): String {
        if (targets.size == SmartDeviceId.entries.size) {
            return if (isMalay) {
                if (turnOn) "Semua peranti dihidupkan" else "Semua peranti dimatikan"
            } else {
                if (turnOn) "All devices turned on" else "All devices turned off"
            }
        }
        val names = targets.joinToString(", ") { if (isMalay) it.malayName else it.englishName }
        return if (isMalay) {
            if (turnOn) "$names dihidupkan" else "$names dimatikan"
        } else {
            if (turnOn) "$names turned on" else "$names turned off"
        }
    }

    private fun handleEsp32Response(line: String) {
        appendLog(LogDirection.RX, line)
        val upper = line.trim().uppercase(Locale.ROOT)
        when {
            upper == "PONG" -> {
                _uiState.update { it.copy(esp32ReadyBanner = "ESP32 PONG diterima") }
            }

            upper == "ZER0-VOICE:READY" -> {
                _uiState.update { it.copy(esp32ReadyBanner = "Zer0-Voice:READY") }
            }

            upper == "CHRISTMAS:ON" -> {
                _uiState.update { it.copy(isChristmasPlaying = true, esp32ReadyBanner = "CHRISTMAS:ON") }
            }

            upper == "CHRISTMAS:OFF" -> {
                _uiState.update { state ->
                    val nextMap = state.deviceStates.toMutableMap()
                    nextMap[SmartDeviceId.LED1] = false
                    nextMap[SmartDeviceId.LED2] = false
                    nextMap[SmartDeviceId.LED3] = false
                    state.copy(isChristmasPlaying = false, deviceStates = nextMap)
                }
            }

            upper.startsWith("ERROR:") -> {
                _uiState.update { it.copy(statusMessage = "ESP32 $upper") }
            }

            upper.contains(":") -> {
                val parts = upper.split(":", limit = 2)
                val device = SmartDeviceId.fromProtocolKey(parts[0])
                val stateStr = parts.getOrNull(1)
                if (device != null && (stateStr == "ON" || stateStr == "OFF")) {
                    val isOn = stateStr == "ON"
                    _uiState.update { state ->
                        val updatedMap = state.deviceStates.toMutableMap()
                        updatedMap[device] = isOn
                        state.copy(deviceStates = updatedMap)
                    }
                }
            }
        }
    }

    private fun speakIfEnabled(message: String, isMalay: Boolean) {
        if (_uiState.value.ttsFeedbackEnabled) {
            ttsManager.speak(message, isMalay)
        }
    }

    private fun appendLog(direction: LogDirection, message: String) {
        val entry = LogEntry(
            id = ++logCounter,
            timestamp = timeFormat.format(Date()),
            direction = direction,
            message = message
        )
        _uiState.update { state ->
            state.copy(logs = (listOf(entry) + state.logs).take(60))
        }
    }

    override fun onCleared() {
        super.onCleared()
        christmasJob?.cancel()
        runCatching { BackgroundVoiceService.stop(getApplication()) }
        speechManager.release()
        ttsManager.release()
        bluetoothManager.release()
        llamaEngine.release()
    }
}
