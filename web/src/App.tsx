import { lazy, Suspense, useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import {
  ArrowSquareOut,
  ArrowUpRight,
  Browser,
  Check,
  Desktop,
  DownloadSimple,
  GithubLogo,
  Globe,
  InstagramLogo,
  LinkedinLogo,
  LockSimple,
  Minus,
  ShieldCheck,
  TerminalWindow,
  WifiSlash,
} from '@phosphor-icons/react';
import { COMPARISON_ROWS, FAQ_ITEMS, FEATURES, RELEASE_META, type Lang } from './data/site';
import { applySeoMeta, HOME_SEO, isStudioPath } from './data/seoRoutes';
import { LiveDot } from './components/LiveDot';
import { PhoneFrame } from './components/PhoneFrame';
import { ScreenshotShowcase } from './components/ScreenshotShowcase';

const WebStudio = lazy(() => import('./studio/WebStudio'));

const HERO_PREVIEW_TABS = [
  { id: 'home', src: '/screenshots/home.webp', en: 'Home', te: 'హోమ్' },
  { id: 'passport-sheet', src: '/screenshots/passport-sheet.webp', en: 'Passport', te: 'పాస్‌పోర్ట్' },
  { id: 'tools', src: '/screenshots/tools.webp', en: 'Tools', te: 'టూల్స్' },
  { id: 'telugu-home', src: '/screenshots/telugu-home.webp', en: 'తెలుగు', te: 'తెలుగు' },
] as const;

export function App() {
  const [lang, setLang] = useState<Lang>('en');
  const [heroShot, setHeroShot] = useState<string>(HERO_PREVIEW_TABS[0].id);
  const [view, setView] = useState<'landing' | 'studio'>(() =>
    typeof window !== 'undefined' && isStudioPath(window.location.pathname) ? 'studio' : 'landing',
  );

  useEffect(() => {
    const onPop = () => {
      const studio = isStudioPath(window.location.pathname);
      setView(studio ? 'studio' : 'landing');
      if (!studio) applySeoMeta(HOME_SEO);
    };
    window.addEventListener('popstate', onPop);
    return () => window.removeEventListener('popstate', onPop);
  }, []);

  const openStudio = () => {
    window.history.pushState({}, '', '/studio');
    setView('studio');
    window.scrollTo({ top: 0 });
  };

  const closeStudio = () => {
    window.history.pushState({}, '', '/');
    applySeoMeta(HOME_SEO);
    setView('landing');
    window.scrollTo({ top: 0 });
  };

  if (view === 'studio') {
    return (
      <Suspense
        fallback={
          <div className="flex min-h-[100dvh] items-center justify-center bg-[#0A0A0C] text-sm text-zinc-400">
            <span className="font-mono text-xs uppercase tracking-widest text-zinc-500">
              Loading Web Studio...
            </span>
          </div>
        }
      >
        <WebStudio lang={lang} setLang={setLang} onExit={closeStudio} />
      </Suspense>
    );
  }

  const currentHero = HERO_PREVIEW_TABS.find((t) => t.id === heroShot) ?? HERO_PREVIEW_TABS[0];

  const apkRows = [
    {
      arch: 'arm64-v8a',
      badgeEn: 'Recommended',
      badgeTe: 'సిఫార్సు',
      descEn: 'Modern Android phones (2018+) — smallest download.',
      descTe: 'కొత్త Android ఫోన్లకు (2018+) — తక్కువ సైజ్.',
      size: RELEASE_META.arm64Size,
      highlight: true,
    },
    {
      arch: 'armeabi-v7a',
      badgeEn: '32-bit',
      badgeTe: '32-bit',
      descEn: 'Older budget Android phones running 32-bit OS.',
      descTe: 'పాత 32-bit Android ఫోన్ల కోసం.',
      size: RELEASE_META.armv7Size,
      highlight: false,
    },
    {
      arch: 'x86_64',
      badgeEn: 'Emulators',
      badgeTe: 'ఎమ్యులేటర్లు',
      descEn: 'Android Studio emulators and x86 Chromebooks.',
      descTe: 'ఎమ్యులేటర్లు మరియు x86 పరికరాల కోసం.',
      size: RELEASE_META.x86_64Size,
      highlight: false,
    },
    {
      arch: 'universal',
      badgeEn: 'All ABIs',
      badgeTe: 'అన్ని ఫోన్లు',
      descEn: 'Single APK if you are unsure which phone CPU you have.',
      descTe: 'మీ ఫోన్ రకం తెలియకపోతే ఇది ఎంచుకోండి.',
      size: RELEASE_META.universalSize,
      highlight: false,
    },
  ];

  return (
    <div className="relative min-h-[100dvh] bg-[#0A0A0C] text-zinc-100">
      {/* Subtle fixed film grain — pointer-events-none, zero scroll repaint cost */}
      <div className="noise-overlay pointer-events-none fixed inset-0 z-0 opacity-60" aria-hidden="true" />

      {/* Top Sticky Navigation */}
      <header className="sticky top-0 z-40 border-b border-zinc-800/80 bg-[#0A0A0C]/85 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 lg:px-8">
          <a href="#" className="flex items-center gap-2.5 text-zinc-50">
            <img
              src="/owndocs-logo.png"
              alt="OwnDocs logo"
              className="h-8 w-8 rounded-lg object-cover"
            />
            <span className="text-base font-semibold tracking-tight">OwnDocs</span>
          </a>

          <nav className="hidden items-center gap-7 text-sm text-zinc-400 md:flex" aria-label="Primary">
            <button
              type="button"
              onClick={openStudio}
              className="font-medium text-emerald-400 transition-colors hover:text-emerald-300"
            >
              {lang === 'en' ? 'Web Studio' : 'వెబ్ స్టూడియో'}
            </button>
            <a href="#screenshots" className="transition-colors hover:text-zinc-100">
              {lang === 'en' ? 'Screenshots' : 'స్క్రీన్‌షాట్లు'}
            </a>
            <a href="#features" className="transition-colors hover:text-zinc-100">
              {lang === 'en' ? 'Capabilities' : 'ఫీచర్లు'}
            </a>
            <a href="#compare" className="transition-colors hover:text-zinc-100">
              {lang === 'en' ? 'Compare' : 'పోలిక'}
            </a>
            <a href="#download" className="transition-colors hover:text-zinc-100">
              {lang === 'en' ? 'Download' : 'డౌన్‌లోడ్'}
            </a>
          </nav>

          <div className="flex items-center gap-2.5">
            {/* Zero-reload EN / Telugu toggle */}
            <div
              className="inline-flex items-center rounded-full border border-zinc-800 bg-zinc-900/70 p-0.5 text-xs"
              role="group"
              aria-label="Language switch"
            >
              {(['en', 'te'] as const).map((code) => {
                const active = lang === code;
                return (
                  <button
                    key={code}
                    type="button"
                    onClick={() => setLang(code)}
                    className={`relative rounded-full px-2.5 py-1 font-medium transition-colors ${
                      active ? 'text-zinc-950' : 'text-zinc-400 hover:text-zinc-200'
                    }`}
                  >
                    {active && (
                      <motion.span
                        layoutId="lang-pill"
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
              href="#download"
              className="inline-flex items-center gap-1.5 rounded-full bg-emerald-500 px-3.5 py-1.5 text-xs font-semibold text-zinc-950 transition-colors hover:bg-emerald-400 active:scale-[0.98] sm:px-4 sm:text-sm"
            >
              <DownloadSimple size={15} weight="bold" />
              <span>{lang === 'en' ? 'Get APK' : 'APK డౌన్‌లోడ్'}</span>
            </a>
          </div>
        </div>
      </header>

      <main className="relative z-10">
        {/* Asymmetric Split Hero */}
        <section className="mx-auto flex min-h-[calc(100dvh-4rem)] max-w-7xl flex-col justify-center px-4 py-14 sm:px-6 md:py-20 lg:px-8">
          <div className="grid grid-cols-1 items-center gap-14 lg:grid-cols-12 lg:gap-10">
            {/* Left content — strictly left aligned */}
            <div className="lg:col-span-7">
              <div className="inline-flex items-center gap-2 rounded-full border border-zinc-800 bg-zinc-900/60 px-3 py-1 text-xs text-zinc-300">
                <LiveDot />
                <span className="font-mono">v{RELEASE_META.version}</span>
                <span className="text-zinc-600">/</span>
                <span>{lang === 'en' ? 'GPL-3.0 · Offline-first' : 'GPL-3.0 · పూర్తి ఆఫ్‌లైన్'}</span>
              </div>

              <h1 className="mt-7 max-w-[16ch] text-4xl font-semibold leading-[1.05] tracking-tighter text-zinc-50 sm:text-5xl md:text-6xl">
                {lang === 'en'
                  ? 'Document tools that stay on your phone.'
                  : 'మీ ఫోన్‌లోనే ఉండే ప్రైవేట్ డాక్యుమెంట్ స్టూడియో.'}
              </h1>

              <p className="mt-6 max-w-[54ch] text-base leading-relaxed text-zinc-400 sm:text-lg">
                {lang === 'en'
                  ? 'Scan certificates, compress PDFs to exact KB, edit real .docx resumes, build 2/4/6/8 passport photo sheets, and message print shops directly on WhatsApp — with zero ads, zero watermarks, and zero cloud uploads.'
                  : 'సర్టిఫికెట్లు స్కాన్ చేయండి, PDF ని ఖచ్చితమైన KB కి తగ్గించండి, .docx ఫైళ్లు ఎడిట్ చేయండి, 2/4/6/8 పాస్‌పోర్ట్ ఫోటో షీట్లు తయారు చేయండి — యాడ్స్, వాటర్‌మార్క్‌లు, క్లౌడ్ అప్‌లోడ్‌లు లేకుండా.'}
              </p>

              <div className="mt-9 flex flex-wrap items-center gap-3">
                <button
                  type="button"
                  onClick={openStudio}
                  className="inline-flex items-center gap-2 rounded-full bg-emerald-500 px-6 py-3 text-sm font-semibold text-zinc-950 transition-all hover:bg-emerald-400 active:scale-[0.98]"
                >
                  <Browser size={17} weight="bold" />
                  <span>{lang === 'en' ? 'Open Web Studio (No Install)' : 'వెబ్ స్టూడియో తెరవండి'}</span>
                </button>
                <a
                  href="#download"
                  className="inline-flex items-center gap-2 rounded-full border border-zinc-700 bg-zinc-900/70 px-5 py-3 text-sm font-medium text-zinc-100 transition-colors hover:border-zinc-500 hover:bg-zinc-900 active:scale-[0.98]"
                >
                  <DownloadSimple size={17} weight="regular" />
                  <span>
                    {lang === 'en'
                      ? `Android APK (${RELEASE_META.arm64Size})`
                      : `APK (${RELEASE_META.arm64Size})`}
                  </span>
                </a>
                <a
                  href={RELEASE_META.repoUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-2 rounded-full border border-zinc-800 px-4 py-3 text-sm font-medium text-zinc-300 transition-colors hover:border-zinc-700 hover:text-zinc-100 active:scale-[0.98]"
                >
                  <GithubLogo size={17} weight="regular" />
                  <span>{lang === 'en' ? 'Source' : 'సోర్స్'}</span>
                </a>
              </div>

              {/* Clean typographic spec strip — border dividers, no boxed cards */}
              <div className="mt-12 grid max-w-2xl grid-cols-2 gap-x-8 gap-y-5 border-t border-zinc-800/80 pt-7 sm:grid-cols-4">
                <div>
                  <p className="font-mono text-lg font-medium tabular-nums text-zinc-100">
                    {RELEASE_META.arm64Size}
                  </p>
                  <p className="mt-0.5 text-xs text-zinc-500">arm64-v8a R8</p>
                </div>
                <div>
                  <p className="font-mono text-lg font-medium tabular-nums text-zinc-100">0 KB</p>
                  <p className="mt-0.5 text-xs text-zinc-500">
                    {lang === 'en' ? 'Cloud uploads' : 'క్లౌడ్ అప్‌లోడ్'}
                  </p>
                </div>
                <div>
                  <p className="font-mono text-lg font-medium tabular-nums text-zinc-100">
                    {RELEASE_META.unitTests}
                  </p>
                  <p className="mt-0.5 text-xs text-zinc-500">
                    {lang === 'en' ? 'Unit tests' : 'యూనిట్ టెస్ట్‌లు'}
                  </p>
                </div>
                <div>
                  <p className="font-mono text-lg font-medium text-zinc-100">EN + తె</p>
                  <p className="mt-0.5 text-xs text-zinc-500">
                    {lang === 'en' ? 'Zero-blink switch' : 'బ్లింక్ లేని భాష'}
                  </p>
                </div>
              </div>
            </div>

            {/* Right phone stage */}
            <div className="flex flex-col items-center lg:col-span-5">
              <div className="relative w-full max-w-[300px] sm:max-w-[320px]">
                <AnimatePresence mode="wait">
                  <motion.div
                    key={currentHero.id}
                    initial={{ opacity: 0, y: 10 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={{ opacity: 0, y: -10 }}
                    transition={{ type: 'spring', stiffness: 230, damping: 28 }}
                  >
                    <PhoneFrame
                      src={currentHero.src}
                      alt={`OwnDocs ${currentHero.en} screen`}
                      priority
                    />
                  </motion.div>
                </AnimatePresence>
              </div>

              {/* Compact screen switcher below phone */}
              <div className="mt-5 inline-flex flex-wrap justify-center gap-1 rounded-full border border-zinc-800/90 bg-zinc-900/60 p-1">
                {HERO_PREVIEW_TABS.map((tab) => {
                  const active = tab.id === heroShot;
                  return (
                    <button
                      key={tab.id}
                      type="button"
                      onClick={() => setHeroShot(tab.id)}
                      className={`relative rounded-full px-3 py-1 text-xs font-medium transition-colors ${
                        active ? 'text-emerald-300' : 'text-zinc-400 hover:text-zinc-200'
                      }`}
                    >
                      {active && (
                        <motion.span
                          layoutId="hero-shot-pill"
                          transition={{ type: 'spring', stiffness: 360, damping: 32 }}
                          className="absolute inset-0 rounded-full border border-emerald-500/30 bg-emerald-500/10"
                        />
                      )}
                      <span className="relative z-10">{lang === 'en' ? tab.en : tab.te}</span>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </section>

        {/* Interactive Real Screenshots Section */}
        <ScreenshotShowcase lang={lang} />

        {/* Capabilities — Asymmetric 12-Col Fractional Bento (no 3-equal-card rows) */}
        <section id="features" className="border-t border-zinc-800/80 py-24 md:py-32">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            <div className="mb-14 max-w-2xl">
              <p className="font-mono text-xs uppercase tracking-[0.2em] text-emerald-400">
                {lang === 'en' ? 'Inside OwnDocs' : 'యాప్ లోపల ఏముంది'}
              </p>
              <h2 className="mt-3 text-3xl font-semibold tracking-tight text-zinc-50 md:text-4xl">
                {lang === 'en'
                  ? 'Four bloated apps replaced by one focused studio.'
                  : 'నాలుగు భారీ యాప్‌ల పని ఒక్క తేలికపాటి యాప్‌లో.'}
              </h2>
              <p className="mt-4 text-base leading-relaxed text-zinc-400">
                {lang === 'en'
                  ? 'Written completely from scratch in Kotlin and Jetpack Compose for students, job applicants, and everyday users who need clean PDFs without uploading Aadhaar, PAN, or marksheets to a website.'
                  : 'విద్యార్థులు, ఉద్యోగ దరఖాస్తుదారులు తమ ఆధార్, PAN, మార్క్‌షీట్లను వెబ్‌సైట్లలో అప్‌లోడ్ చేయకుండానే సురక్షితంగా పనులు చేసుకోవడానికి Kotlin & Jetpack Compose తో రూపొందించబడింది.'}
              </p>
            </div>

            <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
              {FEATURES.map((feat) => (
                <article
                  key={feat.tag}
                  className={`${feat.span} flex flex-col justify-between rounded-2xl border border-zinc-800/90 bg-[#111113] p-7 transition-colors hover:border-zinc-700/90 md:p-8`}
                >
                  <div>
                    <span className="font-mono text-[11px] uppercase tracking-[0.18em] text-emerald-400/90">
                      {feat.tag}
                    </span>
                    <h3 className="mt-3 text-xl font-semibold tracking-tight text-zinc-50">
                      {lang === 'en' ? feat.titleEn : feat.titleTe}
                    </h3>
                    <p className="mt-3 max-w-[60ch] text-sm leading-relaxed text-zinc-400">
                      {lang === 'en' ? feat.bodyEn : feat.bodyTe}
                    </p>
                  </div>
                  <ul className="mt-6 flex flex-wrap gap-x-5 gap-y-2 border-t border-zinc-800/70 pt-5">
                    {(lang === 'en' ? feat.pointsEn : feat.pointsTe).map((pt) => (
                      <li key={pt} className="inline-flex items-center gap-2 text-xs text-zinc-300">
                        <Check size={13} weight="bold" className="shrink-0 text-emerald-400" />
                        <span>{pt}</span>
                      </li>
                    ))}
                  </ul>
                </article>
              ))}
            </div>
          </div>
        </section>

        {/* Honest Comparison Table */}
        <section id="compare" className="border-t border-zinc-800/80 py-24 md:py-32">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            <div className="mb-12 max-w-2xl">
              <p className="font-mono text-xs uppercase tracking-[0.2em] text-emerald-400">
                {lang === 'en' ? 'Honest Comparison' : 'స్పష్టమైన పోలిక'}
              </p>
              <h2 className="mt-3 text-3xl font-semibold tracking-tight text-zinc-50 md:text-4xl">
                {lang === 'en' ? 'Why OwnDocs over free ad-supported apps.' : 'ఇతర ఫ్రీ యాప్‌ల కంటే OwnDocs ఎందుకు భిన్నం.'}
              </h2>
            </div>

            <div className="overflow-x-auto border-y border-zinc-800/80">
              <table className="w-full min-w-[680px] border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-zinc-800/80 text-xs uppercase tracking-wider text-zinc-500">
                    <th className="py-4 pr-6 font-medium">{lang === 'en' ? 'Capability' : 'ఫీచర్'}</th>
                    <th className="px-4 py-4 font-semibold text-emerald-400">OwnDocs</th>
                    <th className="px-4 py-4 font-medium">CamScanner</th>
                    <th className="px-4 py-4 font-medium">iLovePDF</th>
                    <th className="py-4 pl-4 font-medium">MS Word</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-zinc-800/60">
                  <tr>
                    <td className="py-4 pr-6 text-zinc-200">
                      {lang === 'en' ? 'APK Size (arm64-v8a R8)' : 'APK సైజ్ (arm64-v8a)'}
                    </td>
                    <td className="px-4 py-4 font-mono font-medium tabular-nums text-emerald-300">
                      {RELEASE_META.arm64Size}
                    </td>
                    <td className="px-4 py-4 font-mono tabular-nums text-zinc-400">100+ MB</td>
                    <td className="px-4 py-4 font-mono tabular-nums text-zinc-400">80+ MB</td>
                    <td className="py-4 pl-4 font-mono tabular-nums text-zinc-400">100+ MB</td>
                  </tr>
                  {COMPARISON_ROWS.map((row) => (
                    <tr key={row.labelEn} className="transition-colors hover:bg-zinc-900/40">
                      <td className="py-4 pr-6 text-zinc-200">
                        {lang === 'en' ? row.labelEn : row.labelTe}
                      </td>
                      <td className="px-4 py-4 font-medium text-emerald-300">{row.owndocs}</td>
                      <td className="px-4 py-4 text-zinc-400">{row.camscanner}</td>
                      <td className="px-4 py-4 text-zinc-400">{row.ilovepdf}</td>
                      <td className="py-4 pl-4 text-zinc-400">{row.msword}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <p className="mt-4 text-xs text-zinc-500">
              {lang === 'en'
                ? 'Competitor app sizes and tier availability reflect typical Android Play Store builds and may change over time. Trademarks belong to their respective owners.'
                : 'ఇతర యాప్‌ల సైజ్ మరియు ఫీచర్ పరిమితులు సాధారణ Android Play Store వెర్షన్ల ఆధారంగా ఇవ్వబడ్డాయి.'}
            </p>
          </div>
        </section>

        {/* Download Android APKs + Honest Desktop Coming Soon */}
        <section id="download" className="border-t border-zinc-800/80 py-24 md:py-32">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            <div className="grid grid-cols-1 gap-12 lg:grid-cols-12">
              {/* Left: Android APKs */}
              <div className="lg:col-span-7">
                <p className="font-mono text-xs uppercase tracking-[0.2em] text-emerald-400">
                  {lang === 'en' ? 'Android Release · v1.0.0' : 'Android విడుదల · v1.0.0'}
                </p>
                <h2 className="mt-3 text-3xl font-semibold tracking-tight text-zinc-50 md:text-4xl">
                  {lang === 'en' ? 'Download directly from GitHub.' : 'GitHub నుండి నేరుగా డౌన్‌లోడ్ చేసుకోండి.'}
                </h2>
                <p className="mt-3 max-w-[56ch] text-sm leading-relaxed text-zinc-400">
                  {lang === 'en'
                    ? 'Android 8.0+ (API 26–36). Choose arm64-v8a for almost every phone made since 2018. Builds are split by ABI to keep downloads lean.'
                    : 'Android 8.0+ ఫోన్లకు సపోర్ట్ చేస్తుంది. దాదాపు అన్ని కొత్త ఫోన్లకు arm64-v8a ఎంచుకోండి.'}
                </p>

                <div className="mt-8 divide-y divide-zinc-800/80 border-y border-zinc-800/80">
                  {apkRows.map((item) => (
                    <a
                      key={item.arch}
                      href={RELEASE_META.releasesUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="group flex flex-wrap items-center justify-between gap-4 py-4 transition-colors hover:bg-zinc-900/40 sm:px-2"
                    >
                      <div className="min-w-0">
                        <div className="flex items-center gap-2.5">
                          <span className="font-mono text-sm font-semibold text-zinc-100">
                            {item.arch}
                          </span>
                          <span
                            className={`rounded-full border px-2 py-0.5 font-mono text-[10px] ${
                              item.highlight
                                ? 'border-emerald-500/30 bg-emerald-500/10 text-emerald-300'
                                : 'border-zinc-700/80 text-zinc-400'
                            }`}
                          >
                            {lang === 'en' ? item.badgeEn : item.badgeTe}
                          </span>
                        </div>
                        <p className="mt-1 text-xs text-zinc-400">
                          {lang === 'en' ? item.descEn : item.descTe}
                        </p>
                      </div>
                      <div className="flex items-center gap-3">
                        <span className="font-mono text-sm tabular-nums text-zinc-300">
                          {item.size}
                        </span>
                        <span className="inline-flex h-8 w-8 items-center justify-center rounded-full border border-zinc-700 text-zinc-300 transition-colors group-hover:border-emerald-500/60 group-hover:text-emerald-300">
                          <ArrowUpRight size={15} weight="regular" />
                        </span>
                      </div>
                    </a>
                  ))}
                </div>

                <div className="mt-6 flex flex-wrap items-center gap-4 text-xs text-zinc-500">
                  <a
                    href={RELEASE_META.releasesUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1.5 text-zinc-300 underline decoration-zinc-700 underline-offset-4 hover:text-zinc-50"
                  >
                    <GithubLogo size={14} weight="regular" />
                    {lang === 'en' ? 'All GitHub Releases & checksums' : 'అన్ని GitHub రిలీజ్‌లు'}
                  </a>
                  <span>·</span>
                  <span>
                    {lang === 'en' ? 'Build it yourself with Gradle & JDK 21' : 'Gradle & JDK 21 తో స్వయంగా బిల్డ్ చేయవచ్చు'}
                  </span>
                </div>
              </div>

              {/* Right: Honest Desktop Roadmap Panel */}
              <div className="lg:col-span-5">
                <div className="flex h-full flex-col justify-between rounded-2xl border border-zinc-800/90 bg-[#111113] p-7 md:p-8">
                  <div>
                    <div className="flex items-center justify-between">
                      <span className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-zinc-800 bg-zinc-900 text-zinc-200">
                        <Desktop size={20} weight="regular" />
                      </span>
                      <span className="rounded-full border border-zinc-700/80 px-2.5 py-0.5 font-mono text-[10px] uppercase tracking-wider text-zinc-400">
                        {lang === 'en' ? 'Coming Soon' : 'త్వరలో'}
                      </span>
                    </div>

                    <h3 className="mt-6 text-2xl font-semibold tracking-tight text-zinc-50">
                      {lang === 'en'
                        ? 'OwnDocs for Windows & Linux'
                        : 'Windows & Linux కోసం OwnDocs'}
                    </h3>
                    <p className="mt-3 text-sm leading-relaxed text-zinc-400">
                      {lang === 'en'
                        ? 'Desktop builds are on the roadmap next — bringing the same local-first PDF compression, format conversion, .docx studio, and passport sheet generator to laptops with zero cloud uploads.'
                        : 'ల్యాప్‌టాప్ మరియు డెస్క్‌టాప్ యూజర్ల కోసం అదే ఆఫ్‌లైన్ PDF కంప్రెషన్, .docx ఎడిటర్ మరియు పాస్‌పోర్ట్ షీట్ టూల్స్‌తో Windows & Linux వెర్షన్లు త్వరలో రాబోతున్నాయి.'}
                    </p>

                    <ul className="mt-6 space-y-2.5 border-t border-zinc-800/70 pt-5 text-xs text-zinc-300">
                      <li className="flex items-center gap-2.5">
                        <TerminalWindow size={15} weight="regular" className="text-zinc-500" />
                        <span>{lang === 'en' ? 'Windows (.exe / portable ZIP) — Planned' : 'Windows (.exe / portable ZIP) — ప్రణాళికలో'}</span>
                      </li>
                      <li className="flex items-center gap-2.5">
                        <TerminalWindow size={15} weight="regular" className="text-zinc-500" />
                        <span>{lang === 'en' ? 'Linux (AppImage / .deb) — Planned' : 'Linux (AppImage / .deb) — ప్రణాళికలో'}</span>
                      </li>
                    </ul>
                  </div>

                  <div className="mt-8 border-t border-zinc-800/70 pt-5">
                    <a
                      href={RELEASE_META.repoUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-2 text-xs font-medium text-emerald-400 transition-colors hover:text-emerald-300"
                    >
                      <span>{lang === 'en' ? 'Star on GitHub to follow desktop progress' : 'అప్‌డేట్ల కోసం GitHub లో స్టార్ చేయండి'}</span>
                      <ArrowSquareOut size={14} weight="regular" />
                    </a>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Privacy & Honest Permissions */}
        <section id="privacy" className="border-t border-zinc-800/80 py-20">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            <div className="grid grid-cols-1 gap-10 lg:grid-cols-12">
              <div className="lg:col-span-5">
                <p className="font-mono text-xs uppercase tracking-[0.2em] text-emerald-400">
                  {lang === 'en' ? 'Transparency' : 'పారదర్శకత'}
                </p>
                <h2 className="mt-3 text-2xl font-semibold tracking-tight text-zinc-50 md:text-3xl">
                  {lang === 'en' ? 'Permissions explained plainly.' : 'పర్మిషన్ల గురించి స్పష్టమైన వివరణ.'}
                </h2>
              </div>

              <div className="divide-y divide-zinc-800/80 border-y border-zinc-800/80 lg:col-span-7">
                <div className="flex gap-4 py-5">
                  <WifiSlash size={20} weight="regular" className="mt-0.5 shrink-0 text-emerald-400" />
                  <div>
                    <h3 className="text-sm font-medium text-zinc-100">
                      {lang === 'en' ? 'Zero cloud servers & zero analytics' : 'క్లౌడ్ సర్వర్లు & ట్రాకింగ్ లేవు'}
                    </h3>
                    <p className="mt-1 text-sm leading-relaxed text-zinc-400">
                      {lang === 'en'
                        ? 'OwnDocs has no backend, no ads SDK, no crash telemetry, and sets allowBackup="false" so Android does not silently back up sensitive IDs to cloud storage.'
                        : 'OwnDocs కు ఎలాంటి బ్యాకెండ్ సర్వర్, యాడ్స్ SDK లేదా ట్రాకింగ్ లేదు. allowBackup="false" కారణంగా మీ డాక్యుమెంట్లు ఆటోమేటిక్‌గా క్లౌడ్‌లో సేవ్ కావు.'}
                    </p>
                  </div>
                </div>
                <div className="flex gap-4 py-5">
                  <ShieldCheck size={20} weight="regular" className="mt-0.5 shrink-0 text-emerald-400" />
                  <div>
                    <h3 className="text-sm font-medium text-zinc-100">
                      {lang === 'en' ? 'Note on ML Kit INTERNET permission' : 'INTERNET పర్మిషన్ గురించి'}
                    </h3>
                    <p className="mt-1 text-sm leading-relaxed text-zinc-400">
                      {lang === 'en'
                        ? 'Our source AndroidManifest.xml does not declare INTERNET and OwnDocs makes zero network requests. Google Play Services ML Kit AARs merge INTERNET and ACCESS_NETWORK_STATE solely for optional one-time on-device scanner/OCR model downloads.'
                        : 'మా సోర్స్ మానిఫెస్ట్‌లో INTERNET పర్మిషన్ లేదు. కేవలం Google ML Kit ఆప్షనల్ మోడల్ డౌన్‌లోడ్ల కోసం మాత్రమే Play Services AARలు దానిని జతచేస్తాయి.'}
                    </p>
                  </div>
                </div>
                <div className="flex gap-4 py-5">
                  <LockSimple size={20} weight="regular" className="mt-0.5 shrink-0 text-emerald-400" />
                  <div>
                    <h3 className="text-sm font-medium text-zinc-100">
                      {lang === 'en' ? 'CAMERA & optional POST_NOTIFICATIONS' : 'CAMERA & ఐచ్ఛిక నోటిఫికేషన్లు'}
                    </h3>
                    <p className="mt-1 text-sm leading-relaxed text-zinc-400">
                      {lang === 'en'
                        ? 'CAMERA is used strictly inside the Studio Camera and Passport selfie capture. POST_NOTIFICATIONS is optional and powers offline document expiry alerts.'
                        : 'CAMERA కేవలం డాక్యుమెంట్ మరియు పాస్‌పోర్ట్ ఫోటో తీసేటప్పుడే వాడబడుతుంది. POST_NOTIFICATIONS కేవలం గడువు రిమైండర్ల కోసం మాత్రమే.'}
                    </p>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>
        {/* FAQ Section — matches FAQPage JSON-LD verbatim */}
        <section id="faq" className="border-t border-zinc-800/80 py-20">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            <div className="grid grid-cols-1 gap-10 lg:grid-cols-12">
              <div className="lg:col-span-4">
                <p className="font-mono text-xs uppercase tracking-[0.2em] text-emerald-400">
                  {lang === 'en' ? 'Common Questions' : 'సాధారణ ప్రశ్నలు'}
                </p>
                <h2 className="mt-3 text-2xl font-semibold tracking-tight text-zinc-50 md:text-3xl">
                  {lang === 'en' ? 'Frequently asked.' : 'ఎక్కువగా అడిగే ప్రశ్నలు.'}
                </h2>
              </div>

              <div className="divide-y divide-zinc-800/80 border-y border-zinc-800/80 lg:col-span-8">
                {FAQ_ITEMS.map((item) => (
                  <details key={item.qEn} className="group py-5">
                    <summary className="flex cursor-pointer list-none items-center justify-between gap-4 text-sm font-medium text-zinc-100 transition-colors hover:text-emerald-300">
                      <span>{lang === 'en' ? item.qEn : item.qTe}</span>
                      <span className="font-mono text-xs text-zinc-500 transition-transform duration-200 group-open:rotate-45">
                        +
                      </span>
                    </summary>
                    <p className="mt-3 max-w-[66ch] text-sm leading-relaxed text-zinc-400">
                      {lang === 'en' ? item.aEn : item.aTe}
                    </p>
                  </details>
                ))}
              </div>
            </div>
          </div>
        </section>
      </main>

      {/* Footer — Developer, AuraMusic & Legal */}
      <footer className="relative z-10 border-t border-zinc-800/80 bg-[#0D0D10] py-14">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 gap-10 md:grid-cols-12 md:items-center">
            <div className="md:col-span-7">
              <div className="flex items-center gap-3">
                <img
                  src="/owndocs-logo.png"
                  alt="OwnDocs logo"
                  className="h-9 w-9 rounded-lg object-cover"
                />
                <div>
                  <p className="text-sm font-semibold text-zinc-100">OwnDocs by Kami Likhith</p>
                  <p className="text-xs text-zinc-500">
                    {lang === 'en'
                      ? `Built from scratch by ${RELEASE_META.developer.name} (Likhith / Likki · ${RELEASE_META.developer.handle})`
                      : `${RELEASE_META.developer.name} (Likhith / Likki · ${RELEASE_META.developer.handle}) రూపొందించారు`}
                  </p>
                </div>
              </div>

              <div className="mt-5 flex flex-wrap items-center gap-4 text-xs text-zinc-400">
                <a
                  href={RELEASE_META.developer.portfolio}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1.5 transition-colors hover:text-zinc-100"
                >
                  <Globe size={15} weight="regular" />
                  devlikhith.vercel.app
                </a>
                <a
                  href={RELEASE_META.developer.github}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1.5 transition-colors hover:text-zinc-100"
                >
                  <GithubLogo size={15} weight="regular" />
                  GitHub
                </a>
                <a
                  href={RELEASE_META.developer.linkedin}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1.5 transition-colors hover:text-zinc-100"
                >
                  <LinkedinLogo size={15} weight="regular" />
                  LinkedIn
                </a>
                <a
                  href={RELEASE_META.developer.instagram}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1.5 transition-colors hover:text-zinc-100"
                >
                  <InstagramLogo size={15} weight="regular" />
                  Instagram
                </a>
              </div>
            </div>

            {/* Sibling app: AuraMusic with real round logo */}
            <div className="md:col-span-5">
              <a
                href={RELEASE_META.auraMusic.web}
                target="_blank"
                rel="noreferrer"
                className="group flex items-center gap-4 rounded-2xl border border-zinc-800/90 bg-[#121216] p-4 transition-colors hover:border-zinc-700"
              >
                <img
                  src="/auramusic-logo.png"
                  alt="AuraMusic logo"
                  className="h-12 w-12 shrink-0 rounded-full object-cover"
                />
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <span className="text-sm font-semibold text-zinc-100">AuraMusic</span>
                    <span className="font-mono text-[10px] text-zinc-500">
                      {lang === 'en' ? 'Also by Likhith' : 'మరో యాప్'}
                    </span>
                  </div>
                  <p className="mt-0.5 truncate text-xs text-zinc-400">
                    {lang === 'en'
                      ? 'Ad-free music player for Android, Windows & Linux.'
                      : 'Android, Windows & Linux కోసం యాడ్స్ లేని మ్యూజిక్ ప్లేయర్.'}
                  </p>
                </div>
                <ArrowUpRight
                  size={16}
                  weight="regular"
                  className="shrink-0 text-zinc-500 transition-colors group-hover:text-zinc-200"
                />
              </a>
            </div>
          </div>

          <div className="mt-10 flex flex-col gap-3 border-t border-zinc-800/70 pt-6 text-xs text-zinc-500 sm:flex-row sm:items-center sm:justify-between">
            <p className="inline-flex items-center gap-2">
              <Minus size={12} weight="bold" className="text-emerald-500" />
              <span>Licensed under GNU GPL-3.0 · Source on GitHub</span>
            </p>
            <p>
              Independent project. Not affiliated with CamScanner, iLovePDF, Microsoft, WhatsApp, or Google.
            </p>
          </div>
        </div>
      </footer>
    </div>
  );
}

export default App;
