export interface DateDiff {
  years: number;
  months: number;
  days: number;
  totalMonths: number;
  totalWeeks: number;
  totalDays: number;
  totalHours: number;
  totalMinutes: number;
  totalSeconds: number;
}

export interface PersonInput {
  id: string;
  name: string;
  dob: string;
}

export interface ComparedPerson {
  id: string;
  name: string;
  dob: string;
  dobDate: Date;
  age: DateDiff;
  gapFromOldest: DateDiff;
  gapFromYoungest: DateDiff;
  rank: number;
}

export interface GroupComparison {
  sorted: ComparedPerson[];
  oldest: ComparedPerson;
  youngest: ComparedPerson;
  maxSpan: DateDiff;
  averageAge: { years: number; months: number; days: number; totalDays: number };
  medianAge: { years: number; months: number; days: number; totalDays: number };
  minBirthMs: number;
  maxBirthMs: number;
}

export type FlameKey = 'F' | 'L' | 'A' | 'M' | 'E' | 'S';

export interface FlameToken {
  char: string;
  cancelled: boolean;
}

export interface FlameStep {
  before: FlameKey[];
  removed: FlameKey;
  after: FlameKey[];
}

export interface FlamesResult {
  key: FlameKey;
  labelEn: string;
  labelTe: string;
  noteEn: string;
  noteTe: string;
  accentHex: string;
  tokensA: FlameToken[];
  tokensB: FlameToken[];
  cancelledPairs: number;
  remainingCount: number;
  steps: FlameStep[];
  isIdenticalLetters: boolean;
}

export const FLAMES_META: Record<
  FlameKey,
  { labelEn: string; labelTe: string; noteEn: string; noteTe: string; accentHex: string }
> = {
  F: {
    labelEn: 'Friends',
    labelTe: 'స్నేహితులు (Friends)',
    noteEn: 'Easygoing bond built on trust and shared laughs.',
    noteTe: 'నమ్మకం మరియు ఆనందం మీద నిలిచే స్నేహం.',
    accentHex: '#38BDF8',
  },
  L: {
    labelEn: 'Love',
    labelTe: 'ప్రేమ (Love)',
    noteEn: 'Classic spark and strong mutual chemistry.',
    noteTe: 'మంచి అవగాహన మరియు పరస్పర ఆకర్షణ.',
    accentHex: '#F43F5E',
  },
  A: {
    labelEn: 'Affection',
    labelTe: 'ఆప్యాయత (Affection)',
    noteEn: 'Warm care, respect, and quiet closeness.',
    noteTe: 'మంచి గౌరవం మరియు ఆప్యాయమైన అనుబంధం.',
    accentHex: '#FB923C',
  },
  M: {
    labelEn: 'Marriage',
    labelTe: 'వివాహం (Marriage)',
    noteEn: 'Long-term partnership energy in the classic game.',
    noteTe: 'దీర్ఘకాలిక భాగస్వామ్యానికి సూచిక.',
    accentHex: '#22C55E',
  },
  E: {
    labelEn: 'Enemies',
    labelTe: 'విరోధులు (Enemies)',
    noteEn: 'Friendly rivalry — great for debates and games.',
    noteTe: 'సరదా పోటీ మరియు వాదనలతో కూడిన అనుబంధం.',
    accentHex: '#EAB308',
  },
  S: {
    labelEn: 'Siblings',
    labelTe: 'తోబుట్టువులు (Siblings)',
    noteEn: 'Family-like loyalty with nonstop teasing.',
    noteTe: 'కుటుంబ సభ్యుల వంటి అనుబంధం మరియు సరదా.',
    accentHex: '#A78BFA',
  },
};

export function todayIsoLocal(): string {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function formatIsoLocal(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function parseLocalDate(dateStr: string, timeStr?: string): Date | null {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dateStr.trim());
  if (!m) return null;
  const y = Number(m[1]);
  const mo = Number(m[2]);
  const day = Number(m[3]);
  let hh = 0;
  let mm = 0;
  if (timeStr && /^(\d{2}):(\d{2})$/.test(timeStr.trim())) {
    const [hStr, mStr] = timeStr.trim().split(':');
    hh = Math.min(23, Math.max(0, Number(hStr)));
    mm = Math.min(59, Math.max(0, Number(mStr)));
  }
  const d = new Date(y, mo - 1, day, hh, mm, 0, 0);
  if (d.getFullYear() !== y || d.getMonth() !== mo - 1 || d.getDate() !== day) return null;
  return d;
}

export function isLeapYear(year: number): boolean {
  return (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0;
}

/** DST-safe calendar day index */
function utcDayIndex(d: Date): number {
  return Math.floor(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 86_400_000);
}

export function exactDiff(start: Date, end: Date, liveEndMs?: number): DateDiff | null {
  if (end.getTime() < start.getTime()) return null;

  let years = end.getFullYear() - start.getFullYear();
  let months = end.getMonth() - start.getMonth();
  let days = end.getDate() - start.getDate();

  if (days < 0) {
    months--;
    const prevMonthLast = new Date(end.getFullYear(), end.getMonth(), 0).getDate();
    days += prevMonthLast;
  }
  if (months < 0) {
    years--;
    months += 12;
  }

  const endMs = liveEndMs ?? end.getTime();
  const elapsedMs = Math.max(0, endMs - start.getTime());
  const calendarDays = Math.max(0, utcDayIndex(end) - utcDayIndex(start));
  const totalSeconds = Math.floor(elapsedMs / 1000);
  const totalMinutes = Math.floor(totalSeconds / 60);
  const totalHours = Math.floor(totalMinutes / 60);
  const totalDays = liveEndMs !== undefined ? Math.floor(totalHours / 24) : calendarDays;
  const totalWeeks = Math.floor(totalDays / 7);
  const totalMonths = years * 12 + months;

  return {
    years,
    months,
    days,
    totalMonths,
    totalWeeks,
    totalDays,
    totalHours,
    totalMinutes,
    totalSeconds,
  };
}

export function formatShortYMD(d: { years: number; months: number; days: number }): string {
  return `${d.years}y ${d.months}m ${d.days}d`;
}

export function approxDaysToYMD(totalDays: number): { years: number; months: number; days: number; totalDays: number } {
  const safe = Math.max(0, Math.round(totalDays));
  const years = Math.floor(safe / 365.2425);
  const remAfterYears = safe - Math.round(years * 365.2425);
  const clampedRem = Math.max(0, remAfterYears);
  const months = Math.floor(clampedRem / 30.436875);
  const days = Math.max(0, Math.round(clampedRem - months * 30.436875));
  return { years, months, days, totalDays: safe };
}

export function addDaysLocal(base: Date, days: number): Date {
  const out = new Date(base.getFullYear(), base.getMonth(), base.getDate(), 0, 0, 0, 0);
  out.setDate(out.getDate() + Math.trunc(days));
  return out;
}

export function addYearsSafe(dob: Date, yearsToAdd: number): { date: Date; adjustedForLeapDay: boolean } {
  const targetYear = dob.getFullYear() + yearsToAdd;
  const mo = dob.getMonth();
  const day = dob.getDate();
  if (mo === 1 && day === 29 && !isLeapYear(targetYear)) {
    return { date: new Date(targetYear, 1, 28, 0, 0, 0, 0), adjustedForLeapDay: true };
  }
  return { date: new Date(targetYear, mo, day, 0, 0, 0, 0), adjustedForLeapDay: false };
}

export function formatDisplayDate(d: Date, locale = 'en-IN'): string {
  return d.toLocaleDateString(locale, { day: '2-digit', month: 'short', year: 'numeric' });
}

export function formatWeekday(d: Date, locale = 'en-IN'): string {
  return d.toLocaleDateString(locale, { weekday: 'long' });
}

export function getNextBirthday(dob: Date, ref: Date): {
  date: Date;
  daysLeft: number;
  turningAge: number;
  weekday: string;
  isToday: boolean;
  adjustedForLeapDay: boolean;
} {
  const refDay = new Date(ref.getFullYear(), ref.getMonth(), ref.getDate());
  let candidateYear = refDay.getFullYear();
  let next = addYearsSafe(dob, candidateYear - dob.getFullYear());
  if (utcDayIndex(next.date) < utcDayIndex(refDay)) {
    candidateYear += 1;
    next = addYearsSafe(dob, candidateYear - dob.getFullYear());
  }
  const daysLeft = Math.max(0, utcDayIndex(next.date) - utcDayIndex(refDay));
  return {
    date: next.date,
    daysLeft,
    turningAge: candidateYear - dob.getFullYear(),
    weekday: formatWeekday(next.date),
    isToday: daysLeft === 0,
    adjustedForLeapDay: next.adjustedForLeapDay,
  };
}

export function getNextHalfBirthday(dob: Date, ref: Date): { date: Date; daysLeft: number; weekday: string } {
  const refDay = new Date(ref.getFullYear(), ref.getMonth(), ref.getDate());
  const tryHalf = (year: number) => {
    const targetMonth = dob.getMonth() + 6;
    const y = year + Math.floor(targetMonth / 12);
    const m = targetMonth % 12;
    const maxDay = new Date(y, m + 1, 0).getDate();
    return new Date(y, m, Math.min(dob.getDate(), maxDay), 0, 0, 0, 0);
  };
  let next = tryHalf(refDay.getFullYear());
  if (utcDayIndex(next) < utcDayIndex(refDay)) {
    next = tryHalf(refDay.getFullYear() + 1);
  }
  const daysLeft = Math.max(0, utcDayIndex(next) - utcDayIndex(refDay));
  return { date: next, daysLeft, weekday: formatWeekday(next) };
}

export interface MilestoneItem {
  id: string;
  labelEn: string;
  labelTe: string;
  date: Date;
  daysDelta: number; // positive = upcoming, negative = past
  isPast: boolean;
}

export function getMilestones(dob: Date, ref: Date): MilestoneItem[] {
  const refIdx = utcDayIndex(ref);
  const items: MilestoneItem[] = [];

  const dayMarks = [
    { id: 'w1000', days: 7000, en: '1,000 Weeks', te: '1,000 వారాలు' },
    { id: 'd10000', days: 10000, en: '10,000 Days', te: '10,000 రోజులు' },
    { id: 'd15000', days: 15000, en: '15,000 Days', te: '15,000 రోజులు' },
    { id: 'd20000', days: 20000, en: '20,000 Days', te: '20,000 రోజులు' },
  ];
  for (const m of dayMarks) {
    const date = addDaysLocal(dob, m.days);
    const delta = utcDayIndex(date) - refIdx;
    items.push({ id: m.id, labelEn: m.en, labelTe: m.te, date, daysDelta: delta, isPast: delta < 0 });
  }

  for (const yrs of [18, 21, 25, 30, 40, 50, 60, 75, 100]) {
    const { date } = addYearsSafe(dob, yrs);
    const delta = utcDayIndex(date) - refIdx;
    items.push({
      id: `y${yrs}`,
      labelEn: `${yrs}th Birthday`,
      labelTe: `${yrs}వ పుట్టినరోజు`,
      date,
      daysDelta: delta,
      isPast: delta < 0,
    });
  }

  return items.sort((a, b) => a.date.getTime() - b.date.getTime());
}

const WESTERN_ZODIAC = [
  { name: 'Capricorn', month: 1, day: 19 },
  { name: 'Aquarius', month: 2, day: 18 },
  { name: 'Pisces', month: 3, day: 20 },
  { name: 'Aries', month: 4, day: 19 },
  { name: 'Taurus', month: 5, day: 20 },
  { name: 'Gemini', month: 6, day: 20 },
  { name: 'Cancer', month: 7, day: 22 },
  { name: 'Leo', month: 8, day: 22 },
  { name: 'Virgo', month: 9, day: 22 },
  { name: 'Libra', month: 10, day: 22 },
  { name: 'Scorpio', month: 11, day: 21 },
  { name: 'Sagittarius', month: 12, day: 21 },
  { name: 'Capricorn', month: 12, day: 31 },
];

const CHINESE_ANIMALS = [
  'Rat', 'Ox', 'Tiger', 'Rabbit', 'Dragon', 'Snake',
  'Horse', 'Goat', 'Monkey', 'Rooster', 'Dog', 'Pig',
];

const BIRTHSTONES = [
  'Garnet', 'Amethyst', 'Aquamarine', 'Diamond', 'Emerald', 'Pearl',
  'Ruby', 'Peridot', 'Sapphire', 'Opal', 'Topaz', 'Turquoise',
];

export function getBirthFacts(dob: Date) {
  const m = dob.getMonth() + 1;
  const d = dob.getDate();
  const zodiac = WESTERN_ZODIAC.find((z) => m < z.month || (m === z.month && d <= z.day))?.name ?? 'Capricorn';
  const chineseZodiac = CHINESE_ANIMALS[((dob.getFullYear() - 1900) % 12 + 12) % 12];
  const birthstone = BIRTHSTONES[dob.getMonth()];
  return {
    weekday: formatWeekday(dob),
    zodiac,
    chineseZodiac,
    birthstone,
    leapYear: isLeapYear(dob.getFullYear()),
    isFeb29: dob.getMonth() === 1 && dob.getDate() === 29,
  };
}

export function checkEligibility(dob: Date, cutoff: Date, minYears: number, maxYears: number) {
  const age = exactDiff(dob, cutoff);
  if (!age) return null;
  const minDate = addYearsSafe(dob, minYears).date;
  const maxDate = addYearsSafe(dob, maxYears).date;

  if (utcDayIndex(cutoff) < utcDayIndex(minDate)) {
    return {
      status: 'too-young' as const,
      age,
      delta: exactDiff(cutoff, minDate),
      boundaryDate: minDate,
    };
  }
  if (utcDayIndex(cutoff) > utcDayIndex(maxDate)) {
    return {
      status: 'too-old' as const,
      age,
      delta: exactDiff(maxDate, cutoff),
      boundaryDate: maxDate,
    };
  }
  return {
    status: 'eligible' as const,
    age,
    delta: exactDiff(cutoff, maxDate),
    boundaryDate: maxDate,
  };
}

export function compareGroup(people: PersonInput[], ref: Date): GroupComparison | null {
  const valid = people
    .map((p, idx) => {
      const dobDate = parseLocalDate(p.dob);
      if (!dobDate) return null;
      const age = exactDiff(dobDate, ref);
      if (!age) return null;
      return { id: p.id, name: p.name.trim() || `Person ${idx + 1}`, dob: p.dob, dobDate, age };
    })
    .filter((x): x is NonNullable<typeof x> => x !== null);

  if (valid.length < 2) return null;

  // Oldest first (earliest DOB)
  valid.sort((a, b) => a.dobDate.getTime() - b.dobDate.getTime());

  const oldestRaw = valid[0];
  const youngestRaw = valid[valid.length - 1];

  const sorted: ComparedPerson[] = valid.map((p, i) => ({
    ...p,
    gapFromOldest: exactDiff(oldestRaw.dobDate, p.dobDate)!,
    gapFromYoungest: exactDiff(p.dobDate, youngestRaw.dobDate)!,
    rank: i + 1,
  }));

  const daysArr = sorted.map((p) => p.age.totalDays).sort((a, b) => a - b);
  const avgDays = daysArr.reduce((acc, v) => acc + v, 0) / daysArr.length;
  const mid = Math.floor(daysArr.length / 2);
  const medianDays = daysArr.length % 2 === 1 ? daysArr[mid] : (daysArr[mid - 1] + daysArr[mid]) / 2;

  return {
    sorted,
    oldest: sorted[0],
    youngest: sorted[sorted.length - 1],
    maxSpan: exactDiff(oldestRaw.dobDate, youngestRaw.dobDate)!,
    averageAge: approxDaysToYMD(avgDays),
    medianAge: approxDaysToYMD(medianDays),
    minBirthMs: oldestRaw.dobDate.getTime(),
    maxBirthMs: youngestRaw.dobDate.getTime(),
  };
}

export function workingDaysBetween(start: Date, end: Date, excludeSaturday: boolean, holidayCount: number) {
  const sIdx = utcDayIndex(start);
  const eIdx = utcDayIndex(end);
  if (eIdx < sIdx) return null;

  let totalDays = 0;
  let workingDays = 0;
  let sundays = 0;
  let saturdays = 0;

  for (let idx = sIdx; idx <= eIdx; idx++) {
    totalDays++;
    const dow = new Date(idx * 86_400_000).getUTCDay(); // 0=Sun, 6=Sat
    if (dow === 0) {
      sundays++;
    } else if (dow === 6) {
      saturdays++;
      if (!excludeSaturday) workingDays++;
    } else {
      workingDays++;
    }
  }

  const holidays = Math.max(0, Math.min(workingDays, Math.trunc(Number.isFinite(holidayCount) ? holidayCount : 0)));
  return {
    totalDays,
    workingDaysBeforeHolidays: workingDays,
    netWorkingDays: workingDays - holidays,
    sundays,
    saturdays,
    holidays,
    weekendDaysOff: sundays + (excludeSaturday ? saturdays : 0),
  };
}

/**
 * Classic FLAMES letter-cancellation algorithm.
 * Works on ASCII A-Z letters; identical letter multisets return F with `isIdenticalLetters: true`.
 */
export function calcFlames(rawA: string, rawB: string): FlamesResult | null {
  const cleanA = rawA.toUpperCase().replace(/[^A-Z]/g, '');
  const cleanB = rawB.toUpperCase().replace(/[^A-Z]/g, '');
  if (!cleanA || !cleanB) return null;

  const tokensA: FlameToken[] = cleanA.split('').map((char) => ({ char, cancelled: false }));
  const tokensB: FlameToken[] = cleanB.split('').map((char) => ({ char, cancelled: false }));

  let cancelledPairs = 0;
  for (const ta of tokensA) {
    const match = tokensB.find((tb) => !tb.cancelled && tb.char === ta.char);
    if (match) {
      ta.cancelled = true;
      match.cancelled = true;
      cancelledPairs++;
    }
  }

  const remainingCount =
    tokensA.filter((t) => !t.cancelled).length + tokensB.filter((t) => !t.cancelled).length;

  const steps: FlameStep[] = [];
  let key: FlameKey = 'F';
  let isIdenticalLetters = false;

  if (remainingCount === 0) {
    isIdenticalLetters = true;
    key = 'F';
  } else {
    let pool: FlameKey[] = ['F', 'L', 'A', 'M', 'E', 'S'];
    let startIdx = 0;
    while (pool.length > 1) {
      const before = [...pool];
      const hitIdx = (startIdx + remainingCount - 1) % pool.length;
      const removed = pool[hitIdx];
      pool = pool.filter((_, i) => i !== hitIdx);
      startIdx = hitIdx % pool.length;
      steps.push({ before, removed, after: [...pool] });
    }
    key = pool[0];
  }

  const meta = FLAMES_META[key];
  return {
    key,
    ...meta,
    tokensA,
    tokensB,
    cancelledPairs,
    remainingCount,
    steps,
    isIdenticalLetters,
  };
}

/** Shareable matte dark PNG card for N-person comparison */
export function renderCompareCardPng(group: GroupComparison, refLabel: string): Promise<Blob> {
  const rows = group.sorted.slice(0, 12);
  const w = 1080;
  const headerH = 210;
  const statsH = 120;
  const rowH = 68;
  const footerH = 84;
  const h = headerH + statsH + rows.length * rowH + footerH + 40;

  const canvas = document.createElement('canvas');
  canvas.width = w;
  canvas.height = h;
  const ctx = canvas.getContext('2d')!;

  ctx.fillStyle = '#0A0A0C';
  ctx.fillRect(0, 0, w, h);

  // Outer card frame
  ctx.fillStyle = '#111113';
  ctx.strokeStyle = '#27272A';
  ctx.lineWidth = 2;
  roundRect(ctx, 36, 36, w - 72, h - 72, 24);
  ctx.fill();
  ctx.stroke();

  // Brand tag
  ctx.fillStyle = '#22C55E';
  ctx.font = '600 18px ui-monospace, SFMono-Regular, Menlo, monospace';
  ctx.fillText('OWNDOCS  ·  AGE COMPARISON', 76, 98);

  ctx.fillStyle = '#FAFAFA';
  ctx.font = '700 42px system-ui, -apple-system, sans-serif';
  ctx.fillText(`${group.sorted.length} People · Oldest to Youngest`, 76, 152);

  ctx.fillStyle = '#A1A1AA';
  ctx.font = '400 20px ui-monospace, SFMono-Regular, Menlo, monospace';
  ctx.fillText(`Reference date: ${refLabel}`, 76, 190);

  // Stats strip
  const sy = headerH + 16;
  const boxW = (w - 152 - 32) / 3;
  const statBoxes = [
    { label: 'MAX AGE SPAN', value: formatShortYMD(group.maxSpan) },
    { label: 'AVERAGE AGE', value: formatShortYMD(group.averageAge) },
    { label: 'MEDIAN AGE', value: formatShortYMD(group.medianAge) },
  ];
  statBoxes.forEach((sb, i) => {
    const bx = 76 + i * (boxW + 16);
    ctx.fillStyle = '#09090B';
    ctx.strokeStyle = '#27272A';
    ctx.lineWidth = 1.5;
    roundRect(ctx, bx, sy, boxW, 88, 14);
    ctx.fill();
    ctx.stroke();
    ctx.fillStyle = '#71717A';
    ctx.font = '600 14px ui-monospace, SFMono-Regular, Menlo, monospace';
    ctx.fillText(sb.label, bx + 20, sy + 32);
    ctx.fillStyle = i === 0 ? '#22C55E' : '#F4F4F5';
    ctx.font = '700 28px ui-monospace, SFMono-Regular, Menlo, monospace';
    ctx.fillText(sb.value, bx + 20, sy + 68);
  });

  // Rows
  let ry = sy + statsH;
  rows.forEach((p, idx) => {
    ctx.fillStyle = idx % 2 === 0 ? '#141418' : '#111113';
    roundRect(ctx, 76, ry, w - 152, rowH - 8, 12);
    ctx.fill();

    ctx.fillStyle = idx === 0 ? '#22C55E' : '#71717A';
    ctx.font = '700 20px ui-monospace, SFMono-Regular, Menlo, monospace';
    ctx.fillText(`#${p.rank}`, 98, ry + 38);

    ctx.fillStyle = '#F4F4F5';
    ctx.font = '600 22px system-ui, -apple-system, sans-serif';
    ctx.fillText(p.name.slice(0, 22), 160, ry + 38);

    ctx.fillStyle = '#A1A1AA';
    ctx.font = '400 18px ui-monospace, SFMono-Regular, Menlo, monospace';
    ctx.fillText(formatDisplayDate(p.dobDate), 460, ry + 38);

    ctx.fillStyle = '#22C55E';
    ctx.font = '700 21px ui-monospace, SFMono-Regular, Menlo, monospace';
    ctx.fillText(formatShortYMD(p.age), 650, ry + 38);

    ctx.fillStyle = '#71717A';
    ctx.font = '400 17px ui-monospace, SFMono-Regular, Menlo, monospace';
    const gapText = idx === 0 ? 'Oldest' : `-${formatShortYMD(p.gapFromOldest)}`;
    ctx.textAlign = 'right';
    ctx.fillText(gapText, w - 98, ry + 38);
    ctx.textAlign = 'left';

    ry += rowH;
  });

  // Footer
  ctx.fillStyle = '#52525B';
  ctx.font = '500 16px ui-monospace, SFMono-Regular, Menlo, monospace';
  ctx.fillText('owndocsbylikhith.vercel.app/studio?tool=age  ·  Zero uploads · Calculated locally', 76, h - 58);

  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('PNG export failed'))), 'image/png');
  });
}

/** Shareable matte dark PNG card for FLAMES */
export function renderFlamesCardPng(nameA: string, nameB: string, res: FlamesResult): Promise<Blob> {
  const w = 1080;
  const h = 680;
  const canvas = document.createElement('canvas');
  canvas.width = w;
  canvas.height = h;
  const ctx = canvas.getContext('2d')!;

  ctx.fillStyle = '#0A0A0C';
  ctx.fillRect(0, 0, w, h);

  ctx.fillStyle = '#111113';
  ctx.strokeStyle = '#27272A';
  ctx.lineWidth = 2;
  roundRect(ctx, 44, 44, w - 88, h - 88, 28);
  ctx.fill();
  ctx.stroke();

  // Accent top rule
  ctx.fillStyle = res.accentHex;
  roundRect(ctx, 44, 44, w - 88, 8, 4);
  ctx.fill();

  ctx.fillStyle = '#71717A';
  ctx.font = '600 18px ui-monospace, SFMono-Regular, Menlo, monospace';
  ctx.textAlign = 'center';
  ctx.fillText('OWNDOCS  ·  FLAMES MATCH  ·  FOR FUN ONLY', w / 2, 118);

  ctx.fillStyle = '#F4F4F5';
  ctx.font = '600 38px system-ui, -apple-system, sans-serif';
  ctx.fillText(`${nameA.trim().slice(0, 20)}   ×   ${nameB.trim().slice(0, 20)}`, w / 2, 192);

  // Big letter badge
  ctx.fillStyle = '#09090B';
  ctx.strokeStyle = res.accentHex;
  ctx.lineWidth = 3;
  ctx.beginPath();
  ctx.arc(w / 2, 330, 82, 0, Math.PI * 2);
  ctx.fill();
  ctx.stroke();

  ctx.fillStyle = res.accentHex;
  ctx.font = '700 84px ui-monospace, SFMono-Regular, Menlo, monospace';
  ctx.textBaseline = 'middle';
  ctx.fillText(res.key, w / 2, 332);
  ctx.textBaseline = 'alphabetic';

  ctx.fillStyle = '#FAFAFA';
  ctx.font = '700 48px system-ui, -apple-system, sans-serif';
  ctx.fillText(res.labelEn, w / 2, 468);

  ctx.fillStyle = '#A1A1AA';
  ctx.font = '400 22px system-ui, -apple-system, sans-serif';
  ctx.fillText(res.noteEn, w / 2, 514);

  ctx.fillStyle = '#71717A';
  ctx.font = '500 18px ui-monospace, SFMono-Regular, Menlo, monospace';
  ctx.fillText(
    `${res.cancelledPairs} pair(s) cancelled  ·  ${res.remainingCount} remaining letter(s)`,
    w / 2,
    562,
  );

  ctx.fillStyle = '#52525B';
  ctx.font = '500 15px ui-monospace, SFMono-Regular, Menlo, monospace';
  ctx.fillText('owndocsbylikhith.vercel.app/studio?tool=age&tab=flames', w / 2, 608);
  ctx.textAlign = 'left';

  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('PNG export failed'))), 'image/png');
  });
}

function roundRect(ctx: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.lineTo(x + w - r, y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + r);
  ctx.lineTo(x + w, y + h - r);
  ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
  ctx.lineTo(x + r, y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - r);
  ctx.lineTo(x, y + r);
  ctx.quadraticCurveTo(x, y, x + r, y);
  ctx.closePath();
}
