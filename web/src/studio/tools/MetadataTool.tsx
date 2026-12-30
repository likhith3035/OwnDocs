import { useState } from 'react';
import { PDFDocument } from 'pdf-lib';
import { DownloadSimple, ShieldCheck, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { baseName, canvasToBlob, downloadBlob, formatBytes, loadImageElement } from '../utils';

interface MetaField {
  key: string;
  value: string;
}

export function MetadataTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [isPdf, setIsPdf] = useState(false);
  const [fields, setFields] = useState<MetaField[]>([]);
  const [busy, setBusy] = useState(false);
  const [done, setDone] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const handlePick = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    setFile(f);
    setDone(null);
    setError(null);
    setFields([]);

    if (f.type === 'application/pdf' || f.name.toLowerCase().endsWith('.pdf')) {
      setIsPdf(true);
      try {
        const doc = await PDFDocument.load(await f.arrayBuffer(), { ignoreEncryption: true });
        setFields([
          { key: 'Title', value: doc.getTitle() || '—' },
          { key: 'Author', value: doc.getAuthor() || '—' },
          { key: 'Subject', value: doc.getSubject() || '—' },
          { key: 'Keywords', value: doc.getKeywords() || '—' },
          { key: 'Creator', value: doc.getCreator() || '—' },
          { key: 'Producer', value: doc.getProducer() || '—' },
          { key: 'Created', value: doc.getCreationDate()?.toISOString() || '—' },
          { key: 'Modified', value: doc.getModificationDate()?.toISOString() || '—' },
        ]);
      } catch {
        setError(lang === 'en' ? 'Could not inspect PDF metadata.' : 'PDF వివరాలు చదవలేకపోయాము.');
      }
    } else {
      setIsPdf(false);
      setFields([
        { key: 'Filename', value: f.name },
        { key: 'MIME Type', value: f.type || 'image/*' },
        { key: 'Original Size', value: formatBytes(f.size) },
        { key: 'EXIF / GPS Strip', value: 'Re-encodes clean pixels via Canvas (drops all EXIF/GPS/camera tags)' },
      ]);
    }
  };

  const cleanAndDownload = async () => {
    if (!file) return;
    setBusy(true);
    setError(null);
    try {
      if (isPdf) {
        const doc = await PDFDocument.load(await file.arrayBuffer());
        doc.setTitle('');
        doc.setAuthor('');
        doc.setSubject('');
        doc.setKeywords([]);
        doc.setCreator('');
        doc.setProducer('');
        doc.setCreationDate(new Date(0));
        doc.setModificationDate(new Date(0));
        const bytes = await doc.save();
        downloadBlob(new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }), `${baseName(file.name)}_clean.pdf`);
        setDone(lang === 'en' ? 'Clean PDF downloaded with metadata wiped.' : 'మెటాడేటా తొలగించిన PDF డౌన్‌లోడ్ అయింది.');
      } else {
        const img = await loadImageElement(file);
        const canvas = document.createElement('canvas');
        canvas.width = img.naturalWidth;
        canvas.height = img.naturalHeight;
        canvas.getContext('2d')!.drawImage(img, 0, 0);
        const outMime = file.type === 'image/png' ? 'image/png' : 'image/jpeg';
        const ext = outMime === 'image/png' ? 'png' : 'jpg';
        const blob = await canvasToBlob(canvas, outMime, outMime === 'image/jpeg' ? 0.94 : undefined);
        downloadBlob(blob, `${baseName(file.name)}_clean.${ext}`);
        setDone(lang === 'en' ? 'Clean image downloaded with all EXIF/GPS stripped.' : 'EXIF / GPS తొలగించిన ఫోటో డౌన్‌లోడ్ అయింది.');
      }
    } catch {
      setError(lang === 'en' ? 'Could not strip metadata from this file.' : 'మెటాడేటా తొలగించలేకపోయాము.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <FileDrop
          accept="application/pdf,image/*"
          label={lang === 'en' ? 'Drop a PDF or image to inspect & strip hidden metadata' : 'హిడెన్ వివరాలు (EXIF / PDF Meta) తొలగించడానికి ఫైల్ వేయండి'}
          hint={lang === 'en' ? 'Removes GPS location, camera model, author name, and creator tags' : 'GPS లొకేషన్, కెమెరా, రచయిత పేర్లు తొలగిస్తుంది'}
          onFiles={handlePick}
        />
      ) : (
        <div className="mx-auto max-w-2xl rounded-2xl border border-zinc-800/90 bg-[#111113] p-6">
          <div className="flex items-center justify-between gap-3 border-b border-zinc-800/70 pb-4">
            <div className="min-w-0">
              <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
              <p className="font-mono text-[11px] text-zinc-500">{formatBytes(file.size)}</p>
            </div>
            <button type="button" onClick={() => { setFile(null); setDone(null); }} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-white"><Trash size={14} /></button>
          </div>

          <dl className="divide-y divide-zinc-800/70 py-2">
            {fields.map((f) => (
              <div key={f.key} className="grid grid-cols-3 gap-3 py-2.5 text-xs">
                <dt className="font-mono text-zinc-500">{f.key}</dt>
                <dd className="col-span-2 break-all text-zinc-200">{f.value}</dd>
              </div>
            ))}
          </dl>

          {error && <p className="mt-3 text-xs text-rose-400">{error}</p>}
          {done && (
            <p className="mt-3 inline-flex items-center gap-1.5 text-xs text-emerald-400">
              <ShieldCheck size={15} weight="bold" />
              {done}
            </p>
          )}

          <div className="mt-5 border-t border-zinc-800/70 pt-4">
            <button
              type="button"
              disabled={busy}
              onClick={cleanAndDownload}
              className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400 disabled:opacity-50"
            >
              <DownloadSimple size={16} weight="bold" />
              <span>{busy ? 'Cleaning...' : lang === 'en' ? 'Strip Metadata & Download' : 'వివరాలు తొలగించి డౌన్‌లోడ్'}</span>
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
