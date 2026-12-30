import { useEffect, useRef, useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { canvasToBlob, downloadBlob, loadImageElement } from '../utils';

type PresetId = 'india' | 'us' | 'stamp';
type PaperId = '4x6' | 'a4';

const PRESETS: Record<PresetId, { label: string; wMm: number; hMm: number }> = {
  india: { label: 'India 35×45 mm', wMm: 35, hMm: 45 },
  us: { label: 'US 2×2"', wMm: 50.8, hMm: 50.8 },
  stamp: { label: 'Stamp 25×30 mm', wMm: 25, hMm: 30 },
};

const PAPERS: Record<PaperId, { label: string; wMm: number; hMm: number }> = {
  '4x6': { label: '4×6" Photo', wMm: 152.4, hMm: 101.6 },
  a4: { label: 'A4 Sheet', wMm: 210, hMm: 297 },
};

const DPI = 300;
const MM_TO_PX = DPI / 25.4;

export function PassportTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [imgEl, setImgEl] = useState<HTMLImageElement | null>(null);

  const [copies, setCopies] = useState<2 | 4 | 6 | 8>(8);
  const [preset, setPreset] = useState<PresetId>('india');
  const [paper, setPaper] = useState<PaperId>('4x6');
  const [zoom, setZoom] = useState(1);
  const [offsetY, setOffsetY] = useState(0);
  const [brightness, setBrightness] = useState(0);
  const [showStrip, setShowStrip] = useState(false);
  const [stripName, setStripName] = useState('');
  const [stripDate, setStripDate] = useState(() => {
    const d = new Date();
    return `${String(d.getDate()).padStart(2, '0')}/${String(d.getMonth() + 1).padStart(2, '0')}/${d.getFullYear()}`;
  });
  const [busy, setBusy] = useState(false);
  const canvasRef = useRef<HTMLCanvasElement>(null);

  const handlePick = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    const img = await loadImageElement(f);
    setFile(f);
    setImgEl(img);
  };

  const renderSheetCanvas = (target: HTMLCanvasElement, scaleFactor = 1) => {
    const p = PRESETS[preset];
    const sheet = PAPERS[paper];
    const gapMm = 2;
    const marginMm = 2;

    const sheetW = Math.round(sheet.wMm * MM_TO_PX * scaleFactor);
    const sheetH = Math.round(sheet.hMm * MM_TO_PX * scaleFactor);
    target.width = sheetW;
    target.height = sheetH;

    const ctx = target.getContext('2d')!;
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, sheetW, sheetH);

    if (!imgEl) return;

    const photoW = p.wMm * MM_TO_PX * scaleFactor;
    const photoH = p.hMm * MM_TO_PX * scaleFactor;
    const gap = gapMm * MM_TO_PX * scaleFactor;
    const margin = marginMm * MM_TO_PX * scaleFactor;

    const maxCols = Math.max(1, Math.floor((sheetW - margin * 2 + gap) / (photoW + gap)));
    const cols = Math.min(copies, maxCols);
    const rows = Math.ceil(copies / cols);

    const totalW = cols * photoW + (cols - 1) * gap;
    const totalH = rows * photoH + (rows - 1) * gap;
    const startX = (sheetW - totalW) / 2;
    const startY = paper === 'a4' ? margin + 12 * MM_TO_PX * scaleFactor : (sheetH - totalH) / 2;

    // Pre-render single passport tile
    const tile = document.createElement('canvas');
    tile.width = Math.max(1, Math.round(photoW));
    tile.height = Math.max(1, Math.round(photoH));
    const tctx = tile.getContext('2d')!;
    tctx.fillStyle = '#ffffff';
    tctx.fillRect(0, 0, tile.width, tile.height);

    const stripH = showStrip ? Math.round(tile.height * 0.16) : 0;
    const imgAreaH = tile.height - stripH;

    tctx.save();
    tctx.beginPath();
    tctx.rect(0, 0, tile.width, imgAreaH);
    tctx.clip();
    if (brightness !== 0) {
      tctx.filter = `brightness(${100 + brightness}%)`;
    }
    const coverScale = Math.max(tile.width / imgEl.naturalWidth, imgAreaH / imgEl.naturalHeight) * zoom;
    const dw = imgEl.naturalWidth * coverScale;
    const dh = imgEl.naturalHeight * coverScale;
    const dx = (tile.width - dw) / 2;
    const dy = (imgAreaH - dh) / 2 + (offsetY / 100) * imgAreaH * 0.4;
    tctx.drawImage(imgEl, dx, dy, dw, dh);
    tctx.restore();

    if (showStrip) {
      tctx.fillStyle = '#ffffff';
      tctx.fillRect(0, imgAreaH, tile.width, stripH);
      tctx.strokeStyle = '#d4d4d8';
      tctx.lineWidth = Math.max(1, scaleFactor * 1.5);
      tctx.beginPath();
      tctx.moveTo(0, imgAreaH);
      tctx.lineTo(tile.width, imgAreaH);
      tctx.stroke();

      const label = [stripName.trim(), stripDate.trim()].filter(Boolean).join(' · ') || 'NAME · DATE';
      tctx.fillStyle = '#111111';
      tctx.font = `700 ${Math.max(10, Math.round(stripH * 0.42))}px "Geist", "Noto Sans Telugu", sans-serif`;
      tctx.textAlign = 'center';
      tctx.textBaseline = 'middle';
      tctx.fillText(label, tile.width / 2, imgAreaH + stripH / 2, tile.width * 0.94);
    }

    for (let i = 0; i < copies; i++) {
      const r = Math.floor(i / cols);
      const c = i % cols;
      const x = startX + c * (photoW + gap);
      const y = startY + r * (photoH + gap);
      ctx.drawImage(tile, x, y, photoW, photoH);

      ctx.save();
      ctx.strokeStyle = '#a1a1aa';
      ctx.setLineDash([Math.max(2, 6 * scaleFactor), Math.max(2, 5 * scaleFactor)]);
      ctx.lineWidth = Math.max(1, 1.5 * scaleFactor);
      ctx.strokeRect(x, y, photoW, photoH);
      ctx.restore();
    }
  };

  useEffect(() => {
    if (imgEl && canvasRef.current) {
      renderSheetCanvas(canvasRef.current, 0.45);
    }
  });

  const exportJpg = async () => {
    if (!imgEl) return;
    setBusy(true);
    try {
      const full = document.createElement('canvas');
      renderSheetCanvas(full, 1);
      const blob = await canvasToBlob(full, 'image/jpeg', 0.95);
      downloadBlob(blob, `OwnDocs_passport_${copies}x_${preset}_${paper}.jpg`);
    } finally {
      setBusy(false);
    }
  };

  const exportPdf = async () => {
    if (!imgEl) return;
    setBusy(true);
    try {
      const full = document.createElement('canvas');
      renderSheetCanvas(full, 1);
      const blob = await canvasToBlob(full, 'image/jpeg', 0.94);
      const bytes = new Uint8Array(await blob.arrayBuffer());
      const pdf = await PDFDocument.create();
      const sheet = PAPERS[paper];
      const wPt = (sheet.wMm / 25.4) * 72;
      const hPt = (sheet.hMm / 25.4) * 72;
      const page = pdf.addPage([wPt, hPt]);
      const img = await pdf.embedJpg(bytes);
      page.drawImage(img, { x: 0, y: 0, width: wPt, height: hPt });
      const pdfBytes = await pdf.save();
      downloadBlob(new Blob([new Uint8Array(pdfBytes)], { type: 'application/pdf' }), `OwnDocs_passport_${copies}x_${preset}_${paper}.pdf`);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-6">
      {!file ? (
        <div className="space-y-3">
          <FileDrop
            accept="image/*"
            label={lang === 'en' ? 'Upload a portrait photo' : 'పాస్‌పోర్ట్ కోసం ఫోటో ఎంచుకోండి'}
            hint={lang === 'en' ? 'Exact-mm print sheets on 4×6" or A4 paper' : '4×6" లేదా A4 షీట్‌లో ఖచ్చితమైన సైజ్'}
            onFiles={handlePick}
          />
          <p className="text-xs text-zinc-500">
            {lang === 'en'
              ? 'Need instant offline background removal? Use the OwnDocs Android APK (bundled ML Kit Selfie Segmentation).'
              : 'ఆఫ్‌లైన్ బ్యాక్‌గ్రౌండ్ రిమూవల్ కోసం OwnDocs Android యాప్ వాడండి.'}
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <div className="space-y-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-5">
            <div className="flex items-center justify-between gap-3 border-b border-zinc-800/70 pb-4">
              <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
              <button
                type="button"
                onClick={() => { setFile(null); setImgEl(null); }}
                className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-zinc-100"
                aria-label="Remove portrait"
              >
                <Trash size={14} weight="regular" />
              </button>
            </div>

            <div>
              <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Copies' : 'కాపీల సంఖ్య'}
              </label>
              <div className="mt-2 grid grid-cols-4 gap-2">
                {([2, 4, 6, 8] as const).map((n) => (
                  <button
                    key={n}
                    type="button"
                    onClick={() => setCopies(n)}
                    className={`rounded-lg border py-2 font-mono text-xs font-medium ${
                      copies === n
                        ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                        : 'border-zinc-800 bg-zinc-900/60 text-zinc-400'
                    }`}
                  >
                    {n}×
                  </button>
                ))}
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                  {lang === 'en' ? 'Photo Size' : 'ఫోటో సైజ్'}
                </label>
                <select
                  value={preset}
                  onChange={(e) => setPreset(e.target.value as PresetId)}
                  className="mt-2 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 text-xs text-zinc-100 outline-none"
                >
                  {(Object.keys(PRESETS) as PresetId[]).map((k) => (
                    <option key={k} value={k}>{PRESETS[k].label}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                  {lang === 'en' ? 'Paper' : 'పేపర్'}
                </label>
                <select
                  value={paper}
                  onChange={(e) => setPaper(e.target.value as PaperId)}
                  className="mt-2 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 text-xs text-zinc-100 outline-none"
                >
                  {(Object.keys(PAPERS) as PaperId[]).map((k) => (
                    <option key={k} value={k}>{PAPERS[k].label}</option>
                  ))}
                </select>
              </div>
            </div>

            <div className="space-y-3 border-t border-zinc-800/70 pt-4">
              <div>
                <div className="flex justify-between text-xs"><span className="text-zinc-400">{lang === 'en' ? 'Zoom' : 'జూమ్'}</span><span className="font-mono text-emerald-400 tabular-nums">{Math.round(zoom * 100)}%</span></div>
                <input type="range" min={1} max={2} step={0.02} value={zoom} onChange={(e) => setZoom(Number(e.target.value))} className="mt-1 w-full accent-emerald-500" />
              </div>
              <div>
                <div className="flex justify-between text-xs"><span className="text-zinc-400">{lang === 'en' ? 'Vertical Position' : 'పైకి / కిందికి'}</span><span className="font-mono text-emerald-400 tabular-nums">{offsetY}</span></div>
                <input type="range" min={-50} max={50} value={offsetY} onChange={(e) => setOffsetY(Number(e.target.value))} className="mt-1 w-full accent-emerald-500" />
              </div>
              <div>
                <div className="flex justify-between text-xs"><span className="text-zinc-400">{lang === 'en' ? 'Brightness' : 'బ్రైట్‌నెస్'}</span><span className="font-mono text-emerald-400 tabular-nums">{brightness > 0 ? `+${brightness}` : brightness}%</span></div>
                <input type="range" min={-25} max={35} value={brightness} onChange={(e) => setBrightness(Number(e.target.value))} className="mt-1 w-full accent-emerald-500" />
              </div>
            </div>

            <div className="space-y-2.5 border-t border-zinc-800/70 pt-4">
              <div className="flex items-center justify-between">
                <label htmlFor="strip-toggle" className="text-xs font-medium text-zinc-200">
                  {lang === 'en' ? 'Name & Date strip (SSC / Railway)' : 'పేరు & తేదీ స్ట్రిప్'}
                </label>
                <input id="strip-toggle" type="checkbox" checked={showStrip} onChange={(e) => setShowStrip(e.target.checked)} className="h-4 w-4 accent-emerald-500" />
              </div>
              {showStrip && (
                <div className="grid grid-cols-2 gap-2">
                  <input value={stripName} onChange={(e) => setStripName(e.target.value)} placeholder="K. LIKHITH" className="h-9 rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 text-xs text-zinc-100 outline-none" />
                  <input value={stripDate} onChange={(e) => setStripDate(e.target.value)} placeholder="30/12/2026" className="h-9 rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 font-mono text-xs text-zinc-100 outline-none" />
                </div>
              )}
            </div>
          </div>

          <div className="flex flex-col justify-between gap-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-7">
            <div className="flex min-h-[300px] items-center justify-center overflow-auto rounded-xl border border-zinc-800/80 bg-[#0A0A0C] p-4">
              <canvas ref={canvasRef} className="max-h-[420px] max-w-full rounded shadow-sm" />
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 border-t border-zinc-800/70 pt-4">
              <span className="font-mono text-xs text-zinc-500">
                {copies}× · {PRESETS[preset].label} · {PAPERS[paper].label} · 300 DPI
              </span>
              <div className="flex gap-2">
                <button type="button" disabled={busy} onClick={exportJpg} className="inline-flex h-10 items-center gap-2 rounded-full border border-zinc-700 bg-zinc-900 px-4 text-xs font-medium text-zinc-100 hover:bg-zinc-800">
                  <DownloadSimple size={15} weight="regular" />
                  <span>JPG ({copies}×)</span>
                </button>
                <button type="button" disabled={busy} onClick={exportPdf} className="inline-flex h-10 items-center gap-2 rounded-full bg-emerald-500 px-5 text-xs font-semibold text-zinc-950 hover:bg-emerald-400">
                  <DownloadSimple size={15} weight="bold" />
                  <span>PDF ({copies}×)</span>
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
