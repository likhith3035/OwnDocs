import { useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { Check, DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { pdfjsLib } from '../pdfWorker';
import { baseName, canvasToBlob, downloadBlob, formatBytes } from '../utils';

export function RepairPdfTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [busy, setBusy] = useState(false);
  const [method, setMethod] = useState('');
  const [resultBlob, setResultBlob] = useState<Blob | null>(null);
  const [error, setError] = useState<string | null>(null);

  const runRepair = async (f: File) => {
    setFile(f);
    setBusy(true);
    setError(null);
    setResultBlob(null);
    setMethod('');

    try {
      const buf = await f.arrayBuffer();
      // Pass 1: Lossless structural rebuild via pdf-lib
      try {
        const src = await PDFDocument.load(buf.slice(0), { ignoreEncryption: true });
        const clean = await PDFDocument.create();
        const copied = await clean.copyPages(src, src.getPageIndices());
        copied.forEach((p) => clean.addPage(p));
        const bytes = await clean.save();
        setResultBlob(new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }));
        setMethod(`Pass 1 · Structural rebuild succeeded (${copied.length} page(s), text preserved).`);
        return;
      } catch {
        /* fallback to Pass 2 */
      }

      // Pass 2: Tolerant pdfjs-dist pixel recovery
      const pdfDoc = await pdfjsLib.getDocument({ data: buf.slice(0) }).promise;
      const clean = await PDFDocument.create();
      for (let i = 1; i <= pdfDoc.numPages; i++) {
        const page = await pdfDoc.getPage(i);
        const baseVp = page.getViewport({ scale: 1 });
        const vp = page.getViewport({ scale: 1.75 });
        const canvas = document.createElement('canvas');
        canvas.width = Math.max(1, Math.floor(vp.width));
        canvas.height = Math.max(1, Math.floor(vp.height));
        const ctx = canvas.getContext('2d')!;
        ctx.fillStyle = '#ffffff';
        ctx.fillRect(0, 0, canvas.width, canvas.height);
        await page.render({ canvas, canvasContext: ctx, viewport: vp }).promise;
        const jpg = await canvasToBlob(canvas, 'image/jpeg', 0.9);
        const img = await clean.embedJpg(new Uint8Array(await jpg.arrayBuffer()));
        const np = clean.addPage([baseVp.width, baseVp.height]);
        np.drawImage(img, { x: 0, y: 0, width: baseVp.width, height: baseVp.height });
      }
      const bytes = await clean.save();
      setResultBlob(new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }));
      setMethod(`Pass 2 · Deep recovery rebuilt ${pdfDoc.numPages} readable page(s).`);
    } catch {
      setError(
        lang === 'en'
          ? 'This file is too severely corrupted (or strongly password-locked) to recover in the browser.'
          : 'ఈ PDF బాగా దెబ్బతింది లేదా పాస్‌వర్డ్ లాక్ ఉంది.',
      );
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <FileDrop
          accept="application/pdf"
          label={lang === 'en' ? 'Drop a broken or glitchy PDF to rebuild' : 'సరిగ్గా తెరవని PDF ను రిపేర్ చేయడానికి వేయండి'}
          hint={lang === 'en' ? 'Tries lossless xref rebuild first, then tolerant page recovery' : 'ముందుగా సాధారణ రిపేర్, ఆ తర్వాత పేజీ రికవరీ చేస్తుంది'}
          onFiles={(fs) => { if (fs[0]) runRepair(fs[0]); }}
        />
      ) : (
        <div className="mx-auto max-w-xl rounded-2xl border border-zinc-800/90 bg-[#111113] p-6">
          <div className="flex items-center justify-between border-b border-zinc-800/70 pb-4">
            <div className="min-w-0">
              <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
              <p className="font-mono text-xs text-zinc-500">{formatBytes(file.size)}</p>
            </div>
            <button type="button" onClick={() => { setFile(null); setResultBlob(null); setError(null); }} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-white"><Trash size={14} /></button>
          </div>

          <div className="py-5">
            {busy && <p className="text-sm text-zinc-400">Analyzing and rebuilding PDF locally...</p>}
            {error && <p className="text-sm text-rose-400">{error}</p>}
            {resultBlob && (
              <div className="space-y-3">
                <p className="inline-flex items-center gap-2 text-sm text-emerald-400">
                  <Check size={16} weight="bold" />
                  <span>{method}</span>
                </p>
                <p className="font-mono text-xs text-zinc-500">Output size: {formatBytes(resultBlob.size)}</p>
              </div>
            )}
          </div>

          {resultBlob && (
            <button
              type="button"
              onClick={() => downloadBlob(resultBlob, `${baseName(file.name)}_repaired.pdf`)}
              className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400"
            >
              <DownloadSimple size={16} weight="bold" />
              <span>{lang === 'en' ? 'Download Repaired PDF' : 'రిపేర్ PDF డౌన్‌లోడ్'}</span>
            </button>
          )}
        </div>
      )}
    </div>
  );
}
