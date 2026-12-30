import { useEffect, useState } from 'react';
import { Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { pdfjsLib, renderPdfPageToDataUrl } from '../pdfWorker';

type ViewMode = 'side' | 'diff';

export function ComparePdfTool({ lang }: { lang: Lang }) {
  const [docA, setDocA] = useState<pdfjsLib.PDFDocumentProxy | null>(null);
  const [docB, setDocB] = useState<pdfjsLib.PDFDocumentProxy | null>(null);
  const [nameA, setNameA] = useState('');
  const [nameB, setNameB] = useState('');
  const [pageNum, setPageNum] = useState(1);
  const [imgA, setImgA] = useState('');
  const [imgB, setImgB] = useState('');
  const [textA, setTextA] = useState<string[]>([]);
  const [textB, setTextB] = useState<string[]>([]);
  const [mode, setMode] = useState<ViewMode>('side');

  const maxPages = Math.max(docA?.numPages ?? 0, docB?.numPages ?? 0);

  const loadSide = async (side: 'a' | 'b', files: File[]) => {
    const f = files[0];
    if (!f) return;
    const doc = await pdfjsLib.getDocument({ data: await f.arrayBuffer() }).promise;
    if (side === 'a') {
      setDocA(doc);
      setNameA(f.name);
    } else {
      setDocB(doc);
      setNameB(f.name);
    }
    setPageNum(1);
  };

  useEffect(() => {
    let cancel = false;
    const extractPageLines = async (doc: pdfjsLib.PDFDocumentProxy | null, n: number) => {
      if (!doc || n > doc.numPages) return { img: '', lines: [] as string[] };
      const img = await renderPdfPageToDataUrl(doc, n, 520);
      const page = await doc.getPage(n);
      const tc = await page.getTextContent();
      const raw = tc.items
        .map((it) => ('str' in it ? it.str.trim() : ''))
        .filter(Boolean)
        .join(' ');
      const lines = raw.split(/(?<=[.?!])\s+/).filter(Boolean);
      return { img, lines };
    };

    Promise.all([extractPageLines(docA, pageNum), extractPageLines(docB, pageNum)]).then(([a, b]) => {
      if (cancel) return;
      setImgA(a.img);
      setTextA(a.lines);
      setImgB(b.img);
      setTextB(b.lines);
    });
    return () => { cancel = true; };
  }, [docA, docB, pageNum]);

  const setA = new Set(textA);
  const setB = new Set(textB);
  const removed = textA.filter((l) => !setB.has(l));
  const added = textB.filter((l) => !setA.has(l));

  return (
    <div className="space-y-5">
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
          <p className="mb-2 font-mono text-[11px] uppercase tracking-wider text-zinc-500">Version A (Original)</p>
          {docA ? (
            <div className="flex items-center justify-between rounded-xl border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-xs">
              <span className="truncate text-zinc-200">{nameA} ({docA.numPages}p)</span>
              <button type="button" onClick={() => { setDocA(null); setImgA(''); setTextA([]); }} className="text-zinc-500 hover:text-white"><Trash size={14} /></button>
            </div>
          ) : (
            <FileDrop accept="application/pdf" compact label={lang === 'en' ? 'Upload PDF A' : 'PDF A ఎంచుకోండి'} onFiles={(f) => loadSide('a', f)} />
          )}
        </div>

        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
          <p className="mb-2 font-mono text-[11px] uppercase tracking-wider text-zinc-500">Version B (Updated)</p>
          {docB ? (
            <div className="flex items-center justify-between rounded-xl border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-xs">
              <span className="truncate text-zinc-200">{nameB} ({docB.numPages}p)</span>
              <button type="button" onClick={() => { setDocB(null); setImgB(''); setTextB([]); }} className="text-zinc-500 hover:text-white"><Trash size={14} /></button>
            </div>
          ) : (
            <FileDrop accept="application/pdf" compact label={lang === 'en' ? 'Upload PDF B' : 'PDF B ఎంచుకోండి'} onFiles={(f) => loadSide('b', f)} />
          )}
        </div>
      </div>

      {docA && docB && (
        <>
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-3.5">
            <div className="inline-flex rounded-full border border-zinc-800 bg-zinc-950 p-0.5 text-xs">
              <button type="button" onClick={() => setMode('side')} className={`rounded-full px-3.5 py-1 ${mode === 'side' ? 'bg-zinc-100 text-zinc-950 font-medium' : 'text-zinc-400'}`}>Side by Side</button>
              <button type="button" onClick={() => setMode('diff')} className={`rounded-full px-3.5 py-1 ${mode === 'diff' ? 'bg-zinc-100 text-zinc-950 font-medium' : 'text-zinc-400'}`}>Text Changes ({removed.length + added.length})</button>
            </div>

            <div className="flex items-center gap-2 text-xs">
              <span className="text-zinc-500">Page</span>
              <select value={pageNum} onChange={(e) => setPageNum(Number(e.target.value))} className="h-8 rounded-lg border border-zinc-800 bg-zinc-950 px-2 font-mono text-zinc-100">
                {Array.from({ length: maxPages }, (_, i) => i + 1).map((n) => (
                  <option key={n} value={n}>{n} / {maxPages}</option>
                ))}
              </select>
            </div>
          </div>

          {mode === 'side' ? (
            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
              <div className="rounded-2xl border border-zinc-800/90 bg-[#0A0A0C] p-3">
                <p className="mb-2 font-mono text-[10px] text-zinc-500">A · {nameA}</p>
                {imgA ? <img src={imgA} alt="PDF A page" className="w-full rounded-lg bg-white" /> : <p className="py-16 text-center text-xs text-zinc-600">No page {pageNum}</p>}
              </div>
              <div className="rounded-2xl border border-zinc-800/90 bg-[#0A0A0C] p-3">
                <p className="mb-2 font-mono text-[10px] text-emerald-400">B · {nameB}</p>
                {imgB ? <img src={imgB} alt="PDF B page" className="w-full rounded-lg bg-white" /> : <p className="py-16 text-center text-xs text-zinc-600">No page {pageNum}</p>}
              </div>
            </div>
          ) : (
            <div className="space-y-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
              {removed.length === 0 && added.length === 0 ? (
                <p className="text-sm text-emerald-400">No text differences detected on page {pageNum}.</p>
              ) : (
                <>
                  {removed.map((line, i) => (
                    <p key={`r-${i}`} className="rounded-lg border border-rose-500/20 bg-rose-500/10 px-3 py-2 text-xs text-rose-200">
                      <span className="mr-2 font-mono text-rose-400">−</span>{line}
                    </p>
                  ))}
                  {added.map((line, i) => (
                    <p key={`a-${i}`} className="rounded-lg border border-emerald-500/20 bg-emerald-500/10 px-3 py-2 text-xs text-emerald-200">
                      <span className="mr-2 font-mono text-emerald-400">+</span>{line}
                    </p>
                  ))}
                </>
              )}
            </div>
          )}
        </>
      )}
    </div>
  );
}
