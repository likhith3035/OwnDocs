import { useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { DownloadSimple, UploadSimple } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { canvasToBlob, downloadBlob } from '../utils';

function wrapText(ctx: CanvasRenderingContext2D, text: string, maxWidth: number): string[] {
  const words = text.split(/\s+/);
  const lines: string[] = [];
  let line = '';
  for (const w of words) {
    const test = line ? `${line} ${w}` : w;
    if (ctx.measureText(test).width > maxWidth && line) {
      lines.push(line);
      line = w;
    } else {
      line = test;
    }
  }
  if (line) lines.push(line);
  return lines.length ? lines : [''];
}

/**
 * Safely parses HTML markup with DOMParser (never uses innerHTML / script execution)
 * and extracts structured Markdown-like lines for clean A4 PDF export.
 */
function htmlToStructuredLines(rawHtml: string): string[] {
  const parser = new DOMParser();
  const doc = parser.parseFromString(rawHtml, 'text/html');
  doc.querySelectorAll('script, style, noscript').forEach((el) => el.remove());

  const out: string[] = [];
  const walk = (node: Node) => {
    if (node.nodeType !== Node.ELEMENT_NODE) return;
    const el = node as HTMLElement;
    const tag = el.tagName.toLowerCase();
    const txt = (el.textContent || '').replace(/\s+/g, ' ').trim();
    if (!txt) return;

    if (tag === 'h1') { out.push(`# ${txt}`); out.push(''); }
    else if (tag === 'h2' || tag === 'h3') { out.push(`## ${txt}`); out.push(''); }
    else if (tag === 'li') { out.push(`- ${txt}`); }
    else if (tag === 'tr') {
      const cells = Array.from(el.querySelectorAll('th, td')).map((c) => (c.textContent || '').trim());
      if (cells.length) out.push(cells.join('  |  '));
    } else if (tag === 'p' || tag === 'blockquote' || tag === 'pre') {
      out.push(txt);
      out.push('');
    } else {
      Array.from(el.children).forEach(walk);
    }
  };
  walk(doc.body);
  return out.length ? out : (doc.body.textContent || '').split('\n');
}

export function TextToPdfTool({ lang }: { lang: Lang }) {
  const [mode, setMode] = useState<'text' | 'html'>('text');
  const [title, setTitle] = useState('Document Notes');
  const [body, setBody] = useState(
    '# Heading Example\n\nWrite plain text, Markdown headings, or Telugu (తెలుగు) notes here.\n\n- Crisp A4 printable PDF\n- Full Unicode Telugu shaping\n- Zero server uploads',
  );
  const [htmlSource, setHtmlSource] = useState(
    '<h1>Project Summary</h1>\n<p>Clean client-side HTML to PDF conversion with zero server uploads.</p>\n<ul>\n  <li>Supports headings, lists, and tables</li>\n  <li>English and Telugu (తెలుగు) ready</li>\n</ul>',
  );
  const [busy, setBusy] = useState(false);

  const linesToRender = mode === 'html' ? htmlToStructuredLines(htmlSource) : body.replace(/\r/g, '').split('\n');

  const handleHtmlUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const f = e.target.files?.[0];
    if (!f) return;
    setTitle(f.name.replace(/\.html?$/i, ''));
    setHtmlSource(await f.text());
    e.target.value = '';
  };

  const exportPdf = async () => {
    setBusy(true);
    try {
      const W = 1240;
      const H = 1754;
      const marginX = 110;
      const marginTop = 120;
      const marginBottom = 110;
      const maxW = W - marginX * 2;

      const pages: HTMLCanvasElement[] = [];
      let canvas = document.createElement('canvas');
      canvas.width = W; canvas.height = H;
      let ctx = canvas.getContext('2d')!;
      ctx.fillStyle = '#ffffff'; ctx.fillRect(0, 0, W, H);
      pages.push(canvas);
      let y = marginTop;

      const newPage = () => {
        canvas = document.createElement('canvas');
        canvas.width = W; canvas.height = H;
        ctx = canvas.getContext('2d')!;
        ctx.fillStyle = '#ffffff'; ctx.fillRect(0, 0, W, H);
        pages.push(canvas);
        y = marginTop;
      };

      for (const raw of linesToRender) {
        let text = raw.replace(/\*\*(.*?)\*\*/g, '$1').replace(/__(.*?)__/g, '$1');
        let font = '400 28px "Geist", "Noto Sans Telugu", sans-serif';
        let lineH = 42;
        let spaceAfter = 6;

        if (text.startsWith('# ')) {
          text = text.slice(2);
          font = '700 44px "Geist", "Noto Sans Telugu", sans-serif';
          lineH = 58; spaceAfter = 14;
        } else if (text.startsWith('## ')) {
          text = text.slice(3);
          font = '600 34px "Geist", "Noto Sans Telugu", sans-serif';
          lineH = 48; spaceAfter = 10;
        } else if (text.startsWith('- ') || text.startsWith('* ')) {
          text = `• ${text.slice(2)}`;
        } else if (!text.trim()) {
          y += 16; continue;
        }

        ctx.font = font;
        ctx.fillStyle = '#18181b';
        ctx.textBaseline = 'top';
        for (const wl of wrapText(ctx, text, maxW)) {
          if (y + lineH > H - marginBottom) newPage();
          ctx.font = font;
          ctx.fillStyle = '#18181b';
          ctx.textBaseline = 'top';
          ctx.fillText(wl, marginX, y);
          y += lineH;
        }
        y += spaceAfter;
      }

      const pdf = await PDFDocument.create();
      for (const pc of pages) {
        const jpg = await canvasToBlob(pc, 'image/jpeg', 0.9);
        const emb = await pdf.embedJpg(new Uint8Array(await jpg.arrayBuffer()));
        const page = pdf.addPage([595.28, 841.89]);
        page.drawImage(emb, { x: 0, y: 0, width: 595.28, height: 841.89 });
      }
      const bytes = await pdf.save();
      const safeName = (title.trim() || 'owndocs_note').replace(/[^a-zA-Z0-9_-]+/g, '_');
      downloadBlob(new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }), `${safeName}.pdf`);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-4">
      <div className="inline-flex rounded-full border border-zinc-800 bg-[#111113] p-1 text-xs">
        <button type="button" onClick={() => setMode('text')} className={`rounded-full px-4 py-1.5 font-medium ${mode === 'text' ? 'bg-zinc-100 text-zinc-950' : 'text-zinc-400'}`}>Text / Markdown</button>
        <button type="button" onClick={() => setMode('html')} className={`rounded-full px-4 py-1.5 font-medium ${mode === 'html' ? 'bg-zinc-100 text-zinc-950' : 'text-zinc-400'}`}>HTML File / Code</button>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        <div className="space-y-4 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
          <div className="flex items-end gap-2">
            <div className="flex-1">
              <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Filename' : 'ఫైల్ పేరు'}
              </label>
              <input value={title} onChange={(e) => setTitle(e.target.value)} className="mt-1.5 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50" />
            </div>
            {mode === 'html' && (
              <label className="inline-flex h-10 cursor-pointer items-center gap-1.5 rounded-lg border border-zinc-700 bg-zinc-900 px-3 text-xs text-zinc-200 hover:bg-zinc-800">
                <UploadSimple size={14} />
                <span>.html</span>
                <input type="file" accept=".html,.htm" onChange={handleHtmlUpload} className="sr-only" />
              </label>
            )}
          </div>

          <textarea
            value={mode === 'html' ? htmlSource : body}
            onChange={(e) => (mode === 'html' ? setHtmlSource(e.target.value) : setBody(e.target.value))}
            rows={12}
            className="w-full resize-y rounded-xl border border-zinc-800 bg-zinc-950 p-3 font-mono text-xs leading-relaxed text-zinc-100 outline-none focus:border-emerald-500/50"
          />

          <button type="button" disabled={busy} onClick={exportPdf} className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400">
            <DownloadSimple size={16} weight="bold" />
            <span>{busy ? 'Generating PDF...' : lang === 'en' ? 'Download A4 PDF' : 'A4 PDF డౌన్‌లోడ్'}</span>
          </button>
        </div>

        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
          <p className="mb-3 font-mono text-[11px] uppercase tracking-wider text-zinc-500">Live Paper Preview</p>
          <div className="min-h-[380px] rounded-xl bg-white p-7 text-zinc-900 shadow-sm">
            {linesToRender.map((line, idx) => {
              if (line.startsWith('# ')) return <h2 key={idx} className="mb-2 text-xl font-bold">{line.slice(2)}</h2>;
              if (line.startsWith('## ')) return <h3 key={idx} className="mb-1.5 text-base font-semibold">{line.slice(3)}</h3>;
              if (line.startsWith('- ') || line.startsWith('* ')) return <p key={idx} className="ml-3 text-sm leading-relaxed">• {line.slice(2)}</p>;
              if (!line.trim()) return <div key={idx} className="h-3" />;
              return <p key={idx} className="text-sm leading-relaxed">{line.replace(/\*\*(.*?)\*\*/g, '$1')}</p>;
            })}
          </div>
        </div>
      </div>
    </div>
  );
}
