import { useState } from 'react';
import JSZip from 'jszip';
import { Check, FileZip, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { compressImageToTarget, compressPdfInBrowser } from '../pdfCompress';
import { downloadBlob, formatBytes } from '../utils';

interface ExamPreset {
  id: string;
  name: string;
  photoW: number;
  photoH: number;
  photoMaxKb: number;
  sigW: number;
  sigH: number;
  sigMaxKb: number;
  pdfMaxKb: number;
  note: string;
}

const PRESETS: ExamPreset[] = [
  {
    id: 'ssc',
    name: 'SSC CGL / CHSL',
    photoW: 200,
    photoH: 230,
    photoMaxKb: 50,
    sigW: 140,
    sigH: 60,
    sigMaxKb: 20,
    pdfMaxKb: 200,
    note: 'Photo 20–50 KB · Sign 10–20 KB · Doc ≤ 200 KB',
  },
  {
    id: 'gate',
    name: 'GATE',
    photoW: 480,
    photoH: 640,
    photoMaxKb: 100,
    sigW: 560,
    sigH: 160,
    sigMaxKb: 60,
    pdfMaxKb: 500,
    note: 'Photo ≤ 100 KB · Sign ≤ 60 KB · Doc ≤ 500 KB',
  },
  {
    id: 'upsc',
    name: 'UPSC',
    photoW: 350,
    photoH: 350,
    photoMaxKb: 300,
    sigW: 350,
    sigH: 350,
    sigMaxKb: 300,
    pdfMaxKb: 300,
    note: 'Photo/Sign ≤ 300 KB · ID PDF ≤ 300 KB',
  },
  {
    id: 'passport',
    name: 'Passport Seva',
    photoW: 630,
    photoH: 810,
    photoMaxKb: 200,
    sigW: 420,
    sigH: 180,
    sigMaxKb: 100,
    pdfMaxKb: 500,
    note: 'Photo 630×810 ≤ 200 KB · Doc ≤ 500 KB',
  },
];

export function ExamPackTool({ lang }: { lang: Lang }) {
  const [presetId, setPresetId] = useState('ssc');
  const [photo, setPhoto] = useState<File | null>(null);
  const [sig, setSig] = useState<File | null>(null);
  const [docPdf, setDocPdf] = useState<File | null>(null);
  const [busy, setBusy] = useState(false);
  const [summary, setSummary] = useState<Array<{ name: string; before: number; after: number }>>([]);
  const [error, setError] = useState<string | null>(null);

  const preset = PRESETS.find((p) => p.id === presetId) ?? PRESETS[0];

  const buildZip = async () => {
    if (!photo && !sig && !docPdf) return;
    setBusy(true);
    setError(null);
    setSummary([]);
    try {
      const zip = new JSZip();
      const log: Array<{ name: string; before: number; after: number }> = [];

      if (photo) {
        const blob = await compressImageToTarget(photo, {
          widthPx: preset.photoW,
          heightPx: preset.photoH,
          maxKb: preset.photoMaxKb,
          format: 'image/jpeg',
        });
        zip.file('photo.jpg', blob);
        log.push({ name: `photo.jpg (${preset.photoW}×${preset.photoH})`, before: photo.size, after: blob.size });
      }

      if (sig) {
        const blob = await compressImageToTarget(sig, {
          widthPx: preset.sigW,
          heightPx: preset.sigH,
          maxKb: preset.sigMaxKb,
          format: 'image/jpeg',
        });
        zip.file('signature.jpg', blob);
        log.push({ name: `signature.jpg (${preset.sigW}×${preset.sigH})`, before: sig.size, after: blob.size });
      }

      if (docPdf) {
        const res = await compressPdfInBrowser(await docPdf.arrayBuffer(), {
          preset: 'exact',
          grayscale: false,
          targetKb: preset.pdfMaxKb,
        });
        const pdfBlob = new Blob([new Uint8Array(res.bytes)], { type: 'application/pdf' });
        zip.file('document.pdf', pdfBlob);
        log.push({ name: 'document.pdf', before: docPdf.size, after: pdfBlob.size });
      }

      const zipBlob = await zip.generateAsync({ type: 'blob' });
      downloadBlob(zipBlob, `OwnDocs_${preset.id}_pack.zip`);
      setSummary(log);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to build combo ZIP.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
        {PRESETS.map((p) => (
          <button
            key={p.id}
            type="button"
            onClick={() => { setPresetId(p.id); setSummary([]); }}
            className={`rounded-xl border px-3 py-3 text-left transition-colors ${
              presetId === p.id
                ? 'border-emerald-500/40 bg-emerald-500/10 text-zinc-50'
                : 'border-zinc-800/90 bg-[#111113] text-zinc-400 hover:text-zinc-200'
            }`}
          >
            <p className="text-xs font-semibold">{p.name}</p>
            <p className="mt-1 font-mono text-[10px] text-zinc-500">≤ {p.photoMaxKb} KB photo</p>
          </button>
        ))}
      </div>

      <p className="font-mono text-xs text-zinc-400">
        {preset.note}{' '}
        <span className="text-zinc-600">· Always verify latest official notification limits.</span>
      </p>

      <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
        {/* Photo */}
        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
          <div className="mb-2 flex items-center justify-between">
            <span className="text-xs font-medium text-zinc-200">1. Photo</span>
            <span className="font-mono text-[10px] text-zinc-500">{preset.photoW}×{preset.photoH} · ≤{preset.photoMaxKb}KB</span>
          </div>
          {photo ? (
            <div className="flex items-center justify-between rounded-xl border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-xs">
              <span className="truncate text-zinc-200">{photo.name}</span>
              <button type="button" onClick={() => setPhoto(null)} className="text-zinc-500 hover:text-white"><Trash size={14} /></button>
            </div>
          ) : (
            <FileDrop accept="image/*" compact label={lang === 'en' ? 'Add Photo' : 'ఫోటో'} onFiles={(f) => setPhoto(f[0] ?? null)} />
          )}
        </div>

        {/* Signature */}
        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
          <div className="mb-2 flex items-center justify-between">
            <span className="text-xs font-medium text-zinc-200">2. Signature</span>
            <span className="font-mono text-[10px] text-zinc-500">{preset.sigW}×{preset.sigH} · ≤{preset.sigMaxKb}KB</span>
          </div>
          {sig ? (
            <div className="flex items-center justify-between rounded-xl border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-xs">
              <span className="truncate text-zinc-200">{sig.name}</span>
              <button type="button" onClick={() => setSig(null)} className="text-zinc-500 hover:text-white"><Trash size={14} /></button>
            </div>
          ) : (
            <FileDrop accept="image/*" compact label={lang === 'en' ? 'Add Signature' : 'సంతకం'} onFiles={(f) => setSig(f[0] ?? null)} />
          )}
        </div>

        {/* Document PDF */}
        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
          <div className="mb-2 flex items-center justify-between">
            <span className="text-xs font-medium text-zinc-200">3. Document PDF</span>
            <span className="font-mono text-[10px] text-zinc-500">≤{preset.pdfMaxKb}KB</span>
          </div>
          {docPdf ? (
            <div className="flex items-center justify-between rounded-xl border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-xs">
              <span className="truncate text-zinc-200">{docPdf.name}</span>
              <button type="button" onClick={() => setDocPdf(null)} className="text-zinc-500 hover:text-white"><Trash size={14} /></button>
            </div>
          ) : (
            <FileDrop accept="application/pdf" compact label={lang === 'en' ? 'Add PDF' : 'PDF'} onFiles={(f) => setDocPdf(f[0] ?? null)} />
          )}
        </div>
      </div>

      {error && <p className="text-xs text-rose-400">{error}</p>}

      <button
        type="button"
        disabled={busy || (!photo && !sig && !docPdf)}
        onClick={buildZip}
        className="inline-flex h-11 items-center gap-2 rounded-full bg-emerald-500 px-6 text-sm font-semibold text-zinc-950 hover:bg-emerald-400 disabled:opacity-50"
      >
        <FileZip size={17} weight="bold" />
        <span>
          {busy
            ? 'Packing ZIP...'
            : lang === 'en'
              ? `Build ${preset.name} ZIP`
              : `${preset.name} ZIP తయారు చేయి`}
        </span>
      </button>

      {summary.length > 0 && (
        <div className="divide-y divide-zinc-800/80 rounded-2xl border border-zinc-800/90 bg-[#111113] px-5 py-2">
          {summary.map((s) => (
            <div key={s.name} className="flex items-center justify-between py-3 text-xs">
              <span className="inline-flex items-center gap-2 text-zinc-200">
                <Check size={14} weight="bold" className="text-emerald-400" />
                {s.name}
              </span>
              <span className="font-mono tabular-nums text-emerald-400">
                {formatBytes(s.before)} → {formatBytes(s.after)}
              </span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
