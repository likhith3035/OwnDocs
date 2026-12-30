import { useEffect, useRef, useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { Camera, DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { canvasToBlob, downloadBlob, loadImageElement } from '../utils';

type ScanFilter = 'clean' | 'bw' | 'original';

interface ScannedPage {
  id: string;
  rawUrl: string;
  filter: ScanFilter;
}

function applyFilterToCanvas(img: HTMLImageElement, filter: ScanFilter): HTMLCanvasElement {
  const maxSide = 1800;
  const s = Math.min(1, maxSide / Math.max(img.naturalWidth, img.naturalHeight));
  const c = document.createElement('canvas');
  c.width = Math.max(1, Math.round(img.naturalWidth * s));
  c.height = Math.max(1, Math.round(img.naturalHeight * s));
  const ctx = c.getContext('2d')!;
  if (filter === 'clean') {
    ctx.filter = 'contrast(128%) brightness(108%) saturate(108%)';
  } else if (filter === 'bw') {
    ctx.filter = 'grayscale(100%) contrast(175%) brightness(112%)';
  }
  ctx.drawImage(img, 0, 0, c.width, c.height);
  return c;
}

export function ScanToPdfTool({ lang }: { lang: Lang }) {
  const [pages, setPages] = useState<ScannedPage[]>([]);
  const [filter, setFilter] = useState<ScanFilter>('clean');
  const [camActive, setCamActive] = useState(false);
  const [camError, setCamError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const videoRef = useRef<HTMLVideoElement>(null);
  const streamRef = useRef<MediaStream | null>(null);

  const stopCam = () => {
    streamRef.current?.getTracks().forEach((t) => t.stop());
    streamRef.current = null;
    setCamActive(false);
  };

  useEffect(() => () => stopCam(), []);

  const startCam = async () => {
    setCamError(null);
    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: { ideal: 'environment' }, width: { ideal: 1920 }, height: { ideal: 1080 } },
        audio: false,
      });
      streamRef.current = stream;
      setCamActive(true);
      requestAnimationFrame(() => {
        if (videoRef.current) videoRef.current.srcObject = stream;
      });
    } catch {
      setCamError(lang === 'en' ? 'Camera permission denied or unavailable. Upload photos below instead.' : 'కెమెరా అందుబాటులో లేదు. ఫోటో అప్‌లోడ్ చేయండి.');
    }
  };

  const snapPhoto = () => {
    const v = videoRef.current;
    if (!v || !v.videoWidth) return;
    const c = document.createElement('canvas');
    c.width = v.videoWidth;
    c.height = v.videoHeight;
    c.getContext('2d')!.drawImage(v, 0, 0);
    const dataUrl = c.toDataURL('image/jpeg', 0.92);
    setPages((prev) => [...prev, { id: `${Date.now()}-${Math.random()}`, rawUrl: dataUrl, filter }]);
  };

  const addFiles = (files: File[]) => {
    const imgs = files.filter((f) => f.type.startsWith('image/'));
    setPages((prev) => [
      ...prev,
      ...imgs.map((f) => ({ id: `${Date.now()}-${Math.random()}`, rawUrl: URL.createObjectURL(f), filter })),
    ]);
  };

  const exportPdf = async () => {
    if (pages.length === 0) return;
    setBusy(true);
    try {
      const pdf = await PDFDocument.create();
      for (const p of pages) {
        const img = await loadImageElement(p.rawUrl);
        const filtered = applyFilterToCanvas(img, filter);
        const jpg = await canvasToBlob(filtered, 'image/jpeg', 0.88);
        const emb = await pdf.embedJpg(new Uint8Array(await jpg.arrayBuffer()));
        const page = pdf.addPage([595.28, 841.89]);
        const fit = Math.min(559 / emb.width, 805 / emb.height);
        const dw = emb.width * fit;
        const dh = emb.height * fit;
        page.drawImage(emb, { x: (595.28 - dw) / 2, y: (841.89 - dh) / 2, width: dw, height: dh });
      }
      const bytes = await pdf.save();
      downloadBlob(new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }), `OwnDocs_scan_${pages.length}p.pdf`);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
        <div className="flex flex-wrap items-center gap-2 text-xs">
          {(['clean', 'bw', 'original'] as const).map((f) => (
            <button key={f} type="button" onClick={() => setFilter(f)} className={`rounded-full border px-3 py-1 font-medium ${filter === f ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300' : 'border-zinc-800 text-zinc-400'}`}>
              {f === 'clean' ? 'Magic Clean' : f === 'bw' ? 'Crisp B&W' : 'Original'}
            </button>
          ))}
        </div>

        {!camActive ? (
          <button type="button" onClick={startCam} className="inline-flex h-9 items-center gap-2 rounded-full bg-emerald-500 px-4 text-xs font-semibold text-zinc-950 hover:bg-emerald-400">
            <Camera size={15} weight="bold" />
            <span>{lang === 'en' ? 'Open Camera' : 'కెమెరా తెరవండి'}</span>
          </button>
        ) : (
          <div className="flex gap-2">
            <button type="button" onClick={snapPhoto} className="inline-flex h-9 items-center gap-2 rounded-full bg-emerald-500 px-4 text-xs font-semibold text-zinc-950">Capture Page</button>
            <button type="button" onClick={stopCam} className="inline-flex h-9 items-center rounded-full border border-zinc-700 px-4 text-xs text-zinc-300">Close</button>
          </div>
        )}
      </div>

      {camError && <p className="text-xs text-amber-400">{camError}</p>}

      {camActive && (
        <div className="overflow-hidden rounded-2xl border border-emerald-500/40 bg-black">
          <video ref={videoRef} autoPlay playsInline muted className="max-h-[420px] w-full object-contain" />
        </div>
      )}

      <FileDrop
        accept="image/*"
        multiple
        compact
        label={lang === 'en' ? 'Or upload document photos' : 'లేదా డాక్యుమెంట్ ఫోటోలు అప్‌లోడ్ చేయండి'}
        hint={lang === 'en' ? 'Applies selected filter and builds one clean A4 PDF' : 'ఎంచుకున్న ఫిల్టర్‌తో A4 PDF తయారవుతుంది'}
        onFiles={addFiles}
      />

      {pages.length > 0 && (
        <>
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-4">
            {pages.map((p, i) => (
              <div key={p.id} className="rounded-xl border border-zinc-800/90 bg-[#111113] p-2">
                <img
                  src={p.rawUrl}
                  alt={`Scan ${i + 1}`}
                  className="aspect-[3/4] w-full rounded-lg bg-white object-contain"
                  style={{
                    filter: filter === 'clean' ? 'contrast(128%) brightness(108%)' : filter === 'bw' ? 'grayscale(100%) contrast(175%) brightness(112%)' : 'none',
                  }}
                />
                <div className="mt-2 flex items-center justify-between font-mono text-[11px] text-zinc-400">
                  <span>Page {i + 1}</span>
                  <button type="button" onClick={() => setPages((prev) => prev.filter((x) => x.id !== p.id))} className="text-zinc-500 hover:text-rose-300"><Trash size={13} /></button>
                </div>
              </div>
            ))}
          </div>

          <button type="button" disabled={busy} onClick={exportPdf} className="inline-flex h-11 items-center gap-2 rounded-full bg-emerald-500 px-6 text-sm font-semibold text-zinc-950 hover:bg-emerald-400">
            <DownloadSimple size={16} weight="bold" />
            <span>{busy ? 'Building PDF...' : `Save Scan PDF (${pages.length}p)`}</span>
          </button>
        </>
      )}
    </div>
  );
}
