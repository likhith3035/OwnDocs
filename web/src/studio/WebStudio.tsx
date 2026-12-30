import { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import {
  ArrowLeft,
  ArrowsClockwise,
  ArrowsInSimple,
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
  PenNib,
  QrCode,
  Scissors,
  ShieldCheck,
  Signature,
  WhatsappLogo,
  WifiSlash,
} from '@phosphor-icons/react';
import type { Lang } from '../data/site';
import { LiveDot } from '../components/LiveDot';
import { PdfCompressTool } from './tools/PdfCompressTool';
import { PdfConvertTool } from './tools/PdfConvertTool';
import { CropPdfTool } from './tools/CropPdfTool';
import { ComparePdfTool } from './tools/ComparePdfTool';
import { TextToPdfTool } from './tools/TextToPdfTool';
import { RepairPdfTool } from './tools/RepairPdfTool';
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
import { WhatsAppTool } from './tools/WhatsAppTool';

type ToolId =
  | 'compress'
  | 'convert'
  | 'pdf-org'
  | 'crop'
  | 'compare'
  | 'img-pdf'
  | 'text-pdf'
  | 'pdf-mark'
  | 'repair'
  | 'image'
  | 'passport'
  | 'idcard'
  | 'exampack'
  | 'redact'
  | 'signature'
  | 'metadata'
  | 'qr'
  | 'whatsapp';

const TOOLS: Array<{
  id: ToolId;
  group: 'pdf' | 'photo' | 'utility';
  icon: typeof FileImage;
  labelEn: string;
  labelTe: string;
  descEn: string;
  descTe: string;
  tag: string;
}> = [
  {
    id: 'compress',
    group: 'pdf',
    icon: ArrowsInSimple,
    labelEn: 'Compress PDF',
    labelTe: 'PDF సైజ్ తగ్గించు',
    descEn: 'Shrink PDFs with Extreme, Balanced, Print HQ, or Exact Target KB + Grayscale Boost.',
    descTe: 'Extreme, Balanced, Print HQ లేదా Exact KB ద్వారా PDF సైజ్ తగ్గించండి.',
    tag: 'EXACT KB',
  },
  {
    id: 'pdf-org',
    group: 'pdf',
    icon: Scissors,
    labelEn: 'Organize / Merge / Split',
    labelTe: 'PDF కలపండి / విభజించు',
    descEn: 'Merge PDFs, reorder/rotate/delete pages, extract PDF, export ZIP, or stitch into one long image.',
    descTe: 'PDFలు కలపండి, పేజీల క్రమం మార్చండి, రొటేట్ చేయండి లేదా పొడవు ఫోటోగా చేయండి.',
    tag: 'PDF-LIB',
  },
  {
    id: 'convert',
    group: 'pdf',
    icon: FileDoc,
    labelEn: 'PDF → Word / MD / CSV / PPT',
    labelTe: 'PDF → Word / MD / CSV',
    descEn: 'Convert PDFs locally into editable .docx, Markdown (.md), Excel CSV, or PowerPoint (.pptx) slides.',
    descTe: 'PDF ని .docx, Markdown, Excel CSV లేదా PowerPoint (.pptx) గా మార్చండి.',
    tag: 'CONVERT',
  },
  {
    id: 'crop',
    group: 'pdf',
    icon: Crop,
    labelEn: 'Crop PDF Margins',
    labelTe: 'PDF క్రాప్',
    descEn: 'Losslessly trim white margins on one page or every page with a live CropBox preview.',
    descTe: 'అక్షరాల స్పష్టత కోల్పోకుండా PDF మార్జిన్లను కట్ చేయండి.',
    tag: 'CROPBOX',
  },
  {
    id: 'compare',
    group: 'pdf',
    icon: Columns,
    labelEn: 'Compare Two PDFs',
    labelTe: 'రెండు PDFల పోలిక',
    descEn: 'Side-by-side page visual compare plus automatic added/removed text change detection.',
    descTe: 'రెండు PDF వెర్షన్లను పక్కపక్కనే మరియు టెక్స్ట్ మార్పులతో పోల్చి చూడండి.',
    tag: 'DIFF',
  },
  {
    id: 'text-pdf',
    group: 'pdf',
    icon: FileText,
    labelEn: 'Text / Markdown → PDF',
    labelTe: 'టెక్స్ట్ → PDF',
    descEn: 'Write or paste notes, Markdown headings, or Telugu (తెలుగు) text and export a crisp A4 PDF.',
    descTe: 'నోట్స్ లేదా తెలుగు టెక్స్ట్ రాసి A4 PDF గా డౌన్‌లోడ్ చేయండి.',
    tag: 'UNICODE',
  },
  {
    id: 'repair',
    group: 'pdf',
    icon: ArrowsClockwise,
    labelEn: 'Repair PDF',
    labelTe: 'PDF రిపేర్',
    descEn: 'Rebuild broken xref tables losslessly first, with tolerant page-by-page pixel recovery fallback.',
    descTe: 'సరిగ్గా తెరవని PDF ఫైళ్లను స్థానికంగా రిపేర్ చేయండి.',
    tag: 'RECOVER',
  },
  {
    id: 'img-pdf',
    group: 'pdf',
    icon: FilePdf,
    labelEn: 'Images → PDF / N-Up',
    labelTe: 'ఫోటోలు → PDF',
    descEn: 'Combine & reorder images into A4/Letter PDF with 1, 2, 4, or 6 per sheet print saver.',
    descTe: 'ఫోటోలను PDF గా మార్చండి — పేజీకి 1, 2, 4 లేదా 6 ప్రింట్ సేవర్.',
    tag: 'N-UP',
  },
  {
    id: 'pdf-mark',
    group: 'pdf',
    icon: PenNib,
    labelEn: 'Sign & Watermark',
    labelTe: 'సంతకం & వాటర్‌మార్క్',
    descEn: 'Stamp diagonal watermarks, draw your signature, and add EN/తెలుగు page-number footers.',
    descTe: 'వాటర్‌మార్క్, సంతకం మరియు తెలుగు/ఇంగ్లీష్ పేజీ నంబర్ ఫుటర్లు వేయండి.',
    tag: 'UNICODE',
  },
  {
    id: 'image',
    group: 'photo',
    icon: FileImage,
    labelEn: 'Exact-KB & Resize',
    labelTe: 'Exact-KB & సైజ్',
    descEn: 'Compress images to target KB, convert JPG/PNG/WebP, or set exact Width × Height (px / cm).',
    descTe: 'ఫోటోలను ఖచ్చితమైన KB కి తగ్గించి JPG/PNG/WebP లేదా px/cm సైజుకు మార్చండి.',
    tag: 'CANVAS',
  },
  {
    id: 'passport',
    group: 'photo',
    icon: IdentificationBadge,
    labelEn: 'Passport Sheet',
    labelTe: 'పాస్‌పోర్ట్ షీట్',
    descEn: 'Exact-mm 2, 4, 6, or 8 copy sheets on 4×6" or A4 paper with Name + Date exam strip.',
    descTe: '4×6" లేదా A4 షీట్‌పై 2, 4, 6 లేదా 8 పాస్‌పోర్ట్ ఫోటో కాపీలు.',
    tag: '300 DPI',
  },
  {
    id: 'idcard',
    group: 'photo',
    icon: IdentificationCard,
    labelEn: 'ID Card Front+Back',
    labelTe: 'ID కార్డ్ రెండు వైపులా',
    descEn: 'Place front & back ID photos at real ISO 7810 (85.6×54 mm) size centered on A4.',
    descTe: 'ID కార్డ్ ముందు & వెనుక ఫోటోలను ఒకే A4 పేజీపై నిజమైన సైజులో అమర్చండి.',
    tag: 'ISO 7810',
  },
  {
    id: 'exampack',
    group: 'photo',
    icon: FileZip,
    labelEn: 'Exam Combo ZIP',
    labelTe: 'ఎగ్జామ్ కాంబో ZIP',
    descEn: '1-tap SSC, GATE, UPSC & Passport Seva packs — photo, sign & PDF zipped to exact limits.',
    descTe: 'SSC, GATE, UPSC & Passport కోసం ఫోటో, సంతకం & PDF ఒకే ZIP లో.',
    tag: 'PRESETS',
  },
  {
    id: 'redact',
    group: 'utility',
    icon: EyeSlash,
    labelEn: 'Redact / Mask ID',
    labelTe: 'ID వివరాలు దాచండి',
    descEn: 'Draw permanent blackout or pixelate boxes over Aadhaar, PAN, or private numbers.',
    descTe: 'ఆధార్, PAN లేదా ఫోన్ నంబర్లను ఎవరూ చూడకుండా శాశ్వతంగా బ్లాక్ చేయండి.',
    tag: 'FLATTENED',
  },
  {
    id: 'signature',
    group: 'utility',
    icon: Signature,
    labelEn: 'Signature Extractor',
    labelTe: 'సంతకం PNG',
    descEn: 'Convert a pen signature photo on notebook paper into a crisp transparent PNG.',
    descTe: 'కాగితంపై ఉన్న సంతకాన్ని పారదర్శక PNG గా మార్చండి.',
    tag: 'PNG',
  },
  {
    id: 'metadata',
    group: 'utility',
    icon: ShieldCheck,
    labelEn: 'Strip Metadata',
    labelTe: 'మెటాడేటా తొలగించు',
    descEn: 'Inspect and wipe hidden GPS, camera, EXIF, and PDF author/creator metadata.',
    descTe: 'ఫోటోలు & PDFలలో ఉన్న GPS, కెమెరా మరియు రచయిత వివరాలను తొలగించండి.',
    tag: 'PRIVACY',
  },
  {
    id: 'qr',
    group: 'utility',
    icon: QrCode,
    labelEn: 'QR Code Maker',
    labelTe: 'QR కోడ్',
    descEn: 'Generate offline PNG/SVG QR codes for resumes, links, emails, or UPI IDs.',
    descTe: 'లింక్‌లు, రెజ్యూమే లేదా UPI కోసం ఆఫ్‌లైన్ PNG/SVG QR కోడ్‌లు.',
    tag: 'SVG / PNG',
  },
  {
    id: 'whatsapp',
    group: 'utility',
    icon: WhatsappLogo,
    labelEn: 'WhatsApp Direct',
    labelTe: 'WhatsApp డైరెక్ట్',
    descEn: 'Start a WhatsApp chat with any print-shop or office number without saving contacts.',
    descTe: 'నంబర్ సేవ్ చేయకుండానే నేరుగా WhatsApp చాట్ తెరవండి.',
    tag: 'UTILITY',
  },
];

const VALID_IDS = new Set<string>(TOOLS.map((t) => t.id));

function readInitialTool(): ToolId {
  if (typeof window === 'undefined') return 'compress';
  const param = new URLSearchParams(window.location.search).get('tool');
  return param && VALID_IDS.has(param) ? (param as ToolId) : 'compress';
}

interface WebStudioProps {
  lang: Lang;
  setLang: (l: Lang) => void;
  onExit: () => void;
}

export default function WebStudio({ lang, setLang, onExit }: WebStudioProps) {
  const [activeId, setActiveId] = useState<ToolId>(readInitialTool);
  const active = TOOLS.find((t) => t.id === activeId) ?? TOOLS[0];

  useEffect(() => {
    const url = new URL(window.location.href);
    url.searchParams.set('tool', activeId);
    window.history.replaceState({}, '', `${url.pathname}${url.search}`);
  }, [activeId]);

  const groups: Array<{ id: 'pdf' | 'photo' | 'utility'; en: string; te: string }> = [
    { id: 'pdf', en: 'PDF Tools', te: 'PDF టూల్స్' },
    { id: 'photo', en: 'Photo & Exam', te: 'ఫోటో & పరీక్షలు' },
    { id: 'utility', en: 'Privacy & Utility', te: 'ప్రైవసీ & ఇతర' },
  ];

  return (
    <div className="min-h-[100dvh] bg-[#0A0A0C] text-zinc-100">
      <header className="sticky top-0 z-40 border-b border-zinc-800/80 bg-[#0A0A0C]/90 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={onExit}
              className="inline-flex h-9 items-center gap-1.5 rounded-full border border-zinc-800 bg-zinc-900/70 px-3 text-xs font-medium text-zinc-300 transition-colors hover:border-zinc-700 hover:text-zinc-50"
            >
              <ArrowLeft size={14} weight="regular" />
              <span className="hidden sm:inline">{lang === 'en' ? 'Overview' : 'వెనుకకు'}</span>
            </button>

            <div className="flex items-center gap-2.5">
              <img src="/owndocs-logo.png" alt="OwnDocs logo" className="h-7 w-7 rounded-md object-cover" />
              <span className="text-sm font-semibold tracking-tight text-zinc-50">
                OwnDocs <span className="font-mono text-[11px] font-normal text-emerald-400">Studio</span>
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            <span className="hidden items-center gap-1.5 rounded-full border border-zinc-800 bg-zinc-900/50 px-3 py-1 font-mono text-[11px] text-zinc-400 md:inline-flex">
              <WifiSlash size={13} className="text-emerald-400" />
              <span>{lang === 'en' ? 'Zero uploads · Local tab' : 'బ్రౌజర్‌లోనే ప్రాసెస్'}</span>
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
        <div className="grid grid-cols-1 gap-8 lg:grid-cols-12">
          <aside className="lg:col-span-3">
            <div className="mb-4 flex items-center gap-2 text-xs text-zinc-400">
              <LiveDot />
              <span>{lang === 'en' ? '18 local tools · Files stay here' : '18 ఆఫ్‌లైన్ టూల్స్'}</span>
            </div>

            {/* Mobile horizontal strip */}
            <nav
              className="flex gap-1.5 overflow-x-auto pb-2 lg:hidden"
              aria-label="Web Studio Tools"
            >
              {TOOLS.map((tool) => {
                const Icon = tool.icon;
                const isAct = tool.id === activeId;
                return (
                  <button
                    key={tool.id}
                    type="button"
                    onClick={() => setActiveId(tool.id)}
                    className={`inline-flex shrink-0 items-center gap-2 rounded-full border px-3 py-1.5 text-xs font-medium whitespace-nowrap transition-colors ${
                      isAct
                        ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                        : 'border-zinc-800 bg-[#111113] text-zinc-400'
                    }`}
                  >
                    <Icon size={14} />
                    <span>{lang === 'en' ? tool.labelEn : tool.labelTe}</span>
                  </button>
                );
              })}
            </nav>

            {/* Desktop grouped rail */}
            <nav className="hidden space-y-5 lg:block" aria-label="Web Studio Tools">
              {groups.map((grp) => (
                <div key={grp.id}>
                  <p className="mb-1.5 px-3 font-mono text-[10px] uppercase tracking-[0.16em] text-zinc-500">
                    {lang === 'en' ? grp.en : grp.te}
                  </p>
                  <div className="space-y-0.5">
                    {TOOLS.filter((t) => t.group === grp.id).map((tool) => {
                      const Icon = tool.icon;
                      const isAct = tool.id === activeId;
                      return (
                        <button
                          key={tool.id}
                          type="button"
                          onClick={() => setActiveId(tool.id)}
                          className={`relative flex w-full items-center gap-2.5 rounded-xl px-3 py-2 text-left text-[13px] transition-colors ${
                            isAct
                              ? 'text-zinc-50'
                              : 'text-zinc-400 hover:bg-zinc-900/60 hover:text-zinc-200'
                          }`}
                        >
                          {isAct && (
                            <motion.span
                              layoutId="studio-tool-active"
                              transition={{ type: 'spring', stiffness: 360, damping: 32 }}
                              className="absolute inset-0 rounded-xl border border-emerald-500/30 bg-emerald-500/10"
                            />
                          )}
                          <Icon
                            size={16}
                            weight="regular"
                            className={`relative z-10 shrink-0 ${isAct ? 'text-emerald-400' : 'text-zinc-500'}`}
                          />
                          <span className="relative z-10 font-medium">
                            {lang === 'en' ? tool.labelEn : tool.labelTe}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              ))}
            </nav>

            <div className="mt-6 hidden rounded-2xl border border-zinc-800/80 bg-[#111113] p-4 lg:block">
              <p className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Need full offline AI?' : 'ఆఫ్‌లైన్ AI కావాలా?'}
              </p>
              <p className="mt-1.5 text-xs leading-relaxed text-zinc-400">
                {lang === 'en'
                  ? 'The Android APK adds instant ML Kit BG cutout, Magic Pro scanning, .docx Word Studio, and biometric Vault.'
                  : 'Android యాప్‌లో ML Kit బ్యాక్‌గ్రౌండ్ రిమూవల్, స్కానర్, .docx ఎడిటర్ మరియు బయోమెట్రిక్ లాక్ ఉంటాయి.'}
              </p>
              <a
                href="https://github.com/likhith3035/OwnDocs/releases"
                target="_blank"
                rel="noreferrer"
                className="mt-3 inline-flex items-center gap-1.5 text-xs font-medium text-emerald-400 hover:text-emerald-300"
              >
                <DownloadSimple size={13} />
                <span>{lang === 'en' ? 'arm64 APK (19.98 MB)' : 'APK (19.98 MB)'}</span>
              </a>
            </div>
          </aside>

          <div className="lg:col-span-9">
            <div className="mb-6 border-b border-zinc-800/80 pb-5">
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

            <AnimatePresence mode="wait">
              <motion.div
                key={activeId}
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -6 }}
                transition={{ duration: 0.18, ease: [0.16, 1, 0.3, 1] }}
              >
                {activeId === 'compress' && <PdfCompressTool lang={lang} />}
                {activeId === 'convert' && <PdfConvertTool lang={lang} />}
                {activeId === 'crop' && <CropPdfTool lang={lang} />}
                {activeId === 'compare' && <ComparePdfTool lang={lang} />}
                {activeId === 'text-pdf' && <TextToPdfTool lang={lang} />}
                {activeId === 'repair' && <RepairPdfTool lang={lang} />}
                {activeId === 'image' && <ImageTool lang={lang} />}
                {activeId === 'passport' && <PassportTool lang={lang} />}
                {activeId === 'idcard' && <IdCardTool lang={lang} />}
                {activeId === 'exampack' && <ExamPackTool lang={lang} />}
                {activeId === 'redact' && <RedactTool lang={lang} />}
                {activeId === 'signature' && <SignatureTool lang={lang} />}
                {activeId === 'pdf-org' && <PdfOrganizeTool lang={lang} />}
                {activeId === 'img-pdf' && <ImagesToPdfTool lang={lang} />}
                {activeId === 'pdf-mark' && <PdfMarkupTool lang={lang} />}
                {activeId === 'metadata' && <MetadataTool lang={lang} />}
                {activeId === 'qr' && <QrTool lang={lang} />}
                {activeId === 'whatsapp' && <WhatsAppTool lang={lang} />}
              </motion.div>
            </AnimatePresence>
          </div>
        </div>
      </main>
    </div>
  );
}
