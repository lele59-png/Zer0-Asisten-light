import { useEffect, useMemo, useRef, useState } from 'react';
import {
  Bluetooth,
  BluetoothConnected,
  Bolt,
  Check,
  Clock,
  Download,
  Lightbulb,
  Mic,
  MicOff,
  Moon,
  Plus,
  Power,
  RotateCcw,
  Send,
  Settings,
  Sun,
  Trash2,
  Volume2,
  VolumeX,
} from 'lucide-react';
import {
  containsWakeWord,
  DEFAULT_WAKE_WORD,
  DeviceKey,
  ESP32_DEVICES,
  parseVoiceCommand,
  simulateEsp32ProcessCommand,
} from './voiceParser';
import { ProtocolReference } from './components/ProtocolReference';

type ActiveTab = 'simulator' | 'settings' | 'protocol';
type ThemeMode = 'dark-crimson' | 'light-emerald';
type LangMode = 'auto' | 'ms-MY' | 'en-US';

interface SimLogItem {
  id: number;
  time: string;
  dir: 'TX' | 'RX' | 'VOICE' | 'AI' | 'SYS';
  text: string;
}

interface SimScheduleRule {
  id: string;
  target: DeviceKey | 'ALL';
  turnOn: boolean;
  time: string; // "HH:MM"
  enabled: boolean;
  repeatDaily: boolean;
  lastTriggeredKey?: string;
}

interface SpeechRecognitionInstance {
  continuous: boolean;
  interimResults: boolean;
  lang: string;
  onresult: ((event: { results: ArrayLike<ArrayLike<{ transcript: string }> & { isFinal: boolean }> }) => void) | null;
  onerror: ((event: { error: string }) => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
}

const WAKE_SUGGESTIONS = [DEFAULT_WAKE_WORD, 'Hai Rumah', 'Ok Zer0', 'Jarvis', 'Buka Sistem'];

export default function App() {
  const [activeTab, setActiveTab] = useState<ActiveTab>('simulator');
  const [themeMode, setThemeMode] = useState<ThemeMode>('dark-crimson');

  // Simulator & Settings State
  const [btConnected, setBtConnected] = useState(true);
  const [isReconnecting, setIsReconnecting] = useState(false);
  const [reconnectAttempt, setReconnectAttempt] = useState(0);
  const [autoReconnectEnabled, setAutoReconnectEnabled] = useState(true);
  const [useLlamaNlu, setUseLlamaNlu] = useState(true);
  const [espReadyText, setEspReadyText] = useState('Zer0-Voice:READY');
  const [wakeWordEnabled, setWakeWordEnabled] = useState(true);
  const [customWakeWord, setCustomWakeWord] = useState<string>(() => {
    try {
      return localStorage.getItem('zer0_custom_wake_word') || DEFAULT_WAKE_WORD;
    } catch {
      return DEFAULT_WAKE_WORD;
    }
  });
  const [draftWakeWord, setDraftWakeWord] = useState(customWakeWord);
  const [wakeSavedNotice, setWakeSavedNotice] = useState(false);

  const [ttsEnabled, setTtsEnabled] = useState(true);
  const [langMode, setLangMode] = useState<LangMode>('auto');
  const [isListening, setIsListening] = useState(false);
  const [awaitingCommand, setAwaitingCommand] = useState(false);
  const [transcriptText, setTranscriptText] = useState('');
  const [manualCommandInput, setManualCommandInput] = useState('');
  const [speechSupported, setSpeechSupported] = useState(true);
  const [deviceStates, setDeviceStates] = useState<Record<DeviceKey, boolean>>({
    LED1: false,
    LED2: false,
    LED3: false,
    RELAY1: false,
    RELAY2: false,
  });
  const [logs, setLogs] = useState<SimLogItem[]>([
    { id: 1, time: '00:00:00', dir: 'SYS', text: 'Bluetooth Classic SPP disambungkan ke Zer0-Voice' },
    { id: 2, time: '00:00:01', dir: 'TX', text: 'STATUS' },
    { id: 3, time: '00:00:01', dir: 'RX', text: 'Zer0-Voice:READY' },
  ]);
  const [schedules, setSchedules] = useState<SimScheduleRule[]>(() => {
    try {
      const raw = localStorage.getItem('zer0_sim_schedules');
      return raw ? (JSON.parse(raw) as SimScheduleRule[]) : [];
    } catch {
      return [];
    }
  });
  const [scheduleTarget, setScheduleTarget] = useState<DeviceKey | 'ALL'>('LED1');
  const [scheduleTurnOn, setScheduleTurnOn] = useState(true);
  const [scheduleTime, setScheduleTime] = useState(() => {
    const d = new Date(Date.now() + 60_000);
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  });
  const [scheduleRepeatDaily, setScheduleRepeatDaily] = useState(true);
  const [clockDisplay, setClockDisplay] = useState(() => {
    const d = new Date();
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  });

  const logIdRef = useRef(3);
  const recognitionRef = useRef<SpeechRecognitionInstance | null>(null);
  const reconnectTimerRef = useRef<number | null>(null);
  const isListeningRef = useRef(false);
  const awaitingCommandRef = useRef(false);
  const btConnectedRef = useRef(btConnected);
  const autoReconnectRef = useRef(autoReconnectEnabled);
  const useLlamaNluRef = useRef(useLlamaNlu);
  const wakeWordRef = useRef(wakeWordEnabled);
  const customWakeWordRef = useRef(customWakeWord);
  const ttsEnabledRef = useRef(ttsEnabled);
  const langModeRef = useRef(langMode);
  const deviceStatesRef = useRef(deviceStates);

  useEffect(() => { btConnectedRef.current = btConnected; }, [btConnected]);
  useEffect(() => { autoReconnectRef.current = autoReconnectEnabled; }, [autoReconnectEnabled]);
  useEffect(() => { useLlamaNluRef.current = useLlamaNlu; }, [useLlamaNlu]);
  useEffect(() => { wakeWordRef.current = wakeWordEnabled; }, [wakeWordEnabled]);
  useEffect(() => { customWakeWordRef.current = customWakeWord; }, [customWakeWord]);
  useEffect(() => { ttsEnabledRef.current = ttsEnabled; }, [ttsEnabled]);
  useEffect(() => { langModeRef.current = langMode; }, [langMode]);
  useEffect(() => { deviceStatesRef.current = deviceStates; }, [deviceStates]);

  useEffect(() => {
    const isDark = themeMode === 'dark-crimson';
    document.documentElement.classList.toggle('dark', isDark);
  }, [themeMode]);

  useEffect(() => {
    const win = window as unknown as {
      SpeechRecognition?: new () => SpeechRecognitionInstance;
      webkitSpeechRecognition?: new () => SpeechRecognitionInstance;
    };
    setSpeechSupported(Boolean(win.SpeechRecognition || win.webkitSpeechRecognition));
  }, []);

  const schedulesRef = useRef(schedules);
  const firedScheduleKeysRef = useRef<Set<string>>(new Set());

  useEffect(() => {
    schedulesRef.current = schedules;
    try {
      localStorage.setItem('zer0_sim_schedules', JSON.stringify(schedules));
    } catch {}
  }, [schedules]);

  useEffect(() => {
    const checkSchedules = () => {
      const now = new Date();
      const hhmm = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
      const dateMinuteKey = `${now.getFullYear()}-${now.getMonth() + 1}-${now.getDate()}-${hhmm}`;
      setClockDisplay(hhmm);

      const current = schedulesRef.current;
      const due = current.filter(
        (rule) =>
          rule.enabled &&
          rule.time === hhmm &&
          rule.lastTriggeredKey !== dateMinuteKey &&
          !firedScheduleKeysRef.current.has(`${rule.id}:${dateMinuteKey}`)
      );

      if (due.length === 0) return;

      due.forEach((rule) => {
        firedScheduleKeysRef.current.add(`${rule.id}:${dateMinuteKey}`);
        const label = rule.target === 'ALL' ? 'Semua Peranti' : rule.target;
        addLog('SYS', `Timer ${rule.time}: ${label} -> ${rule.turnOn ? 'ON' : 'OFF'}`);
        if (rule.target === 'ALL') {
          ESP32_DEVICES.forEach((d) => dispatchEspCommand(`${d.key}:${rule.turnOn ? 'ON' : 'OFF'}`));
        } else {
          dispatchEspCommand(`${rule.target}:${rule.turnOn ? 'ON' : 'OFF'}`);
        }
      });

      setSchedules((prev) =>
        prev.map((rule) => {
          if (!due.some((d) => d.id === rule.id)) return rule;
          return {
            ...rule,
            enabled: rule.repeatDaily ? true : false,
            lastTriggeredKey: dateMinuteKey,
          };
        })
      );
    };

    checkSchedules();
    const interval = window.setInterval(checkSchedules, 4000);
    return () => window.clearInterval(interval);
  }, []);

  const sampleVoicePhrases = useMemo(
    () => [
      `${customWakeWord} gelap sangat bilik ni buka lampu pertama`,
      `${customWakeWord} panas lah hidupkan kipas kat relay satu`,
      `${customWakeWord} saya nak tidur tutup semua`,
      `${customWakeWord} please turn on the second light`,
      `${customWakeWord} status`,
    ],
    [customWakeWord]
  );

  const addLog = (dir: SimLogItem['dir'], text: string) => {
    const now = new Date();
    const time = now.toTimeString().slice(0, 8);
    logIdRef.current += 1;
    setLogs((prev) => [{ id: logIdRef.current, time, dir, text }, ...prev].slice(0, 40));
  };

  const speakFeedback = (text: string, isMalay: boolean) => {
    if (!ttsEnabledRef.current || typeof window === 'undefined' || !('speechSynthesis' in window)) return;
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = isMalay ? 'ms-MY' : 'en-US';
    utter.rate = 1.02;
    window.speechSynthesis.speak(utter);
  };

  const dispatchEspCommand = (cmd: string) => {
    if (!btConnectedRef.current) {
      addLog('SYS', `TX gagal (Bluetooth terputus): ${cmd}`);
      return;
    }
    addLog('TX', cmd);
    const { response, nextState } = simulateEsp32ProcessCommand(cmd, deviceStatesRef.current);
    deviceStatesRef.current = nextState;
    setDeviceStates(nextState);
    addLog('RX', response);
    if (response === 'Zer0-Voice:READY' || response === 'PONG') {
      setEspReadyText(response === 'PONG' ? 'ESP32 PONG diterima' : 'Zer0-Voice:READY');
    }
  };

  const processTranscript = (raw: string) => {
    const trimmed = raw.trim();
    if (!trimmed) return;
    setTranscriptText(trimmed);
    addLog('VOICE', `"${trimmed}"`);

    const preferMalay = langModeRef.current !== 'en-US';
    const activeWakePhrase = customWakeWordRef.current;
    const needsWake = wakeWordRef.current && !awaitingCommandRef.current;
    const hasWake = containsWakeWord(trimmed, activeWakePhrase);

    if (needsWake && !hasWake) {
      return;
    }

    const intent = parseVoiceCommand(trimmed, preferMalay, activeWakePhrase, useLlamaNluRef.current);
    if ('inferredByAi' in intent && intent.inferredByAi) {
      addLog('AI', 'llama.cpp (SmolLM2-135M) mengenal pasti arahan daripada percakapan');
    }
    if (intent.type === 'WAKE_WORD_ONLY') {
      awaitingCommandRef.current = true;
      setAwaitingCommand(true);
      speakFeedback(preferMalay ? 'Ya, saya dengar' : 'Yes, listening', preferMalay);
      return;
    }

    awaitingCommandRef.current = false;
    setAwaitingCommand(false);

    if (intent.type === 'SYSTEM_COMMAND') {
      dispatchEspCommand(intent.command);
      const msg = intent.command === 'PING'
        ? (intent.isMalay ? 'Menghantar ping ke ESP32' : 'Sending ping to ESP32')
        : (intent.isMalay ? 'Menyemak status peranti' : 'Checking device status');
      speakFeedback(msg, intent.isMalay);
      return;
    }

    if (intent.type === 'DEVICE_CONTROL') {
      if (!btConnectedRef.current) {
        const err = intent.isMalay ? 'Bluetooth belum disambungkan' : 'Bluetooth is not connected';
        addLog('SYS', err);
        speakFeedback(err, intent.isMalay);
        return;
      }
      const action = intent.turnOn ? 'ON' : 'OFF';
      for (const target of intent.targets) {
        dispatchEspCommand(`${target}:${action}`);
      }
      if (intent.targets.length === ESP32_DEVICES.length) {
        speakFeedback(
          intent.isMalay
            ? (intent.turnOn ? 'Semua peranti dihidupkan' : 'Semua peranti dimatikan')
            : (intent.turnOn ? 'All devices turned on' : 'All devices turned off'),
          intent.isMalay
        );
      } else {
        const names = intent.targets
          .map((k) => {
            const meta = ESP32_DEVICES.find((d) => d.key === k)!;
            return intent.isMalay ? meta.malayLabel : meta.englishLabel;
          })
          .join(', ');
        speakFeedback(
          intent.isMalay
            ? `${names} ${intent.turnOn ? 'dihidupkan' : 'dimatikan'}`
            : `${names} ${intent.turnOn ? 'turned on' : 'turned off'}`,
          intent.isMalay
        );
      }
      return;
    }

    speakFeedback(
      intent.isMalay ? 'Maaf, arahan tidak difahami' : 'Sorry, command not recognized',
      intent.isMalay
    );
  };

  const stopBrowserListening = () => {
    isListeningRef.current = false;
    awaitingCommandRef.current = false;
    setIsListening(false);
    setAwaitingCommand(false);
    try {
      recognitionRef.current?.stop();
    } catch {}
    recognitionRef.current = null;
    addLog('SYS', 'Mikrofon dihentikan');
  };

  const startBrowserListening = () => {
    const win = window as unknown as {
      SpeechRecognition?: new () => SpeechRecognitionInstance;
      webkitSpeechRecognition?: new () => SpeechRecognitionInstance;
    };
    const Rec = win.SpeechRecognition || win.webkitSpeechRecognition;
    if (!Rec) {
      addLog('SYS', 'Pelayar tidak menyokong Web Speech API. Gunakan input teks arahan di bawah.');
      return;
    }

    const rec = new Rec();
    rec.continuous = true;
    rec.interimResults = true;
    rec.lang = langModeRef.current === 'en-US' ? 'en-US' : 'ms-MY';

    rec.onresult = (event) => {
      const idx = event.results.length - 1;
      const result = event.results[idx];
      if (!result || !result[0]) return;
      const text = result[0].transcript;
      setTranscriptText(text);
      if (result.isFinal) {
        processTranscript(text);
      }
    };

    rec.onerror = (ev) => {
      if (ev.error === 'not-allowed') {
        addLog('SYS', 'Kebenaran mikrofon pelayar ditolak.');
        stopBrowserListening();
      }
    };

    rec.onend = () => {
      if (isListeningRef.current) {
        try {
          rec.start();
        } catch {}
      }
    };

    recognitionRef.current = rec;
    isListeningRef.current = true;
    setIsListening(true);
    addLog(
      'SYS',
      wakeWordEnabled ? `Mikrofon aktif — sebut "${customWakeWord}"` : 'Mikrofon aktif — mod arahan terus'
    );
    try {
      rec.start();
    } catch {}
  };

  const clearReconnectTimer = () => {
    if (reconnectTimerRef.current !== null) {
      window.clearTimeout(reconnectTimerRef.current);
      reconnectTimerRef.current = null;
    }
  };

  useEffect(() => {
    return () => clearReconnectTimer();
  }, []);

  const toggleBluetooth = () => {
    clearReconnectTimer();
    setIsReconnecting(false);
    setReconnectAttempt(0);
    if (btConnected) {
      setBtConnected(false);
      setEspReadyText('Terputus (Manual)');
      addLog('SYS', 'Bluetooth Classic SPP diputuskan secara manual');
    } else {
      setBtConnected(true);
      addLog('SYS', 'Bluetooth Classic SPP disambungkan ke Zer0-Voice');
      dispatchEspCommand('STATUS');
    }
  };

  const simulateUnexpectedDrop = () => {
    if (!btConnected) return;
    setBtConnected(false);
    setEspReadyText('Terputus');
    addLog('SYS', 'Sambungan Bluetooth ESP32 terputus secara tiba-tiba!');
    if (!autoReconnectRef.current) return;

    setIsReconnecting(true);
    setReconnectAttempt(1);
    addLog('SYS', 'Auto-Reconnect: Cuba sambung semula ke Zer0-Voice (1/5)...');
    clearReconnectTimer();
    reconnectTimerRef.current = window.setTimeout(() => {
      setIsReconnecting(false);
      setReconnectAttempt(0);
      setBtConnected(true);
      addLog('SYS', 'Auto-Reconnect berjaya disambungkan semula ke Zer0-Voice');
      dispatchEspCommand('STATUS');
    }, 2000);
  };

  const cancelAutoReconnect = () => {
    clearReconnectTimer();
    setIsReconnecting(false);
    setReconnectAttempt(0);
    setEspReadyText('Terputus');
    addLog('SYS', 'Auto-Reconnect dibatalkan');
  };

  const saveCustomWakeWord = (phrase: string) => {
    const cleaned = phrase.trim().replace(/\s+/g, ' ') || DEFAULT_WAKE_WORD;
    setCustomWakeWord(cleaned);
    setDraftWakeWord(cleaned);
    awaitingCommandRef.current = false;
    setAwaitingCommand(false);
    try {
      localStorage.setItem('zer0_custom_wake_word', cleaned);
    } catch {}
    setWakeSavedNotice(true);
    addLog('SYS', `Wake word dikemas kini kepada: "${cleaned}"`);
    setTimeout(() => setWakeSavedNotice(false), 2200);
  };

  const handleDownloadZip = () => {
    window.location.href = '/api/download-zip';
  };

  return (
    <div className="min-h-screen bg-white text-slate-900 transition-colors dark:bg-[#0A0A0C] dark:text-white">
      {/* Top Bar Contract: Brand wordmark — Nav Links — 1 Primary Action */}
      <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur-md dark:border-zinc-800 dark:bg-[#0A0A0C]/95">
        <div className="mx-auto flex max-w-7xl items-center justify-between gap-8 px-6 py-3.5">
          <button
            type="button"
            onClick={() => setActiveTab('simulator')}
            className="font-display text-lg font-bold tracking-tight text-slate-900 dark:text-white whitespace-nowrap shrink-0"
          >
            Zer0 Smart Voice
          </button>

          <nav className="hidden md:flex items-center gap-7 text-sm font-medium">
            {([
              ['simulator', 'Simulator'],
              ['settings', 'Tetapan'],
              ['protocol', 'Kod ESP32'],
            ] as const).map(([key, label]) => {
              const active = activeTab === key;
              return (
                <button
                  key={key}
                  type="button"
                  onClick={() => setActiveTab(key)}
                  className={`py-1 transition-colors whitespace-nowrap shrink-0 border-b-2 ${
                    active
                      ? 'border-emerald-600 text-emerald-700 dark:border-red-600 dark:text-white'
                      : 'border-transparent text-slate-600 hover:text-slate-900 dark:text-zinc-400 dark:hover:text-white'
                  }`}
                >
                  {label}
                </button>
              );
            })}
          </nav>

          <button
            type="button"
            onClick={handleDownloadZip}
            className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700 whitespace-nowrap shrink-0"
          >
            <Download className="h-3.5 w-3.5" />
            Muat Turun ZIP
          </button>
        </div>

        {/* Mobile Nav Row */}
        <div className="flex md:hidden items-center gap-5 overflow-x-auto border-t border-slate-100 px-6 py-2 text-xs font-medium dark:border-zinc-900">
          {([
            ['simulator', 'Simulator'],
            ['settings', 'Tetapan'],
            ['protocol', 'Protokol ESP32'],
          ] as const).map(([key, label]) => {
            const active = activeTab === key;
            return (
              <button
                key={key}
                type="button"
                onClick={() => setActiveTab(key)}
                className={`py-1 whitespace-nowrap shrink-0 ${
                  active
                    ? 'font-semibold text-emerald-700 dark:text-red-500'
                    : 'text-slate-600 dark:text-zinc-400'
                }`}
              >
                {label}
              </button>
            );
          })}
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-6 py-8">
        {/* Workspace Hero & Theme Switcher */}
        <section className="mb-8 flex flex-col gap-5 border-b border-slate-200 pb-7 dark:border-zinc-800 lg:flex-row lg:items-end lg:justify-between">
          <div className="max-w-2xl">
            <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500 dark:text-zinc-400">
              <span>Android 8.0–15</span>
              <span aria-hidden="true">·</span>
              <span>Bluetooth Classic SPP</span>
              <span aria-hidden="true">·</span>
              <span>Offline BM &amp; English</span>
              <span aria-hidden="true">·</span>
              <span>Wake Word: &quot;{customWakeWord}&quot;</span>
            </div>
            <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-900 dark:text-white sm:text-4xl [text-wrap:balance]">
              Kawalan Suara ESP32 Zer0-Voice
            </h1>
            <p className="mt-2.5 text-sm leading-relaxed text-slate-600 dark:text-zinc-400">
              Uji kawalan suara dwibahasa, sesuaikan frasa wake word dalam menu Tetapan, dan muat turun projek Android Studio lengkap dalam bentuk fail ZIP.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-3 self-start shrink-0">
            <div className="flex items-center gap-1.5 rounded-xl border border-slate-200 bg-slate-50 p-1 dark:border-zinc-800 dark:bg-[#141418]">
              <button
                type="button"
                onClick={() => setThemeMode('dark-crimson')}
                className={`inline-flex items-center gap-1.5 rounded-lg px-3.5 py-2 text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                  themeMode === 'dark-crimson'
                    ? 'bg-red-600 text-white'
                    : 'text-slate-600 hover:text-slate-900 dark:text-zinc-400 dark:hover:text-white'
                }`}
              >
                <Moon className="h-3.5 w-3.5" />
                Hitam-Merah-Putih
              </button>
              <button
                type="button"
                onClick={() => setThemeMode('light-emerald')}
                className={`inline-flex items-center gap-1.5 rounded-lg px-3.5 py-2 text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                  themeMode === 'light-emerald'
                    ? 'bg-emerald-600 text-white'
                    : 'text-slate-600 hover:text-slate-900 dark:text-zinc-400 dark:hover:text-white'
                }`}
              >
                <Sun className="h-3.5 w-3.5" />
                Putih-Hijau
              </button>
            </div>

            <button
              type="button"
              onClick={handleDownloadZip}
              className="inline-flex items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-xs font-semibold text-slate-900 transition-colors hover:bg-slate-50 dark:border-zinc-700 dark:bg-[#141418] dark:text-white dark:hover:bg-zinc-900 whitespace-nowrap shrink-0"
            >
              <Download className="h-3.5 w-3.5 text-emerald-600 dark:text-red-500" />
              Muat Turun Projek ZIP
            </button>
          </div>
        </section>

        {activeTab === 'simulator' && (
          <div className="grid grid-cols-1 gap-8 lg:grid-cols-12 items-start">
            {/* Left Column: Android App Interactive Preview */}
            <div className="lg:col-span-6 space-y-5">
              <div className="flex items-center justify-between">
                <h2 className="text-lg font-semibold text-slate-900 dark:text-white">
                  Simulasi Aplikasi Android
                </h2>
                <button
                  type="button"
                  onClick={() => setActiveTab('settings')}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-zinc-800 dark:text-zinc-300 dark:hover:bg-zinc-900 whitespace-nowrap"
                >
                  <Settings className="h-3.5 w-3.5" />
                  Ubah Wake Word
                </button>
              </div>

              {/* Bluetooth Card */}
              <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5 dark:border-zinc-800 dark:bg-[#141418]">
                <div className="flex items-center justify-between gap-4">
                  <div className="flex items-center gap-3 min-w-0">
                    <div
                      className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ${
                        btConnected
                          ? 'bg-emerald-600 text-white dark:bg-red-600'
                          : 'bg-slate-200 text-slate-600 dark:bg-zinc-800 dark:text-zinc-400'
                      }`}
                    >
                      {btConnected ? <BluetoothConnected className="h-5 w-5" /> : <Bluetooth className="h-5 w-5" />}
                    </div>
                    <div className="min-w-0">
                      <div className="truncate text-sm font-semibold text-slate-900 dark:text-white">
                        {btConnected
                          ? 'Bluetooth Bersambung · Zer0-Voice'
                          : isReconnecting
                            ? `Menyambung Semula (${reconnectAttempt}/5)...`
                            : 'Bluetooth Terputus'}
                      </div>
                      <div className="truncate font-mono text-xs text-slate-500 dark:text-zinc-400">
                        {btConnected
                          ? `SPP Classic · ${espReadyText} · Auto-Reconnect ${autoReconnectEnabled ? 'Aktif' : 'Off'}`
                          : isReconnecting
                            ? 'Cubaan automatik ke Zer0-Voice...'
                            : 'Sasaran ESP32: Zer0-Voice'}
                      </div>
                    </div>
                  </div>
                  <div className="flex flex-wrap items-center gap-2 shrink-0">
                    {btConnected && (
                      <>
                        <button
                          type="button"
                          onClick={() => dispatchEspCommand('PING')}
                          className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 font-mono text-xs font-medium text-slate-700 hover:bg-slate-100 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800"
                        >
                          PING
                        </button>
                        <button
                          type="button"
                          onClick={() => dispatchEspCommand('STATUS')}
                          className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 font-mono text-xs font-medium text-slate-700 hover:bg-slate-100 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800"
                        >
                          STATUS
                        </button>
                        <button
                          type="button"
                          onClick={simulateUnexpectedDrop}
                          className="rounded-lg border border-amber-300 bg-amber-50 px-2.5 py-1.5 text-xs font-medium text-amber-800 hover:bg-amber-100 dark:border-amber-700/60 dark:bg-amber-950/40 dark:text-amber-300"
                        >
                          Uji Terputus
                        </button>
                      </>
                    )}
                    {isReconnecting ? (
                      <button
                        type="button"
                        onClick={cancelAutoReconnect}
                        className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-800 hover:bg-slate-100 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white whitespace-nowrap"
                      >
                        Batal
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={toggleBluetooth}
                        className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors whitespace-nowrap ${
                          btConnected
                            ? 'border border-slate-300 bg-white text-slate-800 hover:bg-slate-100 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white'
                            : 'bg-emerald-600 text-white hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700'
                        }`}
                      >
                        {btConnected ? 'Putus' : 'Sambung'}
                      </button>
                    )}
                  </div>
                </div>
              </div>

              {/* Microphone, Wake Word & Start/Stop Listening */}
              <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5 space-y-4 dark:border-zinc-800 dark:bg-[#141418]">
                <div className="flex items-center justify-between gap-4">
                  <div className="flex items-center gap-3 min-w-0">
                    <div
                      className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-full ${
                        isListening
                          ? 'bg-emerald-600 text-white dark:bg-red-600'
                          : 'bg-slate-200 text-slate-600 dark:bg-zinc-800 dark:text-zinc-400'
                      }`}
                    >
                      {isListening ? <Mic className="h-5 w-5" /> : <MicOff className="h-5 w-5" />}
                    </div>
                    <div className="min-w-0">
                      <div className="text-sm font-semibold text-slate-900 dark:text-white">
                        {!isListening
                          ? 'Mikrofon Berhenti'
                          : awaitingCommand || !wakeWordEnabled
                            ? 'Mendengar Arahan Suara (BM / EN)...'
                            : `Menunggu Wake Word "${customWakeWord}"`}
                      </div>
                      <div className="truncate text-xs text-slate-500 dark:text-zinc-400">
                        {transcriptText ? `Transkrip: "${transcriptText}"` : 'Sebut atau uji arahan suara di bawah'}
                      </div>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => setTtsEnabled((v) => !v)}
                    aria-label="Toggle Voice Feedback TTS"
                    className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-700 hover:bg-slate-100 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200"
                  >
                    {ttsEnabled ? <Volume2 className="h-4 w-4 text-emerald-600 dark:text-red-500" /> : <VolumeX className="h-4 w-4" />}
                  </button>
                </div>

                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={isListening ? stopBrowserListening : startBrowserListening}
                    disabled={!speechSupported}
                    className={`flex-1 inline-flex items-center justify-center gap-2 rounded-xl px-4 py-3 text-sm font-semibold transition-colors whitespace-nowrap ${
                      isListening
                        ? 'border border-emerald-600 bg-white text-emerald-700 dark:border-red-600 dark:bg-zinc-900 dark:text-red-400'
                        : 'bg-emerald-600 text-white hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700'
                    } disabled:opacity-50`}
                  >
                    {isListening ? <MicOff className="h-4 w-4" /> : <Mic className="h-4 w-4" />}
                    {isListening ? 'Stop Listening' : 'Start Listening'}
                  </button>

                  <div className="flex items-center rounded-xl border border-slate-200 bg-white p-1 dark:border-zinc-800 dark:bg-zinc-900">
                    {([
                      ['auto', 'BM + EN'],
                      ['ms-MY', 'BM'],
                      ['en-US', 'EN'],
                    ] as const).map(([val, label]) => (
                      <button
                        key={val}
                        type="button"
                        onClick={() => setLangMode(val)}
                        className={`rounded-lg px-2.5 py-1.5 text-xs font-semibold transition-colors whitespace-nowrap ${
                          langMode === val
                            ? 'bg-emerald-600 text-white dark:bg-red-600'
                            : 'text-slate-600 hover:text-slate-900 dark:text-zinc-400 dark:hover:text-white'
                        }`}
                      >
                        {label}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="flex items-center justify-between border-t border-slate-200 pt-3 text-xs dark:border-zinc-800">
                  <span className="text-slate-700 dark:text-zinc-300">
                    Wake Word <span className="font-mono font-semibold">&quot;{customWakeWord}&quot;</span> (Aktif bila aplikasi dibuka)
                  </span>
                  <button
                    type="button"
                    onClick={() => setWakeWordEnabled((v) => !v)}
                    className={`rounded-lg px-3 py-1 font-semibold transition-colors ${
                      wakeWordEnabled
                        ? 'bg-emerald-600 text-white dark:bg-red-600'
                        : 'bg-slate-200 text-slate-700 dark:bg-zinc-800 dark:text-zinc-300'
                    }`}
                  >
                    {wakeWordEnabled ? 'Aktif' : 'Dimatikan'}
                  </button>
                </div>

                {/* Manual Voice Transcript Tester */}
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    if (!manualCommandInput.trim()) return;
                    processTranscript(manualCommandInput);
                    setManualCommandInput('');
                  }}
                  className="flex gap-2"
                >
                  <input
                    type="text"
                    value={manualCommandInput}
                    onChange={(e) => setManualCommandInput(e.target.value)}
                    placeholder={`Taip arahan suara, cth: "${customWakeWord} hidupkan lampu satu"`}
                    className="flex-1 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs text-slate-900 placeholder-slate-400 focus:border-emerald-600 focus:outline-none dark:border-zinc-800 dark:bg-zinc-900 dark:text-white dark:placeholder-zinc-500 dark:focus:border-red-600"
                  />
                  <button
                    type="submit"
                    className="inline-flex items-center gap-1.5 rounded-xl bg-slate-900 px-3.5 py-2 text-xs font-semibold text-white hover:bg-slate-800 dark:bg-white dark:text-black dark:hover:bg-zinc-200 whitespace-nowrap shrink-0"
                  >
                    <Send className="h-3.5 w-3.5" />
                    Uji Suara
                  </button>
                </form>

                <div className="flex flex-wrap gap-1.5">
                  {sampleVoicePhrases.map((phrase) => (
                    <button
                      key={phrase}
                      type="button"
                      onClick={() => processTranscript(phrase)}
                      className="rounded-lg border border-slate-200 bg-white px-2.5 py-1 text-xs text-slate-600 transition-colors hover:border-emerald-600 hover:text-emerald-700 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-300 dark:hover:border-red-600 dark:hover:text-white"
                    >
                      {phrase}
                    </button>
                  ))}
                </div>
              </div>

              {/* Device Controls */}
              <div className="space-y-2.5">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-semibold text-slate-900 dark:text-white">
                    Kawalan Peranti (LED1–LED3, RELAY1–RELAY2)
                  </h3>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={() => ESP32_DEVICES.forEach((d) => dispatchEspCommand(`${d.key}:ON`))}
                      className="rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100 dark:border-zinc-800 dark:text-zinc-300 dark:hover:bg-zinc-900"
                    >
                      Semua ON
                    </button>
                    <button
                      type="button"
                      onClick={() => ESP32_DEVICES.forEach((d) => dispatchEspCommand(`${d.key}:OFF`))}
                      className="rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100 dark:border-zinc-800 dark:text-zinc-300 dark:hover:bg-zinc-900"
                    >
                      Semua OFF
                    </button>
                  </div>
                </div>

                {ESP32_DEVICES.map((dev) => {
                  const isOn = deviceStates[dev.key];
                  return (
                    <button
                      key={dev.key}
                      type="button"
                      onClick={() => dispatchEspCommand(`${dev.key}:${isOn ? 'OFF' : 'ON'}`)}
                      className={`flex w-full items-center justify-between rounded-xl border px-4 py-3 text-left transition-all duration-300 ease-out ${
                        isOn
                          ? 'border-emerald-600 bg-emerald-50 ring-1 ring-emerald-500/40 shadow-[0_0_18px_-4px_rgba(16,185,129,0.45)] dark:border-red-600 dark:bg-red-950/35 dark:ring-red-500/40 dark:shadow-[0_0_18px_-4px_rgba(220,38,38,0.5)]'
                          : 'border-slate-200 bg-slate-50 hover:bg-slate-100 dark:border-zinc-800 dark:bg-[#141418] dark:hover:bg-zinc-900'
                      }`}
                    >
                      <div className="flex items-center gap-3">
                        <div className="relative flex h-9 w-9 items-center justify-center">
                          {isOn && (
                            <span className="absolute inset-0 animate-pulse rounded-lg bg-emerald-500/35 blur-[2px] dark:bg-red-500/35" />
                          )}
                          <div
                            className={`relative flex h-9 w-9 items-center justify-center rounded-lg transition-all duration-300 ${
                              isOn
                                ? 'scale-105 bg-emerald-600 text-white dark:bg-red-600'
                                : 'bg-slate-200 text-slate-600 dark:bg-zinc-800 dark:text-zinc-400'
                            }`}
                          >
                            {dev.kind === 'relay' ? <Bolt className="h-4 w-4" /> : <Lightbulb className="h-4 w-4" />}
                          </div>
                        </div>
                        <div>
                          <div className="text-sm font-semibold text-slate-900 dark:text-white">{dev.label}</div>
                          <div className="font-mono text-xs text-slate-500 dark:text-zinc-400">
                            {dev.malayLabel} · GPIO {dev.gpio} · {dev.key}:{isOn ? 'ON' : 'OFF'}
                          </div>
                        </div>
                      </div>
                      <div className="flex items-center gap-2">
                        {isOn && (
                          <span className="h-2 w-2 animate-pulse rounded-full bg-emerald-500 dark:bg-red-500" />
                        )}
                        <span
                          className={`font-mono text-xs font-bold transition-colors duration-300 ${
                            isOn ? 'text-emerald-700 dark:text-red-400' : 'text-slate-500 dark:text-zinc-500'
                          }`}
                        >
                          {isOn ? 'ON' : 'OFF'}
                        </span>
                        <Power
                          className={`h-4 w-4 transition-colors duration-300 ${
                            isOn ? 'text-emerald-600 dark:text-red-500' : 'text-slate-400 dark:text-zinc-500'
                          }`}
                        />
                      </div>
                    </button>
                  );
                })}
              </div>

              {/* Jadual Masa (Timer ON/OFF Automatik) */}
              <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5 space-y-4 dark:border-zinc-800 dark:bg-[#141418]">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2.5">
                    <Clock className="h-4 w-4 text-emerald-600 dark:text-red-500" />
                    <div>
                      <h3 className="text-sm font-semibold text-slate-900 dark:text-white">
                        Jadual Masa ESP32 (Timer)
                      </h3>
                      <p className="font-mono text-[11px] text-slate-500 dark:text-zinc-400">
                        Jam sekarang: {clockDisplay} · Automatik ON/OFF mengikut jam
                      </p>
                    </div>
                  </div>
                </div>

                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    if (!scheduleTime) return;
                    const newRule: SimScheduleRule = {
                      id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
                      target: scheduleTarget,
                      turnOn: scheduleTurnOn,
                      time: scheduleTime,
                      enabled: true,
                      repeatDaily: scheduleRepeatDaily,
                    };
                    setSchedules((prev) =>
                      [...prev, newRule].sort((a, b) => a.time.localeCompare(b.time))
                    );
                    addLog(
                      'SYS',
                      `Jadual ditambah: ${newRule.time} · ${newRule.target === 'ALL' ? 'Semua Peranti' : newRule.target} -> ${newRule.turnOn ? 'ON' : 'OFF'}`
                    );
                  }}
                  className="grid grid-cols-2 gap-2 sm:grid-cols-4"
                >
                  <select
                    aria-label="Sasaran Peranti Jadual"
                    value={scheduleTarget}
                    onChange={(e) => setScheduleTarget(e.target.value as DeviceKey | 'ALL')}
                    className="rounded-xl border border-slate-200 bg-white px-2.5 py-2 text-xs font-medium text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
                  >
                    <option value="ALL">Semua</option>
                    {ESP32_DEVICES.map((d) => (
                      <option key={d.key} value={d.key}>{d.label}</option>
                    ))}
                  </select>

                  <select
                    aria-label="Tindakan Jadual"
                    value={scheduleTurnOn ? 'ON' : 'OFF'}
                    onChange={(e) => setScheduleTurnOn(e.target.value === 'ON')}
                    className="rounded-xl border border-slate-200 bg-white px-2.5 py-2 text-xs font-medium text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
                  >
                    <option value="ON">Hidup (ON)</option>
                    <option value="OFF">Tutup (OFF)</option>
                  </select>

                  <input
                    aria-label="Jam Jadual"
                    type="time"
                    value={scheduleTime}
                    onChange={(e) => setScheduleTime(e.target.value)}
                    className="rounded-xl border border-slate-200 bg-white px-2.5 py-2 font-mono text-xs text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-white"
                  />

                  <button
                    type="submit"
                    className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-emerald-600 px-3 py-2 text-xs font-semibold text-white hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700 whitespace-nowrap"
                  >
                    <Plus className="h-3.5 w-3.5" />
                    Tambah
                  </button>
                </form>

                <div className="flex items-center gap-2 text-xs text-slate-600 dark:text-zinc-400">
                  <button
                    type="button"
                    onClick={() => setScheduleRepeatDaily((v) => !v)}
                    className={`rounded-lg border px-2.5 py-1 font-medium transition-colors ${
                      scheduleRepeatDaily
                        ? 'border-emerald-600 bg-emerald-50 text-emerald-700 dark:border-red-600 dark:bg-red-950/30 dark:text-red-400'
                        : 'border-slate-200 bg-white text-slate-600 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-400'
                    }`}
                  >
                    {scheduleRepeatDaily ? 'Ulang Setiap Hari' : 'Sekali Sahaja'}
                  </button>
                </div>

                {schedules.length === 0 ? (
                  <div className="rounded-xl border border-dashed border-slate-200 p-3 text-xs text-slate-500 dark:border-zinc-800 dark:text-zinc-400">
                    Tiada jadual ditetapkan. Pilih peranti, ON/OFF dan jam di atas untuk automasi mengikut waktu.
                  </div>
                ) : (
                  <div className="space-y-2">
                    {schedules.map((rule) => (
                      <div
                        key={rule.id}
                        className="flex items-center justify-between rounded-xl border border-slate-200 bg-white px-3 py-2.5 dark:border-zinc-800 dark:bg-zinc-900"
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <span className="font-mono text-sm font-bold text-slate-900 dark:text-white">
                            {rule.time}
                          </span>
                          <span
                            className={`rounded px-1.5 py-0.5 font-mono text-[10px] font-bold ${
                              rule.turnOn
                                ? 'bg-emerald-600 text-white dark:bg-red-600'
                                : 'bg-slate-200 text-slate-700 dark:bg-zinc-800 dark:text-zinc-300'
                            }`}
                          >
                            {rule.turnOn ? 'ON' : 'OFF'}
                          </span>
                          <span className="truncate text-xs text-slate-600 dark:text-zinc-400">
                            {rule.target === 'ALL' ? 'Semua Peranti' : rule.target} · {rule.repeatDaily ? 'Harian' : 'Sekali'}
                          </span>
                        </div>
                        <div className="flex items-center gap-2 shrink-0">
                          <button
                            type="button"
                            onClick={() =>
                              setSchedules((prev) =>
                                prev.map((r) => (r.id === rule.id ? { ...r, enabled: !r.enabled } : r))
                              )
                            }
                            className={`rounded-lg px-2 py-1 text-[11px] font-semibold ${
                              rule.enabled
                                ? 'bg-emerald-600 text-white dark:bg-red-600'
                                : 'bg-slate-200 text-slate-600 dark:bg-zinc-800 dark:text-zinc-400'
                            }`}
                          >
                            {rule.enabled ? 'Aktif' : 'Off'}
                          </button>
                          <button
                            type="button"
                            onClick={() => setSchedules((prev) => prev.filter((r) => r.id !== rule.id))}
                            aria-label="Padam jadual"
                            className="p-1 text-slate-400 hover:text-red-500"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>

            {/* Right Column: ESP32 Hardware Twin & Serial Log */}
            <div className="lg:col-span-6 space-y-5">
              <div className="flex items-center justify-between">
                <h2 className="text-lg font-semibold text-slate-900 dark:text-white">
                  Kembar Perkakasan ESP32 &amp; Monitor Serial
                </h2>
                <span className="font-mono text-xs text-slate-500 dark:text-zinc-400">
                  SerialBT.begin(&quot;Zer0-Voice&quot;)
                </span>
              </div>

              <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5 dark:border-zinc-800 dark:bg-[#141418]">
                <div className="grid grid-cols-2 gap-3 sm:grid-cols-5">
                  {ESP32_DEVICES.map((dev) => {
                    const isOn = deviceStates[dev.key];
                    return (
                      <div
                        key={dev.key}
                        className={`rounded-xl border p-3 text-center transition-all duration-300 ease-out ${
                          isOn
                            ? 'animate-pulse border-emerald-600 bg-emerald-600 text-white shadow-[0_0_16px_-2px_rgba(16,185,129,0.55)] dark:border-red-600 dark:bg-red-600 dark:shadow-[0_0_16px_-2px_rgba(220,38,38,0.6)]'
                            : 'border-slate-200 bg-white text-slate-700 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-300'
                        }`}
                      >
                        <div className="font-mono text-xs font-bold">{dev.key}</div>
                        <div className="mt-1 font-mono text-[11px] opacity-80">GPIO {dev.gpio}</div>
                        <div className="mt-2 font-mono text-xs font-semibold">
                          {isOn ? 'HIGH' : 'LOW'}
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>

              <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white dark:border-zinc-800 dark:bg-[#141418]">
                <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3 dark:border-zinc-800">
                  <span className="text-sm font-semibold text-slate-900 dark:text-white">
                    Log Protokol BluetoothSerial &amp; Suara
                  </span>
                  <button
                    type="button"
                    onClick={() => setLogs([])}
                    className="text-xs font-medium text-slate-500 hover:text-slate-900 dark:text-zinc-400 dark:hover:text-white"
                  >
                    Kosongkan
                  </button>
                </div>
                <div className="max-h-[460px] divide-y divide-slate-100 overflow-y-auto bg-slate-950 p-3 font-mono text-xs dark:divide-zinc-900">
                  {logs.length === 0 ? (
                    <div className="py-6 text-center text-zinc-500">Tiada log direkodkan.</div>
                  ) : (
                    logs.map((entry) => (
                      <div key={entry.id} className="flex items-start gap-3 py-2">
                        <span className="text-zinc-500 shrink-0">{entry.time}</span>
                        <span
                          className={`w-12 shrink-0 font-bold ${
                            entry.dir === 'TX'
                              ? 'text-red-400'
                              : entry.dir === 'RX'
                                ? 'text-emerald-400'
                                : entry.dir === 'VOICE'
                                  ? 'text-sky-400'
                                  : entry.dir === 'AI'
                                    ? 'text-amber-400'
                                    : 'text-zinc-400'
                          }`}
                        >
                          {entry.dir}
                        </span>
                        <span className="text-zinc-100 break-all">{entry.text}</span>
                      </div>
                    ))
                  )}
                </div>
              </div>
            </div>
          </div>
        )}

        {activeTab === 'settings' && (
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12 items-start">
            {/* Custom Wake Word Card */}
            <div className="lg:col-span-7 rounded-2xl border border-slate-200 bg-slate-50 p-6 space-y-5 dark:border-zinc-800 dark:bg-[#141418]">
              <div>
                <h2 className="text-xl font-semibold text-slate-900 dark:text-white">
                  Tetapan Wake Word Tersuai
                </h2>
                <p className="mt-1 text-sm text-slate-600 dark:text-zinc-400">
                  Tukar frasa pengaktifan daripada <span className="font-mono font-semibold">&quot;{DEFAULT_WAKE_WORD}&quot;</span> kepada mana-mana frasa pilihan anda.
                </p>
              </div>

              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  saveCustomWakeWord(draftWakeWord);
                }}
                className="space-y-4"
              >
                <div>
                  <label htmlFor="wake-word-input" className="block text-xs font-semibold text-slate-700 dark:text-zinc-300">
                    Frasa Wake Word Aktif
                  </label>
                  <input
                    id="wake-word-input"
                    type="text"
                    value={draftWakeWord}
                    onChange={(e) => {
                      setDraftWakeWord(e.target.value);
                      setWakeSavedNotice(false);
                    }}
                    placeholder={DEFAULT_WAKE_WORD}
                    className="mt-1.5 w-full rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-medium text-slate-900 placeholder-slate-400 focus:border-emerald-600 focus:outline-none dark:border-zinc-700 dark:bg-zinc-900 dark:text-white dark:focus:border-red-600"
                  />
                  <p className="mt-2 font-mono text-xs text-slate-500 dark:text-zinc-400">
                    Pratonton arahan: &quot;{(draftWakeWord.trim() || DEFAULT_WAKE_WORD)} hidupkan lampu satu&quot;
                  </p>
                </div>

                <div className="flex flex-wrap gap-2">
                  {WAKE_SUGGESTIONS.map((suggestion) => (
                    <button
                      key={suggestion}
                      type="button"
                      onClick={() => {
                        setDraftWakeWord(suggestion);
                        setWakeSavedNotice(false);
                      }}
                      className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 transition-colors hover:border-emerald-600 hover:text-emerald-700 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-300 dark:hover:border-red-600 dark:hover:text-white"
                    >
                      {suggestion}
                    </button>
                  ))}
                </div>

                <div className="flex flex-wrap gap-3 pt-1">
                  <button
                    type="submit"
                    className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700 whitespace-nowrap"
                  >
                    <Check className="h-4 w-4" />
                    {wakeSavedNotice ? 'Disimpan' : 'Simpan Wake Word'}
                  </button>
                  <button
                    type="button"
                    onClick={() => saveCustomWakeWord(DEFAULT_WAKE_WORD)}
                    className="inline-flex items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 transition-colors hover:bg-slate-100 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800 whitespace-nowrap"
                  >
                    <RotateCcw className="h-4 w-4" />
                    Tetap Semula ({DEFAULT_WAKE_WORD})
                  </button>
                </div>
              </form>
            </div>

            {/* Voice & Theme Preferences Card */}
            <div className="lg:col-span-5 rounded-2xl border border-slate-200 bg-slate-50 p-6 space-y-5 dark:border-zinc-800 dark:bg-[#141418]">
              <h2 className="text-xl font-semibold text-slate-900 dark:text-white">
                Enjin Suara &amp; Tema
              </h2>

              <div className="flex items-center justify-between border-b border-slate-200 pb-4 dark:border-zinc-800">
                <div>
                  <div className="text-sm font-medium text-slate-900 dark:text-white">Aktifkan Wake Word</div>
                  <div className="text-xs text-slate-500 dark:text-zinc-400">
                    Menunggu &quot;{customWakeWord}&quot; sebelum arahan
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setWakeWordEnabled((v) => !v)}
                  className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                    wakeWordEnabled
                      ? 'bg-emerald-600 text-white dark:bg-red-600'
                      : 'bg-slate-200 text-slate-700 dark:bg-zinc-800 dark:text-zinc-300'
                  }`}
                >
                  {wakeWordEnabled ? 'Aktif' : 'Dimatikan'}
                </button>
              </div>

              <div className="flex items-center justify-between border-b border-slate-200 pb-4 dark:border-zinc-800">
                <div>
                  <div className="text-sm font-medium text-slate-900 dark:text-white">Maklum Balas Suara (TTS)</div>
                  <div className="text-xs text-slate-500 dark:text-zinc-400">
                    TextToSpeech Bahasa Melayu &amp; English
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setTtsEnabled((v) => !v)}
                  className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                    ttsEnabled
                      ? 'bg-emerald-600 text-white dark:bg-red-600'
                      : 'bg-slate-200 text-slate-700 dark:bg-zinc-800 dark:text-zinc-300'
                  }`}
                >
                  {ttsEnabled ? 'Aktif' : 'Dimatikan'}
                </button>
              </div>

              <div className="flex items-center justify-between border-b border-slate-200 pb-4 dark:border-zinc-800">
                <div>
                  <div className="text-sm font-medium text-slate-900 dark:text-white">Auto-Reconnect Bluetooth ESP32</div>
                  <div className="text-xs text-slate-500 dark:text-zinc-400">
                    Cuba sambung semula automatik jika sambungan terputus
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setAutoReconnectEnabled((v) => !v)}
                  className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                    autoReconnectEnabled
                      ? 'bg-emerald-600 text-white dark:bg-red-600'
                      : 'bg-slate-200 text-slate-700 dark:bg-zinc-800 dark:text-zinc-300'
                  }`}
                >
                  {autoReconnectEnabled ? 'Aktif' : 'Dimatikan'}
                </button>
              </div>

              <div className="flex items-center justify-between border-b border-slate-200 pb-4 dark:border-zinc-800">
                <div>
                  <div className="text-sm font-medium text-slate-900 dark:text-white">Pemahaman Percakapan (llama.cpp)</div>
                  <div className="text-xs text-slate-500 dark:text-zinc-400">
                    Model ringan SmolLM2-135M GGUF terbina dalam APK
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setUseLlamaNlu((v) => !v)}
                  className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                    useLlamaNlu
                      ? 'bg-emerald-600 text-white dark:bg-red-600'
                      : 'bg-slate-200 text-slate-700 dark:bg-zinc-800 dark:text-zinc-300'
                  }`}
                >
                  {useLlamaNlu ? 'Aktif' : 'Dimatikan'}
                </button>
              </div>

              <div>
                <div className="text-sm font-medium text-slate-900 dark:text-white">Bahasa Suara</div>
                <div className="mt-2 grid grid-cols-3 gap-2">
                  {([
                    ['auto', 'BM + EN'],
                    ['ms-MY', 'Bahasa Melayu'],
                    ['en-US', 'English'],
                  ] as const).map(([val, label]) => (
                    <button
                      key={val}
                      type="button"
                      onClick={() => setLangMode(val)}
                      className={`rounded-xl px-3 py-2 text-xs font-semibold transition-colors ${
                        langMode === val
                          ? 'bg-emerald-600 text-white dark:bg-red-600'
                          : 'border border-slate-200 bg-white text-slate-700 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-300'
                      }`}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="border-t border-slate-200 pt-4 dark:border-zinc-800">
                <div className="flex items-center justify-between gap-3">
                  <div>
                    <div className="text-sm font-medium text-slate-900 dark:text-white">Pakej Projek Android Studio</div>
                    <div className="text-xs text-slate-500 dark:text-zinc-400">
                      Sertakan skrin Tetapan &amp; wake word tersuai
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={handleDownloadZip}
                    className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700 whitespace-nowrap shrink-0"
                  >
                    <Download className="h-3.5 w-3.5" />
                    Muat Turun ZIP
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}

        {activeTab === 'protocol' && <ProtocolReference />}
      </main>
    </div>
  );
}
