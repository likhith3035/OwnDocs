import { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { ArrowsOutSimple, X } from '@phosphor-icons/react';
import { SCREENSHOTS, type Lang } from '../data/site';
import { PhoneFrame } from './PhoneFrame';

interface ScreenshotShowcaseProps {
  lang: Lang;
}

export function ScreenshotShowcase({ lang }: ScreenshotShowcaseProps) {
  const [activeId, setActiveId] = useState(SCREENSHOTS[0].id);
  const [lightboxOpen, setLightboxOpen] = useState(false);

  const active = SCREENSHOTS.find((s) => s.id === activeId) ?? SCREENSHOTS[0];

  useEffect(() => {
    if (!lightboxOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setLightboxOpen(false);
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [lightboxOpen]);

  return (
    <section id="screenshots" className="border-t border-zinc-800/80 py-24 md:py-32">
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="mb-14 flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
          <div>
            <p className="font-mono text-xs uppercase tracking-[0.2em] text-emerald-400">
              {lang === 'en' ? 'Actual Device Captures' : 'నిజమైన ఫోన్ స్క్రీన్‌షాట్‌లు'}
            </p>
            <h2 className="mt-3 text-3xl font-semibold tracking-tight text-zinc-50 md:text-4xl">
              {lang === 'en' ? 'Every screen, zero mockups.' : 'మాకప్‌లు కావు — నిజమైన యాప్ స్క్రీన్లు.'}
            </h2>
          </div>
          <p className="max-w-md text-sm leading-relaxed text-zinc-400">
            {lang === 'en'
              ? 'Captured directly from OwnDocs v1.0.0 running on Android. Personal phone numbers removed before publishing.'
              : 'Android లో రన్ అవుతున్న OwnDocs v1.0.0 నుండి నేరుగా తీసిన స్క్రీన్‌షాట్‌లు. వ్యక్తిగత నంబర్లు తొలగించబడ్డాయి.'}
          </p>
        </div>

        <div className="grid grid-cols-1 gap-12 lg:grid-cols-12 lg:items-start">
          {/* Left selector list */}
          <div className="lg:col-span-7">
            <div className="divide-y divide-zinc-800/80 border-y border-zinc-800/80">
              {SCREENSHOTS.map((shot, idx) => {
                const isActive = shot.id === activeId;
                return (
                  <button
                    key={shot.id}
                    type="button"
                    onClick={() => setActiveId(shot.id)}
                    className={`group relative flex w-full items-start gap-4 px-2 py-4 text-left transition-colors sm:px-3 ${
                      isActive ? 'text-zinc-50' : 'text-zinc-400 hover:text-zinc-200'
                    }`}
                  >
                    {isActive && (
                      <motion.span
                        layoutId="shot-active-bar"
                        transition={{ type: 'spring', stiffness: 360, damping: 32 }}
                        className="absolute inset-y-2 left-0 w-[2px] rounded-full bg-emerald-400"
                      />
                    )}
                    <span className="mt-1 font-mono text-[11px] tabular-nums text-zinc-500">
                      {String(idx + 1).padStart(2, '0')}
                    </span>
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="text-sm font-medium sm:text-base">
                          {lang === 'en' ? shot.labelEn : shot.labelTe}
                        </span>
                        <span className="font-mono text-[10px] tracking-wider text-zinc-500">
                          {shot.tag}
                        </span>
                      </div>
                      <AnimatePresence initial={false}>
                        {isActive && (
                          <motion.div
                            initial={{ opacity: 0, y: -4 }}
                            animate={{ opacity: 1, y: 0 }}
                            exit={{ opacity: 0, y: -4 }}
                            transition={{ duration: 0.2, ease: [0.16, 1, 0.3, 1] }}
                            className="mt-2"
                          >
                            <p className="text-sm font-medium text-emerald-400/90">
                              {lang === 'en' ? shot.titleEn : shot.titleTe}
                            </p>
                            <p className="mt-1 max-w-[58ch] text-sm leading-relaxed text-zinc-400">
                              {lang === 'en' ? shot.captionEn : shot.captionTe}
                            </p>
                          </motion.div>
                        )}
                      </AnimatePresence>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Right sticky phone preview */}
          <div className="flex justify-center lg:sticky lg:top-24 lg:col-span-5">
            <div className="w-full max-w-[300px]">
              <AnimatePresence mode="wait">
                <motion.div
                  key={active.id}
                  initial={{ opacity: 0, y: 12, scale: 0.98 }}
                  animate={{ opacity: 1, y: 0, scale: 1 }}
                  exit={{ opacity: 0, y: -8, scale: 0.98 }}
                  transition={{ type: 'spring', stiffness: 220, damping: 26 }}
                >
                  <PhoneFrame
                    src={active.src}
                    alt={lang === 'en' ? active.titleEn : active.titleTe}
                    onClick={() => setLightboxOpen(true)}
                  />
                </motion.div>
              </AnimatePresence>

              <button
                type="button"
                onClick={() => setLightboxOpen(true)}
                className="mt-4 inline-flex w-full items-center justify-center gap-2 rounded-full border border-zinc-800 px-4 py-2 text-xs font-medium text-zinc-300 transition-colors hover:border-zinc-700 hover:text-zinc-50 active:scale-[0.98]"
              >
                <ArrowsOutSimple size={14} weight="regular" />
                {lang === 'en' ? 'Inspect full resolution' : 'పెద్దగా చూడండి'}
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Lightbox modal */}
      <AnimatePresence>
        {lightboxOpen && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.18 }}
            onClick={() => setLightboxOpen(false)}
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 p-4 backdrop-blur-sm"
            role="dialog"
            aria-modal="true"
            aria-label={active.titleEn}
          >
            <button
              type="button"
              onClick={() => setLightboxOpen(false)}
              className="absolute right-5 top-5 inline-flex h-10 w-10 items-center justify-center rounded-full border border-zinc-700 bg-zinc-900/90 text-zinc-200 transition-colors hover:bg-zinc-800"
              aria-label="Close screenshot preview"
            >
              <X size={18} weight="regular" />
            </button>
            <motion.img
              initial={{ scale: 0.94, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.96, opacity: 0 }}
              transition={{ type: 'spring', stiffness: 260, damping: 28 }}
              src={active.src}
              alt={lang === 'en' ? active.titleEn : active.titleTe}
              onClick={(e) => e.stopPropagation()}
              className="max-h-[88dvh] w-auto rounded-2xl border border-zinc-800 shadow-2xl"
            />
          </motion.div>
        )}
      </AnimatePresence>
    </section>
  );
}
