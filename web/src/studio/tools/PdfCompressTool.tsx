import { useState } from 'react';
import { ArrowRight, DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { compressPdfInBrowser, type CompressPreset } from '../pdfCompress';
import { baseName, downloadBlob, formatBytes } from '../utils';

export function PdfCompressTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [preset, setPreset] = useState<CompressPreset>('balanced');
  const [grayscale, setGrayscale] = useState(false);
  const [targetKb, setTargetKb] = useState('200');
  const [busy, setBusy] = useState(false);
  const [progress, setProgress] = useState<{ cur: number; total: number } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<{ blob: Blob; pages: number; note: string } | null>(null);

  const handlePick = (files: File[]) => {
    const f = files[0];
    if (!f) return;
    setFile(f);
    setResult(null);
    setError(null);
  };

  const run = async () => {
    if (!file) return;
    setBusy(true);
    setError(null);
    setResult(null);
    setProgress(null);
    try {
      const buf = await file.arrayBuffer();
      const res = await compressPdfInBrowser(buf, {
        preset,
        grayscale,
        targetKb: preset === 'exact' ? Math.max(15, Number(targetKb) || 200) : undefined,
        onProgress: (cur, total) => setProgress({ cur, total }),
      });
      setResult({
        blob: new Blob([new Uint8Array(res.bytes)], { type: 'application/pdf' }),
        pages: res.pageCount,
        note: res.note,
      });
    } catch {
      setError(lang === 'en' ? 'Could not compress PDF (may be encrypted or invalid).' : 'PDF సైజ్ తగ్గించలేకపోయాము.');
    } finally {
      setBusy(false);
      setProgress(null);
    }
  };

  const savedPct =
    file && result ? Math.round(((file.size - result.blob.size) / Math.max(1, file.size)) * 100) : 0;

  return (
    <div className="space-y-5">
      {!file ? (
        <div className="space-y-3">
          <FileDrop
            accept="application/pdf"
            label={lang === 'en' ? 'Drop a PDF to reduce file size' : 'సైజ్ తగ్గించడానికి PDF ఎంచుకోండి'}
            hint={lang === 'en' ? 'Extreme, Balanced, Print HQ, or Exact Target KB · Zero uploads' : 'Extreme, Balanced, Print HQ లేదా Exact KB'}
            onFiles={handlePick}
          />
          <p className="text-xs text-zinc-500">
            {lang === 'en'
              ? 'Browser note: pages are re-rendered as JPEG to hit exact KB limits reliably. Use the OwnDocs Android APK to keep Ctrl+F text selectable.'
              : 'గమనిక: బ్రౌజర్‌లో Exact KB కోసం పేజీలు ఇమేజ్‌లుగా సేవ్ అవుతాయి. టెక్స్ట్ సెలెక్ట్ కావాలంటే Android యాప్ వాడండి.'}
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <div className="space-y-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
            <div className="flex items-start justify-between gap-3 border-b border-zinc-800/70 pb-4">
              <div className="min-w-0">
                <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
                <p className="mt-0.5 font-mono text-xs text-zinc-500 tabular-nums">{formatBytes(file.size)}</p>
              </div>
              <button
                type="button"
                onClick={() => { setFile(null); setResult(null); setError(null); }}
                className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-white"
                aria-label="Remove PDF"
              >
                <Trash size={14} />
              </button>
            </div>

            <div>
              <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Compression Mode' : 'కంప్రెషన్ మోడ్'}
              </label>
              <div className="mt-2 grid grid-cols-2 gap-2 sm:grid-cols-4">
                {(
                  [
                    ['extreme', 'Extreme'],
                    ['balanced', 'Balanced'],
                    ['hq', 'Print HQ'],
                    ['exact', 'Exact KB'],
                  ] as const
                ).map(([id, label]) => (
                  <button
                    key={id}
                    type="button"
                    onClick={() => setPreset(id)}
                    className={`rounded-lg border px-3 py-2 text-xs font-medium transition-colors ${
                      preset === id
                        ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                        : 'border-zinc-800 bg-zinc-900/60 text-zinc-400 hover:text-zinc-200'
                    }`}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>

            {preset === 'exact' && (
              <div className="space-y-2">
                <div className="flex flex-wrap gap-1.5">
                  {['100', '200', '300', '500', '1024'].map((kb) => (
                    <button
                      key={kb}
                      type="button"
                      onClick={() => setTargetKb(kb)}
                      className={`rounded-full border px-2.5 py-1 font-mono text-[11px] ${
                        targetKb === kb
                          ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                          : 'border-zinc-800 text-zinc-400'
                      }`}
                    >
                      {kb === '1024' ? '1 MB' : `${kb} KB`}
                    </button>
                  ))}
                </div>
                <div className="flex items-center gap-2">
                  <input
                    type="number"
                    min={15}
                    max={20480}
                    value={targetKb}
                    onChange={(e) => setTargetKb(e.target.value)}
                    className="h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                  />
                  <span className="font-mono text-xs text-zinc-500">KB</span>
                </div>
              </div>
            )}

            <div className="flex items-center justify-between border-t border-zinc-800/70 pt-4">
              <div>
                <label htmlFor="gray-toggle" className="text-sm font-medium text-zinc-100">
                  {lang === 'en' ? 'Grayscale Boost' : 'బ్లాక్ & వైట్ (చిన్న సైజ్)'}
                </label>
                <p className="text-xs text-zinc-500">
                  {lang === 'en' ? 'Often shrinks text PDFs 40–60% extra.' : 'టెక్స్ట్ PDF సైజ్ మరింత తగ్గుతుంది.'}
                </p>
              </div>
              <input
                id="gray-toggle"
                type="checkbox"
                checked={grayscale}
                onChange={(e) => setGrayscale(e.target.checked)}
                className="h-4 w-4 accent-emerald-500"
              />
            </div>

            {error && <p className="text-xs text-rose-400">{error}</p>}

            <button
              type="button"
              disabled={busy}
              onClick={run}
              className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400 disabled:opacity-50"
            >
              <span>
                {busy
                  ? progress
                    ? `Compressing page ${progress.cur} / ${progress.total}...`
                    : 'Compressing...'
                  : lang === 'en'
                    ? 'Compress PDF'
                    : 'PDF సైజ్ తగ్గించు'}
              </span>
            </button>
          </div>

          <div className="flex flex-col justify-between rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
            <div>
              <span className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Result' : 'ఫలితం'}
              </span>

              {busy && progress ? (
                <div className="mt-8 space-y-3">
                  <div className="flex justify-between font-mono text-xs text-zinc-400">
                    <span>Rendering locally</span>
                    <span>{progress.cur} / {progress.total}</span>
                  </div>
                  <div className="h-1.5 overflow-hidden rounded-full bg-zinc-800">
                    <div
                      className="h-full bg-emerald-500 transition-all duration-150"
                      style={{ width: `${Math.round((progress.cur / Math.max(1, progress.total)) * 100)}%` }}
                    />
                  </div>
                </div>
              ) : result ? (
                <div className="mt-5 space-y-4">
                  <div className="flex items-center gap-3 font-mono text-xl font-semibold tabular-nums">
                    <span className="text-zinc-400">{formatBytes(file.size)}</span>
                    <ArrowRight size={18} className="text-zinc-600" />
                    <span className="text-emerald-400">{formatBytes(result.blob.size)}</span>
                  </div>
                  <div className="inline-flex rounded-full border border-emerald-500/30 bg-emerald-500/10 px-3 py-1 font-mono text-xs text-emerald-300">
                    {savedPct > 0 ? `Saved ${savedPct}%` : `Size change ${Math.abs(savedPct)}%`} · {result.pages} page(s)
                  </div>
                  <p className="text-xs text-zinc-400">{result.note}</p>
                </div>
              ) : (
                <p className="mt-5 text-sm text-zinc-500">
                  {lang === 'en'
                    ? 'Select a compression mode and press Compress PDF. Nothing leaves your browser.'
                    : 'మోడ్ ఎంచుకుని బటన్ నొక్కండి. ఫైల్ మీ ఫోన్‌లోనే ఉంటుంది.'}
                </p>
              )}
            </div>

            {result && (
              <div className="mt-6 border-t border-zinc-800/70 pt-4">
                <button
                  type="button"
                  onClick={() => downloadBlob(result.blob, `${baseName(file.name)}_${preset}_owndocs.pdf`)}
                  className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-zinc-100 text-sm font-semibold text-zinc-950 hover:bg-white"
                >
                  <DownloadSimple size={16} weight="bold" />
                  <span>{lang === 'en' ? 'Download Compressed PDF' : 'PDF డౌన్‌లోడ్'}</span>
                </button>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
