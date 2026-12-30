import { useState } from 'react';
import type { Lang } from '../../data/site';

function calcDiff(dobStr: string, refStr: string) {
  const dob = new Date(`${dobStr}T00:00:00`);
  const ref = new Date(`${refStr}T00:00:00`);
  if (Number.isNaN(dob.getTime()) || Number.isNaN(ref.getTime()) || ref < dob) return null;

  let years = ref.getFullYear() - dob.getFullYear();
  let months = ref.getMonth() - dob.getMonth();
  let days = ref.getDate() - dob.getDate();

  if (days < 0) {
    months--;
    const prevMonthLast = new Date(ref.getFullYear(), ref.getMonth(), 0).getDate();
    days += prevMonthLast;
  }
  if (months < 0) {
    years--;
    months += 12;
  }
  const totalDays = Math.floor((ref.getTime() - dob.getTime()) / (1000 * 60 * 60 * 24));
  const totalMonths = years * 12 + months;
  return { years, months, days, totalDays, totalMonths };
}

export function DateCalcTool({ lang }: { lang: Lang }) {
  const today = new Date().toISOString().slice(0, 10);
  const [dob, setDob] = useState('2005-05-15');
  const [cutoff, setCutoff] = useState(today);
  const [addDays, setAddDays] = useState('90');

  const diff = calcDiff(dob, cutoff);

  const shiftedDate = (() => {
    const base = new Date(`${cutoff}T00:00:00`);
    const n = Number(addDays);
    if (Number.isNaN(base.getTime()) || !Number.isFinite(n)) return '—';
    base.setDate(base.getDate() + Math.trunc(n));
    return base.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  })();

  return (
    <div className="mx-auto max-w-2xl space-y-5">
      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-6">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Date of Birth / Start Date' : 'పుట్టిన తేదీ / ప్రారంభ తేదీ'}
            </label>
            <input type="date" value={dob} onChange={(e) => setDob(e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50" />
          </div>
          <div>
            <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Exam Cutoff / Target Date' : 'కటాఫ్ / చివరి తేదీ'}
            </label>
            <input type="date" value={cutoff} onChange={(e) => setCutoff(e.target.value)} className="mt-1.5 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50" />
          </div>
        </div>

        {diff ? (
          <div className="mt-6 grid grid-cols-3 gap-3 border-t border-zinc-800/70 pt-6">
            <div className="rounded-xl border border-zinc-800 bg-zinc-950 p-4 text-center">
              <p className="font-mono text-3xl font-semibold text-emerald-400 tabular-nums">{diff.years}</p>
              <p className="mt-1 text-xs text-zinc-400">Years</p>
            </div>
            <div className="rounded-xl border border-zinc-800 bg-zinc-950 p-4 text-center">
              <p className="font-mono text-3xl font-semibold text-zinc-100 tabular-nums">{diff.months}</p>
              <p className="mt-1 text-xs text-zinc-400">Months</p>
            </div>
            <div className="rounded-xl border border-zinc-800 bg-zinc-950 p-4 text-center">
              <p className="font-mono text-3xl font-semibold text-zinc-100 tabular-nums">{diff.days}</p>
              <p className="mt-1 text-xs text-zinc-400">Days</p>
            </div>
          </div>
        ) : (
          <p className="mt-5 text-xs text-rose-400">Cutoff date must be on or after the start date.</p>
        )}

        {diff && (
          <p className="mt-4 text-center font-mono text-xs text-zinc-500 tabular-nums">
            Total: {diff.totalMonths.toLocaleString()} months · {diff.totalDays.toLocaleString()} days
          </p>
        )}
      </div>

      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-6">
        <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">Add / Subtract Days from Cutoff</p>
        <div className="mt-3 flex flex-wrap items-center gap-3">
          <input type="number" value={addDays} onChange={(e) => setAddDays(e.target.value)} className="h-10 w-32 rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none" />
          <span className="text-xs text-zinc-500">days →</span>
          <span className="font-mono text-sm font-semibold text-emerald-400">{shiftedDate}</span>
        </div>
      </div>
    </div>
  );
}
