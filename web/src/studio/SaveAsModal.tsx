import { useEffect, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { DownloadSimple, X } from '@phosphor-icons/react';
import type { Lang } from '../data/site';
import { formatBytes, sanitizeBaseName, triggerDirectDownload, type SaveRequest } from './utils';

interface SaveAsModalProps {
  lang: Lang;
  request: SaveRequest | null;
  onClose: () => void;
}

export function SaveAsModal({ lang, request, onClose }: SaveAsModalProps) {
  const [name, setName] = useState('');
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!request) return;
    setName(request.suggestedBase);
    const id = requestAnimationFrame(() => {
      inputRef.current?.focus();
      inputRef.current?.select();
    });
    return () => cancelAnimationFrame(id);
  }, [request]);

  useEffect(() => {
    if (!request) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [request, onClose]);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    if (!request) return;
    const safe = sanitizeBaseName(name);
    triggerDirectDownload(request.blob, `${safe}${request.extension}`);
    onClose();
  };

  return (
    <AnimatePresence>
      {request && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.16 }}
          onClick={onClose}
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-labelledby="save-as-title"
        >
          <motion.form
            onSubmit={handleSave}
            onClick={(e) => e.stopPropagation()}
            initial={{ opacity: 0, y: 10, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 6, scale: 0.98 }}
            transition={{ type: 'spring', stiffness: 320, damping: 30 }}
            className="w-full max-w-md rounded-2xl border border-zinc-700/80 bg-[#121215] p-6 shadow-2xl"
          >
            <div className="flex items-start justify-between gap-3">
              <div>
                <h2 id="save-as-title" className="text-base font-semibold text-zinc-50">
                  {lang === 'en' ? 'Save file as' : 'ఫైల్ పేరు మార్చండి'}
                </h2>
                <p className="mt-1 font-mono text-xs text-zinc-400 tabular-nums">
                  {formatBytes(request.blob.size)}
                  {request.extension ? ` · ${request.extension.slice(1).toUpperCase()}` : ''}
                </p>
              </div>
              <button
                type="button"
                onClick={onClose}
                className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-zinc-100"
                aria-label="Cancel save"
              >
                <X size={14} />
              </button>
            </div>

            <div className="mt-5">
              <label htmlFor="save-as-input" className="block text-[11px] font-mono uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Filename' : 'ఫైల్ పేరు'}
              </label>
              <div className="mt-1.5 flex items-center overflow-hidden rounded-xl border border-zinc-700 bg-zinc-950 focus-within:border-emerald-500/60">
                <input
                  id="save-as-input"
                  ref={inputRef}
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="my_document"
                  className="h-11 min-w-0 flex-1 bg-transparent px-3.5 text-sm text-zinc-100 outline-none"
                />
                {request.extension && (
                  <span className="shrink-0 border-l border-zinc-800 bg-zinc-900 px-3 py-3 font-mono text-xs text-emerald-400">
                    {request.extension}
                  </span>
                )}
              </div>
              <p className="mt-1.5 text-[11px] text-zinc-500">
                {lang === 'en'
                  ? 'Press Enter to save immediately. Extension is locked safely.'
                  : 'వెంటనే సేవ్ చేయడానికి Enter నొక్కండి.'}
              </p>
            </div>

            <div className="mt-6 flex items-center justify-end gap-2">
              <button
                type="button"
                onClick={onClose}
                className="inline-flex h-10 items-center rounded-full border border-zinc-800 px-4 text-xs font-medium text-zinc-300 hover:bg-zinc-900"
              >
                {lang === 'en' ? 'Cancel' : 'రద్దు'}
              </button>
              <button
                type="submit"
                className="inline-flex h-10 items-center gap-2 rounded-full bg-emerald-500 px-5 text-xs font-semibold text-zinc-950 hover:bg-emerald-400 active:scale-[0.98]"
              >
                <DownloadSimple size={15} weight="bold" />
                <span>{lang === 'en' ? 'Save File' : 'సేవ్ చేయి'}</span>
              </button>
            </div>
          </motion.form>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
