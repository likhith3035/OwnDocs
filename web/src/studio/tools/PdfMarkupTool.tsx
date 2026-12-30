import { useRef, useState } from 'react';
import { PDFDocument, degrees } from 'pdf-lib';
import { DownloadSimple, Eraser, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { baseName, downloadBlob, renderTextToPngBytes } from '../utils';

type SigPos = 'bottom-right' | 'bottom-center' | 'bottom-left';

export function PdfMarkupTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [pdfBytes, setPdfBytes] = useState<ArrayBuffer | null>(null);
  const [pageCount, setPageCount] = useState(0);

  const [enableWatermark, setEnableWatermark] = useState(true);
  const [watermarkText, setWatermarkText] = useState('ONLY FOR VERIFICATION');
  const [wmOpacity, setWmOpacity] = useState(22);

  const [enableFooter, setEnableFooter] = useState(true);
  const [footerText, setFooterText] = useState('');

  const [enableSig, setEnableSig] = useState(false);
  const [sigPos, setSigPos] = useState<SigPos>('bottom-right');
  const [sigTarget, setSigTarget] = useState<'last' | 'all' | 'first'>('last');
  const [hasSig, setHasSig] = useState(false);
  const sigCanvasRef = useRef<HTMLCanvasElement>(null);
  const drawingRef = useRef(false);

  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handlePick = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    setError(null);
    try {
      const buf = await f.arrayBuffer();
      const doc = await PDFDocument.load(buf.slice(0));
      setFile(f);
      setPdfBytes(buf);
      setPageCount(doc.getPageCount());
    } catch {
      setError(lang === 'en' ? 'Could not read PDF (may be encrypted).' : 'PDF చదవలేకపోయాము.');
    }
  };

  const getSigPoint = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const rect = e.currentTarget.getBoundingClientRect();
    return {
      x: ((e.clientX - rect.left) / rect.width) * e.currentTarget.width,
      y: ((e.clientY - rect.top) / rect.height) * e.currentTarget.height,
    };
  };

  const startDraw = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const c = sigCanvasRef.current;
    if (!c) return;
    c.setPointerCapture(e.pointerId);
    drawingRef.current = true;
    const ctx = c.getContext('2d')!;
    const p = getSigPoint(e);
    ctx.strokeStyle = '#0f172a';
    ctx.lineWidth = 4;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.beginPath();
    ctx.moveTo(p.x, p.y);
  };

  const moveDraw = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!drawingRef.current || !sigCanvasRef.current) return;
    const ctx = sigCanvasRef.current.getContext('2d')!;
    const p = getSigPoint(e);
    ctx.lineTo(p.x, p.y);
    ctx.stroke();
    setHasSig(true);
  };

  const endDraw = () => {
    drawingRef.current = false;
  };

  const clearSig = () => {
    const c = sigCanvasRef.current;
    if (!c) return;
    c.getContext('2d')!.clearRect(0, 0, c.width, c.height);
    setHasSig(false);
  };

  const applyAndExport = async () => {
    if (!pdfBytes || !file) return;
    setBusy(true);
    setError(null);
    try {
      const pdf = await PDFDocument.load(pdfBytes.slice(0));
      const pages = pdf.getPages();

      // Embed watermark PNG once (supports Telugu Unicode cleanly!)
      let wmImg: Awaited<ReturnType<typeof pdf.embedPng>> | null = null;
      if (enableWatermark && watermarkText.trim()) {
        const rendered = await renderTextToPngBytes(watermarkText.trim(), {
          fontSizePx: 52,
          color: '#18181b',
          fontWeight: '700',
          opacity: wmOpacity / 100,
        });
        wmImg = await pdf.embedPng(rendered.pngBytes);
      }

      // Embed signature PNG
      let sigImg: Awaited<ReturnType<typeof pdf.embedPng>> | null = null;
      if (enableSig && hasSig && sigCanvasRef.current) {
        const dataUrl = sigCanvasRef.current.toDataURL('image/png');
        const b64 = dataUrl.split(',')[1];
        const bin = Uint8Array.from(atob(b64), (ch) => ch.charCodeAt(0));
        sigImg = await pdf.embedPng(bin);
      }

      for (let i = 0; i < pages.length; i++) {
        const page = pages[i];
        const { width, height } = page.getSize();

        if (wmImg) {
          const targetW = Math.min(width * 0.78, 460);
          const scale = targetW / wmImg.width;
          const dw = wmImg.width * scale;
          const dh = wmImg.height * scale;
          page.drawImage(wmImg, {
            x: width / 2 - dw / 2 + dh * 0.25,
            y: height / 2 - dh / 2 - dw * 0.25,
            width: dw,
            height: dh,
            rotate: degrees(32),
          });
        }

        if (enableFooter) {
          const label = [footerText.trim(), `Page ${i + 1} of ${pages.length}`].filter(Boolean).join(' · ');
          const rendered = await renderTextToPngBytes(label, {
            fontSizePx: 20,
            color: '#52525b',
            fontWeight: '500',
            opacity: 0.9,
          });
          const fImg = await pdf.embedPng(rendered.pngBytes);
          const dw = fImg.width * 0.45;
          const dh = fImg.height * 0.45;
          page.drawImage(fImg, {
            x: width / 2 - dw / 2,
            y: 12,
            width: dw,
            height: dh,
          });
        }

        const shouldSign =
          sigTarget === 'all' ||
          (sigTarget === 'first' && i === 0) ||
          (sigTarget === 'last' && i === pages.length - 1);

        if (sigImg && shouldSign) {
          const sw = Math.min(160, width * 0.28);
          const sh = sw * (sigImg.height / sigImg.width);
          const sx =
            sigPos === 'bottom-left'
              ? 36
              : sigPos === 'bottom-center'
                ? width / 2 - sw / 2
                : width - sw - 36;
          page.drawImage(sigImg, {
            x: sx,
            y: enableFooter ? 36 : 24,
            width: sw,
            height: sh,
          });
        }
      }

      const out = await pdf.save();
      downloadBlob(
        new Blob([new Uint8Array(out)], { type: 'application/pdf' }),
        `${baseName(file.name)}_owndocs.pdf`,
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Export failed.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <FileDrop
          accept="application/pdf"
          label={lang === 'en' ? 'Open a PDF to watermark, sign, or number pages' : 'వాటర్‌మార్క్, సంతకం లేదా పేజీ నంబర్ల కోసం PDF తెరవండి'}
          hint={lang === 'en' ? 'Supports English & Telugu Unicode text' : 'ఇంగ్లీష్ & తెలుగు టెక్స్ట్ సపోర్ట్'}
          onFiles={handlePick}
        />
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <div className="space-y-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
            <div className="flex items-center justify-between gap-3 border-b border-zinc-800/70 pb-4">
              <div className="min-w-0">
                <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
                <p className="font-mono text-[11px] text-zinc-500">{pageCount} page(s)</p>
              </div>
              <button
                type="button"
                onClick={() => { setFile(null); setPdfBytes(null); }}
                className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-white"
                aria-label="Remove PDF"
              >
                <Trash size={14} />
              </button>
            </div>

            {/* Watermark */}
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <label htmlFor="wm-toggle" className="text-sm font-medium text-zinc-100">
                  {lang === 'en' ? 'Diagonal Watermark' : 'డయాగనల్ వాటర్‌మార్క్'}
                </label>
                <input id="wm-toggle" type="checkbox" checked={enableWatermark} onChange={(e) => setEnableWatermark(e.target.checked)} className="h-4 w-4 accent-emerald-500" />
              </div>
              {enableWatermark && (
                <>
                  <input
                    value={watermarkText}
                    onChange={(e) => setWatermarkText(e.target.value)}
                    placeholder="ONLY FOR VERIFICATION"
                    className="h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                  />
                  <div>
                    <div className="flex justify-between text-xs"><span className="text-zinc-500">{lang === 'en' ? 'Opacity' : 'స్పష్టత'}</span><span className="font-mono text-emerald-400">{wmOpacity}%</span></div>
                    <input type="range" min={8} max={55} value={wmOpacity} onChange={(e) => setWmOpacity(Number(e.target.value))} className="mt-1 w-full accent-emerald-500" />
                  </div>
                </>
              )}
            </div>

            {/* Footer / Page Numbers */}
            <div className="space-y-3 border-t border-zinc-800/70 pt-4">
              <div className="flex items-center justify-between">
                <label htmlFor="ft-toggle" className="text-sm font-medium text-zinc-100">
                  {lang === 'en' ? 'Page Numbers & Footer' : 'పేజీ నంబర్లు & ఫుటర్'}
                </label>
                <input id="ft-toggle" type="checkbox" checked={enableFooter} onChange={(e) => setEnableFooter(e.target.checked)} className="h-4 w-4 accent-emerald-500" />
              </div>
              {enableFooter && (
                <input
                  value={footerText}
                  onChange={(e) => setFooterText(e.target.value)}
                  placeholder={lang === 'en' ? 'Optional footer (EN or తెలుగు)' : 'ఐచ్ఛిక ఫుటర్ టెక్స్ట్'}
                  className="h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                />
              )}
            </div>
          </div>

          {/* Signature Pad */}
          <div className="flex flex-col justify-between space-y-4 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <label htmlFor="sig-toggle" className="text-sm font-medium text-zinc-100">
                  {lang === 'en' ? 'Draw Signature Stamp' : 'సంతకం గీయండి'}
                </label>
                <input id="sig-toggle" type="checkbox" checked={enableSig} onChange={(e) => setEnableSig(e.target.checked)} className="h-4 w-4 accent-emerald-500" />
              </div>

              {enableSig && (
                <div className="space-y-3">
                  <div className="overflow-hidden rounded-xl border border-zinc-700 bg-white">
                    <canvas
                      ref={sigCanvasRef}
                      width={520}
                      height={180}
                      onPointerDown={startDraw}
                      onPointerMove={moveDraw}
                      onPointerUp={endDraw}
                      onPointerLeave={endDraw}
                      className="block h-[150px] w-full touch-none cursor-crosshair"
                    />
                  </div>
                  <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                    <div className="flex gap-1.5">
                      {(['last', 'first', 'all'] as const).map((t) => (
                        <button key={t} type="button" onClick={() => setSigTarget(t)} className={`rounded-full border px-2.5 py-1 capitalize ${sigTarget === t ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300' : 'border-zinc-800 text-zinc-400'}`}>
                          {t} page{t === 'all' ? 's' : ''}
                        </button>
                      ))}
                    </div>
                    <button type="button" onClick={clearSig} className="inline-flex items-center gap-1 rounded-full border border-zinc-800 px-2.5 py-1 text-zinc-400 hover:text-white">
                      <Eraser size={12} />
                      Clear
                    </button>
                  </div>
                  <div className="grid grid-cols-3 gap-1.5 text-xs">
                    {(['bottom-left', 'bottom-center', 'bottom-right'] as const).map((pos) => (
                      <button key={pos} type="button" onClick={() => setSigPos(pos)} className={`rounded-lg border py-1.5 capitalize ${sigPos === pos ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300' : 'border-zinc-800 text-zinc-400'}`}>
                        {pos.replace('bottom-', '')}
                      </button>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <div className="space-y-2 border-t border-zinc-800/70 pt-4">
              {error && <p className="text-xs text-rose-400">{error}</p>}
              <button
                type="button"
                disabled={busy || (!enableWatermark && !enableFooter && !(enableSig && hasSig))}
                onClick={applyAndExport}
                className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400 disabled:opacity-50"
              >
                <DownloadSimple size={16} weight="bold" />
                <span>{busy ? 'Applying...' : lang === 'en' ? 'Apply & Download PDF' : 'సేవ్ & డౌన్‌లోడ్ PDF'}</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
