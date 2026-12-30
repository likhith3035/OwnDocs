import { useState } from 'react';
import { Check, Copy, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';

export function TextUtilsTool({ lang }: { lang: Lang }) {
  const [text, setText] = useState('');
  const [copied, setCopied] = useState(false);

  const trimmed = text.trim();
  const words = trimmed ? trimmed.split(/\s+/).length : 0;
  const chars = text.length;
  const charsNoSpaces = text.replace(/\s+/g, '').length;
  const lines = text ? text.split('\n').length : 0;
  const readMin = Math.max(1, Math.ceil(words / 200));

  const copy = () => {
    navigator.clipboard?.writeText(text).then(() => {
      setCopied(true);
      setTimeout(() => setCopied(false), 1600);
    });
  };

  const toTitle = () =>
    setText(text.toLowerCase().replace(/\b\w/g, (m) => m.toUpperCase()));

  const cleanSpaces = () =>
    setText(
      text
        .split('\n')
        .map((l) => l.replace(/[ \t]+/g, ' ').trim())
        .filter((l, i, arr) => l !== '' || (i > 0 && arr[i - 1] !== ''))
        .join('\n')
        .trim(),
    );

  const dedupeLines = () =>
    setText(Array.from(new Set(text.split('\n'))).join('\n'));

  const sortLines = () =>
    setText(text.split('\n').sort((a, b) => a.localeCompare(b)).join('\n'));

  return (
    <div className="space-y-5">
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-5">
        {[
          ['Words', words],
          ['Characters', chars],
          ['No Spaces', charsNoSpaces],
          ['Lines', lines],
          ['Read Time', words ? `~${readMin} min` : '0 min'],
        ].map(([label, val]) => (
          <div key={String(label)} className="rounded-xl border border-zinc-800/90 bg-[#111113] px-4 py-3">
            <p className="font-mono text-lg font-semibold text-zinc-100 tabular-nums">{val}</p>
            <p className="text-[11px] text-zinc-500">{label}</p>
          </div>
        ))}
      </div>

      <textarea
        value={text}
        onChange={(e) => setText(e.target.value)}
        rows={11}
        placeholder={lang === 'en' ? 'Paste essays, resumes, SOPs, or lists here...' : 'ఇక్కడ టెక్స్ట్ పేస్ట్ చేయండి...'}
        className="w-full resize-y rounded-2xl border border-zinc-800/90 bg-[#111113] p-4 text-sm leading-relaxed text-zinc-100 placeholder:text-zinc-600 outline-none focus:border-emerald-500/50"
      />

      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap gap-1.5 text-xs">
          <button type="button" onClick={() => setText(text.toUpperCase())} className="rounded-full border border-zinc-800 bg-[#111113] px-3 py-1.5 text-zinc-300 hover:border-zinc-600">UPPERCASE</button>
          <button type="button" onClick={() => setText(text.toLowerCase())} className="rounded-full border border-zinc-800 bg-[#111113] px-3 py-1.5 text-zinc-300 hover:border-zinc-600">lowercase</button>
          <button type="button" onClick={toTitle} className="rounded-full border border-zinc-800 bg-[#111113] px-3 py-1.5 text-zinc-300 hover:border-zinc-600">Title Case</button>
          <button type="button" onClick={cleanSpaces} className="rounded-full border border-zinc-800 bg-[#111113] px-3 py-1.5 text-zinc-300 hover:border-zinc-600">Clean Spaces</button>
          <button type="button" onClick={dedupeLines} className="rounded-full border border-zinc-800 bg-[#111113] px-3 py-1.5 text-zinc-300 hover:border-zinc-600">Remove Dupes</button>
          <button type="button" onClick={sortLines} className="rounded-full border border-zinc-800 bg-[#111113] px-3 py-1.5 text-zinc-300 hover:border-zinc-600">Sort A–Z</button>
        </div>

        <div className="flex gap-2">
          <button type="button" onClick={() => setText('')} className="inline-flex h-9 items-center gap-1.5 rounded-full border border-zinc-800 px-3 text-xs text-zinc-400 hover:text-white"><Trash size={13} /> Clear</button>
          <button type="button" onClick={copy} className="inline-flex h-9 items-center gap-1.5 rounded-full bg-emerald-500 px-4 text-xs font-semibold text-zinc-950 hover:bg-emerald-400">
            {copied ? <Check size={14} weight="bold" /> : <Copy size={14} />}
            <span>{copied ? 'Copied' : 'Copy'}</span>
          </button>
        </div>
      </div>
    </div>
  );
}
