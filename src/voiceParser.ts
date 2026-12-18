export type DeviceKey = 'LED1' | 'LED2' | 'LED3' | 'RELAY1' | 'RELAY2';

export interface Esp32DeviceMeta {
  key: DeviceKey;
  label: string;
  malayLabel: string;
  englishLabel: string;
  gpio: number;
  kind: 'led' | 'relay';
}

export const DEFAULT_WAKE_WORD = 'Hey Zer0';

export const ESP32_DEVICES: Esp32DeviceMeta[] = [
  { key: 'LED1', label: 'LED 1', malayLabel: 'Lampu satu', englishLabel: 'LED one', gpio: 23, kind: 'led' },
  { key: 'LED2', label: 'LED 2', malayLabel: 'Lampu dua', englishLabel: 'LED two', gpio: 22, kind: 'led' },
  { key: 'LED3', label: 'LED 3', malayLabel: 'Lampu tiga', englishLabel: 'LED three', gpio: 21, kind: 'led' },
  { key: 'RELAY1', label: 'RELAY 1', malayLabel: 'Geganti satu', englishLabel: 'Relay one', gpio: 19, kind: 'relay' },
  { key: 'RELAY2', label: 'RELAY 2', malayLabel: 'Geganti dua', englishLabel: 'Relay two', gpio: 18, kind: 'relay' },
];

export type ParsedIntent =
  | { type: 'WAKE_WORD_ONLY' }
  | { type: 'DEVICE_CONTROL'; targets: DeviceKey[]; turnOn: boolean; isMalay: boolean; inferredByAi?: boolean }
  | { type: 'SYSTEM_COMMAND'; command: 'PING' | 'STATUS'; isMalay: boolean; inferredByAi?: boolean }
  | { type: 'CHRISTMAS_MODE'; active: boolean; isMalay: boolean; inferredByAi?: boolean }
  | { type: 'UNRECOGNIZED'; rawText: string; isMalay: boolean };

const DEFAULT_WAKE_PATTERNS = [
  /\b(hey|hei|hai|hi|eh|a)\s+(zer0|zero|xero|hero|nero|ziro|ser0|sero)\b/i,
  /\bheyzer0\b|\bheyzero\b/i,
];

const MALAY_TOKENS = new Set([
  'hidup', 'hidupkan', 'nyala', 'nyalakan', 'buka', 'pasang', 'onkan',
  'mati', 'matikan', 'padam', 'padamkan', 'tutup', 'offkan', 'aktifkan', 'nyahaktifkan',
  'lampu', 'geganti', 'suis', 'satu', 'dua', 'tiga', 'semua', 'semak', 'uji',
]);

const ON_KEYWORDS = [
  'hidupkan', 'hidup', 'nyalakan', 'nyala', 'buka', 'pasang', 'aktifkan', 'onkan',
  'turn on', 'switch on', 'power on', 'enable', 'activate', 'start', 'open', 'on',
];

const OFF_KEYWORDS = [
  'matikan', 'mati', 'padamkan', 'padam', 'tutup', 'nyahaktifkan', 'offkan',
  'turn off', 'switch off', 'power off', 'disable', 'deactivate', 'stop', 'close', 'off',
];

function escapeRegex(value: string): string {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function isUsingDefaultWakeWord(customWakeWord: string): boolean {
  const cleaned = customWakeWord.trim().toLowerCase();
  return !cleaned || cleaned === 'hey zer0' || cleaned === 'hey zero';
}

function buildWakePatterns(customWakeWord: string): RegExp[] {
  if (isUsingDefaultWakeWord(customWakeWord)) {
    return DEFAULT_WAKE_PATTERNS;
  }
  const normalizedPhrase = normalizeVoiceText(customWakeWord);
  if (!normalizedPhrase) {
    return DEFAULT_WAKE_PATTERNS;
  }
  const tokens = normalizedPhrase.split(' ').filter(Boolean);
  const spaced = tokens.map(escapeRegex).join('\\s+');
  const joined = tokens.map(escapeRegex).join('');
  return [
    new RegExp(`\\b${spaced}\\b`, 'i'),
    new RegExp(`\\b${joined}\\b`, 'i'),
  ];
}

export function normalizeVoiceText(input: string): string {
  let text = input
    .toLowerCase()
    .replace(/zer0/g, 'zero')
    .replace(/l e d/g, 'led')
    .replace(/l\.e\.d/g, 'led')
    .replace(/\bswitch\s+on\b/g, 'turn on')
    .replace(/\bswitch\s+off\b/g, 'turn off')
    .replace(/\b(relays|relai|rele|geganti)\b/g, 'relay')
    .replace(/\b(lampu|lights|light|leds)\b/g, 'led')
    .replace(/\b(suis|switch)\b/g, 'relay')
    .replace(/\bsatu\b/g, '1')
    .replace(/\bone\b|\bwon\b/g, '1')
    .replace(/\bdua\b|\btwo\b|\btoo\b|\bto\b/g, '2')
    .replace(/\btiga\b|\bthree\b|\btree\b/g, '3');

  text = text.replace(/\b(led|relay)(\d)\b/g, '$1 $2');
  return text
    .replace(/[^\p{L}\p{N}\s]/gu, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function containsWakeWord(rawText: string, customWakeWord: string = DEFAULT_WAKE_WORD): boolean {
  const norm = normalizeVoiceText(rawText);
  return buildWakePatterns(customWakeWord).some((p) => p.test(norm));
}

export function stripWakeWord(rawText: string, customWakeWord: string = DEFAULT_WAKE_WORD): string {
  let result = normalizeVoiceText(rawText);
  for (const p of buildWakePatterns(customWakeWord)) {
    result = result.replace(new RegExp(p.source, 'gi'), ' ');
  }
  return result.replace(/\s+/g, ' ').trim();
}

function detectMalay(rawOriginal: string, fallback: boolean): boolean {
  const words = rawOriginal.toLowerCase().split(/\s+/);
  if (words.some((w) => MALAY_TOKENS.has(w))) return true;
  const eng = new Set(['turn', 'switch', 'open', 'close', 'enable', 'disable', 'check', 'all', 'everything']);
  if (words.some((w) => eng.has(w))) return false;
  return fallback;
}

function detectAction(body: string): boolean | null {
  const padded = ` ${body} `;
  const hasOn = ON_KEYWORDS.some((kw) =>
    kw.includes(' ') ? padded.includes(` ${kw} `) : new RegExp(`\\b${kw}\\b`).test(body)
  );
  const hasOff = OFF_KEYWORDS.some((kw) =>
    kw.includes(' ') ? padded.includes(` ${kw} `) : new RegExp(`\\b${kw}\\b`).test(body)
  );
  if (hasOn && !hasOff) return true;
  if (hasOff && !hasOn) return false;
  return null;
}

function detectTargets(body: string): DeviceKey[] {
  if (/\b(all|semua|everything)\b/.test(body)) {
    if (/\brelay\b/.test(body) && !/\bled\b/.test(body)) return ['RELAY1', 'RELAY2'];
    if (/\bled\b/.test(body) && !/\brelay\b/.test(body)) return ['LED1', 'LED2', 'LED3'];
    return ['LED1', 'LED2', 'LED3', 'RELAY1', 'RELAY2'];
  }

  const matched: DeviceKey[] = [];
  if (/\bled\s*1\b/.test(body)) matched.push('LED1');
  if (/\bled\s*2\b/.test(body)) matched.push('LED2');
  if (/\bled\s*3\b/.test(body)) matched.push('LED3');
  if (/\brelay\s*1\b/.test(body)) matched.push('RELAY1');
  if (/\brelay\s*2\b/.test(body)) matched.push('RELAY2');

  if (matched.length > 0 && /\bled\b/.test(body)) {
    if (/\b1\b/.test(body) && !matched.includes('LED1')) matched.push('LED1');
    if (/\b2\b/.test(body) && !matched.includes('LED2')) matched.push('LED2');
    if (/\b3\b/.test(body) && !matched.includes('LED3')) matched.push('LED3');
  }

  return Array.from(new Set(matched));
}

export type VoiceEngineKind = 'Rule Parser' | 'Conversational NLU' | 'Unrecognized';

export interface VoiceAnalysisResult {
  intent: ParsedIntent;
  normalizedText: string;
  wakeWordMatched: boolean;
  engine: VoiceEngineKind;
  resolvedCommand: string;
  language: 'BM' | 'EN';
  latencyMs: number;
}

export function parseVoiceCommand(
  rawText: string,
  preferMalay = true,
  customWakeWord: string = DEFAULT_WAKE_WORD,
  useConversationalNlu = true
): ParsedIntent {
  const normFull = normalizeVoiceText(rawText);
  const hasWake = containsWakeWord(normFull, customWakeWord);
  const body = hasWake ? stripWakeWord(normFull, customWakeWord) : normFull;

  if (hasWake && !body) {
    return { type: 'WAKE_WORD_ONLY' };
  }

  const isMalay = detectMalay(rawText, preferMalay);

  if (/\b(ping|uji sambungan|test connection)\b/.test(body)) {
    return { type: 'SYSTEM_COMMAND', command: 'PING', isMalay };
  }
  if (/\b(status|semak status|check status|keadaan)\b/.test(body)) {
    return { type: 'SYSTEM_COMMAND', command: 'STATUS', isMalay };
  }
  if (/\b(christmas|xmas|krismas|hari natal)\b/.test(body)) {
    const wantsStop = /\b(stop|off|henti|hentikan|tutup|padam|matikan|mati|disable|tamatkan)\b/.test(body);
    return { type: 'CHRISTMAS_MODE', active: !wantsStop, isMalay };
  }

  const actionOn = detectAction(body);
  const targets = detectTargets(body);

  if (actionOn !== null && targets.length > 0) {
    return { type: 'DEVICE_CONTROL', targets, turnOn: actionOn, isMalay };
  }

  if (useConversationalNlu) {
    const lower = rawText.toLowerCase();
    if (/\b(alive|connected|connection|sambung|sambungan|ok ke|hidup ke)\b/.test(lower)) {
      return { type: 'SYSTEM_COMMAND', command: 'PING', isMalay, inferredByAi: true };
    }

    const wantsOff =
      /\b(tidur|sleep|keluar|leaving|tutup|padam|matikan|mati|off|stop)\b/.test(lower) &&
      !/\b(gelap sangat|too dark|so dark)\b/.test(lower);
    const wantsOn = /\b(gelap sangat|too dark|so dark|panas|hot|buka|hidup|hidupkan|nyalakan|pasang|on|start)\b/.test(lower);

    if (wantsOn !== wantsOff) {
      const turnOn = wantsOn;
      const aiTargets: DeviceKey[] = [];
      if (/\b(semua|all|everything|seluruh|seisi)\b/.test(lower)) {
        aiTargets.push('LED1', 'LED2', 'LED3', 'RELAY1', 'RELAY2');
      } else if (/\b(pertama|first|1st)\b/.test(lower)) {
        aiTargets.push(/\b(relay|kipas|fan|geganti)\b/.test(lower) ? 'RELAY1' : 'LED1');
      } else if (/\b(kedua|second|2nd)\b/.test(lower)) {
        aiTargets.push(/\b(relay|kipas|fan|geganti)\b/.test(lower) ? 'RELAY2' : 'LED2');
      } else if (/\b(ketiga|third|3rd)\b/.test(lower)) {
        aiTargets.push('LED3');
      } else if (/\b(kipas|fan|aircond|plug|soket)\b/.test(lower)) {
        aiTargets.push('RELAY1');
      } else if (/\b(gelap sangat|too dark|so dark|bilik)\b/.test(lower)) {
        aiTargets.push('LED1');
      }

      if (aiTargets.length > 0) {
        return { type: 'DEVICE_CONTROL', targets: aiTargets, turnOn, isMalay, inferredByAi: true };
      }
    }
  }

  return { type: 'UNRECOGNIZED', rawText: rawText.trim(), isMalay };
}

export function analyzeVoiceCommand(
  rawText: string,
  preferMalay = true,
  customWakeWord: string = DEFAULT_WAKE_WORD,
  useConversationalNlu = true
): VoiceAnalysisResult {
  const start = typeof performance !== 'undefined' ? performance.now() : Date.now();
  const normalizedText = normalizeVoiceText(rawText);
  const wakeWordMatched = containsWakeWord(normalizedText, customWakeWord);
  const intent = parseVoiceCommand(rawText, preferMalay, customWakeWord, useConversationalNlu);
  const end = typeof performance !== 'undefined' ? performance.now() : Date.now();
  const latencyMs = Number(Math.max(0.05, end - start).toFixed(2));

  let engine: VoiceEngineKind = 'Rule Parser';
  let resolvedCommand = '—';
  let language: 'BM' | 'EN' = preferMalay ? 'BM' : 'EN';

  if (intent.type === 'WAKE_WORD_ONLY') {
    resolvedCommand = 'WAKE_ACK';
  } else if (intent.type === 'SYSTEM_COMMAND') {
    engine = intent.inferredByAi ? 'Conversational NLU' : 'Rule Parser';
    resolvedCommand = intent.command;
    language = intent.isMalay ? 'BM' : 'EN';
  } else if (intent.type === 'CHRISTMAS_MODE') {
    engine = intent.inferredByAi ? 'Conversational NLU' : 'Rule Parser';
    resolvedCommand = intent.active ? 'CHRISTMAS:ON' : 'CHRISTMAS:OFF';
    language = intent.isMalay ? 'BM' : 'EN';
  } else if (intent.type === 'DEVICE_CONTROL') {
    engine = intent.inferredByAi ? 'Conversational NLU' : 'Rule Parser';
    const act = intent.turnOn ? 'ON' : 'OFF';
    resolvedCommand =
      intent.targets.length === ESP32_DEVICES.length
        ? `ALL:${act}`
        : intent.targets.map((t) => `${t}:${act}`).join(', ');
    language = intent.isMalay ? 'BM' : 'EN';
  } else {
    engine = 'Unrecognized';
    language = intent.isMalay ? 'BM' : 'EN';
  }

  return {
    intent,
    normalizedText,
    wakeWordMatched,
    engine,
    resolvedCommand,
    language,
    latencyMs,
  };
}

export function simulateEsp32ProcessCommand(
  rawCmd: string,
  state: Record<DeviceKey, boolean>
): { response: string; nextState: Record<DeviceKey, boolean> } {
  const cmd = rawCmd.trim().toUpperCase();
  if (cmd.length >= 80) {
    return { response: 'ERROR:COMMAND_TOO_LONG', nextState: state };
  }
  if (cmd === 'PING') {
    return { response: 'PONG', nextState: state };
  }
  if (cmd === 'STATUS') {
    return { response: 'Zer0-Voice:READY', nextState: state };
  }
  if (cmd === 'CHRISTMAS:ON') {
    return { response: 'CHRISTMAS:ON', nextState: state };
  }
  if (cmd === 'CHRISTMAS:OFF') {
    return {
      response: 'CHRISTMAS:OFF',
      nextState: { ...state, LED1: false, LED2: false, LED3: false },
    };
  }
  const sep = cmd.indexOf(':');
  if (sep < 0) {
    return { response: 'ERROR:INVALID_COMMAND', nextState: state };
  }
  const device = cmd.slice(0, sep) as DeviceKey;
  const action = cmd.slice(sep + 1);
  if (action !== 'ON' && action !== 'OFF') {
    return { response: 'ERROR:INVALID_ACTION', nextState: state };
  }
  if (!['LED1', 'LED2', 'LED3', 'RELAY1', 'RELAY2'].includes(device)) {
    return { response: 'ERROR:UNKNOWN_DEVICE', nextState: state };
  }
  const boolVal = action === 'ON';
  return {
    response: `${device}:${action}`,
    nextState: { ...state, [device]: boolVal },
  };
}
