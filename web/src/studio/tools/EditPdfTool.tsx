import { useEffect, useRef, useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { ArrowCounterClockwise, DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { pdfjsLib } from '../pdfWorker';
import { baseName, canvasToBlob, downloadBlob } from '../utils';

type DrawMode = 'pen' | 'highlight' | 'rect' | 'text';

type StrokeAction =
  | { kind: 'path'; mode: 'pen' | 'highlight'; color: string; width: number; points: Array<{ x: number; y: number }> }
  | { kind: 'rect'; color: string; width: number; x: number; y: number; w: number; h: number }
  | { kind: 'text'; color: string; size: number; text: string; x: number; y: number };

export function EditPdfTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [pdfBytes, setPdfBytes] = useState<ArrayBuffer | null>(null);
  const [pdfDoc, setPdfDoc] = useState<pdfjsLib.PDFDocumentProxy | null>(null);
  const [pageCount, setPageCount] = useState(0);
  const [pageNum, setPageNum] = useState(1);
  const [baseCanvas, setBaseCanvas] = useState<HTMLCanvasElement | null>(null);

  const [mode, setMode] = useState<DrawMode>('pen');
  const [color, setColor] = useState('#ef4444');
  const [strokeW, setStrokeW] = useState(5);
  const [textInput, setTextInput] = useState('Approved');
  const [textSize, setTextSize] = useState(28);
  const [actionsByPage, setActionsByPage] = useState<Record<number, StrokeAction[]>>({});
  const [busy, setBusy] = useState(false);

  const viewRef = useRef<HTMLCanvasElement>(null);
  const activeStroke = useRef<StrokeAction | null>(null);
  const rectStart = useRef<{ x: number; y: number } | null>(null);

  const renderPageBase = async (doc: pdfjsLib.PDFDocumentProxy, num: number) => {
    const page = await doc.getPage(num);
    const vp = page.getViewport({ scale: 1.8 });
    const c = document.createElement('canvas');
    c.width = Math.max(1, Math.floor(vp.width));
    c.height = Math.max(1, Math.floor(vp.height));
    const ctx = c.getContext('2d')!;
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, c.width, c.height);
    await page.render({ canvas: c, canvasContext: ctx, viewport: vp }).promise;
    setBaseCanvas(c);
  };

  const handlePick = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    const buf = await f.arrayBuffer();
    const doc = await pdfjsLib.getDocument({ data: buf.slice(0) }).promise;
    setFile(f);
    setPdfBytes(buf);
    setPdfDoc(doc);
    setPageCount(doc.numPages);
    setPageNum(1);
    setActionsByPage({});
    await renderPageBase(doc, 1);
  };

  useEffect(() => {
    if (pdfDoc) renderPageBase(pdfDoc, pageNum).catch(() => {});
  }, [pdfDoc, pageNum]);

  const drawActions = (target: HTMLCanvasElement, source: HTMLCanvasElement, list: StrokeAction[], draft?: StrokeAction | null) => {
    target.width = source.width;
    target.height = source.height;
    const ctx = target.getContext('2d')!;
    ctx.drawImage(source, 0, 0);

    const all = draft ? [...list, draft] : list;
    for (const a of all) {
      ctx.save();
      if (a.kind === 'path') {
        if (a.points.length < 2) { ctx.restore(); continue; }
        ctx.strokeStyle = a.color;
        ctx.lineWidth = a.mode === 'highlight' ? a.width * 4.5 : a.width;
        ctx.globalAlpha = a.mode === 'highlight' ? 0.34 : 1;
        ctx.lineCap = 'round';
        ctx.lineJoin = 'round';
        ctx.beginPath();
        ctx.moveTo(a.points[0].x, a.points[0].y);
        for (let i = 1; i < a.points.length; i++) ctx.lineTo(a.points[i].x, a.points[i].y);
        ctx.stroke();
      } else if (a.kind === 'rect') {
        ctx.strokeStyle = a.color;
        ctx.lineWidth = a.width;
        ctx.strokeRect(a.x, a.y, a.w, a.h);
      } else if (a.kind === 'text') {
        ctx.fillStyle = a.color;
        ctx.font = `600 ${a.size}px "Geist", "Noto Sans Telugu", sans-serif`;
        ctx.textBaseline = 'top';
        ctx.fillText(a.text, a.x, a.y);
      }
      ctx.restore();
    }
  };

  const currentList = actionsByPage[pageNum] ?? [];

  useEffect(() => {
    if (baseCanvas && viewRef.current) {
      drawActions(viewRef.current, baseCanvas, currentList, activeStroke.current);
    }
  });

  const pt = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const r = e.currentTarget.getBoundingClientRect();
    return {
      x: ((e.clientX - r.left) / r.width) * e.currentTarget.width,
      y: ((e.clientY - r.top) / r.height) * e.currentTarget.height,
    };
  };

  const onDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!baseCanvas) return;
    const p = pt(e);
    if (mode === 'text') {
      if (!textInput.trim()) return;
      const action: StrokeAction = { kind: 'text', color, size: textSize, text: textInput.trim(), x: p.x, y: p.y };
      setActionsByPage((prev) => ({ ...prev, [pageNum]: [...(prev[pageNum] ?? []), action] }));
      return;
    }
    e.currentTarget.setPointerCapture(e.pointerId);
    if (mode === 'rect') {
      rectStart.current = p;
      activeStroke.current = { kind: 'rect', color, width: strokeW, x: p.x, y: p.y, w: 0, h: 0 };
    } else {
      activeStroke.current = { kind: 'path', mode, color, width: strokeW, points: [p] };
    }
  };

  const onMove = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!activeStroke.current || !baseCanvas || !viewRef.current) return;
    const p = pt(e);
    if (activeStroke.current.kind === 'path') {
      activeStroke.current.points.push(p);
    } else if (activeStroke.current.kind === 'rect' && rectStart.current) {
      activeStroke.current = {
        kind: 'rect',
        color,
        width: strokeW,
        x: Math.min(rectStart.current.x, p.x),
        y: Math.min(rectStart.current.y, p.y),
        w: Math.abs(p.x - rectStart.current.x),
        h: Math.abs(p.y - rectStart.current.y),
      };
    }
    drawActions(viewRef.current, baseCanvas, currentList, activeStroke.current);
  };

  const onUp = () => {
    const done = activeStroke.current;
    activeStroke.current = null;
    rectStart.current = null;
    if (!done) return;
    if (done.kind === 'rect' && (done.w < 5 || done.h < 5)) return;
    if (done.kind === 'path' && done.points.length < 2) return;
    setActionsByPage((prev) => ({ ...prev, [pageNum]: [...(prev[pageNum] ?? []), done] }));
  };

  const undo = () => {
    setActionsByPage((prev) => ({ ...prev, [pageNum]: (prev[pageNum] ?? []).slice(0, -1) }));
  };

  const exportPdf = async () => {
    if (!pdfBytes || !pdfDoc || !file) return;
    setBusy(true);
    try {
      const pdf = await PDFDocument.load(pdfBytes.slice(0));
      const pages = pdf.getPages();

      for (let i = 1; i <= pages.length; i++) {
        const list = actionsByPage[i];
        if (!list || list.length === 0) continue;

        const srcPage = await pdfDoc.getPage(i);
        const vp = srcPage.getViewport({ scale: 1.8 });
        const overlay = document.createElement('canvas');
        overlay.width = Math.max(1, Math.floor(vp.width));
        overlay.height = Math.max(1, Math.floor(vp.height));
        const emptyBase = document.createElement('canvas');
        emptyBase.width = overlay.width;
        emptyBase.height = overlay.height;
        drawActions(overlay, emptyBase, list);

        const pngBlob = await canvasToBlob(overlay, 'image/png');
        const pngImg = await pdf.embedPng(new Uint8Array(await pngBlob.arrayBuffer()));
        const targetPage = pages[i - 1];
        const { width, height } = targetPage.getSize();
        targetPage.drawImage(pngImg, { x: 0, y: 0, width, height });
      }

      const out = await pdf.save();
      downloadBlob(new Blob([new Uint8Array(out)], { type: 'application/pdf' }), `${baseName(file.name)}_edited.pdf`);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <FileDrop
          accept="application/pdf"
          label={lang === 'en' ? 'Open a PDF to annotate, highlight, draw, or add text' : 'టెక్స్ట్, పెన్, హైలైట్ వేయడానికి PDF ఎంచుకోండి'}
          hint={lang === 'en' ? 'Preserves original PDF text cleanly underneath transparent overlays' : 'అక్షరాల స్పష్టత కోల్పోకుండా PDF పై ఎడిట్ చేస్తుంది'}
          onFiles={handlePick}
        />
      ) : (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
            <div className="flex flex-wrap items-center gap-1.5 text-xs">
              {(['pen', 'highlight', 'rect', 'text'] as const).map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => setMode(m)}
                  className={`rounded-full border px-3 py-1.5 font-medium capitalize ${
                    mode === m ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300' : 'border-zinc-800 text-zinc-400'
                  }`}
                >
                  {m === 'rect' ? 'Box' : m}
                </button>
              ))}

              <div className="mx-1 flex items-center gap-1.5">
                {['#ef4444', '#1d4ed8', '#16a34a', '#f59e0b', '#18181b'].map((c) => (
                  <button
                    key={c}
                    type="button"
                    onClick={() => setColor(c)}
                    style={{ backgroundColor: c }}
                    className={`h-5 w-5 rounded-full border-2 ${color === c ? 'border-white scale-110' : 'border-zinc-700'}`}
                    aria-label={`Color ${c}`}
                  />
                ))}
              </div>

              {mode === 'text' ? (
                <div className="flex items-center gap-2">
                  <input
                    value={textInput}
                    onChange={(e) => setTextInput(e.target.value)}
                    placeholder="Type text to stamp"
                    className="h-8 w-40 rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 text-xs text-zinc-100 outline-none"
                  />
                  <input type="number" min={14} max={80} value={textSize} onChange={(e) => setTextSize(Number(e.target.value))} className="h-8 w-14 rounded-lg border border-zinc-800 bg-zinc-950 px-2 font-mono text-xs text-zinc-100" />
                </div>
              ) : (
                <input type="range" min={2} max={14} value={strokeW} onChange={(e) => setStrokeW(Number(e.target.value))} className="w-20 accent-emerald-500" />
              )}
            </div>

            <div className="flex items-center gap-2">
              {pageCount > 1 && (
                <select value={pageNum} onChange={(e) => setPageNum(Number(e.target.value))} className="h-8 rounded-lg border border-zinc-800 bg-zinc-950 px-2 font-mono text-xs text-zinc-100">
                  {Array.from({ length: pageCount }, (_, i) => i + 1).map((n) => (
                    <option key={n} value={n}>P{n}/{pageCount}</option>
                  ))}
                </select>
              )}
              <button type="button" onClick={undo} disabled={currentList.length === 0} className="inline-flex h-8 items-center gap-1 rounded-full border border-zinc-700 px-3 text-xs text-zinc-300 disabled:opacity-40">
                <ArrowCounterClockwise size={12} /> Undo
              </button>
              <button type="button" onClick={() => { setFile(null); setPdfDoc(null); setBaseCanvas(null); }} className="inline-flex h-8 w-8 items-center justify-center rounded-full border border-zinc-700 text-zinc-400 hover:text-white"><Trash size={13} /></button>
            </div>
          </div>

          <div className="flex min-h-[340px] items-center justify-center overflow-auto rounded-2xl border border-zinc-800/90 bg-[#0A0A0C] p-4">
            <canvas
              ref={viewRef}
              onPointerDown={onDown}
              onPointerMove={onMove}
              onPointerUp={onUp}
              onPointerLeave={onUp}
              className="max-h-[540px] max-w-full touch-none cursor-crosshair rounded border border-zinc-700 bg-white"
            />
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
            <p className="text-xs text-zinc-400">
              {mode === 'text'
                ? 'Tap anywhere on the page to place your text.'
                : 'Draw directly on the page. Original selectable text stays intact underneath.'}
            </p>
            <button type="button" disabled={busy} onClick={exportPdf} className="inline-flex h-10 items-center gap-2 rounded-full bg-emerald-500 px-6 text-xs font-semibold text-zinc-950 hover:bg-emerald-400">
              <DownloadSimple size={15} weight="bold" />
              <span>{busy ? 'Saving...' : 'Download Edited PDF'}</span>
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
