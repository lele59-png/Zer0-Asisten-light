import { useMemo, useState } from 'react';
import {
  Bluetooth,
  Check,
  Copy,
  Cpu,
  Download,
  FileCode2,
  Music,
  RotateCcw,
} from 'lucide-react';

interface FirmwarePinsConfig {
  btDeviceName: string;
  led1: number;
  led2: number;
  led3: number;
  relay1: number;
  relay2: number;
  buzzer: number;
  pwmChannel: number;
  relayActiveLow: boolean;
}

const DEFAULT_CONFIG: FirmwarePinsConfig = {
  btDeviceName: 'Zer0-Voice',
  led1: 23,
  led2: 22,
  led3: 21,
  relay1: 19,
  relay2: 18,
  buzzer: 25,
  pwmChannel: 0,
  relayActiveLow: false,
};

export function generateEsp32FirmwareCode(
  cfg: FirmwarePinsConfig,
  asPureCpp = false
): string {
  const safeBtName = (cfg.btDeviceName.trim() || 'Zer0-Voice').replace(/"/g, '');
  const arduinoHeader = asPureCpp ? '#include <Arduino.h>\n' : '';
  const relayOnVal = cfg.relayActiveLow ? 'LOW' : 'HIGH';
  const relayOffVal = cfg.relayActiveLow ? 'HIGH' : 'LOW';

  return `${arduinoHeader}#include "BluetoothSerial.h"

#if !defined(CONFIG_BT_ENABLED) || !defined(CONFIG_BLUEDROID_ENABLED)
#error Bluetooth is not enabled! Please run \`make menuconfig\` to enable it.
#endif

BluetoothSerial SerialBT;

// ============================================================
// 1. PEMETAAN PIN GPIO (LED, RELAY & BUZZER PWM)
// ============================================================
#define BT_DEVICE_NAME    "${safeBtName}"
#define LED1_PIN          ${cfg.led1}
#define LED2_PIN          ${cfg.led2}
#define LED3_PIN          ${cfg.led3}
#define RELAY1_PIN        ${cfg.relay1}
#define RELAY2_PIN        ${cfg.relay2}
#define BUZZER_PIN        ${cfg.buzzer}
#define BUZZER_PWM_CH     ${cfg.pwmChannel}
#define BUZZER_PWM_RES    8

struct DeviceGpioMap {
  const char* key;
  uint8_t pin;
  bool isRelay;
};

const DeviceGpioMap DEVICE_MAP[] = {
  { "LED1",   LED1_PIN,   false },
  { "LED2",   LED2_PIN,   false },
  { "LED3",   LED3_PIN,   false },
  { "RELAY1", RELAY1_PIN, true  },
  { "RELAY2", RELAY2_PIN, true  }
};
const size_t DEVICE_COUNT = sizeof(DEVICE_MAP) / sizeof(DEVICE_MAP[0]);

// ============================================================
// 2. PEMAIN MELODI BUZZER PWM (ESP32 LEDC) + BEAT LED
// ============================================================
#define NOTE_REST 0
#define NOTE_C5   523
#define NOTE_D5   587
#define NOTE_E5   659
#define NOTE_F5   698
#define NOTE_G5   784

bool christmasPlaying = false;
int christmasNoteIndex = 0;
unsigned long christmasStepStartMs = 0;
bool christmasNoteActive = false;

const int CHRISTMAS_MELODY[] = {
  NOTE_E5, NOTE_E5, NOTE_E5,
  NOTE_E5, NOTE_E5, NOTE_E5,
  NOTE_E5, NOTE_G5, NOTE_C5, NOTE_D5, NOTE_E5,
  NOTE_F5, NOTE_F5, NOTE_F5, NOTE_F5,
  NOTE_F5, NOTE_E5, NOTE_E5, NOTE_E5, NOTE_E5,
  NOTE_E5, NOTE_D5, NOTE_D5, NOTE_E5, NOTE_D5, NOTE_G5,
  NOTE_REST
};

const int CHRISTMAS_DURATIONS_MS[] = {
  240, 240, 480,
  240, 240, 480,
  240, 240, 320, 160, 640,
  240, 240, 320, 160,
  240, 240, 240, 120, 120,
  240, 240, 240, 240, 480, 560,
  450
};

// Bitmask beat LED: bit 0 = LED1, bit 1 = LED2, bit 2 = LED3
const uint8_t CHRISTMAS_LED_BEAT[] = {
  0b001, 0b010, 0b111,
  0b100, 0b010, 0b111,
  0b001, 0b011, 0b110, 0b101, 0b111,
  0b010, 0b100, 0b001, 0b011,
  0b110, 0b101, 0b010, 0b001, 0b100,
  0b011, 0b110, 0b101, 0b010, 0b100, 0b111,
  0b000
};

const int CHRISTMAS_TOTAL_NOTES = sizeof(CHRISTMAS_MELODY) / sizeof(CHRISTMAS_MELODY[0]);

void initBuzzerPwm() {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcAttach(BUZZER_PIN, 2000, BUZZER_PWM_RES);
  ledcWriteTone(BUZZER_PIN, 0);
#else
  ledcSetup(BUZZER_PWM_CH, 2000, BUZZER_PWM_RES);
  ledcAttachPin(BUZZER_PIN, BUZZER_PWM_CH);
  ledcWriteTone(BUZZER_PWM_CH, 0);
#endif
}

void playBuzzerPwmTone(int freqHz) {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcWriteTone(BUZZER_PIN, (uint32_t)freqHz);
#else
  ledcWriteTone(BUZZER_PWM_CH, (double)freqHz);
#endif
}

void stopBuzzerPwm() {
#if defined(ESP_ARDUINO_VERSION_MAJOR) && ESP_ARDUINO_VERSION_MAJOR >= 3
  ledcWriteTone(BUZZER_PIN, 0);
  ledcWrite(BUZZER_PIN, 0);
#else
  ledcWriteTone(BUZZER_PWM_CH, 0);
  ledcWrite(BUZZER_PWM_CH, 0);
#endif
}

void applyChristmasLedBeat(uint8_t mask) {
  digitalWrite(LED1_PIN, (mask & 0b001) ? HIGH : LOW);
  digitalWrite(LED2_PIN, (mask & 0b010) ? HIGH : LOW);
  digitalWrite(LED3_PIN, (mask & 0b100) ? HIGH : LOW);
}

void startChristmasTheme() {
  christmasPlaying = true;
  christmasNoteIndex = 0;
  christmasNoteActive = false;
  christmasStepStartMs = millis();
  SerialBT.println("CHRISTMAS:ON");
}

void stopChristmasTheme() {
  christmasPlaying = false;
  christmasNoteActive = false;
  stopBuzzerPwm();
  applyChristmasLedBeat(0);
  SerialBT.println("CHRISTMAS:OFF");
}

void updateChristmasPwmPlayer() {
  if (!christmasPlaying) return;

  unsigned long now = millis();
  int noteHz = CHRISTMAS_MELODY[christmasNoteIndex];
  int durationMs = CHRISTMAS_DURATIONS_MS[christmasNoteIndex];
  const int gapMs = 55;

  if (!christmasNoteActive) {
    christmasNoteActive = true;
    christmasStepStartMs = now;
    if (noteHz > 0) {
      playBuzzerPwmTone(noteHz);
    } else {
      stopBuzzerPwm();
    }
    applyChristmasLedBeat(CHRISTMAS_LED_BEAT[christmasNoteIndex]);
  } else if (now - christmasStepStartMs >= (unsigned long)durationMs) {
    stopBuzzerPwm();
    applyChristmasLedBeat(0);
    if (now - christmasStepStartMs >= (unsigned long)(durationMs + gapMs)) {
      christmasNoteActive = false;
      christmasNoteIndex = (christmasNoteIndex + 1) % CHRISTMAS_TOTAL_NOTES;
    }
  }
}

// ============================================================
// 3. PENGENDALI SERIAL BLUETOOTH & KAWALAN GPIO
// ============================================================
String btRxBuffer = "";

int resolvePinLevel(bool isRelay, bool turnOn) {
  if (!isRelay) return turnOn ? HIGH : LOW;
  return turnOn ? ${relayOnVal} : ${relayOffVal};
}

void setDeviceState(const String& device, bool state) {
  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    if (device == DEVICE_MAP[i].key) {
      digitalWrite(DEVICE_MAP[i].pin, resolvePinLevel(DEVICE_MAP[i].isRelay, state));
      SerialBT.println(device + String(state ? ":ON" : ":OFF"));
      return;
    }
  }
  SerialBT.println("ERROR:UNKNOWN_DEVICE");
}

void setAllDevices(bool state) {
  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    digitalWrite(DEVICE_MAP[i].pin, resolvePinLevel(DEVICE_MAP[i].isRelay, state));
    SerialBT.println(String(DEVICE_MAP[i].key) + String(state ? ":ON" : ":OFF"));
  }
}

void processBluetoothCommand(String cmd) {
  cmd.trim();
  cmd.toUpperCase();
  if (cmd.isEmpty()) return;

  if (cmd == "PING") {
    SerialBT.println("PONG");
    return;
  }
  if (cmd == "STATUS") {
    SerialBT.println("Zer0-Voice:READY");
    return;
  }
  if (cmd == "CHRISTMAS:ON") {
    startChristmasTheme();
    return;
  }
  if (cmd == "CHRISTMAS:OFF") {
    stopChristmasTheme();
    return;
  }

  int separator = cmd.indexOf(':');
  if (separator < 0) {
    SerialBT.println("ERROR:INVALID_COMMAND");
    return;
  }

  String device = cmd.substring(0, separator);
  String action = cmd.substring(separator + 1);
  if (action != "ON" && action != "OFF") {
    SerialBT.println("ERROR:INVALID_ACTION");
    return;
  }

  bool turnOn = (action == "ON");
  if (device == "ALL") {
    setAllDevices(turnOn);
  } else {
    setDeviceState(device, turnOn);
  }
}

void handleBluetoothSerial() {
  while (SerialBT.available()) {
    char c = (char)SerialBT.read();
    if (c == '\\n') {
      processBluetoothCommand(btRxBuffer);
      btRxBuffer = "";
    } else if (c != '\\r') {
      if (btRxBuffer.length() < 80) {
        btRxBuffer += c;
      } else {
        btRxBuffer = "";
        SerialBT.println("ERROR:COMMAND_TOO_LONG");
      }
    }
  }
}

void setup() {
  Serial.begin(115200);

  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    pinMode(DEVICE_MAP[i].pin, OUTPUT);
    digitalWrite(DEVICE_MAP[i].pin, resolvePinLevel(DEVICE_MAP[i].isRelay, false));
  }

  initBuzzerPwm();

  SerialBT.begin(BT_DEVICE_NAME);
  Serial.println("Zer0 Smart Voice Ready");
  Serial.print("Bluetooth Classic SPP: ");
  Serial.println(BT_DEVICE_NAME);
}

void loop() {
  handleBluetoothSerial();
  updateChristmasPwmPlayer();
}`;
}

export function FirmwareExportView() {
  const [config, setConfig] = useState<FirmwarePinsConfig>(DEFAULT_CONFIG);
  const [format, setFormat] = useState<'ino' | 'cpp'>('ino');
  const [copied, setCopied] = useState(false);

  const generatedCode = useMemo(
    () => generateEsp32FirmwareCode(config, format === 'cpp'),
    [config, format]
  );

  const lineCount = useMemo(() => generatedCode.split('\n').length, [generatedCode]);

  const handleCopy = async () => {
    await navigator.clipboard.writeText(generatedCode);
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  };

  const handleDownloadFile = async (targetFormat: 'ino' | 'cpp') => {
    const isDefaultIno =
      targetFormat === 'ino' &&
      JSON.stringify(config) === JSON.stringify(DEFAULT_CONFIG);

    let content = generateEsp32FirmwareCode(config, targetFormat === 'cpp');
    if (isDefaultIno && navigator.onLine) {
      try {
        const res = await fetch('/api/download-firmware');
        if (res.ok) {
          content = await res.text();
        }
      } catch {
        // Fallback to locally generated firmware when offline
      }
    }

    const filename =
      targetFormat === 'ino' ? 'Zer0_Smart_Voice_ESP32.ino' : 'main.cpp';
    const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      {/* Header & Primary Export Actions */}
      <div className="flex flex-col gap-4 border-b border-slate-200 px-3 pb-5 dark:border-zinc-800 sm:flex-row sm:items-end sm:justify-between sm:px-0">
        <div className="max-w-2xl">
          <h2 className="text-xl font-semibold tracking-tight text-slate-900 dark:text-white">
            Eksport Firmware C++ Arduino ESP32
          </h2>
          <p className="mt-1 text-sm text-slate-600 dark:text-zinc-400">
            Kod lengkap C++ sedia dimuat naik ke papan ESP32 — merangkumi pengendali{' '}
            <span className="font-mono">BluetoothSerial</span>, pemain melodi buzzer{' '}
            <span className="font-mono">LEDC PWM</span>, dan pemetaan pin GPIO LED serta Relay.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 transition-colors hover:bg-slate-50 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800 whitespace-nowrap shrink-0"
          >
            {copied ? <Check className="h-3.5 w-3.5 text-emerald-600 dark:text-red-500" /> : <Copy className="h-3.5 w-3.5" />}
            {copied ? 'Disalin' : 'Salin Kod'}
          </button>
          <button
            type="button"
            onClick={() => handleDownloadFile('cpp')}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 transition-colors hover:bg-slate-50 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800 whitespace-nowrap shrink-0"
          >
            <FileCode2 className="h-3.5 w-3.5" />
            Eksport main.cpp
          </button>
          <button
            type="button"
            onClick={() => handleDownloadFile('ino')}
            className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700 whitespace-nowrap shrink-0"
          >
            <Download className="h-3.5 w-3.5" />
            Muat Turun .ino
          </button>
        </div>
      </div>

      {/* 3 Firmware Module Summary Cards */}
      <div className="grid grid-cols-1 gap-px overflow-hidden border-y border-slate-200 bg-slate-200 dark:border-zinc-800 dark:bg-zinc-800 sm:rounded-2xl sm:border lg:grid-cols-3">
        <div className="bg-slate-50 p-4 dark:bg-[#141418]">
          <div className="flex items-center gap-2 text-xs font-semibold text-slate-900 dark:text-white">
            <Bluetooth className="h-4 w-4 text-emerald-600 dark:text-red-500" />
            Pengendali Bluetooth Serial
          </div>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600 dark:text-zinc-400">
            Menyokong <span className="font-mono">BluetoothSerial</span> SPP Classic pada 115200 baud dengan penimbal baris <span className="font-mono">\n</span> untuk <span className="font-mono">PING</span>, <span className="font-mono">STATUS</span>, <span className="font-mono">ALL:ON/OFF</span> dan <span className="font-mono">CHRISTMAS:ON/OFF</span>.
          </p>
        </div>

        <div className="bg-slate-50 p-4 dark:bg-[#141418]">
          <div className="flex items-center gap-2 text-xs font-semibold text-slate-900 dark:text-white">
            <Music className="h-4 w-4 text-emerald-600 dark:text-red-500" />
            Pemain Melodi Buzzer LEDC PWM
          </div>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600 dark:text-zinc-400">
            Penjadual tidak menyekat (<span className="font-mono">millis()</span>) menggunakan <span className="font-mono">ledcWriteTone</span> (serasi Arduino ESP32 Core 2.x &amp; 3.x) dengan penyegerakan beat ke LED1–LED3.
          </p>
        </div>

        <div className="bg-slate-50 p-4 dark:bg-[#141418]">
          <div className="flex items-center gap-2 text-xs font-semibold text-slate-900 dark:text-white">
            <Cpu className="h-4 w-4 text-emerald-600 dark:text-red-500" />
            Pemetaan GPIO Relay &amp; LED
          </div>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600 dark:text-zinc-400">
            Jadual <span className="font-mono">DEVICE_MAP[]</span> memetakan LED1–3 dan Relay 1–2 secara berstruktur serta menyokong modul geganti <span className="font-mono">Active HIGH</span> atau <span className="font-mono">Active LOW</span>.
          </p>
        </div>
      </div>

      {/* Live Pin & Hardware Mapping Configurator */}
      <div className="border-y border-slate-200 bg-slate-50 p-4 space-y-4 dark:border-zinc-800 dark:bg-[#141418] sm:rounded-2xl sm:border sm:p-5">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 pb-3 dark:border-zinc-800">
          <div>
            <h3 className="text-sm font-semibold text-slate-900 dark:text-white">
              Konfigurasi Pin GPIO, PWM &amp; Nama Bluetooth
            </h3>
            <p className="text-xs text-slate-500 dark:text-zinc-400">
              Sebarang perubahan di bawah akan dikemas kini terus ke dalam kod C++ sebelum dimuat turun.
            </p>
          </div>
          <button
            type="button"
            onClick={() => setConfig(DEFAULT_CONFIG)}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800 whitespace-nowrap"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            Reset Pin Lalai
          </button>
        </div>

        <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
          <label className="space-y-1 text-xs">
            <span className="block font-medium text-slate-700 dark:text-zinc-300">Nama Bluetooth SPP</span>
            <input
              type="text"
              value={config.btDeviceName}
              onChange={(e) => setConfig((c) => ({ ...c, btDeviceName: e.target.value }))}
              className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 font-mono text-xs text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="block font-medium text-slate-700 dark:text-zinc-300">LED 1 (GPIO)</span>
            <input
              type="number"
              min={0}
              max={39}
              value={config.led1}
              onChange={(e) => setConfig((c) => ({ ...c, led1: Number(e.target.value) || 0 }))}
              className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 font-mono text-xs tabular-nums text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="block font-medium text-slate-700 dark:text-zinc-300">LED 2 (GPIO)</span>
            <input
              type="number"
              min={0}
              max={39}
              value={config.led2}
              onChange={(e) => setConfig((c) => ({ ...c, led2: Number(e.target.value) || 0 }))}
              className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 font-mono text-xs tabular-nums text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="block font-medium text-slate-700 dark:text-zinc-300">LED 3 (GPIO)</span>
            <input
              type="number"
              min={0}
              max={39}
              value={config.led3}
              onChange={(e) => setConfig((c) => ({ ...c, led3: Number(e.target.value) || 0 }))}
              className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 font-mono text-xs tabular-nums text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="block font-medium text-slate-700 dark:text-zinc-300">RELAY 1 (GPIO)</span>
            <input
              type="number"
              min={0}
              max={39}
              value={config.relay1}
              onChange={(e) => setConfig((c) => ({ ...c, relay1: Number(e.target.value) || 0 }))}
              className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 font-mono text-xs tabular-nums text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="block font-medium text-slate-700 dark:text-zinc-300">RELAY 2 (GPIO)</span>
            <input
              type="number"
              min={0}
              max={39}
              value={config.relay2}
              onChange={(e) => setConfig((c) => ({ ...c, relay2: Number(e.target.value) || 0 }))}
              className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 font-mono text-xs tabular-nums text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="block font-medium text-slate-700 dark:text-zinc-300">BUZZER PWM (GPIO)</span>
            <input
              type="number"
              min={0}
              max={39}
              value={config.buzzer}
              onChange={(e) => setConfig((c) => ({ ...c, buzzer: Number(e.target.value) || 0 }))}
              className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 font-mono text-xs tabular-nums text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="block font-medium text-slate-700 dark:text-zinc-300">Logik Geganti (Relay)</span>
            <select
              value={config.relayActiveLow ? 'LOW' : 'HIGH'}
              onChange={(e) => setConfig((c) => ({ ...c, relayActiveLow: e.target.value === 'LOW' }))}
              className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 font-mono text-xs text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
            >
              <option value="HIGH">Active HIGH (3.3V ON)</option>
              <option value="LOW">Active LOW (Optocoupler)</option>
            </select>
          </label>
        </div>
      </div>

      {/* Source Code Preview & Format Toggle */}
      <div className="overflow-hidden border-y border-slate-200 bg-white dark:border-zinc-800 dark:bg-[#141418] sm:rounded-2xl sm:border">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 px-3 py-3 dark:border-zinc-800 sm:px-5">
          <div className="flex items-center gap-3">
            <div className="flex items-center gap-1 rounded-xl border border-slate-200 bg-slate-50 p-1 dark:border-zinc-800 dark:bg-zinc-900">
              <button
                type="button"
                onClick={() => setFormat('ino')}
                className={`rounded-lg px-3 py-1 font-mono text-xs font-semibold transition-colors ${
                  format === 'ino'
                    ? 'bg-emerald-600 text-white dark:bg-red-600'
                    : 'text-slate-600 dark:text-zinc-400'
                }`}
              >
                Arduino (.ino)
              </button>
              <button
                type="button"
                onClick={() => setFormat('cpp')}
                className={`rounded-lg px-3 py-1 font-mono text-xs font-semibold transition-colors ${
                  format === 'cpp'
                    ? 'bg-emerald-600 text-white dark:bg-red-600'
                    : 'text-slate-600 dark:text-zinc-400'
                }`}
              >
                PlatformIO (main.cpp)
              </button>
            </div>
            <span className="font-mono text-xs text-slate-500 dark:text-zinc-400 tabular-nums">
              {lineCount} baris · LEDC PWM Ch {config.pwmChannel}
            </span>
          </div>

          <button
            type="button"
            onClick={() => handleDownloadFile(format)}
            className="inline-flex items-center gap-1.5 rounded-lg bg-slate-900 px-3 py-1.5 text-xs font-semibold text-white hover:bg-slate-800 dark:bg-white dark:text-black dark:hover:bg-zinc-200 whitespace-nowrap"
          >
            <Download className="h-3.5 w-3.5" />
            Muat Turun {format === 'ino' ? 'Zer0_Smart_Voice_ESP32.ino' : 'main.cpp'}
          </button>
        </div>

        <pre className="max-h-[560px] overflow-auto bg-slate-950 p-4 font-mono text-xs leading-relaxed text-slate-100 sm:p-5">
          <code>{generatedCode}</code>
        </pre>
      </div>
    </div>
  );
}
