export function formatBytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export interface SaveRequest {
  blob: Blob;
  suggestedBase: string;
  extension: string;
}

type SaveHandler = (req: SaveRequest) => void;
let registeredSaveHandler: SaveHandler | null = null;

export function registerSaveHandler(handler: SaveHandler | null): void {
  registeredSaveHandler = handler;
}

export function triggerDirectDownload(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

export function splitFilename(filename: string): { base: string; ext: string } {
  const clean = filename.trim() || 'owndocs_file';
  const idx = clean.lastIndexOf('.');
  if (idx > 0 && idx < clean.length - 1) {
    return { base: clean.slice(0, idx), ext: clean.slice(idx) };
  }
  return { base: clean, ext: '' };
}

export function sanitizeBaseName(name: string): string {
  const cleaned = name
    .replace(/[\\/:*?"<>|\u0000-\u001F]+/g, '_')
    .replace(/\s+/g, ' ')
    .replace(/^[.\s]+|[.\s]+$/g, '')
    .trim();
  return cleaned || 'owndocs_file';
}

/**
 * Global save entry point used across every tool in /studio.
 * Shows the pre-filled Save As modal when mounted inside WebStudio,
 * or falls back cleanly to direct browser download.
 */
export function downloadBlob(blob: Blob, filename: string): void {
  if (registeredSaveHandler) {
    const { base, ext } = splitFilename(filename);
    registeredSaveHandler({ blob, suggestedBase: base, extension: ext });
    return;
  }
  triggerDirectDownload(blob, filename);
}

export function loadImageElement(src: string | File): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const img = new Image();
    let revokeUrl: string | null = null;
    img.onload = () => {
      if (revokeUrl) URL.revokeObjectURL(revokeUrl);
      resolve(img);
    };
    img.onerror = () => {
      if (revokeUrl) URL.revokeObjectURL(revokeUrl);
      reject(new Error('Could not decode image file.'));
    };
    if (typeof src === 'string') {
      img.src = src;
    } else {
      revokeUrl = URL.createObjectURL(src);
      img.src = revokeUrl;
    }
  });
}

export function canvasToBlob(canvas: HTMLCanvasElement, mime: string, quality?: number): Promise<Blob> {
  return new Promise((resolve, reject) => {
    canvas.toBlob(
      (blob) => {
        if (blob) resolve(blob);
        else reject(new Error('Image encoding failed.'));
      },
      mime,
      quality,
    );
  });
}

export function baseName(filename: string): string {
  const idx = filename.lastIndexOf('.');
  return idx > 0 ? filename.slice(0, idx) : filename;
}

export function cmToPx(cm: number, dpi = 300): number {
  return Math.max(1, Math.round((cm / 2.54) * dpi));
}

export function mmToPt(mm: number): number {
  return (mm / 25.4) * 72;
}

/**
 * Renders any text (including Telugu Unicode shaping via browser Canvas)
 * to a crisp transparent PNG for embedding inside pdf-lib.
 */
export async function renderTextToPngBytes(
  text: string,
  opts: {
    fontSizePx: number;
    color: string;
    fontWeight?: string;
    opacity?: number;
  },
): Promise<{ pngBytes: Uint8Array; widthPx: number; heightPx: number }> {
  const measure = document.createElement('canvas').getContext('2d')!;
  const font = `${opts.fontWeight ?? '600'} ${opts.fontSizePx}px "Geist", "Noto Sans Telugu", system-ui, sans-serif`;
  measure.font = font;
  const metrics = measure.measureText(text);
  const padX = Math.ceil(opts.fontSizePx * 0.4);
  const padY = Math.ceil(opts.fontSizePx * 0.45);
  const widthPx = Math.max(4, Math.ceil(metrics.width) + padX * 2);
  const heightPx = Math.max(4, Math.ceil(opts.fontSizePx * 1.4) + padY * 2);

  const canvas = document.createElement('canvas');
  canvas.width = widthPx;
  canvas.height = heightPx;
  const ctx = canvas.getContext('2d')!;
  ctx.globalAlpha = opts.opacity ?? 1;
  ctx.font = font;
  ctx.fillStyle = opts.color;
  ctx.textBaseline = 'middle';
  ctx.textAlign = 'center';
  ctx.fillText(text, widthPx / 2, heightPx / 2);

  const blob = await canvasToBlob(canvas, 'image/png');
  return {
    pngBytes: new Uint8Array(await blob.arrayBuffer()),
    widthPx,
    heightPx,
  };
}
