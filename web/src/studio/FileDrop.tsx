import { useRef, useState } from 'react';
import { UploadSimple } from '@phosphor-icons/react';

interface FileDropProps {
  accept: string;
  multiple?: boolean;
  label: string;
  hint?: string;
  onFiles: (files: File[]) => void;
  compact?: boolean;
}

export function FileDrop({ accept, multiple = false, label, hint, onFiles, compact = false }: FileDropProps) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [dragging, setDragging] = useState(false);

  const handleList = (list: FileList | null) => {
    if (!list || list.length === 0) return;
    onFiles(Array.from(list));
    if (inputRef.current) inputRef.current.value = '';
  };

  return (
    <div
      role="button"
      tabIndex={0}
      onClick={() => inputRef.current?.click()}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          inputRef.current?.click();
        }
      }}
      onDragOver={(e) => {
        e.preventDefault();
        setDragging(true);
      }}
      onDragLeave={() => setDragging(false)}
      onDrop={(e) => {
        e.preventDefault();
        setDragging(false);
        handleList(e.dataTransfer.files);
      }}
      className={`group flex w-full cursor-pointer flex-col items-center justify-center rounded-2xl border border-dashed text-center transition-colors ${
        compact ? 'px-5 py-6' : 'px-6 py-12'
      } ${
        dragging
          ? 'border-emerald-400 bg-emerald-500/10 text-emerald-200'
          : 'border-zinc-700/90 bg-[#111113] text-zinc-300 hover:border-zinc-500 hover:bg-[#141418]'
      }`}
    >
      <span
        className={`inline-flex h-10 w-10 items-center justify-center rounded-xl border transition-colors ${
          dragging
            ? 'border-emerald-400/50 bg-emerald-500/15 text-emerald-300'
            : 'border-zinc-800 bg-zinc-900 text-zinc-300 group-hover:text-emerald-300'
        }`}
      >
        <UploadSimple size={18} weight="regular" />
      </span>
      <p className="mt-3 text-sm font-medium text-zinc-100">{label}</p>
      {hint && <p className="mt-1 text-xs text-zinc-500">{hint}</p>}
      <input
        ref={inputRef}
        type="file"
        accept={accept}
        multiple={multiple}
        className="sr-only"
        onChange={(e) => handleList(e.target.files)}
      />
    </div>
  );
}
