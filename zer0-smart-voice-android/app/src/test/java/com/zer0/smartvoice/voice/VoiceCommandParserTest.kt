package com.zer0.smartvoice.voice

import com.zer0.smartvoice.model.SmartDeviceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    @Test
    fun wakeWordDetectsHeyZer0Variants() {
        assertTrue(VoiceCommandParser.containsWakeWord("Hey Zer0"))
        assertTrue(VoiceCommandParser.containsWakeWord("hey zero"))
        assertTrue(VoiceCommandParser.containsWakeWord("Hai zero hidupkan lampu satu"))
    }

    @Test
    fun customWakeWordDetectsAndStripsPhrase() {
        val custom = "Ok Rumah"
        assertTrue(VoiceCommandParser.containsWakeWord("Ok Rumah hidupkan lampu dua", custom))
        assertFalse(VoiceCommandParser.containsWakeWord("Hey Zer0 hidupkan lampu dua", custom))

        val parsed = VoiceCommandParser.parse("Ok Rumah hidupkan lampu dua", preferMalay = true, customWakeWord = custom)
        assertTrue(parsed is ParsedVoiceIntent.DeviceControl)
        parsed as ParsedVoiceIntent.DeviceControl
        assertEquals(listOf(SmartDeviceId.LED2), parsed.targets)
        assertEquals(true, parsed.turnOn)
    }

    @Test
    fun malayCommandParsesLedAndRelay() {
        val ledOn = VoiceCommandParser.parse("Hey Zer0 hidupkan lampu satu")
        assertTrue(ledOn is ParsedVoiceIntent.DeviceControl)
        ledOn as ParsedVoiceIntent.DeviceControl
        assertEquals(listOf(SmartDeviceId.LED1), ledOn.targets)
        assertEquals(true, ledOn.turnOn)
        assertEquals(true, ledOn.isMalay)

        val relayOff = VoiceCommandParser.parse("matikan geganti dua")
        assertTrue(relayOff is ParsedVoiceIntent.DeviceControl)
        relayOff as ParsedVoiceIntent.DeviceControl
        assertEquals(listOf(SmartDeviceId.RELAY2), relayOff.targets)
        assertEquals(false, relayOff.turnOn)
        assertEquals(true, relayOff.isMalay)
    }

    @Test
    fun englishCommandParsesAllAndSingleDevices() {
        val led2Off = VoiceCommandParser.parse("Turn off LED two", preferMalay = false)
        assertTrue(led2Off is ParsedVoiceIntent.DeviceControl)
        led2Off as ParsedVoiceIntent.DeviceControl
        assertEquals(listOf(SmartDeviceId.LED2), led2Off.targets)
        assertEquals(false, led2Off.turnOn)

        val allOn = VoiceCommandParser.parse("Hey Zer0 switch on all devices", preferMalay = false)
        assertTrue(allOn is ParsedVoiceIntent.DeviceControl)
        allOn as ParsedVoiceIntent.DeviceControl
        assertEquals(5, allOn.targets.size)
        assertEquals(true, allOn.turnOn)
        assertEquals(false, allOn.isMalay)

        val stopLed = VoiceCommandParser.parse("Hey Zer0 stop LED 1", preferMalay = false)
        assertTrue(stopLed is ParsedVoiceIntent.DeviceControl)
        stopLed as ParsedVoiceIntent.DeviceControl
        assertEquals(listOf(SmartDeviceId.LED1), stopLed.targets)
        assertEquals(false, stopLed.turnOn)

        val switchRelay = VoiceCommandParser.parse("Turn on switch 1", preferMalay = false)
        assertTrue(switchRelay is ParsedVoiceIntent.DeviceControl)
        switchRelay as ParsedVoiceIntent.DeviceControl
        assertEquals(listOf(SmartDeviceId.RELAY1), switchRelay.targets)
        assertEquals(true, switchRelay.turnOn)
    }

    @Test
    fun systemCommandsParsePingAndStatus() {
        val ping = VoiceCommandParser.parse("Hey Zer0 ping")
        assertTrue(ping is ParsedVoiceIntent.SystemCommand)
        assertEquals("PING", (ping as ParsedVoiceIntent.SystemCommand).command)

        val status = VoiceCommandParser.parse("semak status")
        assertTrue(status is ParsedVoiceIntent.SystemCommand)
        assertEquals("STATUS", (status as ParsedVoiceIntent.SystemCommand).command)
    }

    @Test
    fun christmasCommandParsesStartAndStop() {
        val startWithWake = VoiceCommandParser.parse("Hey Zer0 it's Christmas", preferMalay = false)
        assertTrue(startWithWake is ParsedVoiceIntent.ChristmasMode)
        assertTrue((startWithWake as ParsedVoiceIntent.ChristmasMode).active)

        val directStart = VoiceCommandParser.parse("it's Christmas")
        assertTrue(directStart is ParsedVoiceIntent.ChristmasMode)
        assertTrue((directStart as ParsedVoiceIntent.ChristmasMode).active)

        val stopXmas = VoiceCommandParser.parse("Hey Zer0 stop Christmas", preferMalay = false)
        assertTrue(stopXmas is ParsedVoiceIntent.ChristmasMode)
        assertFalse((stopXmas as ParsedVoiceIntent.ChristmasMode).active)
    }
}
