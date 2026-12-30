import { useState } from 'react';
import { PDFCheckBox, PDFDocument, PDFDropdown, PDFRadioGroup, PDFTextField } from 'pdf-lib';
import { DownloadSimple, Trash } from '@phosphor-icons/react';
import type { Lang } from '../../data/site';
import { FileDrop } from '../FileDrop';
import { baseName, downloadBlob } from '../utils';

interface FormFieldItem {
  name: string;
  kind: 'text' | 'checkbox' | 'dropdown' | 'radio';
  options?: string[];
  value: string | boolean;
}

export function FillFormTool({ lang }: { lang: Lang }) {
  const [file, setFile] = useState<File | null>(null);
  const [pdfBytes, setPdfBytes] = useState<ArrayBuffer | null>(null);
  const [fields, setFields] = useState<FormFieldItem[]>([]);
  const [flatten, setFlatten] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const handlePick = async (files: File[]) => {
    const f = files[0];
    if (!f) return;
    setError(null);
    setFields([]);
    try {
      const buf = await f.arrayBuffer();
      const doc = await PDFDocument.load(buf.slice(0));
      const form = doc.getForm();
      const rawFields = form.getFields();
      const mapped: FormFieldItem[] = [];

      for (const rf of rawFields) {
        const name = rf.getName();
        if (rf instanceof PDFTextField) {
          mapped.push({ name, kind: 'text', value: rf.getText() ?? '' });
        } else if (rf instanceof PDFCheckBox) {
          mapped.push({ name, kind: 'checkbox', value: rf.isChecked() });
        } else if (rf instanceof PDFDropdown) {
          mapped.push({ name, kind: 'dropdown', options: rf.getOptions(), value: rf.getSelected()[0] ?? '' });
        } else if (rf instanceof PDFRadioGroup) {
          mapped.push({ name, kind: 'radio', options: rf.getOptions(), value: rf.getSelected() ?? '' });
        }
      }

      setFile(f);
      setPdfBytes(buf);
      setFields(mapped);
    } catch {
      setError(lang === 'en' ? 'Could not read PDF form fields.' : 'PDF ఫారమ్ ఫీల్డ్‌లు చదవలేకపోయాము.');
    }
  };

  const updateVal = (idx: number, val: string | boolean) => {
    setFields((prev) => prev.map((it, i) => (i === idx ? { ...it, value: val } : it)));
  };

  const exportFilled = async () => {
    if (!pdfBytes || !file) return;
    setBusy(true);
    setError(null);
    try {
      const doc = await PDFDocument.load(pdfBytes.slice(0));
      const form = doc.getForm();
      for (const f of fields) {
        try {
          if (f.kind === 'text') form.getTextField(f.name).setText(String(f.value));
          else if (f.kind === 'checkbox') {
            const cb = form.getCheckBox(f.name);
            if (f.value) cb.check();
            else cb.uncheck();
          } else if (f.kind === 'dropdown' && f.value) form.getDropdown(f.name).select(String(f.value));
          else if (f.kind === 'radio' && f.value) form.getRadioGroup(f.name).select(String(f.value));
        } catch {
          /* skip unsupported individual field */
        }
      }
      if (flatten) form.flatten();
      const out = await doc.save();
      downloadBlob(new Blob([new Uint8Array(out)], { type: 'application/pdf' }), `${baseName(file.name)}_filled.pdf`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save filled PDF.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5">
      {!file ? (
        <FileDrop
          accept="application/pdf"
          label={lang === 'en' ? 'Drop a fillable PDF form to detect & fill fields' : 'నింపడానికి PDF ఫారమ్ ఎంచుకోండి'}
          hint={lang === 'en' ? 'Detects AcroForm text boxes, checkboxes, dropdowns & radio groups' : 'టెక్స్ట్, చెక్‌బాక్స్, డ్రాప్‌డౌన్ ఫీల్డ్‌లను గుర్తిస్తుంది'}
          onFiles={handlePick}
        />
      ) : (
        <div className="mx-auto max-w-2xl rounded-2xl border border-zinc-800/90 bg-[#111113] p-6">
          <div className="flex items-center justify-between border-b border-zinc-800/70 pb-4">
            <div className="min-w-0">
              <p className="truncate text-sm font-medium text-zinc-100">{file.name}</p>
              <p className="font-mono text-xs text-zinc-500">{fields.length} form field(s) detected</p>
            </div>
            <button type="button" onClick={() => { setFile(null); setFields([]); }} className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-zinc-800 text-zinc-400 hover:text-white"><Trash size={14} /></button>
          </div>

          {fields.length === 0 ? (
            <div className="py-8 text-sm text-zinc-400">
              <p>{lang === 'en' ? 'No interactive AcroForm fields were found in this PDF.' : 'ఈ PDF లో ఫారమ్ ఫీల్డ్‌లు లేవు.'}</p>
              <p className="mt-2 text-xs text-zinc-500">
                {lang === 'en'
                  ? 'Tip: For flat/scanned forms, use Edit PDF to type text directly onto the page.'
                  : 'సాధారణ ఫారమ్‌లపై టైప్ చేయడానికి Edit PDF టూల్ వాడండి.'}
              </p>
            </div>
          ) : (
            <div className="mt-4 space-y-4">
              {fields.map((f, idx) => (
                <div key={f.name}>
                  {f.kind === 'checkbox' ? (
                    <label className="flex items-center justify-between rounded-xl border border-zinc-800 bg-zinc-950 px-3.5 py-2.5 text-sm text-zinc-200">
                      <span>{f.name}</span>
                      <input type="checkbox" checked={Boolean(f.value)} onChange={(e) => updateVal(idx, e.target.checked)} className="h-4 w-4 accent-emerald-500" />
                    </label>
                  ) : f.kind === 'dropdown' || f.kind === 'radio' ? (
                    <>
                      <label className="block text-xs text-zinc-400">{f.name}</label>
                      <select
                        value={String(f.value)}
                        onChange={(e) => updateVal(idx, e.target.value)}
                        className="mt-1 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none"
                      >
                        <option value="">— Select —</option>
                        {(f.options ?? []).map((opt) => (
                          <option key={opt} value={opt}>{opt}</option>
                        ))}
                      </select>
                    </>
                  ) : (
                    <>
                      <label className="block text-xs text-zinc-400">{f.name}</label>
                      <input
                        value={String(f.value)}
                        onChange={(e) => updateVal(idx, e.target.value)}
                        className="mt-1 h-10 w-full rounded-lg border border-zinc-800 bg-zinc-950 px-3 text-sm text-zinc-100 outline-none focus:border-emerald-500/50"
                      />
                    </>
                  )}
                </div>
              ))}

              <label className="flex items-center justify-between border-t border-zinc-800/70 pt-4 text-xs text-zinc-300">
                <span>{lang === 'en' ? 'Flatten form fields (lock values before sharing)' : 'ఫారమ్ విలువలను లాక్ చేయి'}</span>
                <input type="checkbox" checked={flatten} onChange={(e) => setFlatten(e.target.checked)} className="h-4 w-4 accent-emerald-500" />
              </label>

              {error && <p className="text-xs text-rose-400">{error}</p>}

              <button type="button" disabled={busy} onClick={exportFilled} className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-full bg-emerald-500 text-sm font-semibold text-zinc-950 hover:bg-emerald-400">
                <DownloadSimple size={16} weight="bold" />
                <span>{busy ? 'Saving...' : 'Download Filled PDF'}</span>
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
