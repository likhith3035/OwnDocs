import { useEffect, useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { DownloadSimple } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { canvasToBlob, downloadBlob } from '../utils';

interface ResumeData {
  name: string;
  role: string;
  email: string;
  phone: string;
  location: string;
  links: string;
  summary: string;
  education: string;
  skills: string;
  projects: string;
  experience: string;
}

const DEFAULT_RESUME: ResumeData = {
  name: 'Your Full Name',
  role: 'Software Developer · B.Tech Final Year',
  email: 'you@example.com',
  phone: '+91 98765 43210',
  location: 'Hyderabad, India',
  links: 'github.com/username · portfolio.vercel.app',
  summary: 'Final-year engineering student focused on building fast, reliable mobile and web applications.',
  education: 'B.Tech in Computer Science (2023–2027) — Your College · CGPA: 8.2 / 10\nIntermediate MPC (2021–2023) — Your Junior College',
  skills: 'Kotlin, Jetpack Compose, TypeScript, React, Next.js, Python, SQL, Git',
  projects: 'Project One — Built an offline-first Android document studio used by students.\nProject Two — Developed a full-stack web dashboard with real-time updates.',
  experience: 'Software Intern — Company Name (May–July 2026)\n• Shipped production UI features and improved load speed.',
};

const STORAGE_KEY = 'owndocs_resume_draft_v1';

function wrapLines(ctx: CanvasRenderingContext2D, text: string, maxW: number): string[] {
  const words = text.split(/\s+/);
  const out: string[] = [];
  let line = '';
  for (const w of words) {
    const t = line ? `${line} ${w}` : w;
    if (ctx.measureText(t).width > maxW && line) {
      out.push(line);
      line = w;
    } else line = t;
  }
  if (line) out.push(line);
  return out.length ? out : [''];
}

export function ResumeBuilderTool({ lang }: { lang: Lang }) {
  const [data, setData] = useState<ResumeData>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      if (saved) return { ...DEFAULT_RESUME, ...JSON.parse(saved) };
    } catch {
      /* ignore */
    }
    return DEFAULT_RESUME;
  });
  const [accent, setAccent] = useState('#18181b');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
    } catch {
      /* ignore */
    }
  }, [data]);

  const set = (k: keyof ResumeData, v: string) => setData((prev) => ({ ...prev, [k]: v }));

  const exportPdf = async () => {
    setBusy(true);
    try {
      // Crisp A4 at 180 DPI
      const W = 1488;
      const H = 2105;
      const mx = 108;
      const maxW = W - mx * 2;
      const c = document.createElement('canvas');
      c.width = W;
      c.height = H;
      const ctx = c.getContext('2d')!;
      ctx.fillStyle = '#ffffff';
      ctx.fillRect(0, 0, W, H);
      ctx.textBaseline = 'top';

      let y = 104;
      // Header
      ctx.fillStyle = accent;
      ctx.font = '700 54px "Geist", "Noto Sans Telugu", sans-serif';
      ctx.fillText(data.name.trim() || 'Your Name', mx, y);
      y += 66;

      ctx.fillStyle = '#52525b';
      ctx.font = '500 28px "Geist", "Noto Sans Telugu", sans-serif';
      ctx.fillText(data.role.trim(), mx, y);
      y += 42;

      const meta = [data.email, data.phone, data.location, data.links].filter((s) => s.trim()).join('   ·   ');
      ctx.fillStyle = '#71717a';
      ctx.font = '400 21px "Geist", sans-serif';
      for (const ml of wrapLines(ctx, meta, maxW)) {
        ctx.fillText(ml, mx, y);
        y += 30;
      }

      y += 14;
      ctx.fillStyle = accent;
      ctx.fillRect(mx, y, maxW, 3);
      y += 34;

      const section = (title: string, content: string) => {
        if (!content.trim() || y > H - 120) return;
        ctx.fillStyle = accent;
        ctx.font = '700 22px "Geist", sans-serif';
        ctx.fillText(title.toUpperCase(), mx, y);
        y += 34;

        ctx.fillStyle = '#18181b';
        ctx.font = '400 23px "Geist", "Noto Sans Telugu", sans-serif';
        for (const raw of content.split('\n')) {
          if (!raw.trim()) { y += 10; continue; }
          for (const wl of wrapLines(ctx, raw, maxW)) {
            if (y > H - 90) break;
            ctx.fillText(wl, mx, y);
            y += 33;
          }
        }
        y += 24;
      };

      section('Summary', data.summary);
      section('Education', data.education);
      section('Skills', data.skills);
      section('Projects', data.projects);
      section('Experience', data.experience);

      const jpg = await canvasToBlob(c, 'image/jpeg', 0.92);
      const pdf = await PDFDocument.create();
      const emb = await pdf.embedJpg(new Uint8Array(await jpg.arrayBuffer()));
      const page = pdf.addPage([595.28, 841.89]);
      page.drawImage(emb, { x: 0, y: 0, width: 595.28, height: 841.89 });
      const out = await pdf.save();
      const safe = (data.name.trim() || 'resume').replace(/[^a-zA-Z0-9_-]+/g, '_');
      downloadBlob(new Blob([new Uint8Array(out)], { type: 'application/pdf' }), `${safe}_Resume.pdf`);
    } finally {
      setBusy(false);
    }
  };

  const inp = 'mt-1 h-9 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-xs text-zinc-100 outline-none focus:border-emerald-500/50';
  const ta = 'mt-1 w-full resize-y rounded-lg border border-zinc-800 bg-zinc-950 p-2.5 text-xs leading-relaxed text-zinc-100 outline-none focus:border-emerald-500/50';

  return (
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
      <div className="space-y-3 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
        <div className="flex items-center justify-between">
          <span className="font-mono text-[10px] uppercase tracking-wider text-emerald-400">Auto-saved locally</span>
          <div className="flex items-center gap-1.5">
            {['#18181b', '#0f766e', '#1d4ed8', '#166534'].map((c) => (
              <button key={c} type="button" onClick={() => setAccent(c)} style={{ backgroundColor: c }} className={`h-5 w-5 rounded-full border-2 ${accent === c ? 'border-white' : 'border-zinc-700'}`} aria-label={`Accent ${c}`} />
            ))}
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2.5">
          <div><label className="text-[11px] text-zinc-500">Full Name</label><input value={data.name} onChange={(e) => set('name', e.target.value)} className={inp} /></div>
          <div><label className="text-[11px] text-zinc-500">Title / Role</label><input value={data.role} onChange={(e) => set('role', e.target.value)} className={inp} /></div>
          <div><label className="text-[11px] text-zinc-500">Email</label><input value={data.email} onChange={(e) => set('email', e.target.value)} className={inp} /></div>
          <div><label className="text-[11px] text-zinc-500">Phone</label><input value={data.phone} onChange={(e) => set('phone', e.target.value)} className={inp} /></div>
          <div><label className="text-[11px] text-zinc-500">Location</label><input value={data.location} onChange={(e) => set('location', e.target.value)} className={inp} /></div>
          <div><label className="text-[11px] text-zinc-500">Links</label><input value={data.links} onChange={(e) => set('links', e.target.value)} className={inp} /></div>
        </div>

        <div><label className="text-[11px] text-zinc-500">Summary</label><textarea rows={2} value={data.summary} onChange={(e) => set('summary', e.target.value)} className={ta} /></div>
        <div><label className="text-[11px] text-zinc-500">Education</label><textarea rows={2} value={data.education} onChange={(e) => set('education', e.target.value)} className={ta} /></div>
        <div><label className="text-[11px] text-zinc-500">Skills</label><input value={data.skills} onChange={(e) => set('skills', e.target.value)} className={inp} /></div>
        <div><label className="text-[11px] text-zinc-500">Projects</label><textarea rows={3} value={data.projects} onChange={(e) => set('projects', e.target.value)} className={ta} /></div>
        <div><label className="text-[11px] text-zinc-500">Experience</label><textarea rows={2} value={data.experience} onChange={(e) => set('experience', e.target.value)} className={ta} /></div>

        <button type="button" disabled={busy} onClick={exportPdf} className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400">
          <DownloadSimple size={16} weight="bold" />
          <span>{busy ? 'Generating PDF...' : lang === 'en' ? 'Export ATS Resume PDF' : 'రెజ్యూమే PDF డౌన్‌లోడ్'}</span>
        </button>
      </div>

      {/* Live A4 Preview */}
      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 lg:col-span-6">
        <p className="mb-3 font-mono text-[11px] uppercase tracking-wider text-zinc-500">Live A4 Resume Preview</p>
        <div className="space-y-4 rounded-xl bg-white p-7 text-zinc-900 shadow-sm">
          <div style={{ borderColor: accent }} className="border-b-2 pb-3">
            <h2 style={{ color: accent }} className="text-2xl font-bold tracking-tight">{data.name}</h2>
            <p className="text-xs font-medium text-zinc-600">{data.role}</p>
            <p className="mt-1 text-[11px] text-zinc-500">
              {[data.email, data.phone, data.location, data.links].filter(Boolean).join(' · ')}
            </p>
          </div>
          {([['Summary', data.summary], ['Education', data.education], ['Skills', data.skills], ['Projects', data.projects], ['Experience', data.experience]] as const).map(([t, c]) =>
            c.trim() ? (
              <div key={t}>
                <h3 style={{ color: accent }} className="text-[11px] font-bold uppercase tracking-wider">{t}</h3>
                <p className="mt-1 whitespace-pre-wrap text-xs leading-relaxed text-zinc-800">{c}</p>
              </div>
            ) : null,
          )}
        </div>
      </div>
    </div>
  );
}
