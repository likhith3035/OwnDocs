import { useState } from 'react';
import mammoth from 'mammoth';
import * as XLSX from 'xlsx';
import { PDFDocument } from 'pdf-lib';
import { DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { baseName, canvasToBlob, downloadBlob, formatBytes } from '../utils';

function wrapLines(ctx: CanvasRenderingContext2D, text: string, maxW: number): string[] {
  const words = text.split(/\s+/);
  const out: string[] = [];
  let line = '';
  for (const w of words) {
    const test = line ? `${line} ${w}` : w;
    if (ctx.measureText(test).width > maxW && line) {
      out.push(line);
      line = w;
    } else {
      line = test;
    }
  }
  if (line) out.push(line);
  return out.length ? out : [''];
}

async function renderLinesToPdf(lines: string[], isTable = false): Promise<Blob> {
  const W = isTable ? 1754 : 1240;
  const H = isTable ? 1240 : 1754;
  const mx = 72;
  const my = 80;
  const maxW = W - mx * 2;
  const pages: HTMLCanvasElement[] = [];

  let c = document.createElement('canvas');
  c.width = W; c.height = H;
  let ctx = c.getContext('2d')!;
  ctx.fillStyle = '#ffffff';
  ctx.fillRect(0, 0, W, H);
  pages.push(c);
  let y = my;

  const nextPage = () => {
    c = document.createElement('canvas');
    c.width = W; c.height = H;
    ctx = c.getContext('2d')!;
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, W, H);
    pages.push(c);
    y = my;
  };

  for (const raw of lines) {
    const trimmed = raw.trimEnd();
    if (!trimmed) { y += 16; continue; }
    const font = isTable
      ? '400 20px "Geist Mono", "Noto Sans Telugu", monospace'
      : '400 26px "Geist", "Noto Sans Telugu", sans-serif';
    const lh = isTable ? 30 : 38;
    ctx.font = font;
    ctx.fillStyle = '#18181b';
    ctx.textBaseline = 'top';
    for (const wl of wrapLines(ctx, trimmed, maxW)) {
      if (y + lh > H - my) nextPage();
      ctx.font = font;
      ctx.fillStyle = '#18181b';
      ctx.textBaseline = 'top';
      ctx.fillText(wl, mx, y);
      y += lh;
    }
    if (isTable) {
      ctx.strokeStyle = '#e4e4e7';
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.moveTo(mx, y - 2);
      ctx.lineTo(W - mx, y - 2);
      ctx.stroke();
    }
  }

  const pdf = await PDFDocument.create();
  const ptW = isTable ? 841.89 : 595.28;
  const ptH = isTable ? 595.28 : 841.89;
  for (const pc of pages) {
    const jpg = await canvasToBlob(pc, 'image/jpeg', 0.9);
    const emb = await pdf.embedJpg(new Uint8Array(await jpg.arrayBuffer()));
    const page = pdf.addPage([ptW, ptH]);
    page.drawImage(emb, { x: 0, y: 0, width: ptW, height: ptH });
  }
  return new Blob([new Uint8Array(await pdf.save())], { type: 'application/pdf' });
}

export function OfficeToPdfTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [kind, setKind] = useState<'word' | 'excel' | null>(null);
  const [previewLines, setPreviewLines] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handlePick = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    setFile(f);
    setError(null);
    setPreviewLines([]);
    const lower = f.name.toLowerCase();

    try {
      const buf = await f.arrayBuffer();
      if (lower.endsWith('.docx')) {
        setKind('word');
        const res = await mammoth.extractRawText({ arrayBuffer: buf });
        const lines = res.value.replace(/\r/g, '').split('\n');
        setPreviewLines(lines);
      } else if (lower.endsWith('.xlsx') || lower.endsWith('.xls') || lower.endsWith('.csv')) {
        setKind('excel');
        const wb = XLSX.read(buf, { type: 'array' });
        const lines: string[] = [];
        for (const sName of wb.SheetNames) {
          lines.push(`[Sheet: ${sName}]`);
          const rows = XLSX.utils.sheet_to_json<string[]>(wb.Sheets[sName], { header: 1, defval: '' });
          for (const row of rows) {
            lines.push(row.map((c) => String(c ?? '')).join('  |  '));
          }
          lines.push('');
        }
        setPreviewLines(lines);
      } else {
        setError(lang === 'en' ? 'Upload a .docx, .xlsx, .xls, or .csv file.' : '.docx, .xlsx లేదా .csv ఫైల్ ఎంచుకోండి.');
        setKind(null);
      }
    } catch {
      setError(lang === 'en' ? 'Could not read that Office file.' : 'ఈ ఫైల్ చదవలేకపోయాము.');
      setKind(null);
    }
  };

  const exportPdf = async () => {
    if (!file || previewLines.length === 0 || !kind) return;
    setBusy(true);
    try {
      const blob = await renderLinesToPdf(previewLines, kind === 'excel');
      downloadBlob(blob, `${baseName(file.name)}.pdf`);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <div className="space-y-3">
          <FileDrop
            accept=".docx,.xlsx,.xls,.csv"
            label={lang === 'en' ? 'Drop a Word (.docx) or Excel (.xlsx / .csv) file' : 'Word (.docx) లేదా Excel (.xlsx / .csv) ఎంచుకోండి'}
            hint={lang === 'en' ? 'Converts cleanly to printable A4 PDF inside your browser' : 'బ్రౌజర్‌లోనే A4 PDF గా మారుతుంది'}
            onFiles={handlePick}
          />
          <p className="text-xs text-zinc-500">
            {lang === 'en'
              ? 'Honest note: complex Word charts/columns are simplified to clean text. For native OOXML layout, use OwnDocs Android Word Studio.'
              : 'క్లిష్టమైన చార్టులు సాధారణ టెక్స్ట్‌గా మారతాయి. పూర్తి లేఅవుట్ కోసం Android యాప్ వాడండి.'}
          </p>
        </div>
      ) : (
        <div className="space-y-4 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
          <div className="flex items-center justify-between border-b border-zinc-800/70 pb-4">
            <div className="min-w-0">
              <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
              <p className="font-mono text-xs text-zinc-500">{formatBytes(file.size)} · {previewLines.length} line(s)</p>
            </div>
            <button type="button" onClick={() => { setFile(null); setPreviewLines([]); setKind(null); }} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-white"><Trash size={14} /></button>
          </div>

          {error && <p className="text-xs text-rose-400">{error}</p>}

          {previewLines.length > 0 && (
            <>
              <pre className="max-h-[340px] overflow-auto whitespace-pre-wrap rounded-xl border border-zinc-800 bg-white p-5 font-sans text-xs leading-relaxed text-zinc-900">
                {previewLines.slice(0, 120).join('\n')}
                {previewLines.length > 120 ? `\n\n... (${previewLines.length - 120} more lines included in PDF)` : ''}
              </pre>
              <button type="button" disabled={busy} onClick={exportPdf} className="inline-flex h-11 items-center gap-2 rounded-full bg-emerald-500 px-6 text-sm font-semibold text-zinc-950 hover:bg-emerald-400">
                <DownloadSimple size={16} weight="bold" />
                <span>{busy ? 'Rendering PDF...' : 'Download A4 PDF'}</span>
              </button>
            </>
          )}
        </div>
      )}
    </div>
  );
}
