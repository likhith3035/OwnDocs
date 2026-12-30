import { useEffect, useState } from 'react';
import QRCode from 'qrcode';
import { DownloadSimple } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { downloadBlob } from '../utils';

export function QrTool({ lang }: { lang: Lang }) {
  const [text, setText] = useState('https://owndocsbylikhith.vercel.app/');
  const [size, setSize] = useState(512);
  const [pngUrl, setPngUrl] = useState('');
  const [svgStr, setSvgStr] = useState('');

  useEffect(() => {
    const val = text.trim() || ' ';
    let cancelled = false;
    QRCode.toDataURL(val, { width: size, margin: 2, errorCorrectionLevel: 'M' })
      .then((url) => { if (!cancelled) setPngUrl(url); })
      .catch(() => {});
    QRCode.toString(val, { type: 'svg', margin: 2, errorCorrectionLevel: 'M' })
      .then((svg) => { if (!cancelled) setSvgStr(svg); })
      .catch(() => {});
    return () => { cancelled = true; };
  }, [text, size]);

  const dlPng = () => {
    if (!pngUrl) return;
    const a = document.createElement('a');
    a.href = pngUrl;
    a.download = 'OwnDocs_qr.png';
    a.click();
  };

  const dlSvg = () => {
    if (!svgStr) return;
    downloadBlob(new Blob([svgStr], { type: 'image/svg+xml' }), 'OwnDocs_qr.svg');
  };

  return (
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
      <div className="space-y-4 rounded-2xl border border-zinc-800/90 bg-[#111113] p-6 lg:col-span-7">
        <div>
          <label className="block text-xs font-medium text-zinc-200">
            {lang === 'en' ? 'Link, Email, UPI ID, or Text' : 'లింక్, ఇమెయిల్, UPI లేదా టెక్స్ట్'}
          </label>
          <textarea
            value={text}
            onChange={(e) => setText(e.target.value)}
            rows={4}
            placeholder="https://example.com or upi://pay?pa=name@upi"
            className="mt-2 w-full resize-none rounded-xl border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
          />
        </div>

        <div className="flex flex-wrap gap-2 text-xs">
          {[
            ['Portfolio', 'https://devlikhith.vercel.app/'],
            ['Email', 'mailto:hello@example.com'],
            ['UPI Template', 'upi://pay?pa=yourname@upi&pn=Your%20Name'],
          ].map(([label, val]) => (
            <button
              key={label}
              type="button"
              onClick={() => setText(val)}
              className="rounded-full border border-zinc-800 px-3 py-1 text-zinc-400 hover:border-zinc-600 hover:text-zinc-200"
            >
              {label}
            </button>
          ))}
        </div>

        <div>
          <div className="flex justify-between text-xs"><span className="text-zinc-400">PNG Resolution</span><span className="font-mono text-emerald-400">{size}×{size} px</span></div>
          <input type="range" min={256} max={1024} step={128} value={size} onChange={(e) => setSize(Number(e.target.value))} className="mt-1.5 w-full accent-emerald-500" />
        </div>
      </div>

      <div className="flex flex-col items-center justify-between gap-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-6 lg:col-span-5">
        <div className="rounded-2xl bg-white p-4">
          {pngUrl && <img src={pngUrl} alt="Generated QR code" className="h-48 w-48 object-contain" />}
        </div>
        <div className="flex w-full gap-2">
          <button type="button" onClick={dlSvg} className="inline-flex h-10 flex-1 items-center justify-center gap-2 rounded-full border border-zinc-700 bg-zinc-900 text-xs font-medium text-zinc-100 hover:bg-zinc-800">
            <DownloadSimple size={15} />
            SVG
          </button>
          <button type="button" onClick={dlPng} className="inline-flex h-10 flex-1 items-center justify-center gap-2 rounded-full bg-emerald-500 text-xs font-semibold text-zinc-950 hover:bg-emerald-400">
            <DownloadSimple size={15} weight="bold" />
            PNG
          </button>
        </div>
      </div>
    </div>
  );
}
