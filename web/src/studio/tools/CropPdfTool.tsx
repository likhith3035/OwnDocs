import { useEffect, useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { pdfjsLib, renderPdfPageToDataUrl } from '../pdfWorker';
import { baseName, downloadBlob } from '../utils';

export function CropPdfTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [pdfBytes, setPdfBytes] = useState<ArrayBuffer | null>(null);
  const [pageCount, setPageCount] = useState(0);
  const [pageNum, setPageNum] = useState(1);
  const [previewUrl, setPreviewUrl] = useState('');
  const [pdfDoc, setPdfDoc] = useState<pdfjsLib.PDFDocumentProxy | null>(null);

  const [top, setTop] = useState(5);
  const [right, setRight] = useState(5);
  const [bottom, setBottom] = useState(5);
  const [left, setLeft] = useState(5);
  const [applyAll, setApplyAll] = useState(true);
  const [busy, setBusy] = useState(false);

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
    const url = await renderPdfPageToDataUrl(doc, 1, 560);
    setPreviewUrl(url);
  };

  useEffect(() => {
    if (!pdfDoc) return;
    renderPdfPageToDataUrl(pdfDoc, pageNum, 560).then(setPreviewUrl).catch(() => {});
  }, [pdfDoc, pageNum]);

  const exportCropped = async () => {
    if (!pdfBytes || !file) return;
    setBusy(true);
    try {
      const pdf = await PDFDocument.load(pdfBytes.slice(0));
      const pages = pdf.getPages();
      pages.forEach((p, idx) => {
        if (!applyAll && idx + 1 !== pageNum) return;
        const box = p.getMediaBox();
        const cutL = (box.width * left) / 100;
        const cutR = (box.width * right) / 100;
        const cutT = (box.height * top) / 100;
        const cutB = (box.height * bottom) / 100;
        const nw = Math.max(20, box.width - cutL - cutR);
        const nh = Math.max(20, box.height - cutT - cutB);
        p.setCropBox(box.x + cutL, box.y + cutB, nw, nh);
        p.setMediaBox(box.x + cutL, box.y + cutB, nw, nh);
      });
      const out = await pdf.save();
      downloadBlob(
        new Blob([new Uint8Array(out)], { type: 'application/pdf' }),
        `${baseName(file.name)}_cropped.pdf`,
      );
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <FileDrop
          accept="application/pdf"
          label={lang === 'en' ? 'Open a PDF to trim white margins' : 'మార్జిన్లు కట్ చేయడానికి PDF ఎంచుకోండి'}
          hint={lang === 'en' ? 'Lossless vector CropBox trim — keeps original text sharp' : 'అక్షరాల నాణ్యత కోల్పోకుండా క్రాప్ చేస్తుంది'}
          onFiles={handlePick}
        />
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <div className="space-y-5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-5">
            <div className="flex items-center justify-between border-b border-zinc-800/70 pb-4">
              <div className="min-w-0">
                <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
                <p className="font-mono text-[11px] text-zinc-500">{pageCount} page(s)</p>
              </div>
              <button type="button" onClick={() => { setFile(null); setPdfDoc(null); setPreviewUrl(''); }} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-white"><Trash size={14} /></button>
            </div>

            {pageCount > 1 && (
              <div className="flex items-center justify-between text-xs">
                <span className="text-zinc-400">Preview page</span>
                <select value={pageNum} onChange={(e) => setPageNum(Number(e.target.value))} className="h-8 rounded-lg border border-zinc-800 bg-zinc-950 px-2 font-mono text-zinc-100">
                  {Array.from({ length: pageCount }, (_, i) => i + 1).map((n) => (
                    <option key={n} value={n}>Page {n}</option>
                  ))}
                </select>
              </div>
            )}

            {(
              [
                ['Top', top, setTop],
                ['Right', right, setRight],
                ['Bottom', bottom, setBottom],
                ['Left', left, setLeft],
              ] as const
            ).map(([label, val, setter]) => (
              <div key={label}>
                <div className="flex justify-between text-xs">
                  <span className="text-zinc-400">{label} trim</span>
                  <span className="font-mono text-emerald-400">{val}%</span>
                </div>
                <input type="range" min={0} max={35} value={val} onChange={(e) => setter(Number(e.target.value))} className="mt-1 w-full accent-emerald-500" />
              </div>
            ))}

            <label className="flex items-center justify-between border-t border-zinc-800/70 pt-4 text-xs text-zinc-200">
              <span>{lang === 'en' ? 'Apply to all pages' : 'అన్ని పేజీలకు వర్తించు'}</span>
              <input type="checkbox" checked={applyAll} onChange={(e) => setApplyAll(e.target.checked)} className="h-4 w-4 accent-emerald-500" />
            </label>

            <button type="button" disabled={busy} onClick={exportCropped} className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400">
              <DownloadSimple size={16} weight="bold" />
              <span>{busy ? 'Cropping...' : lang === 'en' ? 'Download Cropped PDF' : 'క్రాప్ PDF డౌన్‌లోడ్'}</span>
            </button>
          </div>

          <div className="flex items-center justify-center rounded-2xl border border-zinc-800/90 bg-[#0A0A0C] p-6 lg:col-span-7">
            <div className="relative inline-block overflow-hidden rounded-lg border border-zinc-700 bg-white">
              {previewUrl && <img src={previewUrl} alt="Crop preview" className="block max-h-[480px] w-auto" />}
              <div
                className="pointer-events-none absolute border-2 border-emerald-500 shadow-[0_0_0_9999px_rgba(0,0,0,0.52)]"
                style={{
                  top: `${top}%`,
                  right: `${right}%`,
                  bottom: `${bottom}%`,
                  left: `${left}%`,
                }}
              />
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
