import { useState } from 'react';
import { PDFDocument, degrees } from 'pdf-lib';
import JSZip from 'jszip';
import { ArrowLeft, ArrowRight, ArrowDown, ArrowUp, ArrowClockwise, Check, DownloadSimple, FileZip, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { pdfjsLib, renderPdfPageToDataUrl } from '../pdfWorker';
import { baseName, canvasToBlob, downloadBlob, formatBytes } from '../utils';

type SubMode = 'merge' | 'split';

interface ThumbPage {
  num: number;
  url: string;
  selected: boolean;
  rotation: number;
}

export function PdfOrganizeTool({ lang }: { lang: Lang }) {
  const [mode, setMode] = useState<SubMode>('split');

  // Merge state
  const [mergeFiles, setMergeFiles] = useState<File[]>([]);
  const [busy, setBusy] = useState(false);
  const [status, setStatus] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  // Split / visual picker state
  const [splitFile, setSplitFile] = useState<File | null>(null);
  const [splitBytes, setSplitBytes] = useState<ArrayBuffer | null>(null);
  const [thumbs, setThumbs] = useState<ThumbPage[]>([]);
  const [imgFmt, setImgFmt] = useState<'image/jpeg' | 'image/png'>('image/jpeg');

  const moveMerge = (idx: number, delta: number) => {
    const next = [...mergeFiles];
    const target = idx + delta;
    if (target < 0 || target >= next.length) return;
    [next[idx], next[target]] = [next[target], next[idx]];
    setMergeFiles(next);
  };

  const runMerge = async () => {
    if (mergeFiles.length < 2) {
      setError(lang === 'en' ? 'Add at least 2 PDF files to merge.' : 'కలపడానికి కనీసం 2 PDF ఫైళ్లను ఎంచుకోండి.');
      return;
    }
    setBusy(true);
    setError(null);
    setStatus(lang === 'en' ? 'Merging PDFs...' : 'PDFలు కలుపుతున్నాము...');
    try {
      const merged = await PDFDocument.create();
      for (const f of mergeFiles) {
        const bytes = await f.arrayBuffer();
        const doc = await PDFDocument.load(bytes);
        const copied = await merged.copyPages(doc, doc.getPageIndices());
        copied.forEach((p) => merged.addPage(p));
      }
      const out = await merged.save();
      downloadBlob(new Blob([new Uint8Array(out)], { type: 'application/pdf' }), `OwnDocs_merged_${Date.now()}.pdf`);
      setStatus(lang === 'en' ? `Merged ${mergeFiles.length} PDFs cleanly.` : `${mergeFiles.length} PDFలు కలిపాము.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Merge failed.');
      setStatus(null);
    } finally {
      setBusy(false);
    }
  };

  const loadSplitPdf = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    setBusy(true);
    setError(null);
    setThumbs([]);
    setStatus(lang === 'en' ? 'Rendering page previews...' : 'పేజీలు లోడ్ అవుతున్నాయి...');
    try {
      const buf = await f.arrayBuffer();
      const copyForPdfJs = buf.slice(0);
      const pdfDoc = await pdfjsLib.getDocument({ data: copyForPdfJs }).promise;
      const list: ThumbPage[] = [];
      for (let i = 1; i <= pdfDoc.numPages; i++) {
        const url = await renderPdfPageToDataUrl(pdfDoc, i, 240);
        list.push({ num: i, url, selected: true, rotation: 0 });
      }
      setSplitFile(f);
      setSplitBytes(buf);
      setThumbs(list);
      setStatus(null);
    } catch {
      setError(lang === 'en' ? 'Could not open PDF (encrypted or damaged).' : 'ఈ PDF తెరవలేకపోయాము.');
      setStatus(null);
    } finally {
      setBusy(false);
    }
  };

  const applySelection = (fn: (t: ThumbPage, idx: number) => boolean) => {
    setThumbs((prev) => prev.map((t, i) => ({ ...t, selected: fn(t, i) })));
  };

  const togglePage = (num: number) => {
    setThumbs((prev) => prev.map((t) => (t.num === num ? { ...t, selected: !t.selected } : t)));
  };

  const rotatePage = (num: number) => {
    setThumbs((prev) =>
      prev.map((t) => (t.num === num ? { ...t, rotation: (t.rotation + 90) % 360 } : t)),
    );
  };

  const moveThumb = (idx: number, delta: number) => {
    setThumbs((prev) => {
      const next = [...prev];
      const target = idx + delta;
      if (target < 0 || target >= next.length) return prev;
      [next[idx], next[target]] = [next[target], next[idx]];
      return next;
    });
  };

  const selectedPages = thumbs.filter((t) => t.selected);

  const extractPdf = async () => {
    if (!splitBytes || !splitFile || selectedPages.length === 0) return;
    setBusy(true);
    setError(null);
    setStatus(lang === 'en' ? 'Building extracted PDF...' : 'PDF తయారవుతోంది...');
    try {
      const src = await PDFDocument.load(splitBytes.slice(0));
      const out = await PDFDocument.create();
      const indices = selectedPages.map((p) => p.num - 1);
      const copied = await out.copyPages(src, indices);
      copied.forEach((page, i) => {
        const rot = selectedPages[i].rotation;
        if (rot !== 0) {
          page.setRotation(degrees((page.getRotation().angle + rot) % 360));
        }
        out.addPage(page);
      });
      const bytes = await out.save();
      downloadBlob(
        new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }),
        `${baseName(splitFile.name)}_${selectedPages.length}p_owndocs.pdf`,
      );
      setStatus(lang === 'en' ? `Exported ${selectedPages.length} page(s).` : `${selectedPages.length} పేజీలు సేవ్ అయ్యాయి.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Extract failed.');
      setStatus(null);
    } finally {
      setBusy(false);
    }
  };

  const exportImagesZip = async () => {
    if (!splitBytes || !splitFile || selectedPages.length === 0) return;
    setBusy(true);
    setError(null);
    setStatus(lang === 'en' ? 'Rendering pages to images...' : 'పేజీలు ఫోటోలుగా మారుతున్నాయి...');
    try {
      const pdfDoc = await pdfjsLib.getDocument({ data: splitBytes.slice(0) }).promise;
      const ext = imgFmt === 'image/png' ? 'png' : 'jpg';
      const zip = new JSZip();

      for (const sel of selectedPages) {
        const page = await pdfDoc.getPage(sel.num);
        const vp = page.getViewport({ scale: 2.0, rotation: sel.rotation });
        const canvas = document.createElement('canvas');
        canvas.width = Math.max(1, Math.floor(vp.width));
        canvas.height = Math.max(1, Math.floor(vp.height));
        const ctx = canvas.getContext('2d')!;
        ctx.fillStyle = '#ffffff';
        ctx.fillRect(0, 0, canvas.width, canvas.height);
        await page.render({ canvas, canvasContext: ctx, viewport: vp }).promise;
        const dataUrl = canvas.toDataURL(imgFmt, 0.9);
        const b64 = dataUrl.split(',')[1];
        zip.file(`page_${String(sel.num).padStart(2, '0')}.${ext}`, b64, { base64: true });
      }

      if (selectedPages.length === 1) {
        const blob = await zip.file(`page_${String(selectedPages[0].num).padStart(2, '0')}.${ext}`)!.async('blob');
        downloadBlob(blob, `${baseName(splitFile.name)}_p${selectedPages[0].num}.${ext}`);
      } else {
        const zipBlob = await zip.generateAsync({ type: 'blob' });
        downloadBlob(zipBlob, `${baseName(splitFile.name)}_${selectedPages.length}_images.zip`);
      }
      setStatus(lang === 'en' ? `Exported ${selectedPages.length} image(s).` : `${selectedPages.length} ఫోటోలు ఎక్స్‌పోర్ట్ అయ్యాయి.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Image export failed.');
      setStatus(null);
    } finally {
      setBusy(false);
    }
  };

  const exportStitchedImage = async () => {
    if (!splitBytes || !splitFile || selectedPages.length === 0) return;
    setBusy(true);
    setError(null);
    setStatus(lang === 'en' ? 'Stitching pages vertically...' : 'పేజీలను ఒకే ఫోటోగా కలుపుతున్నాము...');
    try {
      const pdfDoc = await pdfjsLib.getDocument({ data: splitBytes.slice(0) }).promise;
      const canvases: HTMLCanvasElement[] = [];
      let maxW = 0;
      let totalH = 0;
      const gap = 16;

      for (const sel of selectedPages) {
        const page = await pdfDoc.getPage(sel.num);
        const vp = page.getViewport({ scale: 1.6, rotation: sel.rotation });
        const c = document.createElement('canvas');
        c.width = Math.max(1, Math.floor(vp.width));
        c.height = Math.max(1, Math.floor(vp.height));
        const ctx = c.getContext('2d')!;
        ctx.fillStyle = '#ffffff';
        ctx.fillRect(0, 0, c.width, c.height);
        await page.render({ canvas: c, canvasContext: ctx, viewport: vp }).promise;
        canvases.push(c);
        if (c.width > maxW) maxW = c.width;
        totalH += c.height;
      }

      totalH += gap * Math.max(0, canvases.length - 1);
      // Respect browser canvas max height safely
      const maxCanvasH = 16000;
      const scale = totalH > maxCanvasH ? maxCanvasH / totalH : 1;

      const out = document.createElement('canvas');
      out.width = Math.max(1, Math.round(maxW * scale));
      out.height = Math.max(1, Math.round(totalH * scale));
      const octx = out.getContext('2d')!;
      octx.fillStyle = '#f4f4f5';
      octx.fillRect(0, 0, out.width, out.height);

      let y = 0;
      for (const c of canvases) {
        const dw = Math.round(c.width * scale);
        const dh = Math.round(c.height * scale);
        octx.drawImage(c, Math.round((out.width - dw) / 2), y, dw, dh);
        y += dh + Math.round(gap * scale);
      }

      const ext = imgFmt === 'image/png' ? 'png' : 'jpg';
      const blob = await canvasToBlob(out, imgFmt, 0.9);
      downloadBlob(blob, `${baseName(splitFile.name)}_stitched_${selectedPages.length}p.${ext}`);
      setStatus(lang === 'en' ? `Stitched ${selectedPages.length} pages into one image.` : `${selectedPages.length} పేజీలను ఒకే ఫోటోగా సేవ్ చేసాము.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Stitch failed.');
      setStatus(null);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      <div className="inline-flex rounded-full border border-zinc-800 bg-[#111113] p-1 text-xs">
        <button
          type="button"
          onClick={() => { setMode('split'); setError(null); setStatus(null); }}
          className={`rounded-full px-4 py-1.5 font-medium transition-colors ${
            mode === 'split' ? 'bg-zinc-100 text-zinc-950' : 'text-zinc-400 hover:text-zinc-200'
          }`}
        >
          {lang === 'en' ? 'Split / Rotate / PDF→Images' : 'విభజించు / రొటేట్ / PDF→ఫోటో'}
        </button>
        <button
          type="button"
          onClick={() => { setMode('merge'); setError(null); setStatus(null); }}
          className={`rounded-full px-4 py-1.5 font-medium transition-colors ${
            mode === 'merge' ? 'bg-zinc-100 text-zinc-950' : 'text-zinc-400 hover:text-zinc-200'
          }`}
        >
          {lang === 'en' ? 'Merge PDFs' : 'PDFలు కలపండి'}
        </button>
      </div>

      {mode === 'merge' ? (
        <div className="space-y-4">
          <FileDrop
            accept="application/pdf"
            multiple
            compact={mergeFiles.length > 0}
            label={lang === 'en' ? 'Add PDF files to merge' : 'కలపడానికి PDF ఫైళ్లు ఎంచుకోండి'}
            hint={lang === 'en' ? 'Lossless merge — keeps original text and vector quality' : 'అక్షరాల స్పష్టత కోల్పోకుండా PDFలు కలుపుతుంది'}
            onFiles={(fs) => setMergeFiles((prev) => [...prev, ...fs.filter((f) => f.type === 'application/pdf' || f.name.toLowerCase().endsWith('.pdf'))])}
          />

          {mergeFiles.length > 0 && (
            <div className="divide-y divide-zinc-800/80 rounded-2xl border border-zinc-800/90 bg-[#111113]">
              {mergeFiles.map((f, i) => (
                <div key={`${f.name}-${i}`} className="flex items-center justify-between gap-3 px-4 py-3">
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-zinc-100">
                      <span className="mr-2 font-mono text-xs text-zinc-500">{i + 1}.</span>
                      {f.name}
                    </p>
                    <p className="font-mono text-[11px] text-zinc-500 tabular-nums">{formatBytes(f.size)}</p>
                  </div>
                  <div className="flex items-center gap-1">
                    <button type="button" onClick={() => moveMerge(i, -1)} disabled={i === 0} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-zinc-100 disabled:opacity-30" aria-label="Move up"><ArrowUp size={13} /></button>
                    <button type="button" onClick={() => moveMerge(i, 1)} disabled={i === mergeFiles.length - 1} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-zinc-100 disabled:opacity-30" aria-label="Move down"><ArrowDown size={13} /></button>
                    <button type="button" onClick={() => setMergeFiles((prev) => prev.filter((_, idx) => idx !== i))} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-rose-300" aria-label="Remove"><Trash size={13} /></button>
                  </div>
                </div>
              ))}
            </div>
          )}

          {error && <p className="text-xs text-rose-400">{error}</p>}
          {status && <p className="text-xs text-emerald-400">{status}</p>}

          {mergeFiles.length > 0 && (
            <button
              type="button"
              disabled={busy || mergeFiles.length < 2}
              onClick={runMerge}
              className="inline-flex h-11 items-center gap-2 rounded-full bg-emerald-500 px-6 text-sm font-semibold text-zinc-950 hover:bg-emerald-400 disabled:opacity-50"
            >
              <DownloadSimple size={16} weight="bold" />
              <span>{lang === 'en' ? `Merge ${mergeFiles.length} PDFs` : `${mergeFiles.length} PDFలు కలపండి`}</span>
            </button>
          )}
        </div>
      ) : (
        <div className="space-y-4">
          {!splitFile ? (
            <FileDrop
              accept="application/pdf"
              label={lang === 'en' ? 'Open a PDF to pick pages visually' : 'పేజీలు ఎంచుకోవడానికి PDF తెరవండి'}
              hint={lang === 'en' ? 'Select, rotate, extract PDF, or export pages as JPG/PNG ZIP' : 'పేజీలు ఎంచుకోండి, రొటేట్ చేయండి లేదా ఫోటోలుగా సేవ్ చేయండి'}
              onFiles={loadSplitPdf}
            />
          ) : (
            <>
              <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
                <div className="min-w-0">
                  <p className="truncate text-sm font-medium text-zinc-100">{splitFile.name}</p>
                  <p className="font-mono text-[11px] text-zinc-500 tabular-nums">
                    {selectedPages.length} / {thumbs.length} selected
                  </p>
                </div>
                <div className="flex flex-wrap gap-1.5 text-xs">
                  <button type="button" onClick={() => applySelection(() => true)} className="rounded-full border border-zinc-700 px-3 py-1 text-zinc-300 hover:text-white">{lang === 'en' ? 'All' : 'అన్నీ'}</button>
                  <button type="button" onClick={() => applySelection(() => false)} className="rounded-full border border-zinc-700 px-3 py-1 text-zinc-300 hover:text-white">{lang === 'en' ? 'Clear' : 'క్లియర్'}</button>
                  <button type="button" onClick={() => applySelection((_, i) => i % 2 === 0)} className="rounded-full border border-zinc-700 px-3 py-1 text-zinc-300 hover:text-white">{lang === 'en' ? 'Odd' : 'బేసి'}</button>
                  <button type="button" onClick={() => applySelection((_, i) => i % 2 === 1)} className="rounded-full border border-zinc-700 px-3 py-1 text-zinc-300 hover:text-white">{lang === 'en' ? 'Even' : 'సరి'}</button>
                  <button type="button" onClick={() => applySelection((t) => !t.selected)} className="rounded-full border border-zinc-700 px-3 py-1 text-zinc-300 hover:text-white">{lang === 'en' ? 'Invert' : 'ఉల్టా'}</button>
                  <button type="button" onClick={() => { setSplitFile(null); setSplitBytes(null); setThumbs([]); }} className="rounded-full border border-zinc-700 px-3 py-1 text-rose-300 hover:bg-zinc-900">{lang === 'en' ? 'Change PDF' : 'మార్చు'}</button>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5">
                {thumbs.map((t, idx) => (
                  <div
                    key={t.num}
                    className={`group relative overflow-hidden rounded-xl border bg-[#111113] p-2 transition-colors ${
                      t.selected ? 'border-emerald-500/70' : 'border-zinc-800/90 opacity-60 hover:opacity-100'
                    }`}
                  >
                    <button
                      type="button"
                      onClick={() => togglePage(t.num)}
                      className="block w-full overflow-hidden rounded-lg bg-zinc-950"
                    >
                      <img
                        src={t.url}
                        alt={`Page ${t.num}`}
                        style={{ transform: `rotate(${t.rotation}deg)` }}
                        className="aspect-[3/4] w-full object-contain transition-transform duration-200"
                      />
                    </button>
                    <div className="mt-2 flex items-center justify-between gap-1">
                      <span className="inline-flex items-center gap-1 font-mono text-[11px] text-zinc-300">
                        {t.selected && <Check size={11} weight="bold" className="text-emerald-400" />}
                        P{t.num}
                      </span>
                      <div className="flex items-center gap-0.5">
                        <button
                          type="button"
                          onClick={() => moveThumb(idx, -1)}
                          disabled={idx === 0}
                          className="inline-flex h-6 w-6 items-center justify-center rounded border border-zinc-800 text-zinc-400 hover:text-zinc-100 disabled:opacity-25"
                          aria-label={`Move page ${t.num} left`}
                        >
                          <ArrowLeft size={11} />
                        </button>
                        <button
                          type="button"
                          onClick={() => moveThumb(idx, 1)}
                          disabled={idx === thumbs.length - 1}
                          className="inline-flex h-6 w-6 items-center justify-center rounded border border-zinc-800 text-zinc-400 hover:text-zinc-100 disabled:opacity-25"
                          aria-label={`Move page ${t.num} right`}
                        >
                          <ArrowRight size={11} />
                        </button>
                        <button
                          type="button"
                          onClick={() => rotatePage(t.num)}
                          className="inline-flex h-6 w-6 items-center justify-center rounded border border-zinc-800 text-zinc-400 hover:text-zinc-100"
                          aria-label={`Rotate page ${t.num}`}
                        >
                          <ArrowClockwise size={11} />
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>

              {error && <p className="text-xs text-rose-400">{error}</p>}
              {status && <p className="text-xs text-emerald-400">{status}</p>}

              <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
                <div className="flex items-center gap-2 text-xs text-zinc-400">
                  <span>{lang === 'en' ? 'Image format:' : 'ఫోటో ఫార్మాట్:'}</span>
                  {(['image/jpeg', 'image/png'] as const).map((f) => (
                    <button
                      key={f}
                      type="button"
                      onClick={() => setImgFmt(f)}
                      className={`rounded-md border px-2.5 py-1 font-mono ${
                        imgFmt === f ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300' : 'border-zinc-800 text-zinc-400'
                      }`}
                    >
                      {f === 'image/png' ? 'PNG' : 'JPG'}
                    </button>
                  ))}
                </div>
                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    disabled={busy || selectedPages.length < 2}
                    onClick={exportStitchedImage}
                    className="inline-flex h-10 items-center gap-2 rounded-full border border-zinc-700 bg-zinc-900 px-4 text-xs font-medium text-zinc-100 hover:bg-zinc-800 disabled:opacity-50"
                  >
                    <DownloadSimple size={15} />
                    <span>{lang === 'en' ? 'Long Image' : 'పొడవు ఫోటో'}</span>
                  </button>
                  <button
                    type="button"
                    disabled={busy || selectedPages.length === 0}
                    onClick={exportImagesZip}
                    className="inline-flex h-10 items-center gap-2 rounded-full border border-zinc-700 bg-zinc-900 px-4 text-xs font-medium text-zinc-100 hover:bg-zinc-800 disabled:opacity-50"
                  >
                    <FileZip size={15} />
                    <span>{selectedPages.length === 1 ? 'Export Image' : `ZIP (${selectedPages.length})`}</span>
                  </button>
                  <button
                    type="button"
                    disabled={busy || selectedPages.length === 0}
                    onClick={extractPdf}
                    className="inline-flex h-10 items-center gap-2 rounded-full bg-emerald-500 px-5 text-xs font-semibold text-zinc-950 hover:bg-emerald-400 disabled:opacity-50"
                  >
                    <DownloadSimple size={15} weight="bold" />
                    <span>{lang === 'en' ? `Extract PDF (${selectedPages.length}p)` : `PDF సేవ్ (${selectedPages.length}p)`}</span>
                  </button>
                </div>
              </div>
            </>
          )}
        </div>
      )}
    </div>
  );
}
