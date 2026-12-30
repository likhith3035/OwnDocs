import { useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import {
  ArrowLeft,
  DownloadSimple,
  FileImage,
  FilePdf,
  IdentificationBadge,
  PenNib,
  Scissors,
  WhatsappLogo,
  WifiSlash,
} from '@phosphor-icons/react';
import type { Lang } from '../data/site';
import { LiveDot } from '../components/LiveDot';
import { ImageTool } from './tools/ImageTool';
import { PassportTool } from './tools/PassportTool';
import { PdfOrganizeTool } from './tools/PdfOrganizeTool';
import { ImagesToPdfTool } from './tools/ImagesToPdfTool';
import { PdfMarkupTool } from './tools/PdfMarkupTool';
import { WhatsAppTool } from './tools/WhatsAppTool';

type ToolId = 'image' | 'passport' | 'pdf-org' | 'img-pdf' | 'pdf-mark' | 'whatsapp';

const TOOLS: Array<{
  id: ToolId;
  icon: typeof FileImage;
  labelEn: string;
  labelTe: string;
  descEn: string;
  descTe: string;
  tag: string;
}> = [
  {
    id: 'image',
    icon: FileImage,
    labelEn: 'Exact-KB & Resize',
    labelTe: 'Exact-KB & సైజ్',
    descEn: 'Compress images to target KB, convert JPG/PNG/WebP, or set exact Width × Height (px / cm).',
    descTe: 'ఫోటోలను ఖచ్చితమైన KB కి తగ్గించి JPG/PNG/WebP లేదా కస్టమ్ px/cm సైజుకు మార్చండి.',
    tag: 'CANVAS',
  },
  {
    id: 'passport',
    icon: IdentificationBadge,
    labelEn: 'Passport Sheet',
    labelTe: 'పాస్‌పోర్ట్ షీట్',
    descEn: 'Create exact-millimeter 2, 4, 6, or 8 copy sheets on 4×6" or A4 paper with Name + Date strip.',
    descTe: '4×6" లేదా A4 పేపర్‌పై 2, 4, 6 లేదా 8 పాస్‌పోర్ట్ ఫోటో కాపీలను పేరు + తేదీతో తయారు చేయండి.',
    tag: '300 DPI',
  },
  {
    id: 'pdf-org',
    icon: Scissors,
    labelEn: 'Merge / Split PDF',
    labelTe: 'PDF కలపండి / విభజించు',
    descEn: 'Losslessly merge PDFs, pick pages visually, rotate 90°, extract PDF, or export images ZIP.',
    descTe: 'PDFలను కలపండి, పేజీలను ఎంచుకుని వేరు చేయండి, రొటేట్ చేయండి లేదా ఫోటోల ZIP చేయండి.',
    tag: 'PDF-LIB',
  },
  {
    id: 'img-pdf',
    icon: FilePdf,
    labelEn: 'Images → PDF / N-Up',
    labelTe: 'ఫోటోలు → PDF',
    descEn: 'Combine multiple photos into one clean PDF with reorder and 1/2/4/6 per sheet (N-Up) layout.',
    descTe: 'పలు ఫోటోలను ఒక్క PDF గా మార్చండి — పేజీకి 1, 2, 4 లేదా 6 ఫోటోల ప్రింట్ సేవర్.',
    tag: 'N-UP',
  },
  {
    id: 'pdf-mark',
    icon: PenNib,
    labelEn: 'Sign & Watermark',
    labelTe: 'సంతకం & వాటర్‌మార్క్',
    descEn: 'Add diagonal anti-misuse watermarks, draw your signature, and stamp EN/తెలుగు page footers.',
    descTe: 'వాటర్‌మార్క్, మీ చేతి సంతకం మరియు తెలుగు/ఇంగ్లీష్ పేజీ నంబర్ ఫుటర్లను PDF పై వేయండి.',
    tag: 'UNICODE',
  },
  {
    id: 'whatsapp',
    icon: WhatsappLogo,
    labelEn: 'WhatsApp Direct',
    labelTe: 'WhatsApp డైరెక్ట్',
    descEn: 'Start a WhatsApp chat with any print-shop or office number without saving it to Contacts.',
    descTe: 'నంబర్ సేవ్ చేయకుండానే నేరుగా WhatsApp చాట్ తెరవండి.',
    tag: 'UTILITY',
  },
];

interface WebStudioProps {
  lang: Lang;
  setLang: (l: Lang) => void;
  onExit: () => void;
}

export default function WebStudio({ lang, setLang, onExit }: WebStudioProps) {
  const [activeId, setActiveId] = useState<ToolId>('image');
  const active = TOOLS.find((t) => t.id === activeId) ?? TOOLS[0];

  return (
    <div className="min-h-[100dvh] bg-[#0A0A0C] text-zinc-100">
      {/* Studio Topbar */}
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
              <span>{lang === 'en' ? 'Local browser processing' : 'బ్రౌజర్‌లోనే ప్రాసెస్'}</span>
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
          {/* Tool Navigation Rail */}
          <aside className="lg:col-span-3">
            <div className="mb-4 flex items-center gap-2 text-xs text-zinc-400">
              <LiveDot />
              <span>
                {lang === 'en' ? 'Files never leave this tab' : 'ఫైళ్లు ఎక్కడికీ అప్‌లోడ్ కావు'}
              </span>
            </div>

            <nav
              className="flex gap-1.5 overflow-x-auto pb-2 lg:flex-col lg:overflow-visible lg:pb-0"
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
                    className={`relative flex shrink-0 items-center gap-3 rounded-xl px-3.5 py-2.5 text-left text-sm transition-colors lg:w-full ${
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
                      size={18}
                      weight="regular"
                      className={`relative z-10 shrink-0 ${isAct ? 'text-emerald-400' : 'text-zinc-500'}`}
                    />
                    <span className="relative z-10 font-medium whitespace-nowrap">
                      {lang === 'en' ? tool.labelEn : tool.labelTe}
                    </span>
                  </button>
                );
              })}
            </nav>

            <div className="mt-6 hidden rounded-2xl border border-zinc-800/80 bg-[#111113] p-4 lg:block">
              <p className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Want offline AI?' : 'ఆఫ్‌లైన్ AI కావాలా?'}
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
                <span>{lang === 'en' ? 'Download arm64 APK (19.98 MB)' : 'APK డౌన్‌లోడ్ (19.98 MB)'}</span>
              </a>
            </div>
          </aside>

          {/* Active Tool Workspace */}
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
                {activeId === 'image' && <ImageTool lang={lang} />}
                {activeId === 'passport' && <PassportTool lang={lang} />}
                {activeId === 'pdf-org' && <PdfOrganizeTool lang={lang} />}
                {activeId === 'img-pdf' && <ImagesToPdfTool lang={lang} />}
                {activeId === 'pdf-mark' && <PdfMarkupTool lang={lang} />}
                {activeId === 'whatsapp' && <WhatsAppTool lang={lang} />}
              </motion.div>
            </AnimatePresence>
          </div>
        </div>
      </main>
    </div>
  );
}
