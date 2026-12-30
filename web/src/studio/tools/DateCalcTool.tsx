import { useEffect, useMemo, useState } from 'react';
import {
  ArrowsLeftRight,
  CalendarBlank,
  Check,
  Clock,
  Copy,
  DownloadSimple,
  Flame,
  Plus,
  Sparkle,
  Trash,
  Users,
  X,
} from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import {
  applySeoMeta,
  findSeoRouteByPath,
  getPrimaryRouteForTool,
  SITE_ORIGIN,
} from '../../data/seoRoutes';
import { downloadBlob } from '../utils';
import {
  addDaysLocal,
  addYearsSafe,
  calcFlames,
  checkEligibility,
  compareGroup,
  exactDiff,
  FLAMES_META,
  formatDisplayDate,
  formatShortYMD,
  formatWeekday,
  getBirthFacts,
  getMilestones,
  getNextBirthday,
  getNextHalfBirthday,
  isLeapYear,
  parseLocalDate,
  renderCompareCardPng,
  renderFlamesCardPng,
  todayIsoLocal,
  workingDaysBetween,
  type FlameKey,
  type FlamesResult,
  type PersonInput,
} from './dateMath';

type TabId = 'my-age' | 'compare' | 'flames' | 'dates';

const COMPARE_STORAGE_KEY = 'owndocs_age_compare_v1';
const FLAMES_HISTORY_KEY = 'owndocs_flames_history_v1';

interface FlamesHistoryItem {
  id: string;
  nameA: string;
  nameB: string;
  key: FlameKey;
  at: string;
}

const DEFAULT_PEOPLE: PersonInput[] = [
  { id: 'p1', name: 'Aarav', dob: '1998-04-12' },
  { id: 'p2', name: 'Meera', dob: '2001-11-24' },
  { id: 'p3', name: 'Karthik', dob: '2005-05-15' },
];

const EXAM_PRESETS = [
  { id: 'ssc', label: 'SSC CGL (18–30)', min: 18, max: 30 },
  { id: 'upsc', label: 'UPSC (21–32)', min: 21, max: 32 },
  { id: 'rrb', label: 'Railways (18–33)', min: 18, max: 33 },
  { id: 'custom', label: 'Custom', min: 18, max: 28 },
];

function readInitialTab(): TabId {
  if (typeof window === 'undefined') return 'my-age';
  const t = new URLSearchParams(window.location.search).get('tab');
  if (t === 'compare' || t === 'flames' || t === 'dates' || t === 'my-age') return t;
  const routeTab = findSeoRouteByPath(window.location.pathname)?.tab;
  if (routeTab === 'compare' || routeTab === 'flames' || routeTab === 'dates' || routeTab === 'my-age') {
    return routeTab;
  }
  return 'my-age';
}

function loadSavedPeople(): PersonInput[] {
  try {
    const raw = localStorage.getItem(COMPARE_STORAGE_KEY);
    if (!raw) return DEFAULT_PEOPLE;
    const parsed = JSON.parse(raw);
    if (Array.isArray(parsed) && parsed.length >= 2) {
      return parsed.filter(
        (x): x is PersonInput =>
          typeof x?.id === 'string' && typeof x?.name === 'string' && typeof x?.dob === 'string',
      );
    }
  } catch {
    // ignore storage failures
  }
  return DEFAULT_PEOPLE;
}

function loadFlamesHistory(): FlamesHistoryItem[] {
  try {
    const raw = localStorage.getItem(FLAMES_HISTORY_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed.slice(0, 10) : [];
  } catch {
    return [];
  }
}

function newId(): string {
  return `p_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}`;
}

export function DateCalcTool({ lang }: { lang: Lang }) {
  const today = useMemo(() => todayIsoLocal(), []);
  const [tab, setTab] = useState<TabId>(readInitialTab);

  // Sync clean SEO slug for age tabs (/age-calculator, /age-comparison, /flames-calculator)
  useEffect(() => {
    const targetRoute =
      tab === 'compare'
        ? getPrimaryRouteForTool('age', 'compare')
        : tab === 'flames'
          ? getPrimaryRouteForTool('age', 'flames')
          : getPrimaryRouteForTool('age', 'my-age');
    if (!targetRoute) return;
    const nextUrl = tab === 'dates' ? '/age-calculator?tab=dates' : `/${targetRoute.slug}`;
    if (`${window.location.pathname}${window.location.search}` !== nextUrl) {
      window.history.replaceState({}, '', nextUrl);
    }
    applySeoMeta({
      title: targetRoute.title,
      description: targetRoute.description,
      canonicalUrl: `${SITE_ORIGIN}/${targetRoute.slug}`,
    });
  }, [tab]);

  const tabs: Array<{ id: TabId; icon: typeof CalendarBlank; en: string; te: string }> = [
    { id: 'my-age', icon: Clock, en: 'My Age & Live', te: 'నా వయస్సు' },
    { id: 'compare', icon: Users, en: 'Compare N People', te: 'N మంది పోలిక' },
    { id: 'flames', icon: Flame, en: 'FLAMES Match', te: 'FLAMES గేమ్' },
    { id: 'dates', icon: CalendarBlank, en: 'Date Math', te: 'తేదీ లెక్కింపు' },
  ];

  return (
    <div className="mx-auto max-w-4xl space-y-5">
      {/* Tab switcher */}
      <div className="flex flex-wrap gap-1.5 rounded-2xl border border-zinc-800/90 bg-[#111113] p-1.5">
        {tabs.map((item) => {
          const Icon = item.icon;
          const active = tab === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => setTab(item.id)}
              className={`inline-flex flex-1 min-w-[130px] items-center justify-center gap-2 rounded-xl px-3.5 py-2.5 text-xs font-medium transition-colors ${
                active
                  ? 'border border-emerald-500/40 bg-emerald-500/12 text-emerald-300'
                  : 'border border-transparent text-zinc-400 hover:bg-zinc-900 hover:text-zinc-200'
              }`}
            >
              <Icon size={15} weight={active ? 'fill' : 'regular'} />
              <span>{lang === 'en' ? item.en : item.te}</span>
            </button>
          );
        })}
      </div>

      {tab === 'my-age' && <MyAgeTab lang={lang} today={today} />}
      {tab === 'compare' && <CompareTab lang={lang} today={today} />}
      {tab === 'flames' && <FlamesTab lang={lang} />}
      {tab === 'dates' && <DateMathTab lang={lang} today={today} />}
    </div>
  );
}

/* ──────────────────────────────────────────────────────────────────────────
 * TAB 1: My Age, Live Counter, Milestones, Birth Facts & Exam Eligibility
 * ────────────────────────────────────────────────────────────────────────── */
function MyAgeTab({ lang, today }: { lang: Lang; today: string }) {
  const [dobStr, setDobStr] = useState('2005-05-15');
  const [birthTime, setBirthTime] = useState('');
  const [refStr, setRefStr] = useState(today);
  const [liveTick, setLiveTick] = useState(true);
  const [nowMs, setNowMs] = useState(() => Date.now());

  const [presetId, setPresetId] = useState('ssc');
  const [minAge, setMinAge] = useState(18);
  const [maxAge, setMaxAge] = useState(30);

  const isLiveToday = refStr === today && liveTick;

  useEffect(() => {
    if (!isLiveToday) return;
    const timer = window.setInterval(() => setNowMs(Date.now()), 1000);
    return () => window.clearInterval(timer);
  }, [isLiveToday]);

  const dob = useMemo(() => parseLocalDate(dobStr, birthTime), [dobStr, birthTime]);
  const ref = useMemo(() => parseLocalDate(refStr), [refStr]);

  const diff = useMemo(() => {
    if (!dob || !ref) return null;
    if (isLiveToday) {
      const now = new Date(nowMs);
      return exactDiff(dob, now, nowMs);
    }
    return exactDiff(dob, ref);
  }, [dob, ref, isLiveToday, nowMs]);

  const nextBday = useMemo(() => (dob && ref ? getNextBirthday(dob, ref) : null), [dob, ref]);
  const nextHalf = useMemo(() => (dob && ref ? getNextHalfBirthday(dob, ref) : null), [dob, ref]);
  const facts = useMemo(() => (dob ? getBirthFacts(dob) : null), [dob]);
  const milestones = useMemo(() => (dob && ref ? getMilestones(dob, ref) : []), [dob, ref]);
  const elig = useMemo(
    () => (dob && ref ? checkEligibility(dob, ref, minAge, maxAge) : null),
    [dob, ref, minAge, maxAge],
  );

  // Live HH:MM:SS inside the current day lived
  const liveClock = (() => {
    if (!diff) return null;
    const h = diff.totalHours % 24;
    const m = diff.totalMinutes % 60;
    const s = diff.totalSeconds % 60;
    return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  })();

  const applyPreset = (id: string) => {
    setPresetId(id);
    const p = EXAM_PRESETS.find((x) => x.id === id);
    if (p && id !== 'custom') {
      setMinAge(p.min);
      setMaxAge(p.max);
    }
  };

  return (
    <div className="space-y-4">
      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <div>
            <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Date of Birth' : 'పుట్టిన తేదీ'}
            </label>
            <input
              type="date"
              value={dobStr}
              onChange={(e) => setDobStr(e.target.value)}
              className="mt-1.5 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
          <div>
            <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Birth Time (optional)' : 'పుట్టిన సమయం'}
            </label>
            <input
              type="time"
              value={birthTime}
              onChange={(e) => setBirthTime(e.target.value)}
              className="mt-1.5 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
          <div>
            <div className="flex items-center justify-between">
              <label className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'As of Date' : 'కటాఫ్ తేదీ'}
              </label>
              {refStr !== today && (
                <button
                  type="button"
                  onClick={() => setRefStr(today)}
                  className="font-mono text-[10px] text-emerald-400 hover:underline"
                >
                  Today
                </button>
              )}
            </div>
            <input
              type="date"
              value={refStr}
              onChange={(e) => setRefStr(e.target.value)}
              className="mt-1.5 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
        </div>

        {diff ? (
          <>
            <div className="mt-6 grid grid-cols-3 gap-3 border-t border-zinc-800/70 pt-6">
              <StatTile value={String(diff.years)} label={lang === 'en' ? 'Years' : 'సంవత్సరాలు'} accent />
              <StatTile value={String(diff.months)} label={lang === 'en' ? 'Months' : 'నెలలు'} />
              <StatTile value={String(diff.days)} label={lang === 'en' ? 'Days' : 'రోజులు'} />
            </div>

            {refStr === today && (
              <div className="mt-3 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-zinc-800/80 bg-zinc-950 px-4 py-2.5">
                <div className="flex items-center gap-2">
                  <span
                    className={`h-1.5 w-1.5 rounded-full ${
                      liveTick ? 'animate-pulse bg-emerald-400' : 'bg-zinc-600'
                    }`}
                  />
                  <span className="font-mono text-[11px] uppercase tracking-wider text-zinc-400">
                    {lang === 'en' ? 'Even age live clock' : 'లైవ్ సమయం'}
                  </span>
                </div>
                <div className="flex items-center gap-3">
                  <span className="font-mono text-sm font-semibold text-emerald-300 tabular-nums">
                    {liveClock}
                  </span>
                  <button
                    type="button"
                    onClick={() => setLiveTick((v) => !v)}
                    className="rounded-md border border-zinc-800 px-2 py-0.5 font-mono text-[10px] text-zinc-400 hover:border-zinc-600 hover:text-zinc-200"
                  >
                    {liveTick ? 'Pause' : 'Live'}
                  </button>
                </div>
              </div>
            )}

            <div className="mt-3 grid grid-cols-2 gap-2.5 sm:grid-cols-3 lg:grid-cols-6">
              <MiniStat label="Months" value={diff.totalMonths.toLocaleString()} />
              <MiniStat label="Weeks" value={diff.totalWeeks.toLocaleString()} />
              <MiniStat label="Days" value={diff.totalDays.toLocaleString()} />
              <MiniStat label="Hours" value={diff.totalHours.toLocaleString()} />
              <MiniStat label="Minutes" value={diff.totalMinutes.toLocaleString()} />
              <MiniStat label="Seconds" value={diff.totalSeconds.toLocaleString()} />
            </div>
          </>
        ) : (
          <p className="mt-5 text-xs text-rose-400">
            {lang === 'en'
              ? 'Reference date must be on or after the date of birth.'
              : 'కటాఫ్ తేదీ పుట్టిన తేదీ తర్వాత ఉండాలి.'}
          </p>
        )}
      </div>

      {/* Next Birthday, Half-Birthday & Birth Facts */}
      {nextBday && nextHalf && facts && (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
          <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
            <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Next Birthday' : 'తదుపరి పుట్టినరోజు'}
            </p>
            <p className="mt-2 font-mono text-2xl font-semibold text-emerald-400 tabular-nums">
              {nextBday.isToday
                ? lang === 'en'
                  ? 'Today'
                  : 'ఈరోజే'
                : `${nextBday.daysLeft} ${lang === 'en' ? 'days' : 'రోజులు'}`}
            </p>
            <p className="mt-1 text-xs text-zinc-300">
              {formatDisplayDate(nextBday.date)} · {nextBday.weekday}
            </p>
            <p className="mt-1 font-mono text-[11px] text-zinc-500">
              Turning {nextBday.turningAge}
              {nextBday.adjustedForLeapDay ? ' · 28 Feb (non-leap yr)' : ''}
            </p>
          </div>

          <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
            <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Next Half-Birthday' : 'తదుపరి హాఫ్-బర్త్‌డే'}
            </p>
            <p className="mt-2 font-mono text-2xl font-semibold text-zinc-100 tabular-nums">
              {nextHalf.daysLeft === 0
                ? lang === 'en'
                  ? 'Today'
                  : 'ఈరోజే'
                : `${nextHalf.daysLeft} ${lang === 'en' ? 'days' : 'రోజులు'}`}
            </p>
            <p className="mt-1 text-xs text-zinc-300">
              {formatDisplayDate(nextHalf.date)} · {nextHalf.weekday}
            </p>
            <p className="mt-1 font-mono text-[11px] text-zinc-500">
              +6 months milestone
            </p>
          </div>

          <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
            <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Birth Facts' : 'పుట్టిన వివరాలు'}
            </p>
            <dl className="mt-2.5 space-y-1.5 text-xs">
              <div className="flex justify-between">
                <dt className="text-zinc-500">Day born</dt>
                <dd className="font-medium text-zinc-200">{facts.weekday}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-zinc-500">Zodiac</dt>
                <dd className="font-medium text-zinc-200">{facts.zodiac}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-zinc-500">Chinese year</dt>
                <dd className="font-medium text-zinc-200">{facts.chineseZodiac}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-zinc-500">Birthstone</dt>
                <dd className="font-medium text-zinc-200">{facts.birthstone}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-zinc-500">Birth year</dt>
                <dd className="font-mono text-[11px] text-emerald-400">
                  {facts.leapYear ? 'Leap year' : 'Common year'}
                </dd>
              </div>
            </dl>
          </div>
        </div>
      )}

      {/* Exam Eligibility Checker */}
      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Exam Age Eligibility Check' : 'పరీక్ష వయస్సు అర్హత'}
            </p>
            <p className="mt-0.5 text-xs text-zinc-400">
              {lang === 'en'
                ? 'Checks your exact age against the selected cutoff date above.'
                : 'పైన ఎంచుకున్న కటాఫ్ తేదీ నాటికి మీ అర్హతను తనిఖీ చేస్తుంది.'}
            </p>
          </div>
          <div className="flex flex-wrap gap-1.5">
            {EXAM_PRESETS.map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => applyPreset(p.id)}
                className={`rounded-lg border px-2.5 py-1 font-mono text-[10px] transition-colors ${
                  presetId === p.id
                    ? 'border-emerald-500/40 bg-emerald-500/12 text-emerald-300'
                    : 'border-zinc-800 text-zinc-400 hover:border-zinc-700 hover:text-zinc-200'
                }`}
              >
                {p.label}
              </button>
            ))}
          </div>
        </div>

        <div className="mt-4 flex flex-wrap items-end gap-3">
          <div>
            <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">Min Age</label>
            <input
              type="number"
              min={0}
              max={120}
              value={minAge}
              onChange={(e) => {
                setPresetId('custom');
                setMinAge(Math.max(0, Number(e.target.value) || 0));
              }}
              className="mt-1 h-10 w-24 rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
          <div>
            <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">Max Age</label>
            <input
              type="number"
              min={0}
              max={120}
              value={maxAge}
              onChange={(e) => {
                setPresetId('custom');
                setMaxAge(Math.max(0, Number(e.target.value) || 0));
              }}
              className="mt-1 h-10 w-24 rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
          {elig && (
            <div
              className={`flex-1 min-w-[220px] rounded-xl border px-4 py-2.5 text-xs ${
                elig.status === 'eligible'
                  ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                  : elig.status === 'too-young'
                    ? 'border-amber-500/40 bg-amber-500/10 text-amber-300'
                    : 'border-rose-500/40 bg-rose-500/10 text-rose-300'
              }`}
            >
              <span className="font-semibold">
                {elig.status === 'eligible'
                  ? lang === 'en'
                    ? 'Eligible'
                    : 'అర్హత ఉంది'
                  : elig.status === 'too-young'
                    ? lang === 'en'
                      ? 'Not yet eligible'
                      : 'ఇంకా అర్హత లేదు'
                    : lang === 'en'
                      ? 'Over max age'
                      : 'గరిష్ట వయస్సు దాటింది'}
              </span>
              <span className="ml-2 font-mono text-[11px] opacity-90">
                {elig.delta
                  ? elig.status === 'eligible'
                    ? `· ${formatShortYMD(elig.delta)} window left (until ${formatDisplayDate(elig.boundaryDate)})`
                    : elig.status === 'too-young'
                      ? `· Eligible in ${formatShortYMD(elig.delta)} (${formatDisplayDate(elig.boundaryDate)})`
                      : `· Exceeded by ${formatShortYMD(elig.delta)} (ended ${formatDisplayDate(elig.boundaryDate)})`
                  : ''}
              </span>
            </div>
          )}
        </div>
      </div>

      {/* Milestones */}
      {milestones.length > 0 && (
        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6">
          <div className="mb-3 flex items-center justify-between">
            <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Life Milestones' : 'ప్రధాన మైలురాళ్లు'}
            </p>
            <span className="font-mono text-[10px] text-zinc-500">{milestones.length} dates</span>
          </div>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-3">
            {milestones.map((m) => (
              <div
                key={m.id}
                className="flex items-center justify-between rounded-xl border border-zinc-800/80 bg-zinc-950 px-3.5 py-2.5"
              >
                <div>
                  <p className="text-xs font-medium text-zinc-200">{lang === 'en' ? m.labelEn : m.labelTe}</p>
                  <p className="font-mono text-[10px] text-zinc-500">{formatDisplayDate(m.date)}</p>
                </div>
                <span
                  className={`font-mono text-[10px] tabular-nums ${
                    m.isPast ? 'text-zinc-600' : 'text-emerald-400'
                  }`}
                >
                  {m.daysDelta === 0
                    ? 'Today'
                    : m.isPast
                      ? `${Math.abs(m.daysDelta).toLocaleString()}d ago`
                      : `in ${m.daysDelta.toLocaleString()}d`}
                </span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

/* ──────────────────────────────────────────────────────────────────────────
 * TAB 2: Compare N People (Leaderboard, Timeline, Matrix, Export)
 * ────────────────────────────────────────────────────────────────────────── */
function CompareTab({ lang, today }: { lang: Lang; today: string }) {
  const [people, setPeople] = useState<PersonInput[]>(loadSavedPeople);
  const [persist, setPersist] = useState(true);
  const [refStr, setRefStr] = useState(today);
  const [pairAId, setPairAId] = useState('');
  const [pairBId, setPairBId] = useState('');
  const [whenPersonId, setWhenPersonId] = useState('');
  const [whenTargetAge, setWhenTargetAge] = useState(30);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    if (!persist) return;
    try {
      localStorage.setItem(COMPARE_STORAGE_KEY, JSON.stringify(people));
    } catch {
      // ignore storage errors
    }
  }, [people, persist]);

  const ref = useMemo(() => parseLocalDate(refStr) ?? new Date(), [refStr]);
  const group = useMemo(() => compareGroup(people, ref), [people, ref]);

  const effectivePairA = group?.sorted.find((p) => p.id === pairAId) ?? group?.oldest ?? null;
  const effectivePairB =
    group?.sorted.find((p) => p.id === pairBId) ?? group?.youngest ?? null;

  const pairwiseDiff = useMemo(() => {
    if (!effectivePairA || !effectivePairB) return null;
    const first =
      effectivePairA.dobDate.getTime() <= effectivePairB.dobDate.getTime()
        ? effectivePairA
        : effectivePairB;
    const second = first.id === effectivePairA.id ? effectivePairB : effectivePairA;
    return { older: first, younger: second, diff: exactDiff(first.dobDate, second.dobDate) };
  }, [effectivePairA, effectivePairB]);

  const whenPerson = group?.sorted.find((p) => p.id === whenPersonId) ?? group?.youngest ?? null;
  const whenDate = useMemo(() => {
    if (!whenPerson) return null;
    return addYearsSafe(whenPerson.dobDate, Math.max(0, Math.min(150, whenTargetAge))).date;
  }, [whenPerson, whenTargetAge]);

  const addPerson = () => {
    setPeople((prev) => [...prev, { id: newId(), name: `Person ${prev.length + 1}`, dob: '2000-01-01' }]);
  };

  const updatePerson = (id: string, patch: Partial<PersonInput>) => {
    setPeople((prev) => prev.map((p) => (p.id === id ? { ...p, ...patch } : p)));
  };

  const removePerson = (id: string) => {
    setPeople((prev) => (prev.length <= 2 ? prev : prev.filter((p) => p.id !== id)));
  };

  const resetSample = () => {
    setPeople(DEFAULT_PEOPLE);
    localStorage.removeItem(COMPARE_STORAGE_KEY);
  };

  const copySummary = async () => {
    if (!group) return;
    const lines = [
      `Age Comparison (${group.sorted.length} people · as of ${formatDisplayDate(ref)})`,
      `Max span: ${formatShortYMD(group.maxSpan)} · Avg: ${formatShortYMD(group.averageAge)} · Median: ${formatShortYMD(group.medianAge)}`,
      '',
      ...group.sorted.map(
        (p) =>
          `#${p.rank} ${p.name} — ${formatDisplayDate(p.dobDate)} — ${formatShortYMD(p.age)}${p.rank === 1 ? ' (Oldest)' : ` (-${formatShortYMD(p.gapFromOldest)})`}`,
      ),
    ];
    await navigator.clipboard.writeText(lines.join('\n'));
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  };

  const exportCsv = () => {
    if (!group) return;
    const header = 'Rank,Name,DOB,Years,Months,Days,TotalDays,GapFromOldest';
    const rows = group.sorted.map(
      (p) =>
        `${p.rank},"${p.name.replace(/"/g, '""')}",${p.dob},${p.age.years},${p.age.months},${p.age.days},${p.age.totalDays},"${formatShortYMD(p.gapFromOldest)}"`,
    );
    const blob = new Blob([[header, ...rows].join('\n')], { type: 'text/csv;charset=utf-8' });
    downloadBlob(blob, 'owndocs_age_comparison.csv');
  };

  const exportPng = async () => {
    if (!group) return;
    const blob = await renderCompareCardPng(group, formatDisplayDate(ref));
    downloadBlob(blob, 'owndocs_age_comparison.png');
  };

  const birthSpanMs = group ? Math.max(1, group.maxBirthMs - group.minBirthMs) : 1;

  return (
    <div className="space-y-4">
      {/* Editable N-person list */}
      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? `Compare Any Number of People (${people.length})` : `ఎంతమందినైనా పోల్చండి (${people.length})`}
            </p>
            <p className="mt-0.5 text-xs text-zinc-400">
              {lang === 'en'
                ? 'Add family, friends, or teammates. Sorted automatically from oldest to youngest.'
                : 'కుటుంబ సభ్యులు లేదా స్నేహితులను జతచేసి వయస్సు తేడాను చూడండి.'}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <input
              type="date"
              value={refStr}
              onChange={(e) => setRefStr(e.target.value)}
              title="Reference date"
              className="h-9 rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 font-mono text-xs text-zinc-200 outline-none focus:border-emerald-500/50"
            />
            <button
              type="button"
              onClick={addPerson}
              className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-emerald-500/40 bg-emerald-500/12 px-3 text-xs font-medium text-emerald-300 hover:bg-emerald-500/20"
            >
              <Plus size={14} weight="bold" />
              <span>{lang === 'en' ? 'Add Person' : 'జతచేయి'}</span>
            </button>
          </div>
        </div>

        <div className="mt-4 space-y-2">
          {people.map((p, idx) => (
            <div key={p.id} className="flex flex-wrap items-center gap-2 sm:flex-nowrap">
              <span className="w-6 shrink-0 font-mono text-[11px] text-zinc-600 tabular-nums">
                {idx + 1}.
              </span>
              <input
                type="text"
                value={p.name}
                placeholder={`Person ${idx + 1}`}
                onChange={(e) => updatePerson(p.id, { name: e.target.value })}
                className="h-10 min-w-[140px] flex-1 rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
              />
              <input
                type="date"
                value={p.dob}
                onChange={(e) => updatePerson(p.id, { dob: e.target.value })}
                className="h-10 w-44 rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-xs text-zinc-100 outline-none focus:border-emerald-500/50"
              />
              <button
                type="button"
                disabled={people.length <= 2}
                onClick={() => removePerson(p.id)}
                title="Remove"
                className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-lg border border-zinc-800 text-zinc-500 hover:border-rose-500/40 hover:text-rose-400 disabled:opacity-30"
              >
                <Trash size={14} />
              </button>
            </div>
          ))}
        </div>

        <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-zinc-800/70 pt-3">
          <label className="flex cursor-pointer items-center gap-2 text-xs text-zinc-400">
            <input
              type="checkbox"
              checked={persist}
              onChange={(e) => setPersist(e.target.checked)}
              className="accent-emerald-500"
            />
            <span>{lang === 'en' ? 'Save list in this browser (private localStorage)' : 'ఈ బ్రౌజర్‌లో జాబితా సేవ్ చేయండి'}</span>
          </label>
          <button
            type="button"
            onClick={resetSample}
            className="font-mono text-[11px] text-zinc-500 hover:text-zinc-300"
          >
            Reset sample
          </button>
        </div>
      </div>

      {group && (
        <>
          {/* Group Stats */}
          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
              <p className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">Max Age Span</p>
              <p className="mt-1.5 font-mono text-xl font-semibold text-emerald-400 tabular-nums">
                {formatShortYMD(group.maxSpan)}
              </p>
              <p className="mt-0.5 text-[11px] text-zinc-500 tabular-nums">
                {group.maxSpan.totalDays.toLocaleString()} days apart
              </p>
            </div>
            <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
              <p className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">Oldest</p>
              <p className="mt-1.5 truncate text-base font-semibold text-zinc-100">{group.oldest.name}</p>
              <p className="mt-0.5 font-mono text-[11px] text-zinc-500">{formatShortYMD(group.oldest.age)}</p>
            </div>
            <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
              <p className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">Average Age</p>
              <p className="mt-1.5 font-mono text-xl font-semibold text-zinc-100 tabular-nums">
                {formatShortYMD(group.averageAge)}
              </p>
              <p className="mt-0.5 text-[11px] text-zinc-500">{group.sorted.length} people</p>
            </div>
            <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-4">
              <p className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">Median Age</p>
              <p className="mt-1.5 font-mono text-xl font-semibold text-zinc-100 tabular-nums">
                {formatShortYMD(group.medianAge)}
              </p>
              <p className="mt-0.5 text-[11px] text-zinc-500">Middle rank</p>
            </div>
          </div>

          {/* Ranked Leaderboard + Birth-order Timeline */}
          <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6">
            <div className="flex flex-wrap items-center justify-between gap-2 pb-3">
              <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Ranked Oldest → Youngest' : 'పెద్దవారు → చిన్నవారు'}
              </p>
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={copySummary}
                  className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-[11px] text-zinc-300 hover:border-zinc-600"
                >
                  {copied ? <Check size={13} className="text-emerald-400" /> : <Copy size={13} />}
                  <span>{copied ? 'Copied' : 'Copy'}</span>
                </button>
                <button
                  type="button"
                  onClick={exportCsv}
                  className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-[11px] text-zinc-300 hover:border-zinc-600"
                >
                  <DownloadSimple size={13} />
                  <span>CSV</span>
                </button>
                <button
                  type="button"
                  onClick={exportPng}
                  className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-emerald-500/40 bg-emerald-500/10 px-3 text-[11px] font-medium text-emerald-300 hover:bg-emerald-500/20"
                >
                  <DownloadSimple size={13} />
                  <span>PNG Card</span>
                </button>
              </div>
            </div>

            <div className="space-y-2">
              {group.sorted.map((p) => {
                const posPct = ((p.dobDate.getTime() - group.minBirthMs) / birthSpanMs) * 100;
                return (
                  <div
                    key={p.id}
                    className="rounded-xl border border-zinc-800/80 bg-zinc-950 p-3.5"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-3 min-w-0">
                        <span
                          className={`inline-flex h-6 w-7 shrink-0 items-center justify-center rounded-md font-mono text-[11px] font-semibold ${
                            p.rank === 1
                              ? 'bg-emerald-500/15 text-emerald-400'
                              : 'bg-zinc-900 text-zinc-400'
                          }`}
                        >
                          #{p.rank}
                        </span>
                        <div className="min-w-0">
                          <p className="truncate text-sm font-medium text-zinc-100">{p.name}</p>
                          <p className="font-mono text-[11px] text-zinc-500">
                            {formatDisplayDate(p.dobDate)} · {p.age.totalDays.toLocaleString()} days lived
                          </p>
                        </div>
                      </div>
                      <div className="text-right">
                        <p className="font-mono text-sm font-semibold text-emerald-400 tabular-nums">
                          {formatShortYMD(p.age)}
                        </p>
                        <p className="font-mono text-[10px] text-zinc-500 tabular-nums">
                          {p.rank === 1 ? 'Oldest' : `${formatShortYMD(p.gapFromOldest)} younger`}
                        </p>
                      </div>
                    </div>
                    {/* Proportional timeline track */}
                    <div className="relative mt-2.5 h-1.5 w-full rounded-full bg-zinc-900">
                      <span
                        style={{ left: `${Math.min(100, Math.max(0, posPct))}%` }}
                        className={`absolute top-1/2 h-2.5 w-2.5 -translate-x-1/2 -translate-y-1/2 rounded-full border border-[#0A0A0C] ${
                          p.rank === 1 ? 'bg-emerald-400' : 'bg-zinc-300'
                        }`}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
            <div className="mt-2 flex justify-between font-mono text-[10px] text-zinc-600">
              <span>{group.oldest.dobDate.getFullYear()} (Oldest)</span>
              <span>Birth order timeline</span>
              <span>{group.youngest.dobDate.getFullYear()} (Youngest)</span>
            </div>
          </div>

          {/* Pairwise Gap Picker + Compact Matrix */}
          <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6 space-y-4">
            <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Exact Gap Between Any Two People' : 'ఇద్దరి మధ్య ఖచ్చితమైన వయస్సు తేడా'}
            </p>
            <div className="flex flex-wrap items-center gap-3">
              <select
                value={effectivePairA?.id ?? ''}
                onChange={(e) => setPairAId(e.target.value)}
                className="h-10 rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-xs text-zinc-100 outline-none focus:border-emerald-500/50"
              >
                {group.sorted.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.name}
                  </option>
                ))}
              </select>
              <span className="font-mono text-xs text-zinc-500">vs</span>
              <select
                value={effectivePairB?.id ?? ''}
                onChange={(e) => setPairBId(e.target.value)}
                className="h-10 rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-xs text-zinc-100 outline-none focus:border-emerald-500/50"
              >
                {group.sorted.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.name}
                  </option>
                ))}
              </select>
              {pairwiseDiff?.diff && (
                <div className="rounded-lg border border-zinc-800 bg-zinc-950 px-3.5 py-2 font-mono text-xs text-zinc-200 tabular-nums">
                  {pairwiseDiff.older.id === pairwiseDiff.younger.id ? (
                    <span>Same person</span>
                  ) : (
                    <>
                      <span className="text-emerald-400 font-semibold">
                        {formatShortYMD(pairwiseDiff.diff)}
                      </span>
                      <span className="ml-2 text-zinc-500">
                        ({pairwiseDiff.diff.totalDays.toLocaleString()}d · {pairwiseDiff.older.name} is older)
                      </span>
                    </>
                  )}
                </div>
              )}
            </div>

            {/* Compact matrix for groups <= 6 */}
            {group.sorted.length <= 6 && (
              <div className="overflow-x-auto">
                <table className="w-full min-w-[420px] border-collapse font-mono text-[11px]">
                  <thead>
                    <tr>
                      <th className="border border-zinc-800/80 bg-zinc-950 p-2 text-left text-zinc-500">Gap</th>
                      {group.sorted.map((col) => (
                        <th key={col.id} className="border border-zinc-800/80 bg-zinc-950 p-2 text-center text-zinc-300">
                          {col.name.slice(0, 10)}
                        </th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {group.sorted.map((row) => (
                      <tr key={row.id}>
                        <td className="border border-zinc-800/80 bg-zinc-950 p-2 font-medium text-zinc-300">
                          {row.name.slice(0, 10)}
                        </td>
                        {group.sorted.map((col) => {
                          if (row.id === col.id) {
                            return (
                              <td key={col.id} className="border border-zinc-800/80 p-2 text-center text-zinc-700">
                                —
                              </td>
                            );
                          }
                          const d =
                            row.dobDate.getTime() <= col.dobDate.getTime()
                              ? exactDiff(row.dobDate, col.dobDate)
                              : exactDiff(col.dobDate, row.dobDate);
                          return (
                            <td
                              key={col.id}
                              className="border border-zinc-800/80 p-2 text-center text-zinc-300 tabular-nums"
                            >
                              {d ? formatShortYMD(d) : '—'}
                            </td>
                          );
                        })}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* "When X turns Y" */}
          {whenPerson && whenDate && (
            <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6">
              <div className="flex flex-wrap items-center gap-2 text-xs text-zinc-300">
                <span className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">When</span>
                <select
                  value={whenPerson.id}
                  onChange={(e) => setWhenPersonId(e.target.value)}
                  className="h-9 rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 text-xs text-zinc-100 outline-none"
                >
                  {group.sorted.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name}
                    </option>
                  ))}
                </select>
                <span className="text-zinc-500">turns</span>
                <input
                  type="number"
                  min={1}
                  max={120}
                  value={whenTargetAge}
                  onChange={(e) => setWhenTargetAge(Math.max(1, Number(e.target.value) || 1))}
                  className="h-9 w-20 rounded-lg border border-zinc-800 bg-zinc-950 px-2.5 font-mono text-xs text-zinc-100 outline-none"
                />
                <span className="font-mono text-emerald-400">({formatDisplayDate(whenDate)})</span>
              </div>
              <div className="mt-4 grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-3">
                {group.sorted.map((p) => {
                  const ageThen = exactDiff(p.dobDate, whenDate);
                  return (
                    <div
                      key={p.id}
                      className="flex items-center justify-between rounded-xl border border-zinc-800/80 bg-zinc-950 px-3.5 py-2.5 text-xs"
                    >
                      <span className="truncate text-zinc-200">{p.name}</span>
                      <span className="font-mono text-zinc-400 tabular-nums">
                        {ageThen ? formatShortYMD(ageThen) : 'Not born yet'}
                      </span>
                    </div>
                  );
                })}
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}

/* ──────────────────────────────────────────────────────────────────────────
 * TAB 3: FLAMES & Name Match (Single + 1-vs-Many + History + PNG Card)
 * ────────────────────────────────────────────────────────────────────────── */
function FlamesTab({ lang }: { lang: Lang }) {
  const [mode, setMode] = useState<'pair' | 'multi'>('pair');
  const [nameA, setNameA] = useState('Aarav');
  const [nameB, setNameB] = useState('Meera');
  const [multiList, setMultiList] = useState('Meera\nAnanya\nKavya\nRohan');
  const [history, setHistory] = useState<FlamesHistoryItem[]>(loadFlamesHistory);
  const [copied, setCopied] = useState(false);

  const pairResult = useMemo(() => calcFlames(nameA, nameB), [nameA, nameB]);

  const multiResults = useMemo(() => {
    const names = multiList
      .split('\n')
      .map((s) => s.trim())
      .filter(Boolean);
    return names
      .map((target) => ({ target, res: calcFlames(nameA, target) }))
      .filter((x): x is { target: string; res: FlamesResult } => x.res !== null);
  }, [nameA, multiList]);

  const saveToHistory = () => {
    if (!pairResult) return;
    const entry: FlamesHistoryItem = {
      id: newId(),
      nameA: nameA.trim(),
      nameB: nameB.trim(),
      key: pairResult.key,
      at: new Date().toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' }),
    };
    const next = [
      entry,
      ...history.filter(
        (h) =>
          !(
            h.nameA.toLowerCase() === entry.nameA.toLowerCase() &&
            h.nameB.toLowerCase() === entry.nameB.toLowerCase()
          ),
      ),
    ].slice(0, 10);
    setHistory(next);
    try {
      localStorage.setItem(FLAMES_HISTORY_KEY, JSON.stringify(next));
    } catch {
      // ignore storage errors
    }
  };

  const clearHistory = () => {
    setHistory([]);
    localStorage.removeItem(FLAMES_HISTORY_KEY);
  };

  const swapNames = () => {
    setNameA(nameB);
    setNameB(nameA);
  };

  const exportPng = async (a = nameA, b = nameB, res = pairResult) => {
    if (!res) return;
    const blob = await renderFlamesCardPng(a, b, res);
    downloadBlob(blob, `owndocs_flames_${res.labelEn.toLowerCase()}.png`);
  };

  const copyResult = async () => {
    if (!pairResult) return;
    await navigator.clipboard.writeText(
      `FLAMES: ${nameA.trim()} x ${nameB.trim()} = ${pairResult.key} (${pairResult.labelEn}) · ${pairResult.remainingCount} letters left`,
    );
    setCopied(true);
    setTimeout(() => setCopied(false), 1600);
  };

  return (
    <div className="space-y-4">
      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              {lang === 'en' ? 'Classic FLAMES · For Fun Only' : 'క్లాసిక్ FLAMES గేమ్ · సరదా కోసం'}
            </p>
            <p className="mt-0.5 text-xs text-zinc-400">
              {lang === 'en'
                ? 'Cancels shared letters 1-to-1 and steps through F·L·A·M·E·S locally.'
                : 'రెండు పేర్లలో ఉన్న సమాన అక్షరాలను తొలగించి FLAMES లెక్కిస్తుంది.'}
            </p>
          </div>
          <div className="flex rounded-lg border border-zinc-800 bg-zinc-950 p-0.5 font-mono text-[11px]">
            <button
              type="button"
              onClick={() => setMode('pair')}
              className={`rounded-md px-3 py-1 ${
                mode === 'pair' ? 'bg-zinc-800 text-zinc-100' : 'text-zinc-500 hover:text-zinc-300'
              }`}
            >
              Pair
            </button>
            <button
              type="button"
              onClick={() => setMode('multi')}
              className={`rounded-md px-3 py-1 ${
                mode === 'multi' ? 'bg-zinc-800 text-zinc-100' : 'text-zinc-500 hover:text-zinc-300'
              }`}
            >
              1 vs Many
            </button>
          </div>
        </div>

        {mode === 'pair' ? (
          <>
            <div className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-end">
              <div className="flex-1">
                <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">Name 1</label>
                <input
                  type="text"
                  value={nameA}
                  onChange={(e) => setNameA(e.target.value)}
                  placeholder="Enter first name"
                  className="mt-1 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                />
              </div>
              <button
                type="button"
                onClick={swapNames}
                title="Swap names"
                className="inline-flex h-11 w-11 shrink-0 items-center justify-center self-center rounded-lg border border-zinc-800 bg-zinc-950 text-zinc-400 hover:border-zinc-600 hover:text-zinc-100 sm:self-end"
              >
                <ArrowsLeftRight size={16} />
              </button>
              <div className="flex-1">
                <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">Name 2</label>
                <input
                  type="text"
                  value={nameB}
                  onChange={(e) => setNameB(e.target.value)}
                  placeholder="Enter second name"
                  className="mt-1 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                />
              </div>
            </div>

            {pairResult && (
              <div className="mt-6 space-y-4 border-t border-zinc-800/70 pt-6">
                {/* Matte Result Card */}
                <div
                  className="rounded-2xl border bg-zinc-950 p-6 text-center"
                  style={{ borderColor: `${pairResult.accentHex}55` }}
                >
                  <div
                    className="mx-auto flex h-20 w-20 items-center justify-center rounded-full border-2 font-mono text-4xl font-bold"
                    style={{ borderColor: pairResult.accentHex, color: pairResult.accentHex }}
                  >
                    {pairResult.key}
                  </div>
                  <p className="mt-4 text-2xl font-semibold tracking-tight text-zinc-50">
                    {lang === 'en' ? pairResult.labelEn : pairResult.labelTe}
                  </p>
                  <p className="mx-auto mt-1 max-w-md text-xs text-zinc-400">
                    {pairResult.isIdenticalLetters
                      ? 'Both names have the exact same letters (0 left) — defaulted to Friends.'
                      : lang === 'en'
                        ? pairResult.noteEn
                        : pairResult.noteTe}
                  </p>
                  <div className="mt-5 flex flex-wrap items-center justify-center gap-2">
                    <button
                      type="button"
                      onClick={saveToHistory}
                      className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-zinc-800 bg-[#111113] px-3 text-xs text-zinc-300 hover:border-zinc-600"
                    >
                      <Sparkle size={13} />
                      <span>Save to history</span>
                    </button>
                    <button
                      type="button"
                      onClick={copyResult}
                      className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-zinc-800 bg-[#111113] px-3 text-xs text-zinc-300 hover:border-zinc-600"
                    >
                      {copied ? <Check size={13} className="text-emerald-400" /> : <Copy size={13} />}
                      <span>{copied ? 'Copied' : 'Copy'}</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => exportPng()}
                      className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-emerald-500/40 bg-emerald-500/12 px-3 text-xs font-medium text-emerald-300 hover:bg-emerald-500/20"
                    >
                      <DownloadSimple size={13} />
                      <span>PNG Card</span>
                    </button>
                  </div>
                </div>

                {/* Transparent cancellation breakdown */}
                <div className="rounded-xl border border-zinc-800/80 bg-zinc-950 p-4 space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2 font-mono text-[11px] text-zinc-400">
                    <span>STEP-BY-STEP CANCELLATION</span>
                    <span>
                      {pairResult.cancelledPairs} cancelled pair(s) ·{' '}
                      <strong className="text-emerald-400">{pairResult.remainingCount} remaining</strong>
                    </span>
                  </div>
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    <div>
                      <p className="mb-1.5 font-mono text-[10px] text-zinc-500">{nameA.trim() || 'Name 1'}</p>
                      <div className="flex flex-wrap gap-1.5">
                        {pairResult.tokensA.map((t, i) => (
                          <span
                            key={`a-${i}`}
                            className={`inline-flex h-7 w-7 items-center justify-center rounded-md border font-mono text-xs font-semibold ${
                              t.cancelled
                                ? 'border-zinc-800 bg-zinc-900/50 text-zinc-600 line-through'
                                : 'border-emerald-500/35 bg-emerald-500/10 text-emerald-300'
                            }`}
                          >
                            {t.char}
                          </span>
                        ))}
                      </div>
                    </div>
                    <div>
                      <p className="mb-1.5 font-mono text-[10px] text-zinc-500">{nameB.trim() || 'Name 2'}</p>
                      <div className="flex flex-wrap gap-1.5">
                        {pairResult.tokensB.map((t, i) => (
                          <span
                            key={`b-${i}`}
                            className={`inline-flex h-7 w-7 items-center justify-center rounded-md border font-mono text-xs font-semibold ${
                              t.cancelled
                                ? 'border-zinc-800 bg-zinc-900/50 text-zinc-600 line-through'
                                : 'border-emerald-500/35 bg-emerald-500/10 text-emerald-300'
                            }`}
                          >
                            {t.char}
                          </span>
                        ))}
                      </div>
                    </div>
                  </div>

                  {pairResult.steps.length > 0 && (
                    <div className="border-t border-zinc-800/70 pt-3">
                      <p className="mb-2 font-mono text-[10px] uppercase tracking-wider text-zinc-500">
                        Elimination sequence (step = {pairResult.remainingCount})
                      </p>
                      <div className="flex flex-wrap gap-2">
                        {pairResult.steps.map((s, idx) => (
                          <div
                            key={idx}
                            className="inline-flex items-center gap-1 rounded-lg border border-zinc-800 bg-[#111113] px-2.5 py-1 font-mono text-[11px]"
                          >
                            {s.before.map((ch) => (
                              <span
                                key={ch}
                                className={
                                  ch === s.removed ? 'text-rose-400 line-through' : 'text-zinc-300'
                                }
                              >
                                {ch}
                              </span>
                            ))}
                          </div>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              </div>
            )}
          </>
        ) : (
          /* 1 vs Many Mode */
          <div className="mt-4 space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">
                  Base Name
                </label>
                <input
                  type="text"
                  value={nameA}
                  onChange={(e) => setNameA(e.target.value)}
                  className="mt-1 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                />
              </div>
              <div>
                <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">
                  Compare Against (one per line)
                </label>
                <textarea
                  rows={4}
                  value={multiList}
                  onChange={(e) => setMultiList(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-zinc-800 bg-zinc-950 p-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                />
              </div>
            </div>

            {multiResults.length > 0 && (
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                {multiResults.map(({ target, res }) => (
                  <div
                    key={target}
                    className="flex items-center justify-between rounded-xl border border-zinc-800 bg-zinc-950 px-4 py-3"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium text-zinc-100">
                        {nameA.trim()} × {target}
                      </p>
                      <p className="font-mono text-[10px] text-zinc-500">
                        {res.remainingCount} letters left · {res.cancelledPairs} cancelled
                      </p>
                    </div>
                    <div className="flex items-center gap-2 shrink-0">
                      <span
                        className="rounded-md border px-2 py-1 font-mono text-[11px] font-semibold"
                        style={{
                          borderColor: `${res.accentHex}55`,
                          color: res.accentHex,
                          backgroundColor: `${res.accentHex}14`,
                        }}
                      >
                        {res.key} · {res.labelEn}
                      </span>
                      <button
                        type="button"
                        onClick={() => exportPng(nameA, target, res)}
                        title="Save PNG card"
                        className="inline-flex h-7 w-7 items-center justify-center rounded-md border border-zinc-800 text-zinc-400 hover:border-zinc-600 hover:text-zinc-100"
                      >
                        <DownloadSimple size={13} />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>

      {/* Saved FLAMES History */}
      {history.length > 0 && (
        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
          <div className="mb-3 flex items-center justify-between">
            <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
              Recent Local Checks ({history.length})
            </p>
            <button
              type="button"
              onClick={clearHistory}
              className="inline-flex items-center gap-1 font-mono text-[10px] text-zinc-500 hover:text-rose-400"
            >
              <X size={11} /> Clear
            </button>
          </div>
          <div className="flex flex-wrap gap-2">
            {history.map((h) => {
              const meta = FLAMES_META[h.key];
              return (
                <button
                  key={h.id}
                  type="button"
                  onClick={() => {
                    setMode('pair');
                    setNameA(h.nameA);
                    setNameB(h.nameB);
                  }}
                  className="inline-flex items-center gap-2 rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-1.5 text-xs text-zinc-300 hover:border-zinc-600"
                >
                  <span>
                    {h.nameA} × {h.nameB}
                  </span>
                  <span className="font-mono text-[11px] font-semibold" style={{ color: meta.accentHex }}>
                    {h.key}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}

/* ──────────────────────────────────────────────────────────────────────────
 * TAB 4: Date Math, Working Days, Retirement & Leap Year Checker
 * ────────────────────────────────────────────────────────────────────────── */
function DateMathTab({ lang, today }: { lang: Lang; today: string }) {
  const [baseStr, setBaseStr] = useState(today);
  const [shiftDays, setShiftDays] = useState('90');

  const [workStartStr, setWorkStartStr] = useState(today);
  const [workEndStr, setWorkEndStr] = useState(() => {
    const d = addDaysLocal(new Date(), 30);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  });
  const [excludeSat, setExcludeSat] = useState(true);
  const [holidays, setHolidays] = useState('0');

  const [retDobStr, setRetDobStr] = useState('2000-01-01');
  const [targetAge, setTargetAge] = useState(60);

  const [leapYearInput, setLeapYearInput] = useState(String(new Date().getFullYear()));

  const shifted = useMemo(() => {
    const base = parseLocalDate(baseStr);
    const n = Number(shiftDays);
    if (!base || !Number.isFinite(n)) return null;
    return addDaysLocal(base, n);
  }, [baseStr, shiftDays]);

  const workStats = useMemo(() => {
    const s = parseLocalDate(workStartStr);
    const e = parseLocalDate(workEndStr);
    if (!s || !e) return null;
    return workingDaysBetween(s, e, excludeSat, Number(holidays) || 0);
  }, [workStartStr, workEndStr, excludeSat, holidays]);

  const workDuration = useMemo(() => {
    const s = parseLocalDate(workStartStr);
    const e = parseLocalDate(workEndStr);
    return s && e ? exactDiff(s, e) : null;
  }, [workStartStr, workEndStr]);

  const retirement = useMemo(() => {
    const dob = parseLocalDate(retDobStr);
    if (!dob) return null;
    const reached = addYearsSafe(dob, Math.max(0, Math.min(150, targetAge)));
    const todayDate = parseLocalDate(today) ?? new Date();
    const diffMs = reached.date.getTime() - todayDate.getTime();
    const daysDelta = Math.round(diffMs / 86_400_000);
    return { ...reached, daysDelta };
  }, [retDobStr, targetAge, today]);

  const leapInfo = useMemo(() => {
    const y = Math.trunc(Number(leapYearInput));
    if (!Number.isFinite(y) || y < 1 || y > 9999) return null;
    const leap = isLeapYear(y);
    let next = y + 1;
    while (!isLeapYear(next)) next++;
    return { year: y, leap, next };
  }, [leapYearInput]);

  return (
    <div className="space-y-4">
      {/* Add / Subtract Days */}
      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6">
        <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
          {lang === 'en' ? 'Add / Subtract Days' : 'రోజులు కలపండి / తీసివేయండి'}
        </p>
        <div className="mt-3 flex flex-wrap items-center gap-3">
          <input
            type="date"
            value={baseStr}
            onChange={(e) => setBaseStr(e.target.value)}
            className="h-10 rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-xs text-zinc-100 outline-none focus:border-emerald-500/50"
          />
          <input
            type="number"
            value={shiftDays}
            onChange={(e) => setShiftDays(e.target.value)}
            className="h-10 w-28 rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
          />
          <span className="text-xs text-zinc-500">days →</span>
          <span className="font-mono text-sm font-semibold text-emerald-400">
            {shifted ? `${formatDisplayDate(shifted)} (${formatWeekday(shifted)})` : '—'}
          </span>
        </div>
        <div className="mt-3 flex flex-wrap gap-1.5">
          {[-30, 30, 90, 180, 365].map((n) => (
            <button
              key={n}
              type="button"
              onClick={() => setShiftDays(String(n))}
              className="rounded-md border border-zinc-800 bg-zinc-950 px-2.5 py-1 font-mono text-[10px] text-zinc-400 hover:border-zinc-600 hover:text-zinc-200"
            >
              {n > 0 ? `+${n}` : n}d
            </button>
          ))}
        </div>
      </div>

      {/* Working Days + Date Duration */}
      <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 md:p-6">
        <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
          {lang === 'en' ? 'Date Duration & Working Days' : 'పని దినాల లెక్కింపు'}
        </p>
        <div className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-3">
          <div>
            <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">Start</label>
            <input
              type="date"
              value={workStartStr}
              onChange={(e) => setWorkStartStr(e.target.value)}
              className="mt-1 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-xs text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
          <div>
            <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">End</label>
            <input
              type="date"
              value={workEndStr}
              onChange={(e) => setWorkEndStr(e.target.value)}
              className="mt-1 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-xs text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
          <div>
            <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500">Extra Holidays</label>
            <input
              type="number"
              min={0}
              value={holidays}
              onChange={(e) => setHolidays(e.target.value)}
              className="mt-1 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
        </div>
        <label className="mt-3 inline-flex cursor-pointer items-center gap-2 text-xs text-zinc-400">
          <input
            type="checkbox"
            checked={excludeSat}
            onChange={(e) => setExcludeSat(e.target.checked)}
            className="accent-emerald-500"
          />
          <span>Exclude Saturdays (Mon–Fri workweek)</span>
        </label>

        {workStats ? (
          <div className="mt-4 grid grid-cols-2 gap-2.5 sm:grid-cols-4">
            <MiniStat label="Working Days" value={String(workStats.netWorkingDays)} accent />
            <MiniStat label="Total Calendar" value={String(workStats.totalDays)} />
            <MiniStat label="Weekend Off" value={String(workStats.weekendDaysOff)} />
            <MiniStat label="Exact Span" value={workDuration ? formatShortYMD(workDuration) : '—'} />
          </div>
        ) : (
          <p className="mt-3 text-xs text-rose-400">End date must be on or after the start date.</p>
        )}
      </div>

      {/* Target Age / Retirement Finder & Leap Year */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
          <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
            Target Age / Retirement Finder
          </p>
          <div className="mt-3 flex flex-wrap gap-2">
            <input
              type="date"
              value={retDobStr}
              onChange={(e) => setRetDobStr(e.target.value)}
              className="h-10 flex-1 min-w-[140px] rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-xs text-zinc-100 outline-none"
            />
            <input
              type="number"
              min={1}
              max={120}
              value={targetAge}
              onChange={(e) => setTargetAge(Math.max(1, Number(e.target.value) || 1))}
              className="h-10 w-20 rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none"
            />
          </div>
          <div className="mt-2.5 flex flex-wrap gap-1.5">
            {[18, 21, 25, 58, 60, 65].map((a) => (
              <button
                key={a}
                type="button"
                onClick={() => setTargetAge(a)}
                className="rounded-md border border-zinc-800 bg-zinc-950 px-2 py-0.5 font-mono text-[10px] text-zinc-400 hover:border-zinc-600"
              >
                {a}y
              </button>
            ))}
          </div>
          {retirement && (
            <div className="mt-4 rounded-xl border border-zinc-800/80 bg-zinc-950 p-3.5">
              <p className="font-mono text-sm font-semibold text-emerald-400">
                {formatDisplayDate(retirement.date)} · {formatWeekday(retirement.date)}
              </p>
              <p className="mt-0.5 font-mono text-[11px] text-zinc-500 tabular-nums">
                {retirement.daysDelta === 0
                  ? 'Reached today'
                  : retirement.daysDelta > 0
                    ? `In ${retirement.daysDelta.toLocaleString()} days`
                    : `Passed ${Math.abs(retirement.daysDelta).toLocaleString()} days ago`}
                {retirement.adjustedForLeapDay ? ' · adjusted 28 Feb' : ''}
              </p>
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
          <p className="font-mono text-[11px] uppercase tracking-wider text-zinc-500">
            Leap Year Checker
          </p>
          <input
            type="number"
            min={1}
            max={9999}
            value={leapYearInput}
            onChange={(e) => setLeapYearInput(e.target.value)}
            className="mt-3 h-10 w-36 rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
          />
          {leapInfo && (
            <div className="mt-4 rounded-xl border border-zinc-800/80 bg-zinc-950 p-3.5">
              <p className={`text-sm font-semibold ${leapInfo.leap ? 'text-emerald-400' : 'text-zinc-200'}`}>
                {leapInfo.year} is {leapInfo.leap ? 'a Leap Year (366 days)' : 'a Common Year (365 days)'}
              </p>
              <p className="mt-1 font-mono text-[11px] text-zinc-500">
                Next leap year: {leapInfo.next}
              </p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

/* ──────────────────────────────────────────────────────────────────────────
 * Shared small UI primitives
 * ────────────────────────────────────────────────────────────────────────── */
function StatTile({ value, label, accent = false }: { value: string; label: string; accent?: boolean }) {
  return (
    <div className="rounded-xl border border-zinc-800 bg-zinc-950 p-4 text-center">
      <p
        className={`font-mono text-3xl font-semibold tabular-nums ${
          accent ? 'text-emerald-400' : 'text-zinc-100'
        }`}
      >
        {value}
      </p>
      <p className="mt-1 text-xs text-zinc-400">{label}</p>
    </div>
  );
}

function MiniStat({ label, value, accent = false }: { label: string; value: string; accent?: boolean }) {
  return (
    <div className="rounded-xl border border-zinc-800/80 bg-zinc-950 px-3 py-2.5 text-center">
      <p className={`font-mono text-sm font-semibold tabular-nums ${accent ? 'text-emerald-400' : 'text-zinc-200'}`}>
        {value}
      </p>
      <p className="mt-0.5 text-[10px] text-zinc-500">{label}</p>
    </div>
  );
}
