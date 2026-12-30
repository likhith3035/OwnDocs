import { useEffect, useState } from 'react';
import { ArrowUpRight, Trash, WhatsappLogo } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';

const STORAGE_KEY = 'owndocs_wa_recent_v1';

export function WhatsAppTool({ lang }: { lang: Lang }) {
  const [cc, setCc] = useState('91');
  const [phone, setPhone] = useState('');
  const [message, setMessage] = useState('');
  const [recent, setRecent] = useState<string[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    try {
      const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]');
      if (Array.isArray(saved)) setRecent(saved.slice(0, 5));
    } catch {
      /* ignore */
    }
  }, []);

  const cleanDigits = (val: string) => val.replace(/\D/g, '');

  const handleOpen = (rawPhone?: string) => {
    setError(null);
    const digits = cleanDigits(rawPhone ?? `${cc}${phone}`);
    if (digits.length < 8 || digits.length > 15) {
      setError(lang === 'en' ? 'Enter a valid phone number.' : 'సరైన ఫోన్ నంబర్ నమోదు చేయండి.');
      return;
    }
    const nextRecent = [digits, ...recent.filter((r) => r !== digits)].slice(0, 5);
    setRecent(nextRecent);
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(nextRecent));
    } catch {
      /* ignore */
    }
    const url = message.trim()
      ? `https://wa.me/${digits}?text=${encodeURIComponent(message.trim())}`
      : `https://wa.me/${digits}`;
    window.open(url, '_blank', 'noopener,noreferrer');
  };

  const clearRecent = () => {
    setRecent([]);
    try {
      localStorage.removeItem(STORAGE_KEY);
    } catch {
      /* ignore */
    }
  };

  return (
    <div className="mx-auto max-w-xl rounded-2xl border border-zinc-800/90 bg-[#111113] p-6 md:p-8">
      <div className="flex items-center gap-3">
        <span className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-emerald-500/25 bg-emerald-500/10 text-emerald-400">
          <WhatsappLogo size={20} weight="regular" />
        </span>
        <div>
          <h3 className="text-base font-semibold text-zinc-100">
            {lang === 'en' ? 'WhatsApp Direct (No Save)' : 'WhatsApp డైరెక్ట్ (నంబర్ సేవ్ చేయకుండా)'}
          </h3>
          <p className="text-xs text-zinc-400">
            {lang === 'en'
              ? 'Message any print shop or office without saving their contact.'
              : 'ప్రింట్ షాప్ లేదా ఆఫీస్ నంబర్‌ను సేవ్ చేయకుండానే నేరుగా చాట్ చేయండి.'}
          </p>
        </div>
      </div>

      <div className="mt-6 space-y-4">
        <div className="grid grid-cols-12 gap-2.5">
          <div className="col-span-3">
            <label className="block text-[11px] text-zinc-500">{lang === 'en' ? 'Code' : 'కోడ్'}</label>
            <input
              value={cc}
              onChange={(e) => setCc(cleanDigits(e.target.value).slice(0, 4))}
              placeholder="91"
              className="mt-1.5 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
          <div className="col-span-9">
            <label className="block text-[11px] text-zinc-500">{lang === 'en' ? 'Phone number' : 'ఫోన్ నంబర్'}</label>
            <input
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') handleOpen();
              }}
              placeholder="98765 43210"
              inputMode="tel"
              className="mt-1.5 h-11 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 font-mono text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
            />
          </div>
        </div>

        <div>
          <label className="block text-[11px] text-zinc-500">
            {lang === 'en' ? 'Message (optional)' : 'మెసేజ్ (ఐచ్ఛికం)'}
          </label>
          <textarea
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            rows={3}
            placeholder={lang === 'en' ? 'Sending documents for printing...' : 'ప్రింటింగ్ కోసం డాక్యుమెంట్లు పంపుతున్నాను...'}
            className="mt-1.5 w-full resize-none rounded-lg border border-zinc-800 bg-zinc-950 px-3 py-2.5 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
          />
        </div>

        {error && <p className="text-xs text-rose-400">{error}</p>}

        <button
          type="button"
          onClick={() => handleOpen()}
          className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 transition-colors hover:bg-emerald-400 active:scale-[0.98]"
        >
          <span>{lang === 'en' ? 'Open WhatsApp Chat' : 'WhatsApp చాట్ తెరవండి'}</span>
          <ArrowUpRight size={16} weight="bold" />
        </button>

        {recent.length > 0 && (
          <div className="border-t border-zinc-800/70 pt-4">
            <div className="flex items-center justify-between">
              <span className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">
                {lang === 'en' ? 'Recent (saved only in this browser)' : 'ఇటీవలి నంబర్లు'}
              </span>
              <button
                type="button"
                onClick={clearRecent}
                className="inline-flex items-center gap-1 text-[11px] text-zinc-500 hover:text-zinc-300"
              >
                <Trash size={12} />
                <span>{lang === 'en' ? 'Clear' : 'తొలగించు'}</span>
              </button>
            </div>
            <div className="mt-2.5 flex flex-wrap gap-2">
              {recent.map((num) => (
                <button
                  key={num}
                  type="button"
                  onClick={() => handleOpen(num)}
                  className="rounded-full border border-zinc-800 bg-zinc-900/70 px-3 py-1 font-mono text-xs text-zinc-300 hover:border-emerald-500/40 hover:text-emerald-300"
                >
                  +{num}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
