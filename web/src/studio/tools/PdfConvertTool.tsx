import { useState } from 'react';
import { Document, HeadingLevel, Packer, PageBreak, Paragraph, TextRun } from 'docx';
import PptxGenJS from 'pptxgenjs';
import * as XLSX from 'xlsx';
import { Copy, Check, DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { pdfjsLib } from '../pdfWorker';
import { baseName, canvasToBlob, downloadBlob, formatBytes } from '../utils';

type TargetFmt = 'docx' | 'xlsx' | 'md' | 'csv' | 'pptx';

interface TextChunk {
  str: string;
  x: number;
  y: number;
  h: number;
}

interface ExtractedLine {
  y: number;
  height: number;
  text: string;
  cells: string[];
}

function groupIntoLines(items: TextChunk[]): ExtractedLine[] {
  const sorted = [...items].sort((a, b) => {
    const dy = b.y - a.y;
    if (Math.abs(dy) > 4.5) return dy;
    return a.x - b.x;
  });

  const rows: TextChunk[][] = [];
  for (const it of sorted) {
    if (!it.str.trim()) continue;
    const last = rows[rows.length - 1];
    if (last && Math.abs(last[0].y - it.y) <= Math.max(4.5, it.h * 0.45)) {
      last.push(it);
    } else {
      rows.push([it]);
    }
  }

  return rows.map((row) => {
    row.sort((a, b) => a.x - b.x);
    const maxH = row.reduce((m, c) => Math.max(m, c.h), 10);
    const cells: string[] = [];
    let current = '';
    let prevEnd = -1;

    for (const c of row) {
      if (prevEnd >= 0 && c.x - prevEnd > Math.max(18, maxH * 1.6)) {
        if (current.trim()) cells.push(current.trim());
        current = c.str;
      } else {
        const needsSpace = prevEnd >= 0 && c.x - prevEnd > 2.2 && !current.endsWith(' ') && !c.str.startsWith(' ');
        current += (needsSpace ? ' ' : '') + c.str;
      }
      prevEnd = c.x + Math.max(c.str.length * (c.h * 0.48), 4);
    }
    if (current.trim()) cells.push(current.trim());

    return {
      y: row[0].y,
      height: maxH,
      text: cells.join(' '),
      cells,
    };
  });
}

function csvEscape(cell: string): string {
  if (/[",\n\r]/.test(cell)) return `"${cell.replace(/"/g, '""')}"`;
  return cell;
}

export function PdfConvertTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [format, setFormat] = useState<TargetFmt>('docx');
  const [busy, setBusy] = useState(false);
  const [progress, setProgress] = useState('');
  const [previewText, setPreviewText] = useState('');
  const [copied, setCopied] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [doneMsg, setDoneMsg] = useState<string | null>(null);

  const extractPages = async (buf: ArrayBuffer) => {
    const pdfDoc = await pdfjsLib.getDocument({ data: buf.slice(0) }).promise;
    const pages: ExtractedLine[][] = [];
    const allHeights: number[] = [];

    for (let i = 1; i <= pdfDoc.numPages; i++) {
      setProgress(`Reading page ${i} / ${pdfDoc.numPages}...`);
      const page = await pdfDoc.getPage(i);
      const tc = await page.getTextContent();
      const chunks: TextChunk[] = [];
      for (const item of tc.items) {
        if ('str' in item && item.str) {
          const tx = item.transform;
          const h = Math.max(8, Math.hypot(tx[2], tx[3]) || item.height || 10);
          chunks.push({ str: item.str, x: tx[4], y: tx[5], h });
          allHeights.push(h);
        }
      }
      pages.push(groupIntoLines(chunks));
    }

    // Estimate median body text height for heading detection
    allHeights.sort((a, b) => a - b);
    const bodyH = allHeights.length ? allHeights[Math.floor(allHeights.length * 0.5)] : 11;
    return { pdfDoc, pages, bodyH };
  };

  const runConvert = async () => {
    if (!file) return;
    setBusy(true);
    setError(null);
    setDoneMsg(null);
    setPreviewText('');
    setProgress('Opening PDF...');

    try {
      const buf = await file.arrayBuffer();
      const name = baseName(file.name);

      if (format === 'pptx') {
        const pdfDoc = await pdfjsLib.getDocument({ data: buf.slice(0) }).promise;
        const pptx = new PptxGenJS();
        pptx.layout = 'LAYOUT_16x9';
        const slideW = 10;
        const slideH = 5.625;

        for (let i = 1; i <= pdfDoc.numPages; i++) {
          setProgress(`Rendering slide ${i} / ${pdfDoc.numPages}...`);
          const page = await pdfDoc.getPage(i);
          const vp = page.getViewport({ scale: 1.8 });
          const canvas = document.createElement('canvas');
          canvas.width = Math.max(1, Math.floor(vp.width));
          canvas.height = Math.max(1, Math.floor(vp.height));
          const ctx = canvas.getContext('2d')!;
          ctx.fillStyle = '#ffffff';
          ctx.fillRect(0, 0, canvas.width, canvas.height);
          await page.render({ canvas, canvasContext: ctx, viewport: vp }).promise;

          const jpg = await canvasToBlob(canvas, 'image/jpeg', 0.88);
          const dataUrl = await new Promise<string>((resolve) => {
            const r = new FileReader();
            r.onload = () => resolve(String(r.result));
            r.readAsDataURL(jpg);
          });

          const slide = pptx.addSlide();
          slide.background = { color: 'FFFFFF' };
          const aspect = canvas.width / canvas.height;
          let dw = slideW;
          let dh = slideW / aspect;
          if (dh > slideH) {
            dh = slideH;
            dw = slideH * aspect;
          }
          slide.addImage({
            data: dataUrl,
            x: (slideW - dw) / 2,
            y: (slideH - dh) / 2,
            w: dw,
            h: dh,
          });
        }
        setProgress('Packing .pptx...');
        const blob = (await pptx.write({ outputType: 'blob' })) as Blob;
        downloadBlob(blob, `${name}_owndocs.pptx`);
        setDoneMsg(lang === 'en' ? `Exported ${pdfDoc.numPages} slide(s) to PowerPoint (.pptx).` : `${pdfDoc.numPages} స్లైడ్‌లు సేవ్ అయ్యాయి.`);
        return;
      }

      const { pages, bodyH } = await extractPages(buf);
      const totalLines = pages.reduce((s, p) => s + p.length, 0);
      if (totalLines === 0) {
        setError(
          lang === 'en'
            ? 'No selectable text found (this looks like a scanned PDF). Use the Android APK offline OCR or export as PPTX slides.'
            : 'ఇందులో టెక్స్ట్ లేదు (స్కాన్ చేసిన PDF కావచ్చు). PPTX లేదా Android OCR వాడండి.',
        );
        return;
      }

      if (format === 'md') {
        const mdChunks: string[] = [];
        pages.forEach((lines, pi) => {
          if (pi > 0) mdChunks.push('\n---\n');
          for (const ln of lines) {
            if (ln.height >= bodyH * 1.45) mdChunks.push(`# ${ln.text}`);
            else if (ln.height >= bodyH * 1.2) mdChunks.push(`## ${ln.text}`);
            else mdChunks.push(ln.text);
          }
        });
        const md = mdChunks.join('\n\n');
        setPreviewText(md);
        downloadBlob(new Blob([md], { type: 'text/markdown;charset=utf-8' }), `${name}_owndocs.md`);
        setDoneMsg(lang === 'en' ? 'Markdown (.md) downloaded and previewed below.' : 'Markdown (.md) డౌన్‌లోడ్ అయింది.');
      } else if (format === 'xlsx') {
        const wb = XLSX.utils.book_new();
        pages.forEach((lines, pi) => {
          const rows = lines.map((ln) => ln.cells);
          const ws = XLSX.utils.aoa_to_sheet(rows.length ? rows : [['']]);
          XLSX.utils.book_append_sheet(wb, ws, `Page_${pi + 1}`);
        });
        const out = XLSX.write(wb, { bookType: 'xlsx', type: 'array' });
        downloadBlob(
          new Blob([out], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }),
          `${name}_owndocs.xlsx`,
        );
        setPreviewText(pages.flat().slice(0, 60).map((l) => l.cells.join(' | ')).join('\n'));
        setDoneMsg(lang === 'en' ? `Excel workbook (.xlsx) downloaded with ${pages.length} sheet(s).` : `Excel (.xlsx) డౌన్‌లోడ్ అయింది.`);
      } else if (format === 'csv') {
        const csvLines: string[] = [];
        pages.forEach((lines, pi) => {
          if (pages.length > 1) csvLines.push(`"--- Page ${pi + 1} ---"`);
          for (const ln of lines) {
            csvLines.push(ln.cells.map(csvEscape).join(','));
          }
        });
        const csv = csvLines.join('\n');
        setPreviewText(csv);
        downloadBlob(new Blob([csv], { type: 'text/csv;charset=utf-8' }), `${name}_owndocs.csv`);
        setDoneMsg(lang === 'en' ? 'Excel-ready CSV downloaded.' : 'Excel కోసం CSV డౌన్‌లోడ్ అయింది.');
      } else {
        const children: Paragraph[] = [];
        pages.forEach((lines, pi) => {
          if (pi > 0) children.push(new Paragraph({ children: [new PageBreak()] }));
          for (const ln of lines) {
            if (ln.height >= bodyH * 1.45) {
              children.push(new Paragraph({ text: ln.text, heading: HeadingLevel.HEADING_1 }));
            } else if (ln.height >= bodyH * 1.2) {
              children.push(new Paragraph({ text: ln.text, heading: HeadingLevel.HEADING_2 }));
            } else {
              children.push(new Paragraph({ children: [new TextRun(ln.text)] }));
            }
          }
        });
        const doc = new Document({ sections: [{ children }] });
        const blob = await Packer.toBlob(doc);
        downloadBlob(blob, `${name}_owndocs.docx`);
        setPreviewText(pages.flat().map((l) => l.text).join('\n').slice(0, 4000));
        setDoneMsg(lang === 'en' ? 'Editable Word (.docx) downloaded.' : 'ఎడిట్ చేయగల Word (.docx) డౌన్‌లోడ్ అయింది.');
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Conversion failed.');
    } finally {
      setBusy(false);
      setProgress('');
    }
  };

  const copyPreview = () => {
    navigator.clipboard?.writeText(previewText).then(() => {
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    });
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <FileDrop
          accept="application/pdf"
          label={lang === 'en' ? 'Drop a PDF to convert to Word, Markdown, CSV, or PowerPoint' : 'Word, Markdown, CSV లేదా PowerPoint గా మార్చడానికి PDF ఎంచుకోండి'}
          hint={lang === 'en' ? '100% browser-local · Works best on text-based PDFs' : 'బ్రౌజర్‌లోనే కన్వర్ట్ అవుతుంది · టెక్స్ట్ PDFలకు బెస్ట్'}
          onFiles={(fs) => { setFile(fs[0] ?? null); setPreviewText(''); setError(null); setDoneMsg(null); }}
        />
      ) : (
        <div className="space-y-5">
          <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
            <div className="flex items-center justify-between gap-3 border-b border-zinc-800/70 pb-4">
              <div className="min-w-0">
                <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
                <p className="font-mono text-xs text-zinc-500">{formatBytes(file.size)}</p>
              </div>
              <button type="button" onClick={() => { setFile(null); setPreviewText(''); setDoneMsg(null); setError(null); }} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-white"><Trash size={14} /></button>
            </div>

            <div className="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-5">
              {(
                [
                  ['docx', 'Word (.docx)', 'Editable doc'],
                  ['xlsx', 'Excel (.xlsx)', 'Multi-sheet'],
                  ['md', 'Markdown (.md)', 'Headings & text'],
                  ['csv', 'CSV (.csv)', 'Rows & columns'],
                  ['pptx', 'Slides (.pptx)', '1 page / slide'],
                ] as const
              ).map(([id, label, sub]) => (
                <button
                  key={id}
                  type="button"
                  onClick={() => { setFormat(id); setDoneMsg(null); setError(null); }}
                  className={`rounded-xl border p-3 text-left transition-colors ${
                    format === id
                      ? 'border-emerald-500/40 bg-emerald-500/10 text-zinc-50'
                      : 'border-zinc-800 bg-zinc-950/60 text-zinc-400 hover:text-zinc-200'
                  }`}
                >
                  <p className="font-mono text-xs font-semibold">{label}</p>
                  <p className="mt-0.5 text-[11px] text-zinc-500">{sub}</p>
                </button>
              ))}
            </div>

            {error && <p className="mt-4 text-xs text-rose-400">{error}</p>}
            {doneMsg && <p className="mt-4 text-xs text-emerald-400">{doneMsg}</p>}

            <button
              type="button"
              disabled={busy}
              onClick={runConvert}
              className="mt-5 inline-flex h-11 items-center gap-2 rounded-full bg-emerald-500 px-6 text-sm font-semibold text-zinc-950 hover:bg-emerald-400 disabled:opacity-50"
            >
              <DownloadSimple size={16} weight="bold" />
              <span>{busy ? progress || 'Converting...' : `Convert to ${format.toUpperCase()}`}</span>
            </button>
          </div>

          {previewText && (
            <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
              <div className="mb-3 flex items-center justify-between">
                <span className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">Extracted Preview</span>
                <button type="button" onClick={copyPreview} className="inline-flex items-center gap-1.5 rounded-full border border-zinc-700 px-3 py-1 text-xs text-zinc-300 hover:text-white">
                  {copied ? <Check size={13} className="text-emerald-400" /> : <Copy size={13} />}
                  <span>{copied ? 'Copied' : 'Copy'}</span>
                </button>
              </div>
              <pre className="max-h-[340px] overflow-auto whitespace-pre-wrap rounded-xl border border-zinc-800 bg-[#0A0A0C] p-4 font-mono text-xs leading-relaxed text-zinc-300">
                {previewText}
              </pre>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
