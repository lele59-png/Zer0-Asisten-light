import { useMemo, useState } from 'react';
import {
  Check,
  Download,
  Play,
  RotateCcw,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import { VoiceEngineKind } from '../voiceParser';

export type AccuracyStatus = 'unverified' | 'accurate' | 'inaccurate';

export interface VoiceHistoryEntry {
  id: string;
  timestamp: string;
  rawTranscript: string;
  normalizedText: string;
  wakeWordMatched: boolean;
  engine: VoiceEngineKind;
  intentType: 'DEVICE_CONTROL' | 'SYSTEM_COMMAND' | 'CHRISTMAS_MODE' | 'WAKE_WORD_ONLY' | 'UNRECOGNIZED';
  resolvedCommand: string;
  language: 'BM' | 'EN';
  latencyMs: number;
  accuracyStatus: AccuracyStatus;
}

interface VoiceHistoryViewProps {
  entries: VoiceHistoryEntry[];
  onSetAccuracy: (id: string, status: AccuracyStatus) => void;
  onReplayPhrase: (phrase: string) => void;
  onRunBenchmarkSuite: () => void;
  onClearHistory: () => void;
}

type OutcomeFilter = 'all' | 'matched' | 'ai' | 'unrecognized';
type LanguageFilter = 'all' | 'BM' | 'EN';
type AccuracyFilter = 'all' | AccuracyStatus;

export function VoiceHistoryView({
  entries,
  onSetAccuracy,
  onReplayPhrase,
  onRunBenchmarkSuite,
  onClearHistory,
}: VoiceHistoryViewProps) {
  const [searchQuery, setSearchQuery] = useState('');
  const [outcomeFilter, setOutcomeFilter] = useState<OutcomeFilter>('all');
  const [languageFilter, setLanguageFilter] = useState<LanguageFilter>('all');
  const [accuracyFilter, setAccuracyFilter] = useState<AccuracyFilter>('all');

  const filteredEntries = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return entries.filter((item) => {
      if (outcomeFilter === 'matched' && item.intentType === 'UNRECOGNIZED') return false;
      if (outcomeFilter === 'ai' && item.engine !== 'Conversational NLU') return false;
      if (outcomeFilter === 'unrecognized' && item.intentType !== 'UNRECOGNIZED') return false;
      if (languageFilter !== 'all' && item.language !== languageFilter) return false;
      if (accuracyFilter !== 'all' && item.accuracyStatus !== accuracyFilter) return false;
      if (q) {
        const hay = `${item.rawTranscript} ${item.normalizedText} ${item.resolvedCommand}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }, [entries, searchQuery, outcomeFilter, languageFilter, accuracyFilter]);

  const metrics = useMemo(() => {
    const total = filteredEntries.length;
    if (total === 0) {
      return {
        total: 0,
        matchedCount: 0,
        recognitionRate: 0,
        verifiedCount: 0,
        verifiedAccuracyRate: null as number | null,
        avgLatencyMs: 0,
        p95LatencyMs: 0,
        aiCount: 0,
        aiShare: 0,
        ruleCount: 0,
        ruleAvgMs: 0,
        aiAvgMs: 0,
        unrecCount: 0,
        unrecAvgMs: 0,
      };
    }

    const matchedCount = filteredEntries.filter((e) => e.intentType !== 'UNRECOGNIZED').length;
    const verified = filteredEntries.filter((e) => e.accuracyStatus !== 'unverified');
    const accurateCount = verified.filter((e) => e.accuracyStatus === 'accurate').length;
    const sortedLatencies = [...filteredEntries].map((e) => e.latencyMs).sort((a, b) => a - b);
    const totalLatency = sortedLatencies.reduce((acc, v) => acc + v, 0);
    const p95Idx = Math.min(sortedLatencies.length - 1, Math.floor(sortedLatencies.length * 0.95));

    const ruleItems = filteredEntries.filter((e) => e.engine === 'Rule Parser');
    const aiItems = filteredEntries.filter((e) => e.engine === 'Conversational NLU');
    const unrecItems = filteredEntries.filter((e) => e.engine === 'Unrecognized');

    const avgOf = (list: VoiceHistoryEntry[]) =>
      list.length === 0 ? 0 : list.reduce((s, i) => s + i.latencyMs, 0) / list.length;

    return {
      total,
      matchedCount,
      recognitionRate: Math.round((matchedCount / total) * 100),
      verifiedCount: verified.length,
      verifiedAccuracyRate: verified.length > 0 ? Math.round((accurateCount / verified.length) * 100) : null,
      avgLatencyMs: totalLatency / total,
      p95LatencyMs: sortedLatencies[p95Idx] ?? 0,
      aiCount: aiItems.length,
      aiShare: Math.round((aiItems.length / total) * 100),
      ruleCount: ruleItems.length,
      ruleAvgMs: avgOf(ruleItems),
      aiAvgMs: avgOf(aiItems),
      unrecCount: unrecItems.length,
      unrecAvgMs: avgOf(unrecItems),
    };
  }, [filteredEntries]);

  const handleExportCsv = () => {
    const headers = [
      'Timestamp',
      'Raw Transcript',
      'Normalized',
      'Wake Word Matched',
      'Engine',
      'Intent Type',
      'Resolved Command',
      'Language',
      'Latency (ms)',
      'Accuracy Review',
    ];
    const escapeCell = (val: string | number | boolean) =>
      `"${String(val).replace(/"/g, '""')}"`;

    const rows = filteredEntries.map((e) =>
      [
        e.timestamp,
        e.rawTranscript,
        e.normalizedText,
        e.wakeWordMatched ? 'Yes' : 'No',
        e.engine,
        e.intentType,
        e.resolvedCommand,
        e.language,
        e.latencyMs.toFixed(2),
        e.accuracyStatus,
      ]
        .map(escapeCell)
        .join(',')
    );

    const csv = [headers.join(','), ...rows].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `zer0-voice-history-${new Date().toISOString().slice(0, 10)}.csv`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  const maxEngineAvg = Math.max(metrics.ruleAvgMs, metrics.aiAvgMs, metrics.unrecAvgMs, 0.5);

  return (
    <div className="space-y-6">
      {/* Header & Actions */}
      <div className="flex flex-col gap-4 border-b border-slate-200 px-3 pb-5 dark:border-zinc-800 sm:flex-row sm:items-end sm:justify-between sm:px-0">
        <div>
          <h2 className="text-xl font-semibold tracking-tight text-slate-900 dark:text-white">
            Sejarah Arahan Suara &amp; Analisis Ketepatan
          </h2>
          <p className="mt-1 text-sm text-slate-600 dark:text-zinc-400">
            Tapis log arahan suara untuk menilai kadar pengecaman niat, semakan ketepatan manual, dan latensi pemprosesan (ms).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={onRunBenchmarkSuite}
            className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-3.5 py-2 text-xs font-semibold text-white transition-colors hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700 whitespace-nowrap shrink-0"
          >
            <Play className="h-3.5 w-3.5" />
            Jalankan Ujian Sampel
          </button>
          <button
            type="button"
            onClick={handleExportCsv}
            disabled={filteredEntries.length === 0}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 transition-colors hover:bg-slate-50 disabled:opacity-40 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800 whitespace-nowrap shrink-0"
          >
            <Download className="h-3.5 w-3.5" />
            Eksport CSV
          </button>
          <button
            type="button"
            onClick={onClearHistory}
            disabled={entries.length === 0}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 transition-colors hover:bg-slate-50 disabled:opacity-40 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-200 dark:hover:bg-zinc-800 whitespace-nowrap shrink-0"
          >
            <Trash2 className="h-3.5 w-3.5" />
            Kosongkan
          </button>
        </div>
      </div>

      {/* 4-Column KPI Metric Strip */}
      <div className="grid grid-cols-2 gap-px overflow-hidden border-y border-slate-200 bg-slate-200 dark:border-zinc-800 dark:bg-zinc-800 sm:rounded-2xl sm:border lg:grid-cols-4">
        <div className="bg-slate-50 p-4 dark:bg-[#141418]">
          <div className="text-xs font-medium text-slate-500 dark:text-zinc-400">
            Jumlah Arahan Ditapis
          </div>
          <div className="mt-1.5 font-mono text-2xl font-bold tabular-nums text-slate-900 dark:text-white">
            {metrics.total}
          </div>
          <div className="mt-1 text-xs text-slate-500 dark:text-zinc-400 tabular-nums">
            {metrics.matchedCount} berjaya · {metrics.unrecCount} gagal
          </div>
        </div>

        <div className="bg-slate-50 p-4 dark:bg-[#141418]">
          <div className="text-xs font-medium text-slate-500 dark:text-zinc-400">
            Kadar Pengecaman Niat
          </div>
          <div className="mt-1.5 font-mono text-2xl font-bold tabular-nums text-emerald-700 dark:text-red-400">
            {metrics.recognitionRate}%
          </div>
          <div className="mt-1 text-xs text-slate-500 dark:text-zinc-400 tabular-nums">
            {metrics.verifiedAccuracyRate !== null
              ? `Disemak: ${metrics.verifiedAccuracyRate}% tepat (${metrics.verifiedCount})`
              : 'Belum ada semakan manual'}
          </div>
        </div>

        <div className="bg-slate-50 p-4 dark:bg-[#141418]">
          <div className="text-xs font-medium text-slate-500 dark:text-zinc-400">
            Purata &amp; P95 Latensi
          </div>
          <div className="mt-1.5 font-mono text-2xl font-bold tabular-nums text-slate-900 dark:text-white">
            {metrics.avgLatencyMs.toFixed(2)} ms
          </div>
          <div className="mt-1 font-mono text-xs text-slate-500 dark:text-zinc-400 tabular-nums">
            P95: {metrics.p95LatencyMs.toFixed(2)} ms
          </div>
        </div>

        <div className="bg-slate-50 p-4 dark:bg-[#141418]">
          <div className="text-xs font-medium text-slate-500 dark:text-zinc-400">
            Pemahaman AI NLU
          </div>
          <div className="mt-1.5 font-mono text-2xl font-bold tabular-nums text-slate-900 dark:text-white">
            {metrics.aiShare}%
          </div>
          <div className="mt-1 text-xs text-slate-500 dark:text-zinc-400 tabular-nums">
            {metrics.aiCount} AI NLU · {metrics.ruleCount} Enjin Peraturan
          </div>
        </div>
      </div>

      {/* Latency Breakdown by Recognition Engine */}
      <div className="border-y border-slate-200 bg-slate-50 p-4 dark:border-zinc-800 dark:bg-[#141418] sm:rounded-2xl sm:border sm:p-5">
        <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-slate-200 dark:border-zinc-800">
          <h3 className="text-sm font-semibold text-slate-900 dark:text-white">
            Perbandingan Latensi Mengikut Enjin
          </h3>
          <span className="font-mono text-xs text-slate-500 dark:text-zinc-400 tabular-nums">
            Diukur dengan performance.now()
          </span>
        </div>

        <div className="mt-4 space-y-3">
          {[
            {
              label: 'Enjin Peraturan (Rule Parser)',
              count: metrics.ruleCount,
              avg: metrics.ruleAvgMs,
              barClass: 'bg-emerald-600 dark:bg-emerald-500',
            },
            {
              label: 'AI NLU Percakapan (SmolLM2 / Fallback)',
              count: metrics.aiCount,
              avg: metrics.aiAvgMs,
              barClass: 'bg-amber-500 dark:bg-amber-400',
            },
            {
              label: 'Tidak Dikenali (Unrecognized)',
              count: metrics.unrecCount,
              avg: metrics.unrecAvgMs,
              barClass: 'bg-slate-400 dark:bg-red-500',
            },
          ].map((row) => {
            const pct = row.count === 0 ? 0 : Math.max(4, Math.round((row.avg / maxEngineAvg) * 100));
            return (
              <div key={row.label} className="space-y-1">
                <div className="flex items-center justify-between gap-3 text-xs">
                  <span className="font-medium text-slate-700 dark:text-zinc-300 truncate">
                    {row.label}
                  </span>
                  <span className="font-mono tabular-nums text-slate-600 dark:text-zinc-400 shrink-0">
                    {row.count} arahan · {row.avg.toFixed(2)} ms
                  </span>
                </div>
                <div className="h-2 w-full overflow-hidden rounded-full bg-slate-200 dark:bg-zinc-800">
                  <div
                    className={`h-full rounded-full transition-all duration-200 ${row.barClass}`}
                    style={{ width: `${pct}%` }}
                  />
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Filter Bar */}
      <div className="space-y-3 border-y border-slate-200 bg-slate-50 p-4 dark:border-zinc-800 dark:bg-[#141418] sm:rounded-2xl sm:border">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Cari transkrip suara atau arahan ESP32 (cth: LED1, lampu, tidur)..."
            className="w-full rounded-xl border border-slate-200 bg-white py-2.5 pl-9 pr-3 text-xs text-slate-900 placeholder-slate-400 focus:border-emerald-600 focus:outline-none dark:border-zinc-700 dark:bg-zinc-900 dark:text-white dark:placeholder-zinc-500 dark:focus:border-red-600"
          />
        </div>

        <div className="flex flex-wrap items-center gap-3">
          {/* Outcome segmented filter */}
          <div className="flex items-center gap-1 rounded-xl border border-slate-200 bg-white p-1 dark:border-zinc-800 dark:bg-zinc-900">
            {([
              ['all', 'Semua'],
              ['matched', 'Berjaya'],
              ['ai', 'AI NLU'],
              ['unrecognized', 'Gagal'],
            ] as const).map(([val, label]) => (
              <button
                key={val}
                type="button"
                onClick={() => setOutcomeFilter(val)}
                className={`rounded-lg px-2.5 py-1.5 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                  outcomeFilter === val
                    ? 'bg-emerald-600 text-white dark:bg-red-600'
                    : 'text-slate-600 hover:text-slate-900 dark:text-zinc-400 dark:hover:text-white'
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          {/* Language filter */}
          <div className="flex items-center gap-1 rounded-xl border border-slate-200 bg-white p-1 dark:border-zinc-800 dark:bg-zinc-900">
            {([
              ['all', 'BM + EN'],
              ['BM', 'BM'],
              ['EN', 'EN'],
            ] as const).map(([val, label]) => (
              <button
                key={val}
                type="button"
                onClick={() => setLanguageFilter(val)}
                className={`rounded-lg px-2.5 py-1.5 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                  languageFilter === val
                    ? 'bg-emerald-600 text-white dark:bg-red-600'
                    : 'text-slate-600 hover:text-slate-900 dark:text-zinc-400 dark:hover:text-white'
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          {/* Accuracy review filter */}
          <div className="flex items-center gap-1 rounded-xl border border-slate-200 bg-white p-1 dark:border-zinc-800 dark:bg-zinc-900">
            {([
              ['all', 'Semua Semakan'],
              ['accurate', 'Tepat'],
              ['inaccurate', 'Salah'],
              ['unverified', 'Belum Semak'],
            ] as const).map(([val, label]) => (
              <button
                key={val}
                type="button"
                onClick={() => setAccuracyFilter(val)}
                className={`rounded-lg px-2.5 py-1.5 text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                  accuracyFilter === val
                    ? 'bg-emerald-600 text-white dark:bg-red-600'
                    : 'text-slate-600 hover:text-slate-900 dark:text-zinc-400 dark:hover:text-white'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* History Data View */}
      {filteredEntries.length === 0 ? (
        <div className="border-y border-slate-200 bg-slate-50 px-5 py-10 text-center dark:border-zinc-800 dark:bg-[#141418] sm:rounded-2xl sm:border">
          <p className="text-sm font-medium text-slate-900 dark:text-white">
            {entries.length === 0
              ? 'Belum ada rekod arahan suara.'
              : 'Tiada rekod sepadan dengan penapis semasa.'}
          </p>
          <p className="mt-1 text-xs text-slate-500 dark:text-zinc-400">
            {entries.length === 0
              ? 'Uji suara di tab Simulator atau jalankan ujian sampel untuk melihat analisis ketepatan & latensi.'
              : 'Cuba ubah kata kunci carian atau tetapkan penapis kepada Semua.'}
          </p>
          {entries.length === 0 && (
            <button
              type="button"
              onClick={onRunBenchmarkSuite}
              className="mt-4 inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emerald-700 dark:bg-red-600 dark:hover:bg-red-700 whitespace-nowrap"
            >
              <Play className="h-3.5 w-3.5" />
              Jalankan Ujian Sampel Sekarang
            </button>
          )}
        </div>
      ) : (
        <div className="overflow-hidden border-y border-slate-200 bg-white dark:border-zinc-800 dark:bg-[#141418] sm:rounded-2xl sm:border">
          {/* Desktop Table */}
          <div className="hidden overflow-x-auto md:block">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-200 bg-slate-50 text-slate-500 dark:border-zinc-800 dark:bg-zinc-900/60 dark:text-zinc-400">
                <tr>
                  <th className="px-4 py-3 font-medium">Masa</th>
                  <th className="px-4 py-3 font-medium">Transkrip Suara</th>
                  <th className="px-4 py-3 font-medium">Arahan ESP32</th>
                  <th className="px-4 py-3 font-medium">Enjin</th>
                  <th className="px-4 py-3 font-medium">Bahasa</th>
                  <th className="px-4 py-3 text-right font-medium">Latensi</th>
                  <th className="px-4 py-3 text-right font-medium">Semakan Ketepatan</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-zinc-800/80">
                {filteredEntries.map((item) => (
                  <tr key={item.id} className="hover:bg-slate-50/70 dark:hover:bg-zinc-900/50">
                    <td className="px-4 py-3 font-mono tabular-nums text-slate-500 dark:text-zinc-400 whitespace-nowrap">
                      {item.timestamp}
                    </td>
                    <td className="px-4 py-3 max-w-xs">
                      <div className="font-medium text-slate-900 dark:text-white break-words">
                        &quot;{item.rawTranscript}&quot;
                      </div>
                      <div className="mt-0.5 font-mono text-[11px] text-slate-500 dark:text-zinc-400 truncate">
                        {item.normalizedText} · Wake: {item.wakeWordMatched ? 'Ya' : 'Tidak'}
                      </div>
                    </td>
                    <td className="px-4 py-3 font-mono font-semibold whitespace-nowrap">
                      <span
                        className={
                          item.intentType === 'UNRECOGNIZED'
                            ? 'text-red-600 dark:text-red-400'
                            : 'text-emerald-700 dark:text-emerald-400'
                        }
                      >
                        {item.resolvedCommand}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-slate-700 dark:text-zinc-300 whitespace-nowrap">
                      {item.engine}
                    </td>
                    <td className="px-4 py-3 font-mono text-slate-600 dark:text-zinc-400 whitespace-nowrap">
                      {item.language}
                    </td>
                    <td className="px-4 py-3 text-right font-mono tabular-nums text-slate-800 dark:text-zinc-200 whitespace-nowrap">
                      {item.latencyMs.toFixed(2)} ms
                    </td>
                    <td className="px-4 py-3 text-right whitespace-nowrap">
                      <div className="inline-flex items-center gap-1">
                        <button
                          type="button"
                          onClick={() =>
                            onSetAccuracy(
                              item.id,
                              item.accuracyStatus === 'accurate' ? 'unverified' : 'accurate'
                            )
                          }
                          title="Tandakan tepat"
                          className={`inline-flex items-center gap-1 rounded-lg border px-2 py-1 text-[11px] font-medium transition-colors ${
                            item.accuracyStatus === 'accurate'
                              ? 'border-emerald-600 bg-emerald-600 text-white'
                              : 'border-slate-200 bg-white text-slate-600 hover:border-emerald-600 hover:text-emerald-700 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-300'
                          }`}
                        >
                          <Check className="h-3 w-3" />
                          Tepat
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            onSetAccuracy(
                              item.id,
                              item.accuracyStatus === 'inaccurate' ? 'unverified' : 'inaccurate'
                            )
                          }
                          title="Tandakan tidak tepat"
                          className={`inline-flex items-center gap-1 rounded-lg border px-2 py-1 text-[11px] font-medium transition-colors ${
                            item.accuracyStatus === 'inaccurate'
                              ? 'border-red-600 bg-red-600 text-white'
                              : 'border-slate-200 bg-white text-slate-600 hover:border-red-600 hover:text-red-600 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-300'
                          }`}
                        >
                          <X className="h-3 w-3" />
                          Salah
                        </button>
                        <button
                          type="button"
                          onClick={() => onReplayPhrase(item.rawTranscript)}
                          title="Uji semula frasa ini"
                          className="inline-flex items-center rounded-lg border border-slate-200 bg-white p-1.5 text-slate-600 hover:text-slate-900 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-300 dark:hover:text-white"
                        >
                          <RotateCcw className="h-3 w-3" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Mobile Edge-to-Edge List */}
          <div className="divide-y divide-slate-200 dark:divide-zinc-800 md:hidden">
            {filteredEntries.map((item) => (
              <div key={item.id} className="space-y-2 p-4">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <div className="text-sm font-medium text-slate-900 dark:text-white break-words">
                      &quot;{item.rawTranscript}&quot;
                    </div>
                    <div className="mt-1 flex flex-wrap items-center gap-1.5 font-mono text-[11px] text-slate-500 dark:text-zinc-400 tabular-nums">
                      <span>{item.timestamp}</span>
                      <span aria-hidden="true">·</span>
                      <span>{item.language}</span>
                      <span aria-hidden="true">·</span>
                      <span>{item.engine}</span>
                      <span aria-hidden="true">·</span>
                      <span>{item.latencyMs.toFixed(2)} ms</span>
                    </div>
                  </div>
                  <span
                    className={`font-mono text-xs font-bold shrink-0 ${
                      item.intentType === 'UNRECOGNIZED'
                        ? 'text-red-600 dark:text-red-400'
                        : 'text-emerald-700 dark:text-emerald-400'
                    }`}
                  >
                    {item.resolvedCommand}
                  </span>
                </div>

                <div className="flex items-center justify-between gap-2 pt-1">
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() =>
                        onSetAccuracy(
                          item.id,
                          item.accuracyStatus === 'accurate' ? 'unverified' : 'accurate'
                        )
                      }
                      className={`inline-flex items-center gap-1 rounded-lg border px-2.5 py-1.5 text-xs font-medium ${
                        item.accuracyStatus === 'accurate'
                          ? 'border-emerald-600 bg-emerald-600 text-white'
                          : 'border-slate-200 bg-white text-slate-700 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-300'
                      }`}
                    >
                      <Check className="h-3.5 w-3.5" />
                      Tepat
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        onSetAccuracy(
                          item.id,
                          item.accuracyStatus === 'inaccurate' ? 'unverified' : 'inaccurate'
                        )
                      }
                      className={`inline-flex items-center gap-1 rounded-lg border px-2.5 py-1.5 text-xs font-medium ${
                        item.accuracyStatus === 'inaccurate'
                          ? 'border-red-600 bg-red-600 text-white'
                          : 'border-slate-200 bg-white text-slate-700 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-300'
                      }`}
                    >
                      <X className="h-3.5 w-3.5" />
                      Salah
                    </button>
                  </div>
                  <button
                    type="button"
                    onClick={() => onReplayPhrase(item.rawTranscript)}
                    className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-700 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-300"
                  >
                    <RotateCcw className="h-3.5 w-3.5" />
                    Uji Semula
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
