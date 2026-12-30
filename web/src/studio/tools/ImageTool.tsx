import { useEffect, useState } from 'react';
import { ArrowRight, DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { baseName, canvasToBlob, cmToPx, downloadBlob, formatBytes, loadImageElement } from '../utils';

type Format = 'image/jpeg' | 'image/webp' | 'image/png';
type SizeUnit = 'px' | 'cm';

const FORMAT_EXT: Record<Format, string> = {
  'image/jpeg': 'jpg',
  'image/webp': 'webp',
  'image/png': 'png',
};

export function ImageTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [srcUrl, setSrcUrl] = useState<string | null>(null);
  const [origDims, setOrigDims] = useState<{ w: number; h: number } | null>(null);

  const [format, setFormat] = useState<Format>('image/jpeg');
  const [quality, setQuality] = useState(82);
  const [useTargetKb, setUseTargetKb] = useState(true);
  const [targetKb, setTargetKb] = useState('50');

  const [useCustomSize, setUseCustomSize] = useState(false);
  const [unit, setUnit] = useState<SizeUnit>('px');
  const [customW, setCustomW] = useState('240');
  const [customH, setCustomH] = useState('320');
  const [keepAspect, setKeepAspect] = useState(false);

  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<{ blob: Blob; url: string; w: number; h: number; note: string } | null>(null);

  useEffect(() => {
    return () => {
      if (srcUrl) URL.revokeObjectURL(srcUrl);
    };
  }, [srcUrl]);

  useEffect(() => {
    return () => {
      if (result?.url) URL.revokeObjectURL(result.url);
    };
  }, [result]);

  const handlePick = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    setError(null);
    setResult(null);
    try {
      const img = await loadImageElement(f);
      if (srcUrl) URL.revokeObjectURL(srcUrl);
      const url = URL.createObjectURL(f);
      setFile(f);
      setSrcUrl(url);
      setOrigDims({ w: img.naturalWidth, h: img.naturalHeight });
    } catch {
      setError(lang === 'en' ? 'Could not read that image. Try JPG, PNG, or WebP.' : 'ఈ ఫోటో చదవలేకపోయాము. JPG, PNG లేదా WebP ప్రయత్నించండి.');
    }
  };

  const reset = () => {
    setFile(null);
    setSrcUrl(null);
    setOrigDims(null);
    setResult(null);
    setError(null);
  };

  const processImage = async () => {
    if (!file || !origDims) return;
    setBusy(true);
    setError(null);
    try {
      const img = await loadImageElement(file);
      let outW = img.naturalWidth;
      let outH = img.naturalHeight;

      if (useCustomSize) {
        const rawW = Number(customW);
        const rawH = Number(customH);
        if (!Number.isFinite(rawW) || !Number.isFinite(rawH) || rawW <= 0 || rawH <= 0) {
          throw new Error(lang === 'en' ? 'Enter valid Width and Height values.' : 'సరైన వెడల్పు మరియు ఎత్తు నమోదు చేయండి.');
        }
        const pxW = unit === 'cm' ? cmToPx(rawW, 300) : Math.round(rawW);
        const pxH = unit === 'cm' ? cmToPx(rawH, 300) : Math.round(rawH);
        outW = Math.min(4000, Math.max(16, pxW));
        outH = Math.min(4000, Math.max(16, pxH));
      }

      const drawToCanvas = (w: number, h: number): HTMLCanvasElement => {
        const canvas = document.createElement('canvas');
        canvas.width = Math.max(1, Math.round(w));
        canvas.height = Math.max(1, Math.round(h));
        const ctx = canvas.getContext('2d')!;
        if (format === 'image/jpeg') {
          ctx.fillStyle = '#ffffff';
          ctx.fillRect(0, 0, canvas.width, canvas.height);
        }
        ctx.imageSmoothingEnabled = true;
        ctx.imageSmoothingQuality = 'high';
        if (keepAspect && useCustomSize) {
          const scale = Math.min(canvas.width / img.naturalWidth, canvas.height / img.naturalHeight);
          const dw = img.naturalWidth * scale;
          const dh = img.naturalHeight * scale;
          ctx.drawImage(img, (canvas.width - dw) / 2, (canvas.height - dh) / 2, dw, dh);
        } else {
          ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
        }
        return canvas;
      };

      const targetBytes = useTargetKb ? Math.max(5, Number(targetKb) || 0) * 1024 : 0;
      let finalBlob: Blob;
      let finalW = outW;
      let finalH = outH;
      let note = '';

      if (useTargetKb && targetBytes > 0 && format !== 'image/png') {
        let best: Blob | null = null;
        let scale = 1;
        for (let pass = 0; pass < 7; pass++) {
          const w = Math.max(48, Math.round(outW * scale));
          const h = Math.max(48, Math.round(outH * scale));
          const canvas = drawToCanvas(w, h);
          let lo = 0.08;
          let hi = 0.96;
          let passBest: Blob | null = null;
          for (let i = 0; i < 8; i++) {
            const mid = (lo + hi) / 2;
            const blob = await canvasToBlob(canvas, format, mid);
            if (blob.size <= targetBytes) {
              passBest = blob;
              lo = mid;
            } else {
              hi = mid;
            }
          }
          if (passBest) {
            best = passBest;
            finalW = w;
            finalH = h;
            break;
          }
          if (useCustomSize) {
            best = await canvasToBlob(canvas, format, 0.08);
            finalW = w;
            finalH = h;
            note = lang === 'en' ? 'Lowest quality used while keeping exact dimensions.' : 'ఖచ్చితమైన సైజు ఉంచి తక్కువ నాణ్యత వాడబడింది.';
            break;
          }
          scale *= 0.8;
        }
        finalBlob = best ?? (await canvasToBlob(drawToCanvas(outW, outH), format, 0.7));
      } else {
        const canvas = drawToCanvas(outW, outH);
        finalBlob = await canvasToBlob(canvas, format, format === 'image/png' ? undefined : quality / 100);
        if (useTargetKb && format === 'image/png') {
          note = lang === 'en' ? 'PNG is lossless — switch to JPG or WebP to hit exact KB.' : 'Exact KB కోసం JPG లేదా WebP ఎంచుకోండి.';
        }
      }

      if (result?.url) URL.revokeObjectURL(result.url);
      setResult({
        blob: finalBlob,
        url: URL.createObjectURL(finalBlob),
        w: finalW,
        h: finalH,
        note,
      });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Processing failed.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-6">
      {!file ? (
        <FileDrop
          accept="image/*"
          label={lang === 'en' ? 'Drop a photo or click to select' : 'ఫోటోను ఎంచుకోండి లేదా ఇక్కడ వేయండి'}
          hint={lang === 'en' ? 'JPG, PNG, or WebP · Stays inside your browser tab' : 'JPG, PNG లేదా WebP · ఫోన్‌లోనే ప్రాసెస్ అవుతుంది'}
          onFiles={handlePick}
        />
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          {/* Controls */}
          <div className="space-y-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-5">
            <div className="flex items-start justify-between gap-3 border-b border-zinc-800/70 pb-4">
              <div className="min-w-0">
                <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
                <p className="mt-0.5 font-mono text-xs text-zinc-500 tabular-nums">
                  {formatBytes(file.size)} · {origDims?.w}×{origDims?.h} px
                </p>
              </div>
              <button
                type="button"
                onClick={reset}
                className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 transition-colors hover:border-zinc-700 hover:text-zinc-100"
                aria-label="Remove image"
              >
                <Trash size={14} weight="regular" />
              </button>
            </div>

            {/* Format */}
            <div>
              <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Output Format' : 'ఫార్మాట్'}
              </label>
              <div className="mt-2 grid grid-cols-3 gap-2">
                {(['image/jpeg', 'image/webp', 'image/png'] as const).map((fmt) => (
                  <button
                    key={fmt}
                    type="button"
                    onClick={() => setFormat(fmt)}
                    className={`rounded-lg border px-3 py-2 font-mono text-xs font-medium uppercase transition-colors ${
                      format === fmt
                        ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                        : 'border-zinc-800 bg-zinc-900/60 text-zinc-400 hover:text-zinc-200'
                    }`}
                  >
                    {FORMAT_EXT[fmt]}
                  </button>
                ))}
              </div>
            </div>

            {/* Target KB vs Quality */}
            <div className="space-y-3 border-t border-zinc-800/70 pt-4">
              <div className="flex items-center justify-between">
                <label htmlFor="target-kb-toggle" className="text-xs font-medium text-zinc-200">
                  {lang === 'en' ? 'Exact Target KB (exam portals)' : 'ఖచ్చితమైన KB సైజ్'}
                </label>
                <input
                  id="target-kb-toggle"
                  type="checkbox"
                  checked={useTargetKb}
                  onChange={(e) => setUseTargetKb(e.target.checked)}
                  className="h-4 w-4 accent-emerald-500"
                />
              </div>

              {useTargetKb ? (
                <div className="space-y-2">
                  <div className="flex flex-wrap gap-1.5">
                    {['20', '50', '100', '200', '500'].map((preset) => (
                      <button
                        key={preset}
                        type="button"
                        onClick={() => setTargetKb(preset)}
                        className={`rounded-full border px-2.5 py-1 font-mono text-[11px] transition-colors ${
                          targetKb === preset
                            ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                            : 'border-zinc-800 text-zinc-400 hover:text-zinc-200'
                        }`}
                      >
                        {preset} KB
                      </button>
                    ))}
                  </div>
                  <div className="flex items-center gap-2">
                    <input
                      type="number"
                      min={5}
                      max={10240}
                      value={targetKb}
                      onChange={(e) => setTargetKb(e.target.value)}
                      className="h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                      placeholder="50"
                    />
                    <span className="font-mono text-xs text-zinc-500">KB</span>
                  </div>
                </div>
              ) : (
                <div>
                  <div className="flex items-center justify-between text-xs">
                    <span className="text-zinc-400">{lang === 'en' ? 'Quality' : 'క్వాలిటీ'}</span>
                    <span className="font-mono text-emerald-400 tabular-nums">{quality}%</span>
                  </div>
                  <input
                    type="range"
                    min={10}
                    max={98}
                    value={quality}
                    onChange={(e) => setQuality(Number(e.target.value))}
                    className="mt-2 w-full accent-emerald-500"
                  />
                </div>
              )}
            </div>

            {/* Custom Width x Height */}
            <div className="space-y-3 border-t border-zinc-800/70 pt-4">
              <div className="flex items-center justify-between">
                <label htmlFor="custom-dim-toggle" className="text-xs font-medium text-zinc-200">
                  {lang === 'en' ? 'Custom Width × Height (px / cm)' : 'కస్టమ్ వెడల్పు × ఎత్తు (px / cm)'}
                </label>
                <input
                  id="custom-dim-toggle"
                  type="checkbox"
                  checked={useCustomSize}
                  onChange={(e) => setUseCustomSize(e.target.checked)}
                  className="h-4 w-4 accent-emerald-500"
                />
              </div>

              {useCustomSize && (
                <div className="space-y-3">
                  <div className="inline-flex rounded-lg border border-zinc-800 bg-zinc-950 p-0.5 text-xs">
                    {(['px', 'cm'] as const).map((u) => (
                      <button
                        key={u}
                        type="button"
                        onClick={() => {
                          setUnit(u);
                          if (u === 'cm') {
                            setCustomW('3.5');
                            setCustomH('4.5');
                          } else {
                            setCustomW('240');
                            setCustomH('320');
                          }
                        }}
                        className={`rounded-md px-3 py-1 font-mono ${
                          unit === u ? 'bg-zinc-800 text-zinc-100' : 'text-zinc-500'
                        }`}
                      >
                        {u}
                      </button>
                    ))}
                  </div>

                  <div className="grid grid-cols-2 gap-2">
                    <div>
                      <label className="block text-[11px] text-zinc-500">
                        {lang === 'en' ? 'Width' : 'వెడల్పు'} ({unit})
                      </label>
                      <input
                        type="number"
                        step={unit === 'cm' ? '0.1' : '1'}
                        value={customW}
                        onChange={(e) => setCustomW(e.target.value)}
                        className="mt-1 h-9 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                      />
                    </div>
                    <div>
                      <label className="block text-[11px] text-zinc-500">
                        {lang === 'en' ? 'Height' : 'ఎత్తు'} ({unit})
                      </label>
                      <input
                        type="number"
                        step={unit === 'cm' ? '0.1' : '1'}
                        value={customH}
                        onChange={(e) => setCustomH(e.target.value)}
                        className="mt-1 h-9 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                      />
                    </div>
                  </div>
                  <label className="flex items-center gap-2 text-xs text-zinc-400">
                    <input
                      type="checkbox"
                      checked={keepAspect}
                      onChange={(e) => setKeepAspect(e.target.checked)}
                      className="h-3.5 w-3.5 accent-emerald-500"
                    />
                    <span>{lang === 'en' ? 'Letterbox inside exact box (no stretch)' : 'సాగకుండా మధ్యలో ఉంచు'}</span>
                  </label>
                </div>
              )}
            </div>

            {error && <p className="text-xs text-rose-400">{error}</p>}

            <button
              type="button"
              onClick={processImage}
              disabled={busy}
              className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 transition-colors hover:bg-emerald-400 active:scale-[0.98] disabled:opacity-50"
            >
              <span>
                {busy
                  ? lang === 'en'
                    ? 'Processing...'
                    : 'ప్రాసెస్ అవుతోంది...'
                  : lang === 'en'
                    ? 'Compress & Convert'
                    : 'సైజ్ తగ్గించు & మార్చు'}
              </span>
            </button>
          </div>

          {/* Preview */}
          <div className="flex flex-col justify-between gap-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-7">
            <div className="flex min-h-[300px] items-center justify-center overflow-hidden rounded-xl border border-zinc-800/80 bg-[#0A0A0C] p-3">
              <img
                src={result?.url ?? srcUrl ?? ''}
                alt="Preview"
                className="max-h-[420px] w-auto rounded-lg object-contain"
              />
            </div>

            {result ? (
              <div className="flex flex-wrap items-center justify-between gap-4 border-t border-zinc-800/70 pt-4">
                <div>
                  <div className="flex items-center gap-2 font-mono text-sm tabular-nums">
                    <span className="text-zinc-400">{formatBytes(file.size)}</span>
                    <ArrowRight size={13} className="text-zinc-600" />
                    <span className="font-semibold text-emerald-400">{formatBytes(result.blob.size)}</span>
                  </div>
                  <p className="mt-0.5 font-mono text-[11px] text-zinc-500">
                    {result.w}×{result.h} px · {FORMAT_EXT[format].toUpperCase()}
                    {result.note ? ` · ${result.note}` : ''}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => downloadBlob(result.blob, `${baseName(file.name)}_owndocs.${FORMAT_EXT[format]}`)}
                  className="inline-flex h-10 items-center gap-2 rounded-full bg-zinc-100 px-5 text-xs font-semibold text-zinc-950 transition-colors hover:bg-white active:scale-[0.98]"
                >
                  <DownloadSimple size={15} weight="bold" />
                  <span>{lang === 'en' ? 'Download' : 'డౌన్‌లోడ్'}</span>
                </button>
              </div>
            ) : (
              <p className="border-t border-zinc-800/70 pt-4 text-xs text-zinc-500">
                {lang === 'en'
                  ? 'Adjust settings on the left and press Compress & Convert to generate your output.'
                  : 'ఎడమ వైపు సెట్టింగ్స్ మార్చి బటన్ నొక్కండి.'}
              </p>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
