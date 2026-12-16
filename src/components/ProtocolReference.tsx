import { useState } from 'react';
import { Check, Copy, Download } from 'lucide-react';
import { ESP32_DEVICES } from '../voiceParser';

const ESP32_CPP_CODE = `#include "BluetoothSerial.h"

BluetoothSerial SerialBT;

// Pin output
#define LED1 23
#define LED2 22
#define LED3 21
#define RELAY1 19
#define RELAY2 18

String input = "";

void setDevice(String device, bool state) {
  int value = state ? HIGH : LOW;
  if (device == "LED1") digitalWrite(LED1, value);
  else if (device == "LED2") digitalWrite(LED2, value);
  else if (device == "LED3") digitalWrite(LED3, value);
  else if (device == "RELAY1") digitalWrite(RELAY1, value);
  else if (device == "RELAY2") digitalWrite(RELAY2, value);
  else {
    SerialBT.println("ERROR:UNKNOWN_DEVICE");
    return;
  }
  SerialBT.println(
    device + String(state ? ":ON" : ":OFF")
  );
}

void processCommand(String cmd) {
  cmd.trim();
  cmd.toUpperCase();

  if (cmd == "PING") {
    SerialBT.println("PONG");
    return;
  }
  if (cmd == "STATUS") {
    SerialBT.println("Zer0-Voice:READY");
    return;
  }

  // Format: LED1:ON
  int separator = cmd.indexOf(':');
  if (separator < 0) {
    SerialBT.println("ERROR:INVALID_COMMAND");
    return;
  }

  String device = cmd.substring(0, separator);
  String action = cmd.substring(separator + 1);

  if (action == "ON") {
    setDevice(device, true);
  }
  else if (action == "OFF") {
    setDevice(device, false);
  }
  else {
    SerialBT.println("ERROR:INVALID_ACTION");
  }
}

void setup() {
  Serial.begin(115200);
  pinMode(LED1, OUTPUT);
  pinMode(LED2, OUTPUT);
  pinMode(LED3, OUTPUT);
  pinMode(RELAY1, OUTPUT);
  pinMode(RELAY2, OUTPUT);

  digitalWrite(LED1, LOW);
  digitalWrite(LED2, LOW);
  digitalWrite(LED3, LOW);
  digitalWrite(RELAY1, LOW);
  digitalWrite(RELAY2, LOW);

  SerialBT.begin("Zer0-Voice");
  Serial.println("Zer0 Smart Voice Ready");
  Serial.println("Bluetooth: Zer0-Voice");
}

void loop() {
  while (SerialBT.available()) {
    char c = SerialBT.read();
    if (c == '\\n') {
      processCommand(input);
      input = "";
    }
    else if (c != '\\r') {
      if (input.length() < 80) {
        input += c;
      } else {
        input = "";
        SerialBT.println("ERROR:COMMAND_TOO_LONG");
      }
    }
  }
}`;

const PROTOCOL_COMMANDS = [
  { tx: 'PING', rx: 'PONG', desc: 'Semak sambungan hidup antara Android & ESP32 BluetoothSerial' },
  { tx: 'STATUS', rx: 'Zer0-Voice:READY', desc: 'Pengesahan automatik sebaik soket Bluetooth Classic SPP disambungkan' },
  { tx: 'LED1:ON / LED1:OFF', rx: 'LED1:ON / LED1:OFF', desc: 'Kawal GPIO 23 (Lampu satu / LED 1)' },
  { tx: 'LED2:ON / LED2:OFF', rx: 'LED2:ON / LED2:OFF', desc: 'Kawal GPIO 22 (Lampu dua / LED 2)' },
  { tx: 'LED3:ON / LED3:OFF', rx: 'LED3:ON / LED3:OFF', desc: 'Kawal GPIO 21 (Lampu tiga / LED 3)' },
  { tx: 'RELAY1:ON / RELAY1:OFF', rx: 'RELAY1:ON / RELAY1:OFF', desc: 'Kawal GPIO 19 (Geganti satu / Relay 1)' },
  { tx: 'RELAY2:ON / RELAY2:OFF', rx: 'RELAY2:ON / RELAY2:OFF', desc: 'Kawal GPIO 18 (Geganti dua / Relay 2)' },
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
    <div className="space-y-8">
      <div>
        <h2 className="text-xl font-semibold tracking-tight text-slate-900 dark:text-white">
          Kod C++ / Arduino ESP32 &amp; Protokol Serial Bluetooth
        </h2>
        <p className="mt-1 text-sm text-slate-600 dark:text-zinc-400">
          Salin atau muat turun kod C++ di bawah untuk dimuat naik ke papan ESP32 anda menggunakan Arduino IDE (<span className="font-mono">BluetoothSerial</span> · <span className="font-mono">Zer0-Voice</span>).
        </p>
      </div>

      {/* ESP32 C++/Arduino Upload Code */}
      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white dark:border-zinc-800 dark:bg-[#141418]">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 px-5 py-3.5 dark:border-zinc-800">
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
        <pre className="max-h-[480px] overflow-auto bg-slate-950 p-5 font-mono text-xs leading-relaxed text-slate-100">
          <code>{ESP32_CPP_CODE}</code>
        </pre>
      </div>

      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white dark:border-zinc-800 dark:bg-[#141418]">
        <div className="border-b border-slate-200 px-5 py-3.5 text-sm font-semibold text-slate-900 dark:border-zinc-800 dark:text-white">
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
            </tbody>
          </table>
        </div>
      </div>

      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white dark:border-zinc-800 dark:bg-[#141418]">
        <div className="border-b border-slate-200 px-5 py-3.5 text-sm font-semibold text-slate-900 dark:border-zinc-800 dark:text-white">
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
