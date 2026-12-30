import { useEffect, useRef, useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { canvasToBlob, downloadBlob, loadImageElement } from '../utils';

// Standard A4 (210x297 mm) and ISO/IEC 7810 ID-1 card (85.6x54 mm) at 300 DPI
const DPI = 300;
const MM = DPI / 25.4;
const A4_W_MM = 210;
const A4_H_MM = 297;
const CARD_W_MM = 85.6;
const CARD_H_MM = 54;

export function IdCardTool({ lang }: { lang: Lang }) {
  const [front, setFront] = useState<HTMLImageElement | null>(null);
  const [back, setBack] = useState<HTMLImageElement | null>(null);
  const [frontName, setFrontName] = useState('');
  const [backName, setBackName] = useState('');
  const [scalePct, setScalePct] = useState(100);
  const [guides, setGuides] = useState(true);
  const [watermark, setWatermark] = useState('');
  const canvasRef = useRef<HTMLCanvasElement>(null);

  const pickSide = async (side: 'front' | 'back', files: File[]) => {
    const f = files[0];
    if (!f) return;
    const img = await loadImageElement(f);
    if (side === 'front') {
      setFront(img);
      setFrontName(f.name);
    } else {
      setBack(img);
      setBackName(f.name);
    }
  };

  const renderA4 = (target: HTMLCanvasElement, scaleFactor = 1) => {
    const W = Math.round(A4_W_MM * MM * scaleFactor);
    const H = Math.round(A4_H_MM * MM * scaleFactor);
    target.width = W;
    target.height = H;
    const ctx = target.getContext('2d')!;
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, W, H);

    const cardW = CARD_W_MM * MM * scaleFactor * (scalePct / 100);
    const cardH = CARD_H_MM * MM * scaleFactor * (scalePct / 100);
    const gap = 18 * MM * scaleFactor;
    const startX = (W - cardW) / 2;
    const startY = (H - (cardH * 2 + gap)) / 2;

    const drawCard = (img: HTMLImageElement | null, label: string, y: number) => {
      if (img) {
        const fit = Math.min(cardW / img.naturalWidth, cardH / img.naturalHeight);
        const dw = img.naturalWidth * fit;
        const dh = img.naturalHeight * fit;
        ctx.drawImage(img, startX + (cardW - dw) / 2, y + (cardH - dh) / 2, dw, dh);
      } else {
        ctx.fillStyle = '#f4f4f5';
        ctx.fillRect(startX, y, cardW, cardH);
        ctx.fillStyle = '#71717a';
        ctx.font = `600 ${Math.max(12, Math.round(14 * scaleFactor * 2))}px "Geist", sans-serif`;
        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';
        ctx.fillText(label, W / 2, y + cardH / 2);
      }

      if (guides) {
        ctx.save();
        ctx.strokeStyle = '#71717a';
        ctx.setLineDash([Math.max(2, 8 * scaleFactor), Math.max(2, 6 * scaleFactor)]);
        ctx.lineWidth = Math.max(1, 2 * scaleFactor);
        ctx.strokeRect(startX, y, cardW, cardH);
        ctx.restore();
      }
    };

    drawCard(front, 'FRONT SIDE', startY);
    drawCard(back, 'BACK SIDE', startY + cardH + gap);

    if (watermark.trim()) {
      ctx.save();
      ctx.translate(W / 2, H / 2);
      ctx.rotate((-32 * Math.PI) / 180);
      ctx.fillStyle = 'rgba(24, 24, 27, 0.2)';
      ctx.font = `700 ${Math.max(18, Math.round(48 * scaleFactor * 1.4))}px "Geist", "Noto Sans Telugu", sans-serif`;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(watermark.trim(), 0, -cardH * 0.65);
      ctx.fillText(watermark.trim(), 0, cardH * 0.65);
      ctx.restore();
    }
  };

  useEffect(() => {
    if (canvasRef.current) {
      renderA4(canvasRef.current, 0.28);
    }
  });

  const exportJpg = async () => {
    const full = document.createElement('canvas');
    renderA4(full, 1);
    const blob = await canvasToBlob(full, 'image/jpeg', 0.94);
    downloadBlob(blob, 'OwnDocs_idcard_A4.jpg');
  };

  const exportPdf = async () => {
    const full = document.createElement('canvas');
    renderA4(full, 1);
    const blob = await canvasToBlob(full, 'image/jpeg', 0.92);
    const pdf = await PDFDocument.create();
    const img = await pdf.embedJpg(new Uint8Array(await blob.arrayBuffer()));
    const page = pdf.addPage([(A4_W_MM / 25.4) * 72, (A4_H_MM / 25.4) * 72]);
    page.drawImage(img, { x: 0, y: 0, width: page.getWidth(), height: page.getHeight() });
    const bytes = await pdf.save();
    downloadBlob(new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }), 'OwnDocs_idcard_A4.pdf');
  };

  return (
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
      <div className="space-y-4 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-5">
        <div>
          <p className="mb-2 font-mono text-[11px] uppercase tracking-wider text-zinc-500">
            {lang === 'en' ? 'Front Side' : 'ముందు వైపు'}
          </p>
          {front ? (
            <div className="flex items-center justify-between rounded-xl border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-xs">
              <span className="truncate text-zinc-200">{frontName}</span>
              <button type="button" onClick={() => setFront(null)} className="text-zinc-500 hover:text-white"><Trash size={14} /></button>
            </div>
          ) : (
            <FileDrop accept="image/*" compact label={lang === 'en' ? 'Upload Front' : 'ముందు ఫోటో'} onFiles={(f) => pickSide('front', f)} />
          )}
        </div>

        <div>
          <p className="mb-2 font-mono text-[11px] uppercase tracking-wider text-zinc-500">
            {lang === 'en' ? 'Back Side' : 'వెనుక వైపు'}
          </p>
          {back ? (
            <div className="flex items-center justify-between rounded-xl border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-xs">
              <span className="truncate text-zinc-200">{backName}</span>
              <button type="button" onClick={() => setBack(null)} className="text-zinc-500 hover:text-white"><Trash size={14} /></button>
            </div>
          ) : (
            <FileDrop accept="image/*" compact label={lang === 'en' ? 'Upload Back' : 'వెనుక ఫోటో'} onFiles={(f) => pickSide('back', f)} />
          )}
        </div>

        <div className="space-y-3 border-t border-zinc-800/70 pt-4">
          <div>
            <div className="flex justify-between text-xs"><span className="text-zinc-400">{lang === 'en' ? 'Card Scale (100% = ISO 85.6×54 mm)' : 'కార్డు సైజ్'}</span><span className="font-mono text-emerald-400">{scalePct}%</span></div>
            <input type="range" min={85} max={140} value={scalePct} onChange={(e) => setScalePct(Number(e.target.value))} className="mt-1 w-full accent-emerald-500" />
          </div>
          <label className="flex items-center justify-between text-xs text-zinc-200">
            <span>{lang === 'en' ? 'Dashed cut guides' : 'కటింగ్ గైడ్లు'}</span>
            <input type="checkbox" checked={guides} onChange={(e) => setGuides(e.target.checked)} className="h-4 w-4 accent-emerald-500" />
          </label>
          <div>
            <label className="block text-xs text-zinc-400">{lang === 'en' ? 'Optional anti-misuse watermark' : 'ఐచ్ఛిక వాటర్‌మార్క్'}</label>
            <input
              value={watermark}
              onChange={(e) => setWatermark(e.target.value)}
              placeholder="ONLY FOR KYC · 30/12/2026"
              className="mt-1.5 h-9 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-xs text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
        </div>
      </div>

      <div className="flex flex-col justify-between gap-4 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-7">
        <div className="flex items-center justify-center rounded-xl border border-zinc-800/80 bg-[#0A0A0C] p-4">
          <canvas ref={canvasRef} className="max-h-[440px] w-auto rounded shadow-sm" />
        </div>
        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-zinc-800/70 pt-4">
          <span className="font-mono text-xs text-zinc-500">A4 · ISO 7810 (85.6×54 mm) · 300 DPI</span>
          <div className="flex gap-2">
            <button type="button" disabled={!front && !back} onClick={exportJpg} className="inline-flex h-10 items-center gap-2 rounded-full border border-zinc-700 bg-zinc-900 px-4 text-xs font-medium text-zinc-100 disabled:opacity-40">
              <DownloadSimple size={15} />
              JPG
            </button>
            <button type="button" disabled={!front && !back} onClick={exportPdf} className="inline-flex h-10 items-center gap-2 rounded-full bg-emerald-500 px-5 text-xs font-semibold text-zinc-950 disabled:opacity-40">
              <DownloadSimple size={15} weight="bold" />
              A4 PDF
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
