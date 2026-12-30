import { useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { DownloadSimple } from '@phosphor-icons/react';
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

export function TextToPdfTool({ lang }: { lang: Lang }) {
  const [title, setTitle] = useState('Document Notes');
  const [body, setBody] = useState(
    '# Heading Example\n\nWrite plain text, Markdown headings, or Telugu (తెలుగు) notes here.\n\n- Crisp A4 printable PDF\n- Full Unicode Telugu shaping\n- Zero server uploads',
  );
  const [busy, setBusy] = useState(false);

  const exportPdf = async () => {
    setBusy(true);
    try {
      // A4 at 150 DPI for crisp readable output & lean PDF size
      const W = 1240;
      const H = 1754;
      const marginX = 110;
      const marginTop = 120;
      const marginBottom = 110;
      const maxW = W - marginX * 2;

      const pages: HTMLCanvasElement[] = [];
      let canvas = document.createElement('canvas');
      canvas.width = W;
      canvas.height = H;
      let ctx = canvas.getContext('2d')!;
      ctx.fillStyle = '#ffffff';
      ctx.fillRect(0, 0, W, H);
      pages.push(canvas);
      let y = marginTop;

      const newPage = () => {
        canvas = document.createElement('canvas');
        canvas.width = W;
        canvas.height = H;
        ctx = canvas.getContext('2d')!;
        ctx.fillStyle = '#ffffff';
        ctx.fillRect(0, 0, W, H);
        pages.push(canvas);
        y = marginTop;
      };

      const rawLines = body.replace(/\r/g, '').split('\n');
      for (const raw of rawLines) {
        let text = raw.replace(/\*\*(.*?)\*\*/g, '$1').replace(/__(.*?)__/g, '$1');
        let font = '400 28px "Geist", "Noto Sans Telugu", sans-serif';
        let lineH = 42;
        let color = '#18181b';
        let spaceAfter = 6;

        if (text.startsWith('# ')) {
          text = text.slice(2);
          font = '700 44px "Geist", "Noto Sans Telugu", sans-serif';
          lineH = 58;
          spaceAfter = 14;
        } else if (text.startsWith('## ')) {
          text = text.slice(3);
          font = '600 34px "Geist", "Noto Sans Telugu", sans-serif';
          lineH = 48;
          spaceAfter = 10;
        } else if (text.startsWith('- ') || text.startsWith('* ')) {
          text = `• ${text.slice(2)}`;
        } else if (!text.trim()) {
          y += 18;
          continue;
        }

        ctx.font = font;
        ctx.fillStyle = color;
        ctx.textBaseline = 'top';
        const wrapped = wrapText(ctx, text, maxW);
        for (const wl of wrapped) {
          if (y + lineH > H - marginBottom) newPage();
          ctx.font = font;
          ctx.fillStyle = color;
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
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
      <div className="space-y-4 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
        <div>
          <label className="block text-[11px] font-mono uppercase tracking-wider text-zinc-500">
            {lang === 'en' ? 'Filename / Title' : 'ఫైల్ పేరు'}
          </label>
          <input
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            className="mt-1.5 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
          />
        </div>
        <div>
          <label className="block text-[11px] font-mono uppercase tracking-wider text-zinc-500">
            {lang === 'en' ? 'Text / Markdown (EN & తెలుగు)' : 'టెక్స్ట్ / మార్క్‌డౌన్'}
          </label>
          <textarea
            value={body}
            onChange={(e) => setBody(e.target.value)}
            rows={12}
            className="mt-1.5 w-full resize-y rounded-xl border border-zinc-800 bg-zinc-950 p-3 font-mono text-xs leading-relaxed text-zinc-100 outline-none focus:border-emerald-500/50"
          />
        </div>
        <button
          type="button"
          disabled={busy || !body.trim()}
          onClick={exportPdf}
          className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400 disabled:opacity-50"
        >
          <DownloadSimple size={16} weight="bold" />
          <span>{busy ? 'Generating PDF...' : lang === 'en' ? 'Download A4 PDF' : 'A4 PDF డౌన్‌లోడ్'}</span>
        </button>
      </div>

      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
        <p className="mb-3 font-mono text-[11px] uppercase tracking-wider text-zinc-500">Live Paper Preview</p>
        <div className="min-h-[380px] rounded-xl bg-white p-7 text-zinc-900 shadow-sm">
          {body.split('\n').map((line, idx) => {
            if (line.startsWith('# ')) return <h2 key={idx} className="mb-2 text-xl font-bold">{line.slice(2)}</h2>;
            if (line.startsWith('## ')) return <h3 key={idx} className="mb-1.5 text-base font-semibold">{line.slice(3)}</h3>;
            if (line.startsWith('- ') || line.startsWith('* ')) return <p key={idx} className="ml-3 text-sm leading-relaxed">• {line.slice(2)}</p>;
            if (!line.trim()) return <div key={idx} className="h-3" />;
            return <p key={idx} className="text-sm leading-relaxed">{line.replace(/\*\*(.*?)\*\*/g, '$1')}</p>;
          })}
        </div>
      </div>
    </div>
  );
}
