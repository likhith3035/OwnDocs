export interface SearchableTool {
  id: string;
  labelEn: string;
  labelTe: string;
  descEn: string;
  descTe: string;
  keywords: string[];
}

// Indic-safe tokenizer: preserves Telugu combining vowel marks & splits on whitespace/punctuation
function tokenize(raw: string): string[] {
  return raw
    .toLowerCase()
    .replace(/[\u200c\u200d]/g, '')
    .split(/[\s,.;:!?/\\()[\]{}"'+\-→_]+/)
    .map((t) => t.trim())
    .filter(Boolean);
}

// Bounded Levenshtein distance for typo tolerance ("compres", "pasport", "redcat")
function editDistance(a: string, b: string): number {
  if (a === b) return 0;
  if (Math.abs(a.length - b.length) > 2) return 3;
  const dp: number[] = Array.from({ length: b.length + 1 }, (_, i) => i);
  for (let i = 1; i <= a.length; i++) {
    let prev = dp[0];
    dp[0] = i;
    for (let j = 1; j <= b.length; j++) {
      const temp = dp[j];
      const cost = a[i - 1] === b[j - 1] ? 0 : 1;
      dp[j] = Math.min(dp[j] + 1, dp[j - 1] + 1, prev + cost);
      prev = temp;
    }
  }
  return dp[b.length];
}

// Everyday English + Telugu synonyms -> tool id boosts
const SYNONYM_MAP: Record<string, string[]> = {
  small: ['compress', 'image', 'exampack'],
  shrink: ['compress', 'image'],
  reduce: ['compress', 'image'],
  kb: ['compress', 'image', 'exampack'],
  size: ['compress', 'image', 'exampack'],
  తగ్గించు: ['compress', 'image'],
  సైజ్: ['compress', 'image'],
  join: ['pdf-org'],
  combine: ['pdf-org', 'img-pdf'],
  కలపండి: ['pdf-org'],
  cut: ['pdf-org', 'crop'],
  trim: ['crop'],
  margin: ['crop'],
  page: ['pdf-org', 'pdf-mark', 'crop'],
  word: ['convert', 'office-pdf'],
  doc: ['convert', 'office-pdf'],
  docx: ['convert', 'office-pdf'],
  excel: ['convert', 'office-pdf'],
  xlsx: ['convert', 'office-pdf'],
  csv: ['convert', 'office-pdf'],
  ppt: ['convert'],
  pptx: ['convert'],
  slides: ['convert'],
  markdown: ['convert', 'text-pdf'],
  md: ['convert', 'text-pdf'],
  html: ['text-pdf'],
  aadhaar: ['redact', 'idcard', 'pdf-mark'],
  pan: ['redact', 'idcard'],
  hide: ['redact'],
  blur: ['redact'],
  blackout: ['redact'],
  mask: ['redact'],
  దాచండి: ['redact'],
  id: ['idcard', 'redact'],
  card: ['idcard'],
  back: ['idcard'],
  photo: ['image', 'passport', 'img-pdf', 'scan'],
  ఫోటో: ['image', 'passport', 'img-pdf'],
  passport: ['passport', 'exampack'],
  పాస్‌పోర్ట్: ['passport'],
  visa: ['passport'],
  stamp: ['passport', 'pdf-mark'],
  sign: ['signature', 'pdf-mark', 'edit-pdf'],
  signature: ['signature', 'pdf-mark', 'edit-pdf'],
  సంతకం: ['signature', 'pdf-mark'],
  draw: ['edit-pdf', 'pdf-mark'],
  annotate: ['edit-pdf'],
  highlight: ['edit-pdf'],
  form: ['fill-form'],
  fillable: ['fill-form'],
  checkbox: ['fill-form'],
  scan: ['scan', 'img-pdf'],
  camera: ['scan'],
  స్కాన్: ['scan'],
  broken: ['repair'],
  corrupt: ['repair'],
  fix: ['repair'],
  diff: ['compare'],
  compare: ['compare', 'age'],
  exif: ['metadata'],
  gps: ['metadata'],
  privacy: ['metadata', 'redact'],
  qr: ['qr'],
  upi: ['qr'],
  wifi: ['qr'],
  vcard: ['qr'],
  contact: ['qr'],
  poster: ['qr'],
  pay: ['qr'],
  resume: ['resume', 'text-pdf'],
  cv: ['resume'],
  biodata: ['resume'],
  రెజ్యూమే: ['resume'],
  age: ['age'],
  dob: ['age'],
  birthday: ['age'],
  halfbirthday: ['age'],
  cutoff: ['age'],
  eligibility: ['age'],
  date: ['age'],
  flames: ['age'],
  love: ['age'],
  friends: ['age'],
  marriage: ['age'],
  match: ['age'],
  zodiac: ['age'],
  milestone: ['age'],
  retirement: ['age'],
  working: ['age'],
  leap: ['age'],
  gap: ['age'],
  family: ['age'],
  వయస్సు: ['age'],
  ఫ్లేమ్స్: ['age'],
  పుట్టినరోజు: ['age'],
  counter: ['text-utils'],
  words: ['text-utils'],
  characters: ['text-utils'],
  uppercase: ['text-utils'],
  case: ['text-utils'],
  whatsapp: ['whatsapp'],
  chat: ['whatsapp'],
  print: ['img-pdf', 'passport', 'idcard'],
  ssc: ['exampack', 'passport', 'image'],
  gate: ['exampack', 'image'],
  upsc: ['exampack', 'image'],
  exam: ['exampack', 'passport', 'image'],
  పరీక్ష: ['exampack', 'passport'],
};

export function searchTools<T extends SearchableTool>(tools: T[], query: string): T[] {
  const q = query.trim();
  if (!q) return tools;
  const qTokens = tokenize(q);
  if (qTokens.length === 0) return tools;
  const qLower = q.toLowerCase();

  const scored: Array<{ tool: T; score: number }> = [];

  for (const tool of tools) {
    const labelEn = tool.labelEn.toLowerCase();
    const labelTe = tool.labelTe.toLowerCase();
    const hay = `${labelEn} ${labelTe} ${tool.descEn.toLowerCase()} ${tool.descTe.toLowerCase()} ${tool.keywords.join(' ').toLowerCase()}`;
    const hayTokens = tokenize(hay);

    let score = 0;

    // Exact phrase match bonus
    if (labelEn.includes(qLower) || labelTe.includes(qLower)) score += 60;
    else if (hay.includes(qLower)) score += 28;

    let matchedCount = 0;
    for (const qt of qTokens) {
      let tokenScore = 0;

      // Synonym boost
      const synTargets = SYNONYM_MAP[qt];
      if (synTargets && synTargets.includes(tool.id)) {
        tokenScore = Math.max(tokenScore, 42);
      }

      // Direct prefix/substring match
      if (labelEn.split(/\s+/).some((w) => w.startsWith(qt)) || labelTe.startsWith(qt)) {
        tokenScore = Math.max(tokenScore, 34);
      } else if (hayTokens.some((ht) => ht === qt)) {
        tokenScore = Math.max(tokenScore, 26);
      } else if (hay.includes(qt)) {
        tokenScore = Math.max(tokenScore, 18);
      } else if (qt.length >= 4) {
        // Fuzzy typo tolerance
        for (const ht of hayTokens) {
          if (ht.length < 3) continue;
          const dist = editDistance(qt, ht);
          if (dist <= 1) {
            tokenScore = Math.max(tokenScore, 20);
            break;
          }
          if (dist === 2 && qt.length >= 6) {
            tokenScore = Math.max(tokenScore, 12);
            break;
          }
        }
      }

      if (tokenScore > 0) {
        matchedCount++;
        score += tokenScore;
      }
    }

    if (matchedCount > 0 && score > 0) {
      // Bonus when all query tokens match
      if (matchedCount === qTokens.length) score += 20;
      scored.push({ tool, score });
    }
  }

  return scored.sort((a, b) => b.score - a.score).map((s) => s.tool);
}
