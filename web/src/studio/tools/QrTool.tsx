import { useEffect, useMemo, useRef, useState } from 'react';
import QRCode from 'qrcode';
import { PDFDocument } from 'pdf-lib';
import { Check, Copy, DownloadSimple, Trash, UploadSimple } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { canvasToBlob, downloadBlob, loadImageElement } from '../utils';

type QrMode = 'url' | 'upi' | 'wifi' | 'whatsapp' | 'vcard' | 'text';
type EccLevel = 'L' | 'M' | 'Q' | 'H';

const FG_SWATCHES = ['#09090b', '#0f172a', '#166534', '#1d4ed8', '#7c2d12'];
const BG_SWATCHES = ['#ffffff', '#f8fafc', '#f0fdf4', '#eff6ff', '#fefce8'];

export function QrTool({ lang }: { lang: Lang }) {
  const [mode, setMode] = useState<QrMode>('url');

  // Mode inputs
  const [urlVal, setUrlVal] = useState('https://owndocsbylikhith.vercel.app/');
  const [textVal, setTextVal] = useState('');
  const [upiId, setUpiId] = useState('');
  const [upiName, setUpiName] = useState('');
  const [upiAmount, setUpiAmount] = useState('');
  const [upiNote, setUpiNote] = useState('');

  const [wifiSsid, setWifiSsid] = useState('');
  const [wifiPass, setWifiPass] = useState('');
  const [wifiEnc, setWifiEnc] = useState<'WPA' | 'WEP' | 'nopass'>('WPA');

  const [waCc, setWaCc] = useState('91');
  const [waPhone, setWaPhone] = useState('');
  const [waMsg, setWaMsg] = useState('');

  const [vcName, setVcName] = useState('');
  const [vcPhone, setVcPhone] = useState('');
  const [vcEmail, setVcEmail] = useState('');
  const [vcOrg, setVcOrg] = useState('');

  // Styling
  const [size, setSize] = useState(768);
  const [fg, setFg] = useState('#09090b');
  const [bg, setBg] = useState('#ffffff');
  const [ecc, setEcc] = useState<EccLevel>('M');
  const [label, setLabel] = useState('');
  const [logoImg, setLogoImg] = useState<HTMLImageElement | null>(null);
  const [logoName, setLogoName] = useState('');

  const [svgStr, setSvgStr] = useState('');
  const [copied, setCopied] = useState(false);
  const canvasRef = useRef<HTMLCanvasElement>(null);

  const payload = useMemo(() => {
    switch (mode) {
      case 'url':
        return urlVal.trim() || 'https://owndocsbylikhith.vercel.app/';
      case 'text':
        return textVal.trim() || 'OwnDocs QR';
      case 'upi': {
        if (!upiId.trim()) return 'upi://pay?pa=example@upi';
        const p = new URLSearchParams();
        p.set('pa', upiId.trim());
        if (upiName.trim()) p.set('pn', upiName.trim());
        if (upiAmount.trim() && Number(upiAmount) > 0) p.set('am', upiAmount.trim());
        if (upiNote.trim()) p.set('tn', upiNote.trim());
        p.set('cu', 'INR');
        return `upi://pay?${p.toString()}`;
      }
      case 'wifi': {
        const esc = (s: string) => s.replace(/([\\;,:])/g, '\\$1');
        return `WIFI:T:${wifiEnc};S:${esc(wifiSsid.trim() || 'WiFi')};P:${wifiEnc === 'nopass' ? '' : esc(wifiPass)};;`;
      }
      case 'whatsapp': {
        const digits = `${waCc}${waPhone}`.replace(/\D/g, '') || '919876543210';
        return waMsg.trim()
          ? `https://wa.me/${digits}?text=${encodeURIComponent(waMsg.trim())}`
          : `https://wa.me/${digits}`;
      }
      case 'vcard': {
        return [
          'BEGIN:VCARD',
          'VERSION:3.0',
          `FN:${vcName.trim() || 'Your Name'}`,
          vcOrg.trim() ? `ORG:${vcOrg.trim()}` : '',
          vcPhone.trim() ? `TEL:${vcPhone.trim()}` : '',
          vcEmail.trim() ? `EMAIL:${vcEmail.trim()}` : '',
          'END:VCARD',
        ]
          .filter(Boolean)
          .join('\n');
      }
    }
  }, [mode, urlVal, textVal, upiId, upiName, upiAmount, upiNote, wifiSsid, wifiPass, wifiEnc, waCc, waPhone, waMsg, vcName, vcPhone, vcEmail, vcOrg]);

  const effectiveEcc: EccLevel = logoImg ? 'H' : ecc;

  useEffect(() => {
    let cancel = false;

    const render = async () => {
      try {
        const qrCanvas = document.createElement('canvas');
        await QRCode.toCanvas(qrCanvas, payload, {
          width: size,
          margin: 2,
          errorCorrectionLevel: effectiveEcc,
          color: { dark: fg, light: bg },
        });

        const captionH = label.trim() ? Math.round(size * 0.13) : 0;
        const target = canvasRef.current;
        if (!target || cancel) return;
        target.width = size;
        target.height = size + captionH;
        const ctx = target.getContext('2d')!;
        ctx.fillStyle = bg;
        ctx.fillRect(0, 0, target.width, target.height);
        ctx.drawImage(qrCanvas, 0, 0);

        if (logoImg) {
          const box = Math.round(size * 0.22);
          const cx = size / 2;
          const cy = size / 2;
          const r = box / 2 + Math.round(size * 0.02);
          ctx.save();
          ctx.fillStyle = bg;
          ctx.beginPath();
          ctx.arc(cx, cy, r, 0, Math.PI * 2);
          ctx.fill();
          ctx.beginPath();
          ctx.arc(cx, cy, box / 2, 0, Math.PI * 2);
          ctx.clip();
          const fit = Math.max(box / logoImg.naturalWidth, box / logoImg.naturalHeight);
          const dw = logoImg.naturalWidth * fit;
          const dh = logoImg.naturalHeight * fit;
          ctx.drawImage(logoImg, cx - dw / 2, cy - dh / 2, dw, dh);
          ctx.restore();
        }

        if (label.trim()) {
          ctx.fillStyle = fg;
          ctx.font = `700 ${Math.round(captionH * 0.44)}px "Geist", "Noto Sans Telugu", sans-serif`;
          ctx.textAlign = 'center';
          ctx.textBaseline = 'middle';
          ctx.fillText(label.trim(), size / 2, size + captionH / 2 - 4, size * 0.9);
        }

        const svg = await QRCode.toString(payload, {
          type: 'svg',
          margin: 2,
          errorCorrectionLevel: effectiveEcc,
          color: { dark: fg, light: bg },
        });
        if (!cancel) setSvgStr(svg);
      } catch {
        /* ignore */
      }
    };

    render();
    return () => { cancel = true; };
  }, [payload, size, fg, bg, effectiveEcc, label, logoImg]);

  const handleLogo = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const f = e.target.files?.[0];
    if (!f) return;
    const img = await loadImageElement(f);
    setLogoImg(img);
    setLogoName(f.name);
    e.target.value = '';
  };

  const dlPng = async () => {
    if (!canvasRef.current) return;
    const blob = await canvasToBlob(canvasRef.current, 'image/png');
    downloadBlob(blob, `OwnDocs_qr_${mode}.png`);
  };

  const dlSvg = () => {
    if (!svgStr) return;
    downloadBlob(new Blob([svgStr], { type: 'image/svg+xml' }), `OwnDocs_qr_${mode}.svg`);
  };

  const dlPosterPdf = async () => {
    if (!canvasRef.current) return;
    const blob = await canvasToBlob(canvasRef.current, 'image/png');
    const pdf = await PDFDocument.create();
    const img = await pdf.embedPng(new Uint8Array(await blob.arrayBuffer()));
    const page = pdf.addPage([595.28, 841.89]);
    const w = 360;
    const h = w * (img.height / img.width);
    page.drawImage(img, {
      x: (595.28 - w) / 2,
      y: (841.89 - h) / 2,
      width: w,
      height: h,
    });
    const out = await pdf.save();
    downloadBlob(new Blob([new Uint8Array(out)], { type: 'application/pdf' }), `OwnDocs_qr_poster_${mode}.pdf`);
  };

  const copyImage = async () => {
    if (!canvasRef.current || !navigator.clipboard?.write) return;
    try {
      const blob = await canvasToBlob(canvasRef.current, 'image/png');
      await navigator.clipboard.write([new ClipboardItem({ 'image/png': blob })]);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      /* ignore unsupported clipboard */
    }
  };

  const modes: Array<{ id: QrMode; en: string; te: string }> = [
    { id: 'url', en: 'Link', te: 'లింక్' },
    { id: 'upi', en: 'UPI Pay', te: 'UPI పే' },
    { id: 'wifi', en: 'Wi-Fi', te: 'Wi-Fi' },
    { id: 'whatsapp', en: 'WhatsApp', te: 'WhatsApp' },
    { id: 'vcard', en: 'Contact', te: 'కాంటాక్ట్' },
    { id: 'text', en: 'Text', te: 'టెక్స్ట్' },
  ];

  const inputCls = 'mt-1.5 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50';

  return (
    <div className="space-y-5">
      {/* Mode selector */}
      <div className="flex flex-wrap gap-1.5">
        {modes.map((m) => (
          <button
            key={m.id}
            type="button"
            onClick={() => setMode(m.id)}
            className={`rounded-full border px-3.5 py-1.5 text-xs font-medium transition-colors ${
              mode === m.id
                ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                : 'border-zinc-800 bg-[#111113] text-zinc-400 hover:text-zinc-200'
            }`}
          >
            {lang === 'en' ? m.en : m.te}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* Inputs & Styling */}
        <div className="space-y-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-7">
          {mode === 'url' && (
            <div>
              <label className="block text-xs text-zinc-400">Website / Resume / Drive Link</label>
              <input value={urlVal} onChange={(e) => setUrlVal(e.target.value)} placeholder="https://..." className={inputCls} />
            </div>
          )}

          {mode === 'text' && (
            <div>
              <label className="block text-xs text-zinc-400">Plain Text or Email</label>
              <textarea value={textVal} onChange={(e) => setTextVal(e.target.value)} rows={4} placeholder="Type any text..." className="mt-1.5 w-full resize-none rounded-xl border border-zinc-800 bg-zinc-950 p-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50" />
            </div>
          )}

          {mode === 'upi' && (
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div className="sm:col-span-2">
                <label className="block text-xs text-zinc-400">UPI ID (required)</label>
                <input value={upiId} onChange={(e) => setUpiId(e.target.value)} placeholder="yourname@okaxis / @ybl" className={`${inputCls} font-mono`} />
              </div>
              <div>
                <label className="block text-xs text-zinc-400">Payee Name</label>
                <input value={upiName} onChange={(e) => setUpiName(e.target.value)} placeholder="Shop / Your Name" className={inputCls} />
              </div>
              <div>
                <label className="block text-xs text-zinc-400">Amount (₹ optional)</label>
                <input value={upiAmount} onChange={(e) => setUpiAmount(e.target.value)} type="number" min="1" placeholder="Leave blank for any" className={`${inputCls} font-mono`} />
              </div>
              <div className="sm:col-span-2">
                <label className="block text-xs text-zinc-400">Note (optional)</label>
                <input value={upiNote} onChange={(e) => setUpiNote(e.target.value)} placeholder="Payment for prints" className={inputCls} />
              </div>
            </div>
          )}

          {mode === 'wifi' && (
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label className="block text-xs text-zinc-400">Wi-Fi Name (SSID)</label>
                <input value={wifiSsid} onChange={(e) => setWifiSsid(e.target.value)} placeholder="Home_5G" className={inputCls} />
              </div>
              <div>
                <label className="block text-xs text-zinc-400">Security</label>
                <select value={wifiEnc} onChange={(e) => setWifiEnc(e.target.value as 'WPA' | 'WEP' | 'nopass')} className={inputCls}>
                  <option value="WPA">WPA / WPA2 / WPA3</option>
                  <option value="WEP">WEP</option>
                  <option value="nopass">Open (No password)</option>
                </select>
              </div>
              {wifiEnc !== 'nopass' && (
                <div className="sm:col-span-2">
                  <label className="block text-xs text-zinc-400">Password</label>
                  <input value={wifiPass} onChange={(e) => setWifiPass(e.target.value)} placeholder="Wi-Fi password" className={`${inputCls} font-mono`} />
                </div>
              )}
            </div>
          )}

          {mode === 'whatsapp' && (
            <div className="grid grid-cols-12 gap-3">
              <div className="col-span-3">
                <label className="block text-xs text-zinc-400">Code</label>
                <input value={waCc} onChange={(e) => setWaCc(e.target.value.replace(/\D/g, ''))} className={`${inputCls} font-mono`} />
              </div>
              <div className="col-span-9">
                <label className="block text-xs text-zinc-400">Phone Number</label>
                <input value={waPhone} onChange={(e) => setWaPhone(e.target.value)} placeholder="98765 43210" className={`${inputCls} font-mono`} />
              </div>
              <div className="col-span-12">
                <label className="block text-xs text-zinc-400">Pre-filled Message (optional)</label>
                <input value={waMsg} onChange={(e) => setWaMsg(e.target.value)} placeholder="Hi, I found your QR code..." className={inputCls} />
              </div>
            </div>
          )}

          {mode === 'vcard' && (
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div><label className="block text-xs text-zinc-400">Full Name</label><input value={vcName} onChange={(e) => setVcName(e.target.value)} placeholder="Kami Likhith" className={inputCls} /></div>
              <div><label className="block text-xs text-zinc-400">Organization / Role</label><input value={vcOrg} onChange={(e) => setVcOrg(e.target.value)} placeholder="Developer" className={inputCls} /></div>
              <div><label className="block text-xs text-zinc-400">Phone</label><input value={vcPhone} onChange={(e) => setVcPhone(e.target.value)} placeholder="+91 98765 43210" className={`${inputCls} font-mono`} /></div>
              <div><label className="block text-xs text-zinc-400">Email</label><input value={vcEmail} onChange={(e) => setVcEmail(e.target.value)} placeholder="you@example.com" className={inputCls} /></div>
            </div>
          )}

          {/* Styling & Branding */}
          <div className="space-y-4 border-t border-zinc-800/70 pt-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <span className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">QR Color</span>
                <div className="mt-2 flex items-center gap-2">
                  {FG_SWATCHES.map((c) => (
                    <button key={c} type="button" onClick={() => setFg(c)} style={{ backgroundColor: c }} className={`h-6 w-6 rounded-full border-2 ${fg === c ? 'border-emerald-400 scale-110' : 'border-zinc-700'}`} aria-label={`FG ${c}`} />
                  ))}
                  <input type="color" value={fg} onChange={(e) => setFg(e.target.value)} className="h-6 w-6 cursor-pointer rounded border-0 bg-transparent" aria-label="Custom QR color" />
                </div>
              </div>
              <div>
                <span className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">Background</span>
                <div className="mt-2 flex items-center gap-2">
                  {BG_SWATCHES.map((c) => (
                    <button key={c} type="button" onClick={() => setBg(c)} style={{ backgroundColor: c }} className={`h-6 w-6 rounded-full border-2 ${bg === c ? 'border-emerald-400 scale-110' : 'border-zinc-700'}`} aria-label={`BG ${c}`} />
                  ))}
                  <input type="color" value={bg} onChange={(e) => setBg(e.target.value)} className="h-6 w-6 cursor-pointer rounded border-0 bg-transparent" aria-label="Custom background color" />
                </div>
              </div>
            </div>

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label className="block text-xs text-zinc-400">Caption below QR (optional)</label>
                <input value={label} onChange={(e) => setLabel(e.target.value)} placeholder="SCAN TO PAY · LINK" className={inputCls} />
              </div>
              <div>
                <label className="block text-xs text-zinc-400">Center Logo (auto-sets H error fix)</label>
                <div className="mt-1.5 flex items-center gap-2">
                  {logoImg ? (
                    <div className="flex h-10 flex-1 items-center justify-between rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-xs">
                      <span className="truncate text-zinc-300">{logoName}</span>
                      <button type="button" onClick={() => { setLogoImg(null); setLogoName(''); }} className="text-zinc-500 hover:text-white"><Trash size={13} /></button>
                    </div>
                  ) : (
                    <label className="inline-flex h-10 flex-1 cursor-pointer items-center justify-center gap-2 rounded-lg border border-dashed border-zinc-700 text-xs text-zinc-300 hover:border-zinc-500">
                      <UploadSimple size={14} />
                      <span>Upload logo</span>
                      <input type="file" accept="image/*" onChange={handleLogo} className="sr-only" />
                    </label>
                  )}
                </div>
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="flex-1">
                <div className="flex justify-between text-xs"><span className="text-zinc-500">Resolution</span><span className="font-mono text-emerald-400">{size}px</span></div>
                <input type="range" min={256} max={1024} step={128} value={size} onChange={(e) => setSize(Number(e.target.value))} className="mt-1 w-full accent-emerald-500" />
              </div>
              <div className="flex items-center gap-1 text-xs">
                {(['L', 'M', 'Q', 'H'] as const).map((lvl) => (
                  <button key={lvl} type="button" disabled={Boolean(logoImg)} onClick={() => setEcc(lvl)} className={`h-8 w-8 rounded-lg border font-mono ${effectiveEcc === lvl ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300' : 'border-zinc-800 text-zinc-500'} disabled:opacity-60`}>
                    {lvl}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>

        {/* Live QR Preview & Export */}
        <div className="flex flex-col items-center justify-between gap-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-6 lg:col-span-5">
          <div className="flex flex-col items-center">
            <canvas ref={canvasRef} className="max-h-[280px] max-w-[280px] rounded-xl border border-zinc-700/80 shadow-sm" />
            <p className="mt-3 max-w-[280px] truncate font-mono text-[10px] text-zinc-500" title={payload}>
              {payload}
            </p>
          </div>

          <div className="grid w-full grid-cols-2 gap-2">
            <button type="button" onClick={dlPng} className="inline-flex h-10 items-center justify-center gap-2 rounded-full bg-emerald-500 text-xs font-semibold text-zinc-950 hover:bg-emerald-400">
              <DownloadSimple size={15} weight="bold" /> PNG
            </button>
            <button type="button" onClick={dlSvg} className="inline-flex h-10 items-center justify-center gap-2 rounded-full border border-zinc-700 bg-zinc-900 text-xs font-medium text-zinc-100 hover:bg-zinc-800">
              <DownloadSimple size={15} /> SVG
            </button>
            <button type="button" onClick={dlPosterPdf} className="inline-flex h-10 items-center justify-center gap-2 rounded-full border border-zinc-700 bg-zinc-900 text-xs font-medium text-zinc-100 hover:bg-zinc-800">
              <DownloadSimple size={15} /> A4 Poster PDF
            </button>
            <button type="button" onClick={copyImage} className="inline-flex h-10 items-center justify-center gap-2 rounded-full border border-zinc-700 bg-zinc-900 text-xs font-medium text-zinc-100 hover:bg-zinc-800">
              {copied ? <Check size={14} className="text-emerald-400" /> : <Copy size={14} />}
              <span>{copied ? 'Copied' : 'Copy PNG'}</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
