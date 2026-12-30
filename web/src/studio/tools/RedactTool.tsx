import { useEffect, useRef, useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { ArrowCounterClockwise, DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { pdfjsLib } from '../pdfWorker';
import { baseName, canvasToBlob, downloadBlob, loadImageElement } from '../utils';

interface MaskBox {
  x: number;
  y: number;
  w: number;
  h: number;
}

type MaskStyle = 'black' | 'blur';

export function RedactTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [isPdf, setIsPdf] = useState(false);
  const [pageNum, setPageNum] = useState(1);
  const [pageCount, setPageCount] = useState(1);
  const [pdfDoc, setPdfDoc] = useState<pdfjsLib.PDFDocumentProxy | null>(null);
  const [baseCanvas, setBaseCanvas] = useState<HTMLCanvasElement | null>(null);

  const [boxes, setBoxes] = useState<MaskBox[]>([]);
  const [draft, setDraft] = useState<MaskBox | null>(null);
  const [style, setStyle] = useState<MaskStyle>('black');
  const startPt = useRef<{ x: number; y: number } | null>(null);
  const viewCanvasRef = useRef<HTMLCanvasElement>(null);

  const loadPdfPage = async (doc: pdfjsLib.PDFDocumentProxy, num: number) => {
    const page = await doc.getPage(num);
    const vp = page.getViewport({ scale: 2.0 });
    const c = document.createElement('canvas');
    c.width = Math.max(1, Math.floor(vp.width));
    c.height = Math.max(1, Math.floor(vp.height));
    const ctx = c.getContext('2d')!;
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, c.width, c.height);
    await page.render({ canvas: c, canvasContext: ctx, viewport: vp }).promise;
    setBaseCanvas(c);
    setBoxes([]);
  };

  const handlePick = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    setFile(f);
    setBoxes([]);
    if (f.type === 'application/pdf' || f.name.toLowerCase().endsWith('.pdf')) {
      setIsPdf(true);
      const buf = await f.arrayBuffer();
      const doc = await pdfjsLib.getDocument({ data: buf }).promise;
      setPdfDoc(doc);
      setPageCount(doc.numPages);
      setPageNum(1);
      await loadPdfPage(doc, 1);
    } else {
      setIsPdf(false);
      setPdfDoc(null);
      setPageCount(1);
      const img = await loadImageElement(f);
      const c = document.createElement('canvas');
      c.width = img.naturalWidth;
      c.height = img.naturalHeight;
      c.getContext('2d')!.drawImage(img, 0, 0);
      setBaseCanvas(c);
    }
  };

  const drawMasked = (target: HTMLCanvasElement, source: HTMLCanvasElement, list: MaskBox[], activeDraft?: MaskBox | null) => {
    target.width = source.width;
    target.height = source.height;
    const ctx = target.getContext('2d')!;
    ctx.drawImage(source, 0, 0);

    const all = activeDraft ? [...list, activeDraft] : list;
    for (const b of all) {
      const rx = Math.round(b.x);
      const ry = Math.round(b.y);
      const rw = Math.max(1, Math.round(b.w));
      const rh = Math.max(1, Math.round(b.h));
      if (style === 'black') {
        ctx.fillStyle = '#09090b';
        ctx.fillRect(rx, ry, rw, rh);
      } else {
        // Pixelate irreversibly (burned into pixels)
        const block = Math.max(10, Math.round(Math.min(source.width, source.height) * 0.02));
        const tinyW = Math.max(1, Math.ceil(rw / block));
        const tinyH = Math.max(1, Math.ceil(rh / block));
        const tmp = document.createElement('canvas');
        tmp.width = tinyW;
        tmp.height = tinyH;
        const tctx = tmp.getContext('2d')!;
        tctx.imageSmoothingEnabled = false;
        tctx.drawImage(source, rx, ry, rw, rh, 0, 0, tinyW, tinyH);
        ctx.save();
        ctx.imageSmoothingEnabled = false;
        ctx.drawImage(tmp, 0, 0, tinyW, tinyH, rx, ry, rw, rh);
        ctx.restore();
      }
    }
  };

  useEffect(() => {
    if (baseCanvas && viewCanvasRef.current) {
      drawMasked(viewCanvasRef.current, baseCanvas, boxes, draft);
    }
  });

  const toCanvasPt = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const rect = e.currentTarget.getBoundingClientRect();
    return {
      x: ((e.clientX - rect.left) / rect.width) * e.currentTarget.width,
      y: ((e.clientY - rect.top) / rect.height) * e.currentTarget.height,
    };
  };

  const onDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!baseCanvas) return;
    e.currentTarget.setPointerCapture(e.pointerId);
    const p = toCanvasPt(e);
    startPt.current = p;
    setDraft({ x: p.x, y: p.y, w: 0, h: 0 });
  };

  const onMove = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!startPt.current) return;
    const p = toCanvasPt(e);
    setDraft({
      x: Math.min(startPt.current.x, p.x),
      y: Math.min(startPt.current.y, p.y),
      w: Math.abs(p.x - startPt.current.x),
      h: Math.abs(p.y - startPt.current.y),
    });
  };

  const onUp = () => {
    if (draft && draft.w > 8 && draft.h > 8) {
      setBoxes((prev) => [...prev, draft]);
    }
    startPt.current = null;
    setDraft(null);
  };

  const exportImage = async () => {
    if (!baseCanvas || !file) return;
    const out = document.createElement('canvas');
    drawMasked(out, baseCanvas, boxes);
    const blob = await canvasToBlob(out, 'image/png');
    downloadBlob(blob, `${baseName(file.name)}_redacted.png`);
  };

  const exportPdf = async () => {
    if (!baseCanvas || !file) return;
    const out = document.createElement('canvas');
    drawMasked(out, baseCanvas, boxes);
    const jpg = await canvasToBlob(out, 'image/jpeg', 0.92);
    const pdf = await PDFDocument.create();
    const img = await pdf.embedJpg(new Uint8Array(await jpg.arrayBuffer()));
    const page = pdf.addPage([img.width * 0.5, img.height * 0.5]);
    page.drawImage(img, { x: 0, y: 0, width: page.getWidth(), height: page.getHeight() });
    const bytes = await pdf.save();
    downloadBlob(new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }), `${baseName(file.name)}_redacted.pdf`);
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <FileDrop
          accept="image/*,application/pdf"
          label={lang === 'en' ? 'Drop an ID photo or PDF to hide private info' : 'ప్రైవేట్ వివరాలు దాచడానికి ID ఫోటో లేదా PDF ఎంచుకోండి'}
          hint={lang === 'en' ? 'Drag boxes over Aadhaar digits, phone numbers, or addresses — permanently burned into pixels' : 'బాక్స్‌లు గీయండి — సేవ్ చేసిన తర్వాత ఎవరూ తీసివేయలేరు'}
          onFiles={handlePick}
        />
      ) : (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
            <div className="flex flex-wrap items-center gap-2 text-xs">
              {(['black', 'blur'] as const).map((s) => (
                <button
                  key={s}
                  type="button"
                  onClick={() => setStyle(s)}
                  className={`rounded-full border px-3 py-1 font-medium capitalize ${
                    style === s ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300' : 'border-zinc-800 text-zinc-400'
                  }`}
                >
                  {s === 'black' ? (lang === 'en' ? 'Solid Blackout' : 'బ్లాక్‌అవుట్') : (lang === 'en' ? 'Pixelate' : 'పిక్సెలేట్')}
                </button>
              ))}
              {isPdf && pageCount > 1 && (
                <select
                  value={pageNum}
                  onChange={async (e) => {
                    const n = Number(e.target.value);
                    setPageNum(n);
                    if (pdfDoc) await loadPdfPage(pdfDoc, n);
                  }}
                  className="h-8 rounded-lg border border-zinc-800 bg-zinc-950 px-2 font-mono text-zinc-100 outline-none"
                >
                  {Array.from({ length: pageCount }, (_, i) => i + 1).map((n) => (
                    <option key={n} value={n}>Page {n} / {pageCount}</option>
                  ))}
                </select>
              )}
              <span className="font-mono text-zinc-500">{boxes.length} mask(s)</span>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                disabled={boxes.length === 0}
                onClick={() => setBoxes((prev) => prev.slice(0, -1))}
                className="inline-flex h-8 items-center gap-1 rounded-full border border-zinc-700 px-3 text-xs text-zinc-300 disabled:opacity-40"
              >
                <ArrowCounterClockwise size={13} />
                Undo
              </button>
              <button
                type="button"
                onClick={() => { setFile(null); setBaseCanvas(null); setBoxes([]); }}
                className="inline-flex h-8 w-8 items-center justify-center rounded-full border border-zinc-700 text-zinc-400 hover:text-white"
                aria-label="Remove file"
              >
                <Trash size={13} />
              </button>
            </div>
          </div>

          <div className="flex min-h-[320px] items-center justify-center overflow-auto rounded-2xl border border-zinc-800/90 bg-[#0A0A0C] p-4">
            <canvas
              ref={viewCanvasRef}
              onPointerDown={onDown}
              onPointerMove={onMove}
              onPointerUp={onUp}
              onPointerLeave={onUp}
              className="max-h-[520px] max-w-full cursor-crosshair touch-none rounded-lg border border-zinc-800"
            />
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
            <p className="text-xs text-zinc-400">
              {lang === 'en' ? 'Drag directly on the image above to hide sensitive areas. Exports are permanently flattened.' : 'దాచాల్సిన భాగంపై వేలితో లేదా మౌస్‌తో గీయండి.'}
            </p>
            <div className="flex gap-2">
              <button type="button" onClick={exportImage} className="inline-flex h-10 items-center gap-2 rounded-full border border-zinc-700 bg-zinc-900 px-4 text-xs font-medium text-zinc-100 hover:bg-zinc-800">
                <DownloadSimple size={15} />
                PNG
              </button>
              <button type="button" onClick={exportPdf} className="inline-flex h-10 items-center gap-2 rounded-full bg-emerald-500 px-5 text-xs font-semibold text-zinc-950 hover:bg-emerald-400">
                <DownloadSimple size={15} weight="bold" />
                Flattened PDF
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
