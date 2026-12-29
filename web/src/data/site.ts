export type Lang = 'en' | 'te';

export const RELEASE_META = {
  version: '1.0.0',
  arm64Size: '19.98 MB',
  armv7Size: '16.58 MB',
  x86_64Size: '21.11 MB',
  universalSize: '48.93 MB',
  unitTests: '44/44',
  repoUrl: 'https://github.com/likhith3035/OwnDocs',
  releasesUrl: 'https://github.com/likhith3035/OwnDocs/releases',
  siteUrl: 'https://owndocsbylikhith.vercel.app/',
  developer: {
    name: 'Kami Likhith',
    handle: '@likhith3035',
    portfolio: 'https://devlikhith.vercel.app/',
    github: 'https://github.com/likhith3035',
    linkedin: 'https://linkedin.com/in/likhith-kami',
    instagram: 'https://www.instagram.com/lucky__likhith',
  },
  auraMusic: {
    name: 'AuraMusic',
    web: 'https://auramusic-web-psi.vercel.app/',
    github: 'https://github.com/likhith3035/Auramusic',
  },
};

export interface ShotItem {
  id: string;
  src: string;
  labelEn: string;
  labelTe: string;
  titleEn: string;
  titleTe: string;
  captionEn: string;
  captionTe: string;
  tag: string;
}

export const SCREENSHOTS: ShotItem[] = [
  {
    id: 'home',
    src: '/screenshots/home.webp',
    labelEn: 'Home',
    labelTe: 'హోమ్',
    titleEn: 'Private dashboard with zero cloud clutter',
    titleTe: 'ఎటువంటి క్లౌడ్ లేకుండా ప్రైవేట్ హోమ్ స్క్రీన్',
    captionEn:
      'Live device-only stats, quick actions for WhatsApp Direct, Word Studio, Convert Hub, and Compress, plus recent files with crisp PDF and DOCX badges.',
    captionTe:
      'ఫోన్‌లోనే సేవ్ అయ్యే వివరాలు, WhatsApp డైరెక్ట్, వర్డ్ స్టూడియో, ఫైల్ కన్వర్షన్ మరియు సైజ్ తగ్గించే టూల్స్ ఒకే చోట.',
    tag: 'HOME',
  },
  {
    id: 'tools',
    src: '/screenshots/tools.webp',
    labelEn: 'Tools',
    labelTe: 'టూల్స్',
    titleEn: 'Every document tool grouped by task',
    titleTe: 'ప్రతి డాక్యుమెంట్ పని కోసం ప్రత్యేక టూల్స్',
    captionEn:
      'Filter by All, Photos, PDF, or Sign. Jump straight into Passport Photos (2/4/6/8 copies), ID Card Front+Back, Exact-KB Photo resize, or WhatsApp Direct.',
    captionTe:
      'ఫోటోలు, PDF, సంతకం విభాగాలుగా విభజించిన టూల్స్ — పాస్‌పోర్ట్ ఫోటోలు, ID కార్డ్, Exact KB సైజ్ అన్నీ ఆఫ్‌లైన్‌లో.',
    tag: 'TOOLKIT',
  },
  {
    id: 'passport-sheet',
    src: '/screenshots/passport-sheet.webp',
    labelEn: 'Passport 8×',
    labelTe: 'పాస్‌పోర్ట్ 8×',
    titleEn: 'Exact-millimeter 2 / 4 / 6 / 8 print sheets',
    titleTe: '2 / 4 / 6 / 8 పాస్‌పోర్ట్ ఫోటో ప్రింట్ షీట్',
    captionEn:
      'India 35×45 mm, US 2×2", and Stamp 25×30 mm layouts on 4×6" or A4 paper with cut guides, optional Name + Date exam strip, and offline portrait cutout.',
    captionTe:
      'India 35×45 mm, US 2×2", Stamp 25×30 mm సైజుల్లో 4×6" లేదా A4 ప్రింట్ షీట్ మరియు పేరు + తేదీ స్ట్రిప్ సపోర్ట్.',
    tag: 'STUDIO',
  },
  {
    id: 'passport-guide',
    src: '/screenshots/passport-guide.webp',
    labelEn: 'Photo Guide',
    labelTe: 'ఫోటో గైడ్',
    titleEn: 'Built-in compliance checklist for exams & visas',
    titleTe: 'పరీక్షలు & వీసా ఫోటోల కోసం స్పష్టమైన గైడ్',
    captionEn:
      'Quick reference for framing, background selection (White vs Sky/Studio Blue), brush edge polishing, and 100%-scale print instructions.',
    captionTe:
      'ముఖం అమరిక, బ్యాక్‌గ్రౌండ్ రంగు, బ్రష్ సవరణ మరియు 100% స్కేల్ ప్రింటింగ్ సూచనలు యాప్‌లోనే.',
    tag: 'GUIDE',
  },
  {
    id: 'processing',
    src: '/screenshots/processing.webp',
    labelEn: 'Live Progress',
    labelTe: 'ప్రోగ్రెస్',
    titleEn: 'Smooth local processing feedback',
    titleTe: 'స్పష్టమైన ఆఫ్‌లైన్ ప్రాసెసింగ్ చూపు',
    captionEn:
      'Pure-Compose laser-scan animation shows active compression, OCR, or export work so heavy PDF jobs never look frozen.',
    captionTe:
      'PDF కంప్రెస్ లేదా కన్వర్ట్ అవుతున్నప్పుడు యాప్ ఆగిపోకుండా లైవ్ యానిమేషన్ ద్వారా తెలియజేస్తుంది.',
    tag: 'UX',
  },
  {
    id: 'compress-result',
    src: '/screenshots/compress-result.webp',
    labelEn: 'Compress Lab',
    labelTe: 'కంప్రెస్',
    titleEn: 'Text-preserving PDF compression',
    titleTe: 'అక్షరాల స్పష్టత కోల్పోని PDF కంప్రెషన్',
    captionEn:
      'Extreme, Balanced, Print HQ, and Exact KB modes with Grayscale Boost. Only embedded images are recompressed so searchable text stays crisp.',
    captionTe:
      'Extreme, Balanced, Print HQ, Exact KB మోడ్స్‌తో ఫోటోల సైజ్ మాత్రమే తగ్గిస్తూ టెక్స్ట్ నాణ్యతను కాపాడుతుంది.',
    tag: 'PDF LAB',
  },
  {
    id: 'whatsapp-direct',
    src: '/screenshots/whatsapp-direct.webp',
    labelEn: 'WA Direct',
    labelTe: 'WA డైరెక్ట్',
    titleEn: 'Send to print shops without saving contacts',
    titleTe: 'నంబర్ సేవ్ చేయకుండానే WhatsApp లో పంపండి',
    captionEn:
      'Type any number (default +91) and open a direct WhatsApp chat or send a compressed PDF without cluttering your contacts list.',
    captionTe:
      'ప్రింట్ షాప్ లేదా ఆఫీస్ నంబర్‌ను సేవ్ చేయకుండానే నేరుగా WhatsApp చాట్ లేదా PDF పంపండి.',
    tag: 'UTILITY',
  },
  {
    id: 'files',
    src: '/screenshots/files.webp',
    labelEn: 'Files',
    labelTe: 'ఫైళ్లు',
    titleEn: 'Local vault for scans and written documents',
    titleTe: 'స్కాన్లు & డాక్యుమెంట్ల కోసం సురక్షిత ఫైల్స్',
    captionEn:
      'Jump straight into Doc, ID Card, Multi-page, or Portal scan modes, import files, or manage saved .docx drafts in one local vault.',
    captionTe:
      'Doc, ID Card, Multi, Portal మోడ్స్‌తో స్కాన్ చేయండి లేదా సేవ్ చేసిన .docx ఫైళ్లను ఒకే చోట నిర్వహించండి.',
    tag: 'VAULT',
  },
  {
    id: 'telugu-home',
    src: '/screenshots/telugu-home.webp',
    labelEn: 'Telugu UI',
    labelTe: 'తెలుగు UI',
    titleEn: 'Instant zero-blink Telugu interface',
    titleTe: 'ఒక్క క్లిక్‌తో పూర్తి తెలుగు ఇంటర్‌ఫేస్',
    captionEn:
      'Switch between English, తెలుగు, and Phone language in-place with zero Activity restart, plus bundled Noto Sans Telugu font for PDF export.',
    captionTe:
      'స్క్రీన్ బ్లింక్ లేకుండానే English మరియు తెలుగు మధ్య మారండి; PDF లో తెలుగు అక్షరాలు స్పష్టంగా వచ్చేలా Noto Sans Telugu ఫాంట్.',
    tag: 'తెలుగు',
  },
];

export const FEATURES = [
  {
    span: 'lg:col-span-7',
    tag: 'CAPTURE',
    titleEn: 'Hybrid ML Kit Scanner + CameraX Studio',
    titleTe: 'హైబ్రిడ్ ML Kit స్కానర్ + CameraX స్టూడియో',
    bodyEn:
      'Pairs Google ML Kit Document Scanner with a built-in CameraX viewfinder featuring live edge guides, steady-hold auto-shutter, ISO 7810 ID card framing, 3× loupe crop, and 2-page book spread splitting.',
    bodyTe:
      'ML Kit డాక్యుమెంట్ స్కానర్‌తో పాటు ఆటో-ఎడ్జ్ గైడ్స్, ID కార్డ్ ఫ్రేమ్, 3× జూమ్ క్రాప్, మరియు 2-పేజీల బుక్ స్ప్లిట్ సపోర్ట్.',
    pointsEn: ['Magic Pro shadow removal', 'Before / After split slider', 'Drag-and-drop page reorder'],
    pointsTe: ['Magic Pro నీడల తొలగింపు', 'Before / After కంపేర్ స్లైడర్', 'పేజీల డ్రాగ్ రీ-ఆర్డర్'],
  },
  {
    span: 'lg:col-span-5',
    tag: 'OOXML',
    titleEn: 'Pure-Kotlin Word Studio (.docx)',
    titleTe: 'ఆఫ్‌లైన్ వర్డ్ స్టూడియో (.docx)',
    bodyEn:
      'Opens and saves real .docx files with zero Apache POI bloat. Edit headings, bold/italic/underline, checklists, tables, embedded signatures, and headers/footers — then export cleanly to PDF, Markdown, HTML, or TXT.',
    bodyTe:
      'భారీ లైబ్రరీలు లేకుండానే నిజమైన .docx ఫైళ్లను ఎడిట్ చేసి PDF, Markdown, HTML లేదా TXT గా ఎక్స్‌పోర్ట్ చేయండి.',
    pointsEn: ['6 ready-made templates', 'White print / OLED paper toggle', 'Undo, Redo & Find/Replace'],
    pointsTe: ['6 రెడీమేడ్ టెంప్లేట్లు', 'వైట్ / డార్క్ పేపర్ మోడ్', 'Undo, Redo & Find/Replace'],
  },
  {
    span: 'lg:col-span-5',
    tag: 'PORTRAIT',
    titleEn: 'Offline Passport Photo Studio',
    titleTe: 'ఆఫ్‌లైన్ పాస్‌పోర్ట్ ఫోటో స్టూడియో',
    bodyEn:
      'Bundled ML Kit selfie segmentation strips backgrounds right on the phone. Fine-tune edges with the Erase/Restore brush, adjust Clarity & Saturation, add a Name + Date exam strip, and export 2, 4, 6, or 8 exact-size copies.',
    bodyTe:
      'ఇంటర్నెట్ లేకుండానే బ్యాక్‌గ్రౌండ్ తొలగించి, 2, 4, 6 లేదా 8 పాస్‌పోర్ట్ ఫోటో షీట్లను ఖచ్చితమైన సైజులో తయారు చేయండి.',
    pointsEn: ['India 35×45, US 2×2", Stamp', '4×6" and A4 cut-guide sheets', 'Single portal resize (px / cm)'],
    pointsTe: ['India 35×45, US 2×2", Stamp', '4×6" మరియు A4 షీట్లు', 'కస్టమ్ Width × Height (px / cm)'],
  },
  {
    span: 'lg:col-span-7',
    tag: 'PIPELINE',
    titleEn: 'Compression Lab & Convert Hub',
    titleTe: 'కంప్రెషన్ ల్యాబ్ & కన్వర్ట్ హబ్',
    bodyEn:
      'Shrink PDFs to exact target KB for exam portals while keeping selectable text intact. Convert PDF ↔ Word (layout-aware + OCR fallback), PDF → multi-DPI images with a visual page picker, N-Up print savers, and 1-tap exam combo ZIPs.',
    bodyTe:
      'పరీక్ష ఫారమ్‌ల కోసం PDF ని ఖచ్చితమైన KB కి తగ్గించండి. PDF ↔ Word, PDF → ఫోటోలు, విజువల్ పేజీ పికర్ మరియు ఎగ్జామ్ కాంబో ZIP ప్యాక్‌లు.',
    pointsEn: ['Extreme, Balanced, Print HQ, Exact KB', 'Direct PDF signing & page footers', 'GATE, UPSC, SSC CGL, Passport packs'],
    pointsTe: ['Extreme, Balanced, Print HQ, Exact KB', 'PDF పై నేరుగా సంతకం & ఫుటర్లు', 'GATE, UPSC, SSC CGL, Passport ప్యాక్‌లు'],
  },
  {
    span: 'lg:col-span-7',
    tag: 'PRIVACY',
    titleEn: 'Local Vault, Redaction & WhatsApp Direct',
    titleTe: 'లాక్ వాల్ట్, రిడాక్షన్ & WhatsApp డైరెక్ట్',
    bodyEn:
      'Lock documents behind biometrics, encrypt PDFs with AES-256, create password-protected .aurabackup archives (PBKDF2 + AES-256-GCM), burn permanent blackouts onto sensitive IDs, and send files to print shops without saving phone numbers.',
    bodyTe:
      'బయోమెట్రిక్ లాక్, AES-256 PDF ఎన్‌క్రిప్షన్, పర్మనెంట్ ID బ్లర్/మాస్క్, మరియు నంబర్ సేవ్ చేయకుండానే WhatsApp లో ఫైల్ పంపడం.',
    pointsEn: ['Anti-misuse diagonal watermarks', 'Offline document expiry alerts', 'Smart OCR field extractor'],
    pointsTe: ['డయాగనల్ వాటర్‌మార్క్ రక్షణ', 'డాక్యుమెంట్ గడువు రిమైండర్లు', 'స్మార్ట్ OCR కాపీ ఫీల్డ్స్'],
  },
  {
    span: 'lg:col-span-5',
    tag: 'ACCESSIBILITY',
    titleEn: 'Smart Search, Voice & Native Telugu',
    titleTe: 'స్మార్ట్ సెర్చ్, వాయిస్ & పూర్తి తెలుగు',
    bodyEn:
      'Inline fuzzy search understands typos and everyday English + Telugu words (including voice input via RecognizerIntent with 0 KB added bloat). Home-screen long-press shortcuts jump straight to Scan, Passport, Compress, or WhatsApp.',
    bodyTe:
      'టైపింగ్ తప్పులు ఉన్నా, వాయిస్ ద్వారా చెప్పినా ఇంగ్లీష్ & తెలుగులో తక్షణమే వెతకగల స్మార్ట్ సెర్చ్ మరియు హోమ్-స్క్రీన్ షార్ట్‌కట్స్.',
    pointsEn: ['Zero-blink language switching', 'Bundled Noto Sans Telugu PDF font', '4 static launcher shortcuts'],
    pointsTe: ['బ్లింక్ లేని భాష మార్పు', 'Noto Sans Telugu PDF ఫాంట్', '4 యాప్ షార్ట్‌కట్స్'],
  },
];

export const COMPARISON_ROWS = [
  {
    labelEn: 'Ads & Forced Watermarks',
    labelTe: 'యాడ్స్ & వాటర్‌మార్క్‌లు',
    owndocs: 'None',
    camscanner: 'Heavy ads + logo',
    ilovepdf: 'Paywalled limits',
    msword: 'Account / 365 prompts',
  },
  {
    labelEn: 'Document Cloud Uploads',
    labelTe: 'క్లౌడ్ అప్‌లోడ్లు',
    owndocs: 'Zero',
    camscanner: 'Yes',
    ilovepdf: 'Yes (web tools)',
    msword: 'OneDrive default',
  },
  {
    labelEn: 'Exact-KB Portal Compression',
    labelTe: 'ఖచ్చితమైన KB కంప్రెషన్',
    owndocs: 'Built-in',
    camscanner: 'Paid',
    ilovepdf: 'Paid / partial',
    msword: 'No',
  },
  {
    labelEn: 'Offline .docx Word Editor',
    labelTe: 'ఆఫ్‌లైన్ .docx ఎడిటర్',
    owndocs: 'Built-in (pure Kotlin)',
    camscanner: 'No',
    ilovepdf: 'No',
    msword: 'Yes (100+ MB)',
  },
  {
    labelEn: '2/4/6/8 Passport Sheet + BG Cutout',
    labelTe: 'పాస్‌పోర్ట్ షీట్ + BG రిమూవల్',
    owndocs: 'Built-in offline',
    camscanner: 'Paid',
    ilovepdf: 'No',
    msword: 'No',
  },
  {
    labelEn: 'WhatsApp Direct (No Save)',
    labelTe: 'WhatsApp డైరెక్ట్ (సేవ్ లేకుండా)',
    owndocs: 'Built-in',
    camscanner: 'No',
    ilovepdf: 'No',
    msword: 'No',
  },
  {
    labelEn: 'Native Telugu UI + PDF Font',
    labelTe: 'పూర్తి తెలుగు UI + PDF ఫాంట్',
    owndocs: 'Built-in',
    camscanner: 'Partial',
    ilovepdf: 'No',
    msword: 'Partial',
  },
  {
    labelEn: 'Open Source License',
    labelTe: 'ఓపెన్ సోర్స్ లైసెన్స్',
    owndocs: 'GPL-3.0',
    camscanner: 'Proprietary',
    ilovepdf: 'Proprietary',
    msword: 'Proprietary',
  },
];

export const FAQ_ITEMS = [
  {
    qEn: 'What is OwnDocs?',
    qTe: 'OwnDocs అంటే ఏమిటి?',
    aEn: 'OwnDocs (also known as OwnDocs by Likhith or OwnDocs by Kami Likhith) is a free, open-source (GPL-3.0) offline Android document studio for scanning certificates, compressing PDFs to exact KB, editing real .docx files, making 2/4/6/8 passport photo sheets, and sending files via WhatsApp Direct with zero ads and zero cloud uploads.',
    aTe: 'OwnDocs అనేది యాడ్స్, వాటర్‌మార్క్‌లు, క్లౌడ్ అప్‌లోడ్‌లు లేకుండా సర్టిఫికెట్ స్కానింగ్, Exact KB PDF కంప్రెషన్, .docx వర్డ్ ఎడిటింగ్, 2/4/6/8 పాస్‌పోర్ట్ ఫోటో షీట్లను ఫోన్‌లోనే చేసే ఉచిత ఓపెన్-సోర్స్ Android యాప్.',
  },
  {
    qEn: 'Who created OwnDocs by Likhith / Likki?',
    qTe: 'OwnDocs ను ఎవరు రూపొందించారు?',
    aEn: 'OwnDocs was designed and built from scratch in Kotlin and Jetpack Compose by Kami Likhith (also known as Likhith / Likki, @likhith3035), the developer behind AuraMusic and devlikhith.vercel.app.',
    aTe: 'AuraMusic మరియు devlikhith.vercel.app రూపొందించిన Kami Likhith (Likhith / Likki, @likhith3035) ఈ యాప్‌ను Kotlin & Jetpack Compose తో మొదటి నుండి రూపొందించారు.',
  },
  {
    qEn: 'Is OwnDocs completely free and offline?',
    qTe: 'OwnDocs పూర్తిగా ఉచితం & ఆఫ్‌లైన్ లో పనిచేస్తుందా?',
    aEn: 'Yes. OwnDocs is free with zero ads, zero watermarks, and zero document cloud uploads. All scanning, Word editing, compression, conversion, redaction, passport background removal, and vault encryption happen directly on your phone.',
    aTe: 'అవును. పూర్తిగా ఉచితం — స్కానింగ్, వర్డ్ ఎడిటింగ్, కంప్రెషన్, కన్వర్షన్, పాస్‌పోర్ట్ బ్యాక్‌గ్రౌండ్ రిమూవల్ మరియు వాల్ట్ ఎన్‌క్రిప్షన్ అన్నీ మీ ఫోన్‌లోనే జరుగుతాయి.',
  },
  {
    qEn: 'Which OwnDocs APK should I download?',
    qTe: 'ఏ OwnDocs APK డౌన్‌లోడ్ చేయాలి?',
    aEn: 'Download the arm64-v8a APK (19.98 MB) for almost every Android phone made since 2018. Older 32-bit phones can use armeabi-v7a (16.58 MB), and emulators can use x86_64 (21.11 MB). If unsure, pick the universal APK (48.93 MB).',
    aTe: '2018 తర్వాత వచ్చిన దాదాపు అన్ని Android ఫోన్లకు arm64-v8a APK (19.98 MB) ఎంచుకోండి. పాత 32-bit ఫోన్లకు armeabi-v7a (16.58 MB), మీకు తెలియకపోతే universal APK (48.93 MB) డౌన్‌లోడ్ చేయండి.',
  },
  {
    qEn: 'Does OwnDocs support Telugu and Desktop?',
    qTe: 'తెలుగు మరియు డెస్క్‌టాప్ సపోర్ట్ ఉందా?',
    aEn: 'Yes — OwnDocs includes a full English and Telugu interface with zero-blink switching, Telugu voice search, and a bundled Noto Sans Telugu PDF font. Native Windows and Linux desktop versions are planned next.',
    aTe: 'అవును — బ్లింక్ లేని పూర్తి తెలుగు ఇంటర్‌ఫేస్, తెలుగు వాయిస్ సెర్చ్, మరియు Noto Sans Telugu PDF ఫాంట్ ఉన్నాయి. Windows & Linux డెస్క్‌టాప్ వెర్షన్లు త్వరలో రాబోతున్నాయి.',
  },
];
