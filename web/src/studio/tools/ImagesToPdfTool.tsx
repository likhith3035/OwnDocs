import { useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { ArrowDown, ArrowUp, DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { canvasToBlob, downloadBlob, formatBytes, loadImageElement } from '../utils';

interface PickedImg {
  id: string;
  file: File;
  url: string;
}

type PaperSize = 'a4' | 'letter';
type PerPage = 1 | 2 | 4 | 6;

const PAPER_PT: Record<PaperSize, { w: number; h: number }> = {
  a4: { w: 595.28, h: 841.89 },
  letter: { w: 612, h: 792 },
};

export function ImagesToPdfTool({ lang }: { lang: Lang }) {
  const [items, setItems] = useState<PickedImg[]>([]);
  const [paper, setPaper] = useState<PaperSize>('a4');
  const [perPage, setPerPage] = useState<PerPage>(1);
  const [marginPt, setMarginPt] = useState(18);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const addFiles = (files: File[]) => {
    const valid = files.filter((f) => f.type.startsWith('image/'));
    setItems((prev) => [
      ...prev,
      ...valid.map((file) => ({
        id: `${file.name}-${Date.now()}-${Math.random()}`,
        file,
        url: URL.createObjectURL(file),
      })),
    ]);
  };

  const move = (idx: number, delta: number) => {
    const next = [...items];
    const target = idx + delta;
    if (target < 0 || target >= next.length) return;
    [next[idx], next[target]] = [next[target], next[idx]];
    setItems(next);
  };

  const remove = (id: string) => {
    const target = items.find((i) => i.id === id);
    if (target) URL.revokeObjectURL(target.url);
    setItems((prev) => prev.filter((i) => i.id !== id));
  };

  const buildPdf = async () => {
    if (items.length === 0) return;
    setBusy(true);
    setError(null);
    try {
      const pdf = await PDFDocument.create();
      const base = PAPER_PT[paper];
      const cols = perPage === 1 ? 1 : perPage === 2 ? 1 : 2;
      const rows = Math.ceil(perPage / cols);
      const gap = perPage === 1 ? 0 : 12;

      for (let start = 0; start < items.length; start += perPage) {
        const chunk = items.slice(start, start + perPage);
        const page = pdf.addPage([base.w, base.h]);
        const cellW = (base.w - marginPt * 2 - gap * (cols - 1)) / cols;
        const cellH = (base.h - marginPt * 2 - gap * (rows - 1)) / rows;

        for (let idx = 0; idx < chunk.length; idx++) {
          const item = chunk[idx];
          const imgEl = await loadImageElement(item.file);
          const canvas = document.createElement('canvas');
          const maxSide = 2200;
          const scale = Math.min(1, maxSide / Math.max(imgEl.naturalWidth, imgEl.naturalHeight));
          canvas.width = Math.max(1, Math.round(imgEl.naturalWidth * scale));
          canvas.height = Math.max(1, Math.round(imgEl.naturalHeight * scale));
          const ctx = canvas.getContext('2d')!;
          ctx.fillStyle = '#ffffff';
          ctx.fillRect(0, 0, canvas.width, canvas.height);
          ctx.drawImage(imgEl, 0, 0, canvas.width, canvas.height);
          const jpgBlob = await canvasToBlob(canvas, 'image/jpeg', 0.9);
          const embedded = await pdf.embedJpg(new Uint8Array(await jpgBlob.arrayBuffer()));

          const r = Math.floor(idx / cols);
          const c = idx % cols;
          const boxX = marginPt + c * (cellW + gap);
          const boxY = base.h - marginPt - (r + 1) * cellH - r * gap;
          const fit = Math.min(cellW / embedded.width, cellH / embedded.height);
          const dw = embedded.width * fit;
          const dh = embedded.height * fit;
          page.drawImage(embedded, {
            x: boxX + (cellW - dw) / 2,
            y: boxY + (cellH - dh) / 2,
            width: dw,
            height: dh,
          });
        }
      }

      const bytes = await pdf.save();
      downloadBlob(
        new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }),
        `OwnDocs_images_${items.length}p.pdf`,
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : 'PDF creation failed.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      <FileDrop
        accept="image/*"
        multiple
        compact={items.length > 0}
        label={lang === 'en' ? 'Add images to combine into a PDF' : 'PDF గా మార్చడానికి ఫోటోలు ఎంచుకోండి'}
        hint={lang === 'en' ? 'JPG, PNG, or WebP · Reorder pages or print 2/4/6 per sheet (N-Up)' : 'పేజీల క్రమం మార్చండి లేదా ఒకే పేజీలో 2/4/6 ప్రింట్ చేయండి'}
        onFiles={addFiles}
      />

      {items.length > 0 && (
        <>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {items.map((it, idx) => (
              <div key={it.id} className="rounded-xl border border-zinc-800/90 bg-[#111113] p-2.5">
                <img src={it.url} alt={it.file.name} className="aspect-[3/4] w-full rounded-lg bg-zinc-950 object-contain" />
                <div className="mt-2.5 flex items-center justify-between gap-2">
                  <div className="min-w-0">
                    <p className="truncate font-mono text-[11px] text-zinc-200">{idx + 1}. {it.file.name}</p>
                    <p className="font-mono text-[10px] text-zinc-500">{formatBytes(it.file.size)}</p>
                  </div>
                  <div className="flex shrink-0 gap-1">
                    <button type="button" onClick={() => move(idx, -1)} disabled={idx === 0} className="inline-flex h-7 w-7 items-center justify-center rounded border border-zinc-800 text-zinc-400 hover:text-white disabled:opacity-30" aria-label="Move earlier"><ArrowUp size={12} /></button>
                    <button type="button" onClick={() => move(idx, 1)} disabled={idx === items.length - 1} className="inline-flex h-7 w-7 items-center justify-center rounded border border-zinc-800 text-zinc-400 hover:text-white disabled:opacity-30" aria-label="Move later"><ArrowDown size={12} /></button>
                    <button type="button" onClick={() => remove(it.id)} className="inline-flex h-7 w-7 items-center justify-center rounded border border-zinc-800 text-zinc-400 hover:text-rose-300" aria-label="Remove"><Trash size={12} /></button>
                  </div>
                </div>
              </div>
            ))}
          </div>

          <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
            <div className="flex flex-wrap items-center gap-4 text-xs">
              <div className="flex items-center gap-2">
                <span className="text-zinc-500">{lang === 'en' ? 'Paper' : 'పేపర్'}</span>
                <select value={paper} onChange={(e) => setPaper(e.target.value as PaperSize)} className="h-8 rounded-lg border border-zinc-800 bg-zinc-950 px-2 text-zinc-100 outline-none">
                  <option value="a4">A4</option>
                  <option value="letter">Letter</option>
                </select>
              </div>
              <div className="flex items-center gap-1.5">
                <span className="text-zinc-500">{lang === 'en' ? 'Per sheet (N-Up)' : 'పేజీకి ఫోటోలు'}</span>
                {([1, 2, 4, 6] as const).map((n) => (
                  <button
                    key={n}
                    type="button"
                    onClick={() => setPerPage(n)}
                    className={`rounded-md border px-2.5 py-1 font-mono ${
                      perPage === n ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300' : 'border-zinc-800 text-zinc-400'
                    }`}
                  >
                    {n}
                  </button>
                ))}
              </div>
              <div className="flex items-center gap-2">
                <span className="text-zinc-500">{lang === 'en' ? 'Margin' : 'మార్జిన్'}</span>
                <select value={marginPt} onChange={(e) => setMarginPt(Number(e.target.value))} className="h-8 rounded-lg border border-zinc-800 bg-zinc-950 px-2 font-mono text-zinc-100 outline-none">
                  <option value={0}>0 pt</option>
                  <option value={18}>Small</option>
                  <option value={36}>Print</option>
                </select>
              </div>
            </div>

            <button
              type="button"
              disabled={busy}
              onClick={buildPdf}
              className="inline-flex h-10 items-center gap-2 rounded-full bg-emerald-500 px-5 text-xs font-semibold text-zinc-950 hover:bg-emerald-400 disabled:opacity-50"
            >
              <DownloadSimple size={15} weight="bold" />
              <span>{busy ? 'Building...' : `Download PDF (${items.length})`}</span>
            </button>
          </div>
          {error && <p className="text-xs text-rose-400">{error}</p>}
        </>
      )}
    </div>
  );
}
