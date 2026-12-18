package com.zer0.smartvoice.voice

import com.zer0.smartvoice.model.SmartDeviceId
import java.util.Locale

sealed class ParsedVoiceIntent {
    data object WakeWordOnly : ParsedVoiceIntent()
    data class DeviceControl(
        val targets: List<SmartDeviceId>,
        val turnOn: Boolean,
        val isMalay: Boolean
    ) : ParsedVoiceIntent()

    data class SystemCommand(
        val command: String, // "PING" or "STATUS"
        val isMalay: Boolean
    ) : ParsedVoiceIntent()

    data class ChristmasMode(
        val active: Boolean,
        val isMalay: Boolean
    ) : ParsedVoiceIntent()

    data class Unrecognized(
        val rawText: String,
        val isMalay: Boolean
    ) : ParsedVoiceIntent()
}

object VoiceCommandParser {

    const val DEFAULT_WAKE_WORD = "Hey Zer0"

    private val defaultWakeWordPatterns = listOf(
        Regex("""\b(hey|hei|hai|hi|eh|a)\s+(zer0|zero|xero|hero|nero|ziro|ser0|sero)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bheyzer0\b|\bheyzero\b""", RegexOption.IGNORE_CASE)
    )

    private val malayTokens = setOf(
        "hidup", "hidupkan", "nyala", "nyalakan", "buka", "pasang", "onkan",
        "mati", "matikan", "padam", "padamkan", "tutup", "offkan", "aktifkan", "nyahaktifkan",
        "lampu", "geganti", "suis", "satu", "dua", "tiga", "semua", "semak", "uji"
    )

    private val onKeywords = listOf(
        "hidupkan", "hidup", "nyalakan", "nyala", "buka", "pasang", "aktifkan", "onkan",
        "turn on", "switch on", "power on", "enable", "activate", "start", "open", "on"
    )

    private val offKeywords = listOf(
        "matikan", "mati", "padamkan", "padam", "tutup", "nyahaktifkan", "offkan",
        "turn off", "switch off", "power off", "disable", "deactivate", "stop", "close", "off"
    )

    private fun isUsingDefaultWakeWord(customWakeWord: String): Boolean {
        val cleaned = customWakeWord.trim()
        return cleaned.isEmpty() ||
            cleaned.equals(DEFAULT_WAKE_WORD, ignoreCase = true) ||
            cleaned.equals("Hey Zero", ignoreCase = true)
    }

    private fun buildWakePatterns(customWakeWord: String): List<Regex> {
        if (isUsingDefaultWakeWord(customWakeWord)) {
            return defaultWakeWordPatterns
        }
        val normalizedPhrase = normalize(customWakeWord)
        if (normalizedPhrase.isBlank()) {
            return defaultWakeWordPatterns
        }
        val tokens = normalizedPhrase.split(" ").filter { it.isNotBlank() }
        val spacedPattern = tokens.joinToString("""\s+""") { Regex.escape(it) }
        val joinedPattern = tokens.joinToString("") { Regex.escape(it) }
        return listOf(
            Regex("""\b$spacedPattern\b""", RegexOption.IGNORE_CASE),
            Regex("""\b$joinedPattern\b""", RegexOption.IGNORE_CASE)
        )
    }

    fun containsWakeWord(rawText: String, customWakeWord: String = DEFAULT_WAKE_WORD): Boolean {
        val normalized = normalize(rawText)
        val patterns = buildWakePatterns(customWakeWord)
        return patterns.any { it.containsMatchIn(normalized) }
    }

    fun stripWakeWord(rawText: String, customWakeWord: String = DEFAULT_WAKE_WORD): String {
        var result = normalize(rawText)
        for (pattern in buildWakePatterns(customWakeWord)) {
            result = pattern.replace(result, " ")
        }
        return result.replace(Regex("""\s+"""), " ").trim()
    }

    fun parse(
        rawText: String,
        preferMalay: Boolean = true,
        customWakeWord: String = DEFAULT_WAKE_WORD
    ): ParsedVoiceIntent {
        val normalizedFull = normalize(rawText)
        val hasWakeWord = containsWakeWord(normalizedFull, customWakeWord)
        val commandBody = if (hasWakeWord) stripWakeWord(normalizedFull, customWakeWord) else normalizedFull

        if (hasWakeWord && commandBody.isBlank()) {
            return ParsedVoiceIntent.WakeWordOnly
        }

        val isMalay = detectMalay(rawText, preferMalay)

        // Check PING / STATUS
        if (containsAnyWord(commandBody, listOf("ping", "uji sambungan", "test connection"))) {
            return ParsedVoiceIntent.SystemCommand("PING", isMalay)
        }
        if (containsAnyWord(commandBody, listOf("status", "semak status", "check status", "keadaan"))) {
            return ParsedVoiceIntent.SystemCommand("STATUS", isMalay)
        }
        if (containsAnyWord(commandBody, listOf("christmas", "xmas", "krismas", "hari natal"))) {
            val wantsStop = containsAnyWord(
                commandBody,
                listOf("stop", "off", "henti", "hentikan", "tutup", "padam", "matikan", "mati", "disable", "tamatkan")
            )
            return ParsedVoiceIntent.ChristmasMode(active = !wantsStop, isMalay = isMalay)
        }

        val actionOn = detectAction(commandBody)
        val targets = detectTargets(commandBody)

        if (actionOn != null && targets.isNotEmpty()) {
            return ParsedVoiceIntent.DeviceControl(
                targets = targets,
                turnOn = actionOn,
                isMalay = isMalay
            )
        }

        if (hasWakeWord && commandBody.split(" ").size <= 1 && actionOn == null && targets.isEmpty()) {
            return ParsedVoiceIntent.WakeWordOnly
        }

        return ParsedVoiceIntent.Unrecognized(rawText.trim(), isMalay)
    }

    fun normalize(input: String): String {
        var text = input.lowercase(Locale.ROOT)
            .replace("zer0", "zero")
            .replace("l e d", "led")
            .replace("l.e.d", "led")
            .replace(Regex("""\bswitch\s+on\b"""), "turn on")
            .replace(Regex("""\bswitch\s+off\b"""), "turn off")
            .replace(Regex("""\b(relays|relai|rele|geganti)\b"""), "relay")
            .replace(Regex("""\b(lampu|lights|light|leds)\b"""), "led")
            .replace(Regex("""\b(suis|switch)\b"""), "relay")
            .replace(Regex("""\b(satu|one|won)\b"""), "1")
            .replace(Regex("""\b(dua|two|too|to)\b"""), "2")
            .replace(Regex("""\b(tiga|three|tree)\b"""), "3")

        text = text.replace(Regex("""\b(led|relay)(\d)\b"""), "$1 $2")
        return text.replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun detectMalay(rawOriginal: String, fallback: Boolean): Boolean {
        val rawWords = rawOriginal.lowercase(Locale.ROOT)
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
        val hasMalay = rawWords.any { it in malayTokens }
        if (hasMalay) return true
        val englishTokens = setOf("turn", "switch", "open", "close", "enable", "disable", "check", "all", "everything", "light", "lights", "relay")
        if (rawWords.any { it in englishTokens }) return false
        return fallback
    }

    private fun detectAction(body: String): Boolean? {
        val padded = " $body "
        val hasOn = onKeywords.any { kw ->
            if (kw.contains(" ")) padded.contains(" $kw ") else Regex("""\b$kw\b""").containsMatchIn(body)
        }
        val hasOff = offKeywords.any { kw ->
            if (kw.contains(" ")) padded.contains(" $kw ") else Regex("""\b$kw\b""").containsMatchIn(body)
        }
        return when {
            hasOn && !hasOff -> true
            hasOff && !hasOn -> false
            else -> null
        }
    }

    private fun detectTargets(body: String): List<SmartDeviceId> {
        if (Regex("""\b(all|semua|everything)\b""").containsMatchIn(body)) {
            if (Regex("""\brelay\b""").containsMatchIn(body) && !Regex("""\bled\b""").containsMatchIn(body)) {
                return listOf(SmartDeviceId.RELAY1, SmartDeviceId.RELAY2)
            }
            if (Regex("""\bled\b""").containsMatchIn(body) && !Regex("""\brelay\b""").containsMatchIn(body)) {
                return listOf(SmartDeviceId.LED1, SmartDeviceId.LED2, SmartDeviceId.LED3)
            }
            return SmartDeviceId.entries.toList()
        }

        val matched = mutableListOf<SmartDeviceId>()
        if (Regex("""\bled\s*1\b""").containsMatchIn(body)) matched += SmartDeviceId.LED1
        if (Regex("""\bled\s*2\b""").containsMatchIn(body)) matched += SmartDeviceId.LED2
        if (Regex("""\bled\s*3\b""").containsMatchIn(body)) matched += SmartDeviceId.LED3
        if (Regex("""\brelay\s*1\b""").containsMatchIn(body)) matched += SmartDeviceId.RELAY1
        if (Regex("""\brelay\s*2\b""").containsMatchIn(body)) matched += SmartDeviceId.RELAY2

        if (matched.isNotEmpty() && Regex("""\bled\b""").containsMatchIn(body)) {
            if (Regex("""\b1\b""").containsMatchIn(body) && SmartDeviceId.LED1 !in matched) matched += SmartDeviceId.LED1
            if (Regex("""\b2\b""").containsMatchIn(body) && SmartDeviceId.LED2 !in matched) matched += SmartDeviceId.LED2
            if (Regex("""\b3\b""").containsMatchIn(body) && SmartDeviceId.LED3 !in matched) matched += SmartDeviceId.LED3
        }
        if (matched.isNotEmpty() && Regex("""\brelay\b""").containsMatchIn(body) && !Regex("""\bled\b""").containsMatchIn(body)) {
            if (Regex("""\b1\b""").containsMatchIn(body) && SmartDeviceId.RELAY1 !in matched) matched += SmartDeviceId.RELAY1
            if (Regex("""\b2\b""").containsMatchIn(body) && SmartDeviceId.RELAY2 !in matched) matched += SmartDeviceId.RELAY2
        }

        return matched.distinct()
    }

    private fun containsAnyWord(body: String, keywords: List<String>): Boolean {
        return keywords.any { kw -> Regex("""\b${Regex.escape(kw)}\b""").containsMatchIn(body) }
    }
}
