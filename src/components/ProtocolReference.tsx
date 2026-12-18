import { useState } from 'react';
import { Check, Copy, Download } from 'lucide-react';
import { ESP32_DEVICES } from '../voiceParser';

const ESP32_CPP_CODE = `#include "BluetoothSerial.h"

#if !defined(CONFIG_BT_ENABLED) || !defined(CONFIG_BLUEDROID_ENABLED)
#error Bluetooth is not enabled! Please run \`make menuconfig\` to enable it.
#endif

BluetoothSerial SerialBT;

// Pin output GPIO (LED, Relay & Buzzer PWM)
#define BT_DEVICE_NAME    "Zer0-Voice"
#define LED1_PIN          23
#define LED2_PIN          22
#define LED3_PIN          21
#define RELAY1_PIN        19
#define RELAY2_PIN        18
#define BUZZER_PIN        25
#define BUZZER_PWM_CH     0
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

// Nada lagu Krismas (Jingle Bells) dalam Hz
#define NOTE_REST 0
#define NOTE_C5   523
#define NOTE_D5   587
#define NOTE_E5   659
#define NOTE_F5   698
#define NOTE_G5   784

String btRxBuffer = "";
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
    if (noteHz > 0) playBuzzerPwmTone(noteHz); else stopBuzzerPwm();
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

void setDeviceState(const String& device, bool state) {
  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    if (device == DEVICE_MAP[i].key) {
      digitalWrite(DEVICE_MAP[i].pin, state ? HIGH : LOW);
      SerialBT.println(device + String(state ? ":ON" : ":OFF"));
      return;
    }
  }
  SerialBT.println("ERROR:UNKNOWN_DEVICE");
}

void setAllDevices(bool state) {
  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    digitalWrite(DEVICE_MAP[i].pin, state ? HIGH : LOW);
    SerialBT.println(String(DEVICE_MAP[i].key) + String(state ? ":ON" : ":OFF"));
  }
}

void processBluetoothCommand(String cmd) {
  cmd.trim();
  cmd.toUpperCase();
  if (cmd.isEmpty()) return;
  if (cmd == "PING") { SerialBT.println("PONG"); return; }
  if (cmd == "STATUS") { SerialBT.println("Zer0-Voice:READY"); return; }
  if (cmd == "CHRISTMAS:ON") { startChristmasTheme(); return; }
  if (cmd == "CHRISTMAS:OFF") { stopChristmasTheme(); return; }

  int separator = cmd.indexOf(':');
  if (separator < 0) { SerialBT.println("ERROR:INVALID_COMMAND"); return; }
  String device = cmd.substring(0, separator);
  String action = cmd.substring(separator + 1);
  if (action != "ON" && action != "OFF") { SerialBT.println("ERROR:INVALID_ACTION"); return; }

  bool turnOn = (action == "ON");
  if (device == "ALL") setAllDevices(turnOn);
  else setDeviceState(device, turnOn);
}

void setup() {
  Serial.begin(115200);
  for (size_t i = 0; i < DEVICE_COUNT; i++) {
    pinMode(DEVICE_MAP[i].pin, OUTPUT);
    digitalWrite(DEVICE_MAP[i].pin, LOW);
  }
  initBuzzerPwm();
  SerialBT.begin(BT_DEVICE_NAME);
}

void loop() {
  while (SerialBT.available()) {
    char c = (char)SerialBT.read();
    if (c == '\\n') { processBluetoothCommand(btRxBuffer); btRxBuffer = ""; }
    else if (c != '\\r') {
      if (btRxBuffer.length() < 80) btRxBuffer += c;
      else { btRxBuffer = ""; SerialBT.println("ERROR:COMMAND_TOO_LONG"); }
    }
  }
  updateChristmasPwmPlayer();
}`;

const PROTOCOL_COMMANDS = [
  { tx: 'PING', rx: 'PONG', desc: 'Semak sambungan hidup antara Android & ESP32 BluetoothSerial' },
  { tx: 'STATUS', rx: 'Zer0-Voice:READY', desc: 'Pengesahan automatik sebaik soket Bluetooth Classic SPP disambungkan' },
  { tx: 'LED1:ON / LED1:OFF', rx: 'LED1:ON / LED1:OFF', desc: 'Kawal GPIO 23 (Lampu satu / LED 1)' },
  { tx: 'LED2:ON / LED2:OFF', rx: 'LED2:ON / LED2:OFF', desc: 'Kawal GPIO 22 (Lampu dua / LED 2)' },
  { tx: 'LED3:ON / LED3:OFF', rx: 'LED3:ON / LED3:OFF', desc: 'Kawal GPIO 21 (Lampu tiga / LED 3)' },
  { tx: 'RELAY1:ON / RELAY1:OFF', rx: 'RELAY1:ON / RELAY1:OFF', desc: 'Kawal GPIO 19 (Geganti satu / Relay 1)' },
  { tx: 'RELAY2:ON / RELAY2:OFF', rx: 'RELAY2:ON / RELAY2:OFF', desc: 'Kawal GPIO 18 (Geganti dua / Relay 2)' },
  { tx: 'CHRISTMAS:ON / CHRISTMAS:OFF', rx: 'CHRISTMAS:ON / CHRISTMAS:OFF', desc: 'Mainkan/hentikan lagu Krismas pada Buzzer GPIO 25 dengan beat LED1–LED3 ("It\'s Christmas")' },
];

export function ProtocolReference() {
  const [copied, setCopied] = useState(false);

  const handleCopyCode = async () => {
    await navigator.clipboard.writeText(ESP32_CPP_CODE);
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  };

  const handleDownloadIno = () => {
    const blob = new Blob([ESP32_CPP_CODE], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'Zer0_Smart_Voice_ESP32.ino';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6 sm:space-y-8">
      <div className="px-3 sm:px-0">
        <h2 className="text-xl font-semibold tracking-tight text-slate-900 dark:text-white">
          Kod C++ / Arduino ESP32 &amp; Protokol Serial Bluetooth
        </h2>
        <p className="mt-1 text-sm text-slate-600 dark:text-zinc-400">
          Salin atau muat turun kod C++ di bawah untuk dimuat naik ke papan ESP32 anda menggunakan Arduino IDE (<span className="font-mono">BluetoothSerial</span> · <span className="font-mono">Zer0-Voice</span>).
        </p>
      </div>

      {/* ESP32 C++/Arduino Upload Code */}
      <div className="overflow-hidden border-y border-slate-200 bg-white dark:border-zinc-800 dark:bg-[#141418] sm:rounded-2xl sm:border">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 px-3 py-3.5 dark:border-zinc-800 sm:px-5">
          <div>
            <div className="font-mono text-xs font-semibold text-slate-900 dark:text-white">
              Zer0_Smart_Voice_ESP32.ino
            </div>
            <div className="text-xs text-slate-500 dark:text-zinc-400">
              Board: ESP32 Dev Module · Baud: 115200 · Bluetooth Classic SPP
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={handleCopyCode}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition-colors hover:bg-slate-50 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800 whitespace-nowrap"
            >
              {copied ? <Check className="h-3.5 w-3.5 text-emerald-600 dark:text-red-500" /> : <Copy className="h-3.5 w-3.5" />}
              {copied ? 'Disalin' : 'Salin Kod C++'}
            </button>
            <button
              type="button"
              onClick={handleDownloadIno}
              className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white transition-colors hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700 whitespace-nowrap"
            >
              <Download className="h-3.5 w-3.5" />
              Muat Turun .ino
            </button>
          </div>
        </div>
        <pre className="max-h-[480px] overflow-auto bg-slate-950 p-4 font-mono text-xs leading-relaxed text-slate-100 sm:p-5">
          <code>{ESP32_CPP_CODE}</code>
        </pre>
      </div>

      <div className="overflow-hidden border-y border-slate-200 bg-white dark:border-zinc-800 dark:bg-[#141418] sm:rounded-2xl sm:border">
        <div className="border-b border-slate-200 px-3 py-3.5 text-sm font-semibold text-slate-900 dark:border-zinc-800 dark:text-white sm:px-5">
          Jadual Pin GPIO ESP32
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs text-slate-500 dark:border-zinc-800 dark:bg-zinc-900/60 dark:text-zinc-400">
              <tr>
                <th className="px-5 py-3 font-medium">Peranti</th>
                <th className="px-5 py-3 font-medium">Pin GPIO</th>
                <th className="px-5 py-3 font-medium">Nama Bahasa Melayu</th>
                <th className="px-5 py-3 font-medium">Nama English</th>
                <th className="px-5 py-3 font-medium">Protokol</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-zinc-800/70">
              {ESP32_DEVICES.map((d) => (
                <tr key={d.key} className="hover:bg-slate-50/60 dark:hover:bg-zinc-900/40">
                  <td className="px-5 py-3 font-mono font-semibold text-slate-900 dark:text-white">{d.key}</td>
                  <td className="px-5 py-3 font-mono text-emerald-700 dark:text-red-400">GPIO {d.gpio}</td>
                  <td className="px-5 py-3 text-slate-700 dark:text-zinc-300">{d.malayLabel}</td>
                  <td className="px-5 py-3 text-slate-700 dark:text-zinc-300">{d.englishLabel}</td>
                  <td className="px-5 py-3 font-mono text-xs text-slate-500 dark:text-zinc-400">
                    {d.key}:ON / {d.key}:OFF
                  </td>
                </tr>
              ))}
              <tr className="hover:bg-slate-50/60 dark:hover:bg-zinc-900/40">
                <td className="px-5 py-3 font-mono font-semibold text-slate-900 dark:text-white">BUZZER</td>
                <td className="px-5 py-3 font-mono text-emerald-700 dark:text-red-400">GPIO 25</td>
                <td className="px-5 py-3 text-slate-700 dark:text-zinc-300">Pembaz lagu Krismas</td>
                <td className="px-5 py-3 text-slate-700 dark:text-zinc-300">Christmas Buzzer</td>
                <td className="px-5 py-3 font-mono text-xs text-slate-500 dark:text-zinc-400">
                  CHRISTMAS:ON / CHRISTMAS:OFF
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div className="overflow-hidden border-y border-slate-200 bg-white dark:border-zinc-800 dark:bg-[#141418] sm:rounded-2xl sm:border">
        <div className="border-b border-slate-200 px-3 py-3.5 text-sm font-semibold text-slate-900 dark:border-zinc-800 dark:text-white sm:px-5">
          Senarai Arahan Protokol (Ditamatkan dengan <span className="font-mono">\n</span>)
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs text-slate-500 dark:border-zinc-800 dark:bg-zinc-900/60 dark:text-zinc-400">
              <tr>
                <th className="px-5 py-3 font-medium">TX (Android ke ESP32)</th>
                <th className="px-5 py-3 font-medium">RX (Balasan ESP32)</th>
                <th className="px-5 py-3 font-medium">Penerangan &amp; Contoh Suara</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-zinc-800/70">
              {PROTOCOL_COMMANDS.map((row) => (
                <tr key={row.tx} className="hover:bg-slate-50/60 dark:hover:bg-zinc-900/40">
                  <td className="px-5 py-3 font-mono text-xs font-semibold text-emerald-700 dark:text-red-400">{row.tx}</td>
                  <td className="px-5 py-3 font-mono text-xs text-slate-800 dark:text-zinc-200">{row.rx}</td>
                  <td className="px-5 py-3 text-slate-600 dark:text-zinc-400">{row.desc}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
