import { useEffect, useRef, useState } from 'react';
import { DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { baseName, canvasToBlob, downloadBlob, loadImageElement } from '../utils';

type InkColor = 'original' | 'black' | 'navy';

export function SignatureTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [imgEl, setImgEl] = useState<HTMLImageElement | null>(null);
  const [threshold, setThreshold] = useState(192);
  const [softness, setSoftness] = useState(28);
  const [ink, setInk] = useState<InkColor>('navy');
  const canvasRef = useRef<HTMLCanvasElement>(null);

  const handlePick = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    const img = await loadImageElement(f);
    setFile(f);
    setImgEl(img);
  };

  useEffect(() => {
    if (!imgEl || !canvasRef.current) return;
    const maxSide = 1200;
    const scale = Math.min(1, maxSide / Math.max(imgEl.naturalWidth, imgEl.naturalHeight));
    const w = Math.max(1, Math.round(imgEl.naturalWidth * scale));
    const h = Math.max(1, Math.round(imgEl.naturalHeight * scale));
    const c = canvasRef.current;
    c.width = w;
    c.height = h;
    const ctx = c.getContext('2d')!;
    ctx.clearRect(0, 0, w, h);
    ctx.drawImage(imgEl, 0, 0, w, h);

    const imgData = ctx.getImageData(0, 0, w, h);
    const data = imgData.data;
    const soft = Math.max(1, softness);

    for (let i = 0; i < data.length; i += 4) {
      const r = data[i];
      const g = data[i + 1];
      const b = data[i + 2];
      const lum = 0.299 * r + 0.587 * g + 0.114 * b;

      if (lum >= threshold) {
        data[i + 3] = 0;
      } else {
        const edge = Math.min(1, (threshold - lum) / soft);
        data[i + 3] = Math.round(255 * Math.pow(edge, 0.75));
        if (ink === 'black') {
          data[i] = 15;
          data[i + 1] = 15;
          data[i + 2] = 18;
        } else if (ink === 'navy') {
          data[i] = 18;
          data[i + 1] = 52;
          data[i + 2] = 138;
        }
      }
    }
    ctx.putImageData(imgData, 0, 0);
  }, [imgEl, threshold, softness, ink]);

  const exportPng = async () => {
    if (!canvasRef.current || !file) return;
    const blob = await canvasToBlob(canvasRef.current, 'image/png');
    downloadBlob(blob, `${baseName(file.name)}_signature.png`);
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <FileDrop
          accept="image/*"
          label={lang === 'en' ? 'Upload a photo of your signature on paper' : 'కాగితంపై మీ సంతకం ఫోటో ఎంచుకోండి'}
          hint={lang === 'en' ? 'Removes white paper background into a crisp transparent PNG' : 'తెల్ల కాగితం బ్యాక్‌గ్రౌండ్ తొలగించి PNG గా ఇస్తుంది'}
          onFiles={handlePick}
        />
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <div className="space-y-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-5">
            <div className="flex items-center justify-between border-b border-zinc-800/70 pb-4">
              <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
              <button type="button" onClick={() => { setFile(null); setImgEl(null); }} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-white"><Trash size={14} /></button>
            </div>

            <div>
              <div className="flex justify-between text-xs"><span className="text-zinc-400">{lang === 'en' ? 'Paper Cutoff Threshold' : 'బ్యాక్‌గ్రౌండ్ కట్'}</span><span className="font-mono text-emerald-400">{threshold}</span></div>
              <input type="range" min={90} max={245} value={threshold} onChange={(e) => setThreshold(Number(e.target.value))} className="mt-1.5 w-full accent-emerald-500" />
            </div>

            <div>
              <div className="flex justify-between text-xs"><span className="text-zinc-400">{lang === 'en' ? 'Edge Smoothness' : 'అంచుల స్మూత్‌నెస్'}</span><span className="font-mono text-emerald-400">{softness}</span></div>
              <input type="range" min={5} max={70} value={softness} onChange={(e) => setSoftness(Number(e.target.value))} className="mt-1.5 w-full accent-emerald-500" />
            </div>

            <div>
              <span className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Ink Color' : 'ఇంక్ రంగు'}
              </span>
              <div className="mt-2 grid grid-cols-3 gap-2 text-xs">
                {(['original', 'black', 'navy'] as const).map((c) => (
                  <button
                    key={c}
                    type="button"
                    onClick={() => setInk(c)}
                    className={`rounded-lg border py-2 capitalize ${
                      ink === c ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300' : 'border-zinc-800 text-zinc-400'
                    }`}
                  >
                    {c}
                  </button>
                ))}
              </div>
            </div>

            <button type="button" onClick={exportPng} className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400">
              <DownloadSimple size={16} weight="bold" />
              <span>{lang === 'en' ? 'Download Transparent PNG' : 'PNG డౌన్‌లోడ్'}</span>
            </button>
          </div>

          <div className="flex flex-col justify-center rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-7">
            <div
              className="flex min-h-[280px] items-center justify-center rounded-xl border border-zinc-700 p-4"
              style={{
                backgroundColor: '#f4f4f5',
                backgroundImage:
                  'linear-gradient(45deg, #e4e4e7 25%, transparent 25%), linear-gradient(-45deg, #e4e4e7 25%, transparent 25%), linear-gradient(45deg, transparent 75%, #e4e4e7 75%), linear-gradient(-45deg, transparent 75%, #e4e4e7 75%)',
                backgroundSize: '18px 18px',
                backgroundPosition: '0 0, 0 9px, 9px -9px, -9px 0',
              }}
            >
              <canvas ref={canvasRef} className="max-h-[340px] max-w-full object-contain" />
            </div>
            <p className="mt-3 text-center text-xs text-zinc-500">
              {lang === 'en' ? 'Checkerboard indicates transparent background.' : 'చెకర్‌బోర్డ్ అంటే పారదర్శక బ్యాక్‌గ్రౌండ్.'}
            </p>
          </div>
        </div>
      )}
    </div>
  );
}
