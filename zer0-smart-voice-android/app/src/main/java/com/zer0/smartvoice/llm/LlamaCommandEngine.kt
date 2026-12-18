package com.zer0.smartvoice.llm

import android.content.Context
import com.zer0.smartvoice.model.LlamaEngineStatus
import com.zer0.smartvoice.model.SmartDeviceId
import com.zer0.smartvoice.voice.ParsedVoiceIntent
import com.zer0.smartvoice.voice.VoiceCommandParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class LlamaCommandEngine(context: Context) {

    companion object {
        const val ASSET_MODEL_PATH = "models/smollm2-135m-instruct-q4_k_m.gguf"
        const val MODEL_FILENAME = "smollm2-135m-instruct-q4_k_m.gguf"
    }

    private val appContext = context.applicationContext
    private val inferenceMutex = Mutex()
    private var nativeHandle: Long = 0L

    @Volatile
    var status: LlamaEngineStatus = LlamaEngineStatus.IDLE
        private set

    suspend fun initialize(): LlamaEngineStatus = withContext(Dispatchers.IO) {
        if (nativeHandle != 0L) {
            status = LlamaEngineStatus.READY
            return@withContext status
        }
        if (!LlamaNativeBridge.isNativeLibraryAvailable()) {
            status = LlamaEngineStatus.UNAVAILABLE
            return@withContext status
        }

        status = LlamaEngineStatus.LOADING
        val modelFile = extractBundledModelIfNeeded()
        if (modelFile == null || !modelFile.exists() || modelFile.length() < 1024L) {
            status = LlamaEngineStatus.UNAVAILABLE
            return@withContext status
        }

        val cores = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        val handle = runCatching {
            LlamaNativeBridge.nativeLoadModel(modelFile.absolutePath, cores)
        }.getOrDefault(0L)

        nativeHandle = handle
        status = if (handle != 0L) LlamaEngineStatus.READY else LlamaEngineStatus.UNAVAILABLE
        status
    }

    private fun extractBundledModelIfNeeded(): File? {
        val targetDir = File(appContext.filesDir, "models")
        if (!targetDir.exists()) targetDir.mkdirs()
        val outFile = File(targetDir, MODEL_FILENAME)
        if (outFile.exists() && outFile.length() > 1_000_000L) {
            return outFile
        }

        return runCatching {
            appContext.assets.open(ASSET_MODEL_PATH).use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            outFile
        }.getOrNull()
    }

    suspend fun interpretConversationalSpeech(
        rawUtterance: String,
        preferMalay: Boolean,
        customWakeWord: String,
        useLlamaModel: Boolean
    ): Pair<ParsedVoiceIntent, Boolean> {
        // 1. Fast-path deterministic command parser
        val fastIntent = VoiceCommandParser.parse(rawUtterance, preferMalay, customWakeWord)
        if (fastIntent !is ParsedVoiceIntent.Unrecognized) {
            return fastIntent to false
        }

        val cleanedUtterance = VoiceCommandParser.stripWakeWord(rawUtterance, customWakeWord)
            .ifBlank { rawUtterance.trim() }

        // 2. Real llama.cpp inference with bundled SmolLM2-135M GGUF model
        if (useLlamaModel && nativeHandle != 0L && status == LlamaEngineStatus.READY) {
            val llmOutput = runLlamaPrompt(cleanedUtterance)
            val parsedFromLlm = parseLlmProtocolOutput(llmOutput, cleanedUtterance, preferMalay)
            if (parsedFromLlm != null) {
                return parsedFromLlm to true
            }
        }

        // 3. Semantic conversational fallback when GGUF asset is absent or ambiguous
        val semanticFallback = parseConversationalSemanticFallback(cleanedUtterance, preferMalay)
        if (semanticFallback != null) {
            return semanticFallback to false
        }

        return fastIntent to false
    }

    private suspend fun runLlamaPrompt(utterance: String): String = withContext(Dispatchers.IO) {
        inferenceMutex.withLock {
            if (nativeHandle == 0L) return@withLock ""
            val prompt = buildString {
                append("<|im_start|>system\n")
                append("Map Malay or English smart-home speech to ONE command token only: ")
                append("LED1:ON, LED1:OFF, LED2:ON, LED2:OFF, LED3:ON, LED3:OFF, ")
                append("RELAY1:ON, RELAY1:OFF, RELAY2:ON, RELAY2:OFF, ALL:ON, ALL:OFF, CHRISTMAS:ON, CHRISTMAS:OFF, PING, STATUS, or NONE.\n")
                append("Examples:\n")
                append("gelap sangat bilik ni buka lampu pertama -> LED1:ON\n")
                append("panas lah hidupkan kipas kat relay satu -> RELAY1:ON\n")
                append("saya nak tidur tutup semua -> ALL:OFF\n")
                append("it's christmas -> CHRISTMAS:ON\n")
                append("please turn on the second light -> LED2:ON\n")
                append("check esp32 connection -> PING\n")
                append("<|im_end|>\n")
                append("<|im_start|>user\n")
                append(utterance)
                append("\n<|im_end|>\n<|im_start|>assistant\n")
            }
            runCatching {
                LlamaNativeBridge.nativeInferCommand(nativeHandle, prompt, 14)
            }.getOrDefault("")
        }
    }

    private fun parseLlmProtocolOutput(
        rawOutput: String,
        originalUtterance: String,
        preferMalay: Boolean
    ): ParsedVoiceIntent? {
        val upper = rawOutput.trim().uppercase(Locale.ROOT)
        if (upper.isBlank() || upper.contains("NONE")) return null

        val isMalay = detectLanguageIsMalay(originalUtterance, preferMalay)

        if (upper.contains("PING")) return ParsedVoiceIntent.SystemCommand("PING", isMalay)
        if (upper.contains("STATUS")) return ParsedVoiceIntent.SystemCommand("STATUS", isMalay)
        if (upper.contains("CHRISTMAS:ON")) return ParsedVoiceIntent.ChristmasMode(true, isMalay)
        if (upper.contains("CHRISTMAS:OFF")) return ParsedVoiceIntent.ChristmasMode(false, isMalay)
        if (upper.contains("ALL:ON")) return ParsedVoiceIntent.DeviceControl(SmartDeviceId.entries.toList(), true, isMalay)
        if (upper.contains("ALL:OFF")) return ParsedVoiceIntent.DeviceControl(SmartDeviceId.entries.toList(), false, isMalay)

        val match = Regex("""(LED[1-3]|RELAY[1-2]):(ON|OFF)""").find(upper) ?: return null
        val device = SmartDeviceId.fromProtocolKey(match.groupValues[1]) ?: return null
        val turnOn = match.groupValues[2] == "ON"
        return ParsedVoiceIntent.DeviceControl(listOf(device), turnOn, isMalay)
    }

    private fun parseConversationalSemanticFallback(
        utterance: String,
        preferMalay: Boolean
    ): ParsedVoiceIntent? {
        val lower = utterance.lowercase(Locale.ROOT)
        val isMalay = detectLanguageIsMalay(lower, preferMalay)

        if (Regex("""\b(alive|connected|connection|sambung|sambungan|ok ke|hidup ke)\b""").containsMatchIn(lower)) {
            return ParsedVoiceIntent.SystemCommand("PING", isMalay)
        }

        // Ordinal & room-context Malay/English conversational understanding
        val wantsOff = Regex("""\b(tidur|sleep|keluar|leaving|gelap|darkness|tutup|padam|matikan|mati|off|stop)\b""").containsMatchIn(lower) &&
            !Regex("""\b(gelap sangat|too dark|so dark)\b""").containsMatchIn(lower)
        val wantsOn = Regex("""\b(gelap sangat|too dark|so dark|panas|hot|buka|hidup|hidupkan|nyalakan|pasang|on|start)\b""").containsMatchIn(lower)

        if (!wantsOn && !wantsOff) return null
        val turnOn = wantsOn && !wantsOff

        val targets = mutableListOf<SmartDeviceId>()
        when {
            Regex("""\b(semua|all|everything|seluruh|seisi)\b""").containsMatchIn(lower) -> {
                targets.addAll(SmartDeviceId.entries)
            }
            Regex("""\b(pertama|first|1st)\b""").containsMatchIn(lower) -> {
                if (lower.contains("relay") || lower.contains("kipas") || lower.contains("fan") || lower.contains("geganti")) {
                    targets.add(SmartDeviceId.RELAY1)
                } else {
                    targets.add(SmartDeviceId.LED1)
                }
            }
            Regex("""\b(kedua|second|2nd)\b""").containsMatchIn(lower) -> {
                if (lower.contains("relay") || lower.contains("kipas") || lower.contains("fan") || lower.contains("geganti")) {
                    targets.add(SmartDeviceId.RELAY2)
                } else {
                    targets.add(SmartDeviceId.LED2)
                }
            }
            Regex("""\b(ketiga|third|3rd)\b""").containsMatchIn(lower) -> {
                targets.add(SmartDeviceId.LED3)
            }
            Regex("""\b(kipas|fan|aircond|plug|soket)\b""").containsMatchIn(lower) -> {
                targets.add(SmartDeviceId.RELAY1)
            }
            Regex("""\b(gelap sangat|too dark|so dark|bilik)\b""").containsMatchIn(lower) -> {
                targets.add(SmartDeviceId.LED1)
            }
        }

        if (targets.isEmpty()) return null
        return ParsedVoiceIntent.DeviceControl(targets.distinct(), turnOn, isMalay)
    }

    private fun detectLanguageIsMalay(text: String, fallback: Boolean): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        val malayHints = listOf("bilik", "tolong", "buka", "tutup", "hidup", "mati", "lampu", "kipas", "gelap", "panas", "tidur", "semua", "pertama", "kedua", "ketiga", "sangat", "lah", "ni", "nak")
        if (malayHints.any { lower.contains(it) }) return true
        val englishHints = listOf("please", "turn", "switch", "light", "dark", "hot", "sleep", "first", "second", "third", "all")
        if (englishHints.any { lower.contains(it) }) return false
        return fallback
    }

    fun release() {
        if (nativeHandle != 0L) {
            runCatching { LlamaNativeBridge.nativeRelease(nativeHandle) }
            nativeHandle = 0L
        }
        status = LlamaEngineStatus.IDLE
    }
}
