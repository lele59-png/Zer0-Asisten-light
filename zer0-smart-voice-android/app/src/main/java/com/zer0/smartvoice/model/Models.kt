package com.zer0.smartvoice.model

enum class AppThemeMode {
    DARK_CRIMSON,   // Hitam - Merah - Putih
    LIGHT_EMERALD,  // Putih - Hijau
    CHRISTMAS       // Tema Krismas (25/12)
}

enum class VoiceLanguage(val localeTag: String, val label: String) {
    AUTO("ms-MY", "BM + EN"),
    MALAY("ms-MY", "Bahasa Melayu"),
    ENGLISH("en-US", "English")
}

enum class BluetoothStatus {
    DISCONNECTED,
    CONNECTING,
    RECONNECTING,
    CONNECTED,
    ERROR
}

enum class LlamaEngineStatus {
    IDLE,
    LOADING,
    READY,
    UNAVAILABLE
}

enum class MicStatus {
    STOPPED,
    WAITING_WAKE_WORD,
    LISTENING_COMMAND,
    SPEAKING_TTS,
    PAUSED_BACKGROUND,
    ERROR
}

enum class SmartDeviceId(
    val protocolKey: String,
    val displayName: String,
    val malayName: String,
    val englishName: String,
    val gpioPin: Int,
    val isRelay: Boolean
) {
    LED1("LED1", "LED 1", "Lampu satu", "LED one", 23, false),
    LED2("LED2", "LED 2", "Lampu dua", "LED two", 22, false),
    LED3("LED3", "LED 3", "Lampu tiga", "LED three", 21, false),
    RELAY1("RELAY1", "RELAY 1", "Geganti satu", "Relay one", 19, true),
    RELAY2("RELAY2", "RELAY 2", "Geganti dua", "Relay two", 18, true);

    companion object {
        fun fromProtocolKey(key: String): SmartDeviceId? =
            entries.firstOrNull { it.protocolKey.equals(key.trim(), ignoreCase = true) }
    }
}

data class BluetoothDeviceInfo(
    val name: String,
    val address: String,
    val isZer0Target: Boolean
)

data class LogEntry(
    val id: Long,
    val timestamp: String,
    val direction: LogDirection,
    val message: String
)

enum class LogDirection {
    TX,
    RX,
    VOICE,
    AI,
    SYSTEM
}

data class ScheduleRule(
    val id: String,
    val targetKey: String, // "LED1", "LED2", "LED3", "RELAY1", "RELAY2", or "ALL"
    val turnOn: Boolean,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val repeatDaily: Boolean = true,
    val lastTriggeredDateKey: String = ""
) {
    val formattedTime: String
        get() = "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    val targetDisplayName: String
        get() = if (targetKey.equals("ALL", ignoreCase = true)) {
            "Semua Peranti"
        } else {
            SmartDeviceId.fromProtocolKey(targetKey)?.displayName ?: targetKey
        }
}

enum class DashboardTab(val label: String) {
    KAWALAN("Kawalan"),
    PROTOKOL("Protokol"),
    SEJARAH("Sejarah"),
    FIRMWARE("Firmware")
}

enum class AccuracyReview {
    UNVERIFIED,
    ACCURATE,
    INACCURATE
}

data class VoiceHistoryEntry(
    val id: Long,
    val timestamp: String,
    val rawTranscript: String,
    val normalizedText: String,
    val wakeWordMatched: Boolean,
    val engine: String,
    val resolvedCommand: String,
    val isRecognized: Boolean,
    val isMalay: Boolean,
    val latencyMs: Long,
    val review: AccuracyReview = AccuracyReview.UNVERIFIED
)
