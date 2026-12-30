import { useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import {
  ArrowLeft,
  ArrowsClockwise,
  ArrowsInSimple,
  CalendarBlank,
  Camera,
  Columns,
  Crop,
  DownloadSimple,
  EyeSlash,
  FileDoc,
  FileImage,
  FilePdf,
  FileText,
  FileZip,
  IdentificationBadge,
  IdentificationCard,
  MagnifyingGlass,
  MicrosoftWordLogo,
  PenNib,
  QrCode,
  ReadCvLogo,
  Scissors,
  ShieldCheck,
  Signature,
  TextAa,
  Textbox,
  WhatsappLogo,
  WifiSlash,
  X,
} from '@phosphor-icons/react';
import type { Lang } from '../data/site';
import {
  applySeoMeta,
  findSeoRouteByPath,
  getPrimaryRouteForTool,
  SITE_ORIGIN,
} from '../data/seoRoutes';
import { LiveDot } from '../components/LiveDot';
import { SaveAsModal } from './SaveAsModal';
import { searchTools, type SearchableTool } from './smartSearch';
import { registerSaveHandler, type SaveRequest } from './utils';
import { PdfCompressTool } from './tools/PdfCompressTool';
import { PdfConvertTool } from './tools/PdfConvertTool';
import { CropPdfTool } from './tools/CropPdfTool';
import { ComparePdfTool } from './tools/ComparePdfTool';
import { TextToPdfTool } from './tools/TextToPdfTool';
import { RepairPdfTool } from './tools/RepairPdfTool';
import { EditPdfTool } from './tools/EditPdfTool';
import { FillFormTool } from './tools/FillFormTool';
import { OfficeToPdfTool } from './tools/OfficeToPdfTool';
import { ScanToPdfTool } from './tools/ScanToPdfTool';
import { ImageTool } from './tools/ImageTool';
import { PassportTool } from './tools/PassportTool';
import { IdCardTool } from './tools/IdCardTool';
import { ExamPackTool } from './tools/ExamPackTool';
import { RedactTool } from './tools/RedactTool';
import { SignatureTool } from './tools/SignatureTool';
import { PdfOrganizeTool } from './tools/PdfOrganizeTool';
import { ImagesToPdfTool } from './tools/ImagesToPdfTool';
import { PdfMarkupTool } from './tools/PdfMarkupTool';
import { MetadataTool } from './tools/MetadataTool';
import { QrTool } from './tools/QrTool';
import { ResumeBuilderTool } from './tools/ResumeBuilderTool';
import { DateCalcTool } from './tools/DateCalcTool';
import { TextUtilsTool } from './tools/TextUtilsTool';
import { WhatsAppTool } from './tools/WhatsAppTool';

type GroupId = 'organize' | 'optimize' | 'convert' | 'edit' | 'security' | 'photo' | 'utility';

type ToolId =
  | 'pdf-org'
  | 'scan'
  | 'compress'
  | 'repair'
  | 'convert'
  | 'office-pdf'
  | 'img-pdf'
  | 'text-pdf'
  | 'edit-pdf'
  | 'fill-form'
  | 'crop'
  | 'pdf-mark'
  | 'redact'
  | 'compare'
  | 'metadata'
  | 'image'
  | 'passport'
  | 'idcard'
  | 'exampack'
  | 'signature'
  | 'qr'
  | 'resume'
  | 'age'
  | 'text-utils'
  | 'whatsapp';

interface ToolDef extends SearchableTool {
  id: ToolId;
  group: GroupId;
  icon: typeof FileImage;
  tag: string;
}

const GROUPS: Array<{ id: GroupId; en: string; te: string }> = [
  { id: 'organize', en: 'Organize PDF', te: 'PDF అమరిక' },
  { id: 'optimize', en: 'Optimize PDF', te: 'PDF సైజ్ & రిపేర్' },
  { id: 'convert', en: 'Convert PDF', te: 'ఫార్మాట్ మార్పులు' },
  { id: 'edit', en: 'Edit & Forms', te: 'ఎడిట్ & ఫారమ్స్' },
  { id: 'security', en: 'PDF Security', te: 'ప్రైవసీ & భద్రత' },
  { id: 'photo', en: 'Photo & Exam Studio', te: 'ఫోటో & పరీక్షలు' },
  { id: 'utility', en: 'Everyday Utilities', te: 'రోజువారీ టూల్స్' },
];

const TOOLS: ToolDef[] = [
  {
    id: 'pdf-org',
    group: 'organize',
    icon: Scissors,
    labelEn: 'Organize, Merge & Split',
    labelTe: 'PDF కలపండి / విభజించు',
    descEn: 'Merge PDFs, reorder, rotate, delete pages, export ZIP, or stitch one long image.',
    descTe: 'PDFలు కలపండి, వేరు చేయండి, క్రమం మార్చండి లేదా పొడవు ఫోటోగా చేయండి.',
    tag: 'PDF-LIB',
    keywords: ['merge', 'split', 'extract', 'remove', 'delete', 'rotate', 'reorder', 'stitch', 'long image', 'zip', 'pdf to jpg', 'pdf to png'],
  },
  {
    id: 'scan',
    group: 'organize',
    icon: Camera,
    labelEn: 'Scan to PDF',
    labelTe: 'స్కాన్ → PDF',
    descEn: 'Capture pages with your camera or upload photos with Clean / B&W filters.',
    descTe: 'కెమెరా లేదా ఫోటోలతో డాక్యుమెంట్లను స్కాన్ చేసి PDF గా సేవ్ చేయండి.',
    tag: 'CAMERA',
    keywords: ['scan', 'camera', 'document', 'bw', 'clean', 'capture', 'scanner'],
  },
  {
    id: 'compress',
    group: 'optimize',
    icon: ArrowsInSimple,
    labelEn: 'Compress PDF',
    labelTe: 'PDF సైజ్ తగ్గించు',
    descEn: 'Extreme, Balanced, Print HQ, or Exact Target KB + Grayscale Boost.',
    descTe: 'Extreme, Balanced, Print HQ లేదా Exact KB ద్వారా PDF సైజ్ తగ్గించండి.',
    tag: 'EXACT KB',
    keywords: ['compress', 'reduce', 'small', 'shrink', 'kb', 'size', 'grayscale', 'portal'],
  },
  {
    id: 'repair',
    group: 'optimize',
    icon: ArrowsClockwise,
    labelEn: 'Repair PDF',
    labelTe: 'PDF రిపేర్',
    descEn: 'Rebuild broken xref tables losslessly or recover readable pages.',
    descTe: 'సరిగ్గా తెరవని PDF ఫైళ్లను స్థానికంగా రిపేర్ చేయండి.',
    tag: 'RECOVER',
    keywords: ['repair', 'fix', 'broken', 'corrupt', 'recover', 'damaged'],
  },
  {
    id: 'convert',
    group: 'convert',
    icon: FileDoc,
    labelEn: 'PDF → Word / Excel / PPT / MD',
    labelTe: 'PDF → Word / Excel / PPT',
    descEn: 'Convert PDFs into .docx, .xlsx, .csv, Markdown (.md), or .pptx slides.',
    descTe: 'PDF ని .docx, .xlsx, .csv, Markdown లేదా .pptx గా మార్చండి.',
    tag: 'CONVERT',
    keywords: ['pdf to word', 'docx', 'excel', 'xlsx', 'csv', 'pptx', 'powerpoint', 'slides', 'markdown', 'md', 'convert'],
  },
  {
    id: 'office-pdf',
    group: 'convert',
    icon: MicrosoftWordLogo,
    labelEn: 'Word / Excel → PDF',
    labelTe: 'Word / Excel → PDF',
    descEn: 'Convert .docx, .xlsx, .xls, or .csv files into printable A4 PDFs.',
    descTe: '.docx, .xlsx లేదా .csv ఫైళ్లను A4 PDF గా మార్చండి.',
    tag: 'OFFICE',
    keywords: ['word to pdf', 'excel to pdf', 'docx to pdf', 'xlsx to pdf', 'csv to pdf', 'office'],
  },
  {
    id: 'img-pdf',
    group: 'convert',
    icon: FilePdf,
    labelEn: 'Images → PDF / N-Up',
    labelTe: 'ఫోటోలు → PDF',
    descEn: 'Combine & reorder images into A4/Letter PDF with 1/2/4/6 per sheet.',
    descTe: 'ఫోటోలను PDF గా మార్చండి — పేజీకి 1, 2, 4 లేదా 6 ప్రింట్ సేవర్.',
    tag: 'N-UP',
    keywords: ['jpg to pdf', 'png to pdf', 'images to pdf', 'nup', 'print saver', 'combine photos'],
  },
  {
    id: 'text-pdf',
    group: 'convert',
    icon: FileText,
    labelEn: 'Text / Markdown / HTML → PDF',
    labelTe: 'టెక్స్ట్ / HTML → PDF',
    descEn: 'Paste notes, Markdown, HTML, or Telugu text and export an A4 PDF.',
    descTe: 'నోట్స్, HTML లేదా తెలుగు టెక్స్ట్ రాసి A4 PDF గా డౌన్‌లోడ్ చేయండి.',
    tag: 'HTML / MD',
    keywords: ['html to pdf', 'text to pdf', 'markdown to pdf', 'notes', 'telugu'],
  },
  {
    id: 'edit-pdf',
    group: 'edit',
    icon: PenNib,
    labelEn: 'Edit PDF',
    labelTe: 'PDF ఎడిట్',
    descEn: 'Draw freehand, highlight, add boxes, and stamp text directly on pages.',
    descTe: 'PDF పేజీలపై టెక్స్ట్, పెన్, హైలైట్ మరియు బాక్స్‌లు వేయండి.',
    tag: 'ANNOTATE',
    keywords: ['edit', 'draw', 'pen', 'highlighter', 'box', 'text stamp', 'annotate'],
  },
  {
    id: 'fill-form',
    group: 'edit',
    icon: Textbox,
    labelEn: 'Fill PDF Forms',
    labelTe: 'PDF ఫారమ్ నింపండి',
    descEn: 'Auto-detect fillable AcroForm fields, enter values, and flatten safely.',
    descTe: 'PDF ఫారమ్ ఫీల్డ్‌లను గుర్తించి నింపి లాక్ చేయండి.',
    tag: 'ACROFORM',
    keywords: ['form', 'fill', 'checkbox', 'dropdown', 'acroform', 'application'],
  },
  {
    id: 'crop',
    group: 'edit',
    icon: Crop,
    labelEn: 'Crop PDF Margins',
    labelTe: 'PDF క్రాప్',
    descEn: 'Trim margins losslessly with live CropBox preview on one or all pages.',
    descTe: 'అక్షరాల నాణ్యత కోల్పోకుండా PDF మార్జిన్లను కట్ చేయండి.',
    tag: 'CROPBOX',
    keywords: ['crop', 'trim', 'margin', 'cut edges'],
  },
  {
    id: 'pdf-mark',
    group: 'edit',
    icon: Signature,
    labelEn: 'Sign, Watermark & Numbers',
    labelTe: 'సంతకం & వాటర్‌మార్క్',
    descEn: 'Stamp diagonal watermarks, draw signature, and add EN/తెలుగు footers.',
    descTe: 'వాటర్‌మార్క్, సంతకం మరియు పేజీ నంబర్ ఫుటర్లను PDF పై వేయండి.',
    tag: 'UNICODE',
    keywords: ['sign', 'signature', 'watermark', 'page numbers', 'footer', 'anti misuse', 'kyc'],
  },
  {
    id: 'redact',
    group: 'security',
    icon: EyeSlash,
    labelEn: 'Redact / Mask ID',
    labelTe: 'ID వివరాలు దాచండి',
    descEn: 'Burn permanent solid blackout or pixelate boxes over Aadhaar/PAN info.',
    descTe: 'ఆధార్, PAN లేదా ఫోన్ నంబర్లను శాశ్వతంగా బ్లాక్ చేయండి.',
    tag: 'FLATTENED',
    keywords: ['redact', 'mask', 'aadhaar', 'pan', 'blackout', 'hide', 'blur', 'pixelate', 'kyc'],
  },
  {
    id: 'compare',
    group: 'security',
    icon: Columns,
    labelEn: 'Compare Two PDFs',
    labelTe: 'రెండు PDFల పోలిక',
    descEn: 'Side-by-side page visual compare plus added/removed text change diff.',
    descTe: 'రెండు PDF వెర్షన్లను పక్కపక్కనే మరియు టెక్స్ట్ మార్పులతో పోల్చండి.',
    tag: 'DIFF',
    keywords: ['compare', 'diff', 'versions', 'changes', 'side by side'],
  },
  {
    id: 'metadata',
    group: 'security',
    icon: ShieldCheck,
    labelEn: 'Strip Metadata',
    labelTe: 'మెటాడేటా తొలగించు',
    descEn: 'Inspect and wipe hidden GPS, EXIF, camera, and PDF author tags.',
    descTe: 'ఫోటోలు & PDFలలో ఉన్న GPS, కెమెరా, రచయిత వివరాలను తొలగించండి.',
    tag: 'PRIVACY',
    keywords: ['metadata', 'exif', 'gps', 'strip', 'remove author', 'clean', 'privacy'],
  },
  {
    id: 'image',
    group: 'photo',
    icon: FileImage,
    labelEn: 'Exact-KB & Portal Resize',
    labelTe: 'Exact-KB & సైజ్',
    descEn: 'Compress to target KB, convert JPG/PNG/WebP, or exact Width×Height (px/cm).',
    descTe: 'ఫోటోలను Exact KB కి తగ్గించి JPG/PNG/WebP లేదా px/cm సైజుకు మార్చండి.',
    tag: 'CANVAS',
    keywords: ['image', 'resize', 'kb', 'compress', 'webp', 'jpg', 'png', 'px', 'cm', 'portal'],
  },
  {
    id: 'passport',
    group: 'photo',
    icon: IdentificationBadge,
    labelEn: 'Passport Photo Sheet',
    labelTe: 'పాస్‌పోర్ట్ షీట్',
    descEn: 'Exact-mm 2, 4, 6, or 8 copies on 4×6" or A4 paper with Name + Date strip.',
    descTe: '4×6" లేదా A4 షీట్‌పై 2, 4, 6 లేదా 8 పాస్‌పోర్ట్ ఫోటో కాపీలు.',
    tag: '300 DPI',
    keywords: ['passport', 'visa', 'stamp', '2x2', '35x45', '4x6', 'name date', 'ssc'],
  },
  {
    id: 'idcard',
    group: 'photo',
    icon: IdentificationCard,
    labelEn: 'ID Card Front+Back A4',
    labelTe: 'ID కార్డ్ రెండు వైపులా',
    descEn: 'Exact ISO 7810 (85.6×54 mm) front & back layout centered on one A4.',
    descTe: 'ID కార్డ్ ముందు & వెనుక ఫోటోలను ఒకే A4 పేజీలో అమర్చండి.',
    tag: 'ISO 7810',
    keywords: ['id card', 'front back', 'aadhaar', 'pan', 'voter', 'driving', 'a4', 'xerox'],
  },
  {
    id: 'exampack',
    group: 'photo',
    icon: FileZip,
    labelEn: 'Exam Combo ZIP',
    labelTe: 'ఎగ్జామ్ కాంబో ZIP',
    descEn: '1-tap SSC, GATE, UPSC & Passport packs — photo, sign & PDF in one ZIP.',
    descTe: 'SSC, GATE, UPSC & Passport కోసం ఫోటో, సంతకం & PDF ఒకే ZIP లో.',
    tag: 'PRESETS',
    keywords: ['exam', 'ssc', 'gate', 'upsc', 'passport seva', 'combo', 'zip', 'portal'],
  },
  {
    id: 'signature',
    group: 'photo',
    icon: Signature,
    labelEn: 'Signature Extractor PNG',
    labelTe: 'సంతకం PNG',
    descEn: 'Remove white paper background into a crisp transparent signature PNG.',
    descTe: 'కాగితంపై ఉన్న సంతకాన్ని పారదర్శక PNG గా మార్చండి.',
    tag: 'PNG',
    keywords: ['signature', 'extract', 'transparent', 'paper', 'sign png'],
  },
  {
    id: 'qr',
    group: 'utility',
    icon: QrCode,
    labelEn: 'QR Code Studio',
    labelTe: 'QR కోడ్ స్టూడియో',
    descEn: 'Link, UPI Pay, Wi-Fi, WhatsApp & Contact QR with custom colors, logo & A4 poster PDF.',
    descTe: 'UPI, Wi-Fi, WhatsApp, కాంటాక్ట్ QR కోడ్‌లు — లోగో, రంగు & ప్రింట్ PDF తో.',
    tag: '6 MODES',
    keywords: ['qr', 'code', 'upi', 'wifi', 'vcard', 'contact', 'poster', 'pay', 'logo', 'svg', 'png'],
  },
  {
    id: 'resume',
    group: 'utility',
    icon: ReadCvLogo,
    labelEn: 'Quick Resume Builder',
    labelTe: 'రెజ్యూమే బిల్డర్',
    descEn: 'Auto-saved ATS-friendly A4 resume builder with live preview & instant PDF export.',
    descTe: 'సులభమైన ATS రెజ్యూమే తయారు చేసి A4 PDF గా డౌన్‌లోడ్ చేయండి.',
    tag: 'ATS PDF',
    keywords: ['resume', 'cv', 'biodata', 'job', 'student', 'fresher', 'pdf'],
  },
  {
    id: 'age',
    group: 'utility',
    icon: CalendarBlank,
    labelEn: 'Age, Compare & FLAMES',
    labelTe: 'వయస్సు, పోలిక & FLAMES',
    descEn: 'Live even age, milestones, N-person age comparison, FLAMES game, exam cutoff & working days.',
    descTe: 'లైవ్ వయస్సు, N మంది పోలిక, FLAMES గేమ్, పరీక్ష కటాఫ్ & పని దినాల లెక్కింపు.',
    tag: '4-IN-1',
    keywords: [
      'age',
      'date',
      'dob',
      'cutoff',
      'eligibility',
      'ssc',
      'upsc',
      'days',
      'compare',
      'age gap',
      'family',
      'flames',
      'love',
      'friends',
      'marriage',
      'zodiac',
      'birthday',
      'half birthday',
      'milestone',
      'working days',
      'retirement',
      'leap year',
    ],
  },
  {
    id: 'text-utils',
    group: 'utility',
    icon: TextAa,
    labelEn: 'Word Counter & Cleaner',
    labelTe: 'వర్డ్ కౌంటర్ & క్లీనర్',
    descEn: 'Live word/char/read-time count, case convert, trim spaces, dedupe & sort A–Z.',
    descTe: 'పదాలు, అక్షరాలు లెక్కించండి, కేస్ మార్చండి, డూప్లికేట్ లైన్లు తొలగించండి.',
    tag: 'TEXT',
    keywords: ['word count', 'character', 'uppercase', 'lowercase', 'title case', 'clean', 'sort', 'dedupe'],
  },
  {
    id: 'whatsapp',
    group: 'utility',
    icon: WhatsappLogo,
    labelEn: 'WhatsApp Direct',
    labelTe: 'WhatsApp డైరెక్ట్',
    descEn: 'Message any print-shop or office number without saving to Contacts.',
    descTe: 'నంబర్ సేవ్ చేయకుండానే నేరుగా WhatsApp చాట్ తెరవండి.',
    tag: 'UTILITY',
    keywords: ['whatsapp', 'no save', 'direct', 'chat', 'print shop'],
  },
];

const QUICK_CHIPS = [
  { label: 'small pdf', q: 'small pdf' },
  { label: 'passport', q: 'passport' },
  { label: 'aadhaar hide', q: 'aadhaar hide' },
  { label: 'pdf to word', q: 'pdf to word' },
  { label: 'ssc exam', q: 'ssc' },
  { label: 'సంతకం', q: 'సంతకం' },
];

const VALID_IDS = new Set<string>(TOOLS.map((t) => t.id));

function readInitialTool(): ToolId | null {
  if (typeof window === 'undefined') return null;
  const param = new URLSearchParams(window.location.search).get('tool');
  if (param && VALID_IDS.has(param)) return param as ToolId;
  const seo = findSeoRouteByPath(window.location.pathname);
  return seo?.toolId && VALID_IDS.has(seo.toolId) ? (seo.toolId as ToolId) : null;
}

interface WebStudioProps {
  lang: Lang;
  setLang: (l: Lang) => void;
  onExit: () => void;
}

export default function WebStudio({ lang, setLang, onExit }: WebStudioProps) {
  const [activeId, setActiveId] = useState<ToolId | null>(readInitialTool);
  const [query, setQuery] = useState('');
  const [groupFilter, setGroupFilter] = useState<'all' | GroupId>('all');
  const [saveRequest, setSaveRequest] = useState<SaveRequest | null>(null);
  const searchRef = useRef<HTMLInputElement>(null);

  // Wire global Save As modal for every single tool download!
  useEffect(() => {
    registerSaveHandler((req) => setSaveRequest(req));
    return () => registerSaveHandler(null);
  }, []);

  // Keep clean SEO URL + meta tags synced with active tool
  useEffect(() => {
    const currentRoute = findSeoRouteByPath(window.location.pathname);
    if (activeId) {
      const currentTab = new URLSearchParams(window.location.search).get('tab');
      const targetRoute =
        currentRoute && currentRoute.toolId === activeId
          ? currentRoute
          : getPrimaryRouteForTool(activeId, currentTab ?? undefined);
      if (targetRoute) {
        const nextSearch =
          targetRoute.slug === 'age-calculator' && currentTab === 'dates' ? '?tab=dates' : '';
        if (window.location.pathname !== `/${targetRoute.slug}` || window.location.search !== nextSearch) {
          window.history.replaceState({}, '', `/${targetRoute.slug}${nextSearch}`);
        }
        applySeoMeta({
          title: targetRoute.title,
          description: targetRoute.description,
          canonicalUrl: `${SITE_ORIGIN}/${targetRoute.slug}`,
        });
      }
    } else {
      const hubRoute = findSeoRouteByPath('/studio');
      if (window.location.pathname !== '/studio' || window.location.search) {
        window.history.replaceState({}, '', '/studio');
      }
      if (hubRoute) {
        applySeoMeta({
          title: hubRoute.title,
          description: hubRoute.description,
          canonicalUrl: `${SITE_ORIGIN}/studio`,
        });
      }
    }
  }, [activeId]);

  // Ctrl+K / / focuses smart search when on the All-Tools hub
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (activeId) return;
      const inInput = ['INPUT', 'TEXTAREA', 'SELECT'].includes(document.activeElement?.tagName ?? '');
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        searchRef.current?.focus();
      } else if (e.key === '/' && !inInput) {
        e.preventDefault();
        searchRef.current?.focus();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [activeId]);

  const active = activeId ? TOOLS.find((t) => t.id === activeId) ?? null : null;

  const filteredTools = useMemo(() => {
    const searched = query.trim() ? searchTools(TOOLS, query) : TOOLS;
    if (groupFilter === 'all' || query.trim()) return searched;
    return searched.filter((t) => t.group === groupFilter);
  }, [query, groupFilter]);

  const openTool = (id: ToolId) => {
    setActiveId(id);
    window.scrollTo({ top: 0 });
  };

  return (
    <div className="min-h-[100dvh] bg-[#0A0A0C] text-zinc-100">
      <header className="sticky top-0 z-40 border-b border-zinc-800/80 bg-[#0A0A0C]/90 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={active ? () => setActiveId(null) : onExit}
              className="inline-flex h-9 items-center gap-1.5 rounded-full border border-zinc-800 bg-zinc-900/70 px-3 text-xs font-medium text-zinc-300 transition-colors hover:border-zinc-700 hover:text-zinc-50"
            >
              <ArrowLeft size={14} weight="regular" />
              <span>{active ? (lang === 'en' ? 'All Tools' : 'అన్ని టూల్స్') : (lang === 'en' ? 'Overview' : 'వెనుకకు')}</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveId(null)}
              className="flex items-center gap-2 text-sm font-semibold tracking-tight text-zinc-50"
            >
              <img src="/owndocs-logo.png" alt="OwnDocs logo" className="h-7 w-7 rounded-md object-cover" />
              <span className="hidden sm:inline">
                OwnDocs <span className="font-mono text-[11px] font-normal text-emerald-400">Studio</span>
              </span>
            </button>
          </div>

          <div className="flex items-center gap-2.5">
            <span className="hidden items-center gap-1.5 rounded-full border border-zinc-800 bg-zinc-900/50 px-3 py-1 font-mono text-[11px] text-zinc-400 md:inline-flex">
              <WifiSlash size={13} className="text-emerald-400" />
              <span>{lang === 'en' ? 'Zero uploads · Local browser' : 'బ్రౌజర్‌లోనే ప్రాసెస్'}</span>
            </span>

            <div className="inline-flex items-center rounded-full border border-zinc-800 bg-zinc-900/70 p-0.5 text-xs">
              {(['en', 'te'] as const).map((code) => {
                const isAct = lang === code;
                return (
                  <button
                    key={code}
                    type="button"
                    onClick={() => setLang(code)}
                    className={`relative rounded-full px-2.5 py-1 font-medium transition-colors ${
                      isAct ? 'text-zinc-950' : 'text-zinc-400 hover:text-zinc-200'
                    }`}
                  >
                    {isAct && (
                      <motion.span
                        layoutId="studio-lang-pill"
                        transition={{ type: 'spring', stiffness: 420, damping: 32 }}
                        className="absolute inset-0 rounded-full bg-zinc-100"
                      />
                    )}
                    <span className="relative z-10">{code === 'en' ? 'EN' : 'తెలుగు'}</span>
                  </button>
                );
              })}
            </div>

            <a
              href="https://github.com/likhith3035/OwnDocs/releases"
              target="_blank"
              rel="noreferrer"
              className="hidden items-center gap-1.5 rounded-full border border-zinc-700 px-3.5 py-1.5 text-xs font-medium text-zinc-200 hover:bg-zinc-900 sm:inline-flex"
            >
              <DownloadSimple size={14} />
              <span>{lang === 'en' ? 'Get APK' : 'APK'}</span>
            </a>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8 lg:py-10">
        <AnimatePresence mode="wait">
          {!active ? (
            /* ── All-Tools Category Hub (iLovePDF clarity, OwnDocs matte taste) ── */
            <motion.div
              key="hub"
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -6 }}
              transition={{ duration: 0.18, ease: [0.16, 1, 0.3, 1] }}
              className="space-y-8"
            >
              {/* Hub header + Intelligent Search */}
              <div className="flex flex-col gap-6 border-b border-zinc-800/80 pb-8 lg:flex-row lg:items-end lg:justify-between">
                <div className="max-w-2xl">
                  <div className="inline-flex items-center gap-2 font-mono text-[11px] uppercase tracking-[0.18em] text-emerald-400">
                    <LiveDot />
                    <span>{TOOLS.length} {lang === 'en' ? 'Zero-Upload Tools' : 'ఆఫ్‌లైన్ టూల్స్'}</span>
                  </div>
                  <h1 className="mt-3 text-3xl font-semibold tracking-tight text-zinc-50 md:text-4xl">
                    {lang === 'en' ? 'Every document tool, right in your browser.' : 'అన్ని డాక్యుమెంట్ టూల్స్ ఒకే చోట.'}
                  </h1>
                  <p className="mt-2.5 text-sm leading-relaxed text-zinc-400">
                    {lang === 'en'
                      ? 'Pick a category below or type what you want to do — files never leave your device.'
                      : 'కింది విభాగం ఎంచుకోండి లేదా ఏం చేయాలో వెతకండి — ఫైళ్లు మీ ఫోన్‌లోనే ఉంటాయి.'}
                  </p>
                </div>

                {/* Intelligent Search Bar */}
                <div className="w-full max-w-md space-y-2.5">
                  <div className="relative">
                    <MagnifyingGlass
                      size={17}
                      weight="regular"
                      className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-zinc-500"
                    />
                    <input
                      ref={searchRef}
                      value={query}
                      onChange={(e) => setQuery(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' && filteredTools.length > 0 && query.trim()) {
                          openTool(filteredTools[0].id);
                        }
                      }}
                      placeholder={
                        lang === 'en'
                          ? 'Search tools... (e.g. "small pdf", "aadhaar", "సంతకం")'
                          : 'టూల్స్ వెతకండి... (ఉదా. "సైజ్", "పాస్‌పోర్ట్")'
                      }
                      className="h-11 w-full rounded-full border border-zinc-700/90 bg-[#111113] pl-10 pr-16 text-sm text-zinc-100 placeholder:text-zinc-500 outline-none transition-colors focus:border-emerald-500/60"
                    />
                    {query ? (
                      <button
                        type="button"
                        onClick={() => setQuery('')}
                        className="absolute right-3 top-1/2 inline-flex h-6 w-6 -translate-y-1/2 items-center justify-center rounded-full text-zinc-400 hover:text-white"
                        aria-label="Clear search"
                      >
                        <X size={13} />
                      </button>
                    ) : (
                      <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 rounded border border-zinc-800 px-1.5 py-0.5 font-mono text-[10px] text-zinc-500">
                        Ctrl K
                      </span>
                    )}
                  </div>

                  <div className="flex flex-wrap gap-1.5">
                    {QUICK_CHIPS.map((chip) => (
                      <button
                        key={chip.label}
                        type="button"
                        onClick={() => setQuery(chip.q)}
                        className="rounded-full border border-zinc-800/90 bg-[#111113] px-2.5 py-0.5 text-[11px] text-zinc-400 transition-colors hover:border-zinc-600 hover:text-zinc-200"
                      >
                        {chip.label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              {/* Category Filter Pills */}
              {!query.trim() && (
                <div className="flex flex-wrap gap-1.5">
                  <button
                    type="button"
                    onClick={() => setGroupFilter('all')}
                    className={`rounded-full border px-3.5 py-1.5 text-xs font-medium transition-colors ${
                      groupFilter === 'all'
                        ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                        : 'border-zinc-800 bg-[#111113] text-zinc-400 hover:text-zinc-200'
                    }`}
                  >
                    {lang === 'en' ? 'All' : 'అన్నీ'} <span className="ml-1 font-mono text-[10px] opacity-75">{TOOLS.length}</span>
                  </button>
                  {GROUPS.map((g) => {
                    const count = TOOLS.filter((t) => t.group === g.id).length;
                    const isAct = groupFilter === g.id;
                    return (
                      <button
                        key={g.id}
                        type="button"
                        onClick={() => setGroupFilter(g.id)}
                        className={`rounded-full border px-3.5 py-1.5 text-xs font-medium transition-colors ${
                          isAct
                            ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                            : 'border-zinc-800 bg-[#111113] text-zinc-400 hover:text-zinc-200'
                        }`}
                      >
                        {lang === 'en' ? g.en : g.te}{' '}
                        <span className="ml-1 font-mono text-[10px] opacity-75">{count}</span>
                      </button>
                    );
                  })}
                </div>
              )}

              {/* Search Results vs Grouped Category Directory */}
              {query.trim() ? (
                filteredTools.length === 0 ? (
                  <div className="rounded-2xl border border-dashed border-zinc-800 py-14 text-center">
                    <p className="text-sm text-zinc-400">
                      {lang === 'en' ? `No tool matched "${query}".` : `"${query}" కు ఏ టూల్ దొరకలేదు.`}
                    </p>
                    <button
                      type="button"
                      onClick={() => setQuery('')}
                      className="mt-3 rounded-full border border-zinc-700 px-4 py-1.5 text-xs text-zinc-200 hover:bg-zinc-900"
                    >
                      {lang === 'en' ? 'Clear search' : 'క్లియర్'}
                    </button>
                  </div>
                ) : (
                  <div className="space-y-4">
                    <p className="font-mono text-xs text-zinc-500">
                      {filteredTools.length} matching tool(s) · press Enter to open top result
                    </p>
                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
                      {filteredTools.map((tool) => {
                        const Icon = tool.icon;
                        return (
                          <button
                            key={tool.id}
                            type="button"
                            onClick={() => openTool(tool.id)}
                            className="group flex flex-col justify-between rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 text-left transition-colors hover:border-emerald-500/40 hover:bg-[#141418]"
                          >
                            <div>
                              <div className="flex items-center justify-between">
                                <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-zinc-800 bg-zinc-900 text-zinc-200 group-hover:text-emerald-400">
                                  <Icon size={18} weight="regular" />
                                </span>
                                <span className="font-mono text-[10px] tracking-wider text-zinc-500">{tool.tag}</span>
                              </div>
                              <h3 className="mt-4 text-sm font-semibold text-zinc-100 group-hover:text-emerald-300">
                                {lang === 'en' ? tool.labelEn : tool.labelTe}
                              </h3>
                              <p className="mt-1 text-xs leading-relaxed text-zinc-400">
                                {lang === 'en' ? tool.descEn : tool.descTe}
                              </p>
                            </div>
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )
              ) : (
                <div className="space-y-10">
                  {GROUPS.filter((g) => groupFilter === 'all' || groupFilter === g.id).map((grp) => {
                    const items = TOOLS.filter((t) => t.group === grp.id);
                    return (
                      <section key={grp.id}>
                        <div className="mb-3.5 flex items-baseline justify-between border-b border-zinc-800/70 pb-2">
                          <h2 className="font-mono text-[11px] uppercase tracking-[0.18em] text-zinc-400">
                            {lang === 'en' ? grp.en : grp.te}
                          </h2>
                          <span className="font-mono text-[11px] text-zinc-600">{items.length}</span>
                        </div>
                        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
                          {items.map((tool) => {
                            const Icon = tool.icon;
                            return (
                              <button
                                key={tool.id}
                                type="button"
                                onClick={() => openTool(tool.id)}
                                className="group flex flex-col justify-between rounded-2xl border border-zinc-800/90 bg-[#111113] p-5 text-left transition-all duration-200 hover:-translate-y-0.5 hover:border-emerald-500/40 hover:bg-[#141418]"
                              >
                                <div>
                                  <div className="flex items-center justify-between">
                                    <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-zinc-800 bg-zinc-950 text-zinc-200 transition-colors group-hover:border-emerald-500/30 group-hover:text-emerald-400">
                                      <Icon size={18} weight="regular" />
                                    </span>
                                    <span className="font-mono text-[10px] tracking-wider text-zinc-500">{tool.tag}</span>
                                  </div>
                                  <h3 className="mt-4 text-sm font-semibold text-zinc-100 transition-colors group-hover:text-emerald-300">
                                    {lang === 'en' ? tool.labelEn : tool.labelTe}
                                  </h3>
                                  <p className="mt-1.5 text-xs leading-relaxed text-zinc-400">
                                    {lang === 'en' ? tool.descEn : tool.descTe}
                                  </p>
                                </div>
                              </button>
                            );
                          })}
                        </div>
                      </section>
                    );
                  })}
                </div>
              )}

              {/* Honest Android APK vs Web note */}
              <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-zinc-800/90 bg-[#111113] p-5">
                <p className="max-w-[66ch] text-xs leading-relaxed text-zinc-400">
                  {lang === 'en'
                    ? 'Need bundled offline AI background cutout for passports, AES-256 PDF lock/unlock, offline OCR, or a native .docx Word Studio? Grab the free 19.98 MB Android APK.'
                    : 'పాస్‌పోర్ట్ బ్యాక్‌గ్రౌండ్ రిమూవల్, AES-256 PDF లాక్, ఆఫ్‌లైన్ OCR లేదా .docx ఎడిటర్ కోసం Android APK డౌన్‌లోడ్ చేయండి.'}
                </p>
                <a
                  href="https://github.com/likhith3035/OwnDocs/releases"
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex h-9 items-center gap-2 rounded-full border border-emerald-500/40 bg-emerald-500/10 px-4 text-xs font-medium text-emerald-300 hover:bg-emerald-500/15"
                >
                  <DownloadSimple size={14} weight="bold" />
                  <span>{lang === 'en' ? 'Android APK (19.98 MB)' : 'Android APK'}</span>
                </a>
              </div>
            </motion.div>
          ) : (
            /* ── Focused Single Tool Workspace ── */
            <motion.div
              key={active.id}
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -6 }}
              transition={{ duration: 0.18, ease: [0.16, 1, 0.3, 1] }}
            >
              <div className="mb-6 flex flex-wrap items-end justify-between gap-4 border-b border-zinc-800/80 pb-5">
                <div>
                  <span className="font-mono text-[11px] uppercase tracking-[0.18em] text-emerald-400">
                    {active.tag}
                  </span>
                  <h1 className="mt-2 text-2xl font-semibold tracking-tight text-zinc-50 md:text-3xl">
                    {lang === 'en' ? active.labelEn : active.labelTe}
                  </h1>
                  <p className="mt-1.5 max-w-[65ch] text-sm text-zinc-400">
                    {lang === 'en' ? active.descEn : active.descTe}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setActiveId(null)}
                  className="inline-flex h-9 items-center gap-1.5 rounded-full border border-zinc-800 bg-[#111113] px-3.5 text-xs text-zinc-300 hover:border-zinc-600 hover:text-white"
                >
                  <ArrowLeft size={13} />
                  <span>{lang === 'en' ? 'Switch tool' : 'వేరే టూల్'}</span>
                </button>
              </div>

              {active.id === 'pdf-org' && <PdfOrganizeTool lang={lang} />}
              {active.id === 'scan' && <ScanToPdfTool lang={lang} />}
              {active.id === 'compress' && <PdfCompressTool lang={lang} />}
              {active.id === 'repair' && <RepairPdfTool lang={lang} />}
              {active.id === 'convert' && <PdfConvertTool lang={lang} />}
              {active.id === 'office-pdf' && <OfficeToPdfTool lang={lang} />}
              {active.id === 'img-pdf' && <ImagesToPdfTool lang={lang} />}
              {active.id === 'text-pdf' && <TextToPdfTool lang={lang} />}
              {active.id === 'edit-pdf' && <EditPdfTool lang={lang} />}
              {active.id === 'fill-form' && <FillFormTool lang={lang} />}
              {active.id === 'crop' && <CropPdfTool lang={lang} />}
              {active.id === 'pdf-mark' && <PdfMarkupTool lang={lang} />}
              {active.id === 'redact' && <RedactTool lang={lang} />}
              {active.id === 'compare' && <ComparePdfTool lang={lang} />}
              {active.id === 'metadata' && <MetadataTool lang={lang} />}
              {active.id === 'image' && <ImageTool lang={lang} />}
              {active.id === 'passport' && <PassportTool lang={lang} />}
              {active.id === 'idcard' && <IdCardTool lang={lang} />}
              {active.id === 'exampack' && <ExamPackTool lang={lang} />}
              {active.id === 'signature' && <SignatureTool lang={lang} />}
              {active.id === 'qr' && <QrTool lang={lang} />}
              {active.id === 'resume' && <ResumeBuilderTool lang={lang} />}
              {active.id === 'age' && <DateCalcTool lang={lang} />}
              {active.id === 'text-utils' && <TextUtilsTool lang={lang} />}
              {active.id === 'whatsapp' && <WhatsAppTool lang={lang} />}
            </motion.div>
          )}
        </AnimatePresence>
      </main>

      {/* Global pre-save filename dialog for all 25 tools */}
      <SaveAsModal lang={lang} request={saveRequest} onClose={() => setSaveRequest(null)} />
    </div>
  );
}
