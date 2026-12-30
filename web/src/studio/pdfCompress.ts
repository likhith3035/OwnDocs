import { PDFDocument } from 'pdf-lib';
import { pdfjsLib } from './pdfWorker';
import { canvasToBlob } from './utils';

export type CompressPreset = 'extreme' | 'balanced' | 'hq' | 'exact';

export interface CompressOptions {
  preset: CompressPreset;
  grayscale: boolean;
  targetKb?: number;
  onProgress?: (current: number, total: number) => void;
}

export interface CompressResult {
  bytes: Uint8Array;
  pageCount: number;
  note: string;
}

async function renderCompressedPass(
  pdfDoc: pdfjsLib.PDFDocumentProxy,
  scale: number,
  jpegQuality: number,
  grayscale: boolean,
  onProgress?: (current: number, total: number) => void,
): Promise<Uint8Array> {
  const out = await PDFDocument.create();
  for (let i = 1; i <= pdfDoc.numPages; i++) {
    onProgress?.(i, pdfDoc.numPages);
    const page = await pdfDoc.getPage(i);
    const baseVp = page.getViewport({ scale: 1 });
    const vp = page.getViewport({ scale });

    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.floor(vp.width));
    canvas.height = Math.max(1, Math.floor(vp.height));
    const ctx = canvas.getContext('2d')!;
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    if (grayscale) {
      ctx.filter = 'grayscale(100%) contrast(108%)';
    }
    await page.render({ canvas, canvasContext: ctx, viewport: vp }).promise;

    const jpgBlob = await canvasToBlob(canvas, 'image/jpeg', jpegQuality);
    const jpgBytes = new Uint8Array(await jpgBlob.arrayBuffer());
    const img = await out.embedJpg(jpgBytes);
    const newPage = out.addPage([baseVp.width, baseVp.height]);
    newPage.drawImage(img, {
      x: 0,
      y: 0,
      width: baseVp.width,
      height: baseVp.height,
    });
  }
  return out.save();
}

export async function compressPdfInBrowser(
  inputBytes: ArrayBuffer,
  opts: CompressOptions,
): Promise<CompressResult> {
  const pdfDoc = await pdfjsLib.getDocument({ data: inputBytes.slice(0) }).promise;
  const pageCount = pdfDoc.numPages;

  if (opts.preset !== 'exact' || !opts.targetKb || opts.targetKb <= 0) {
    const profile =
      opts.preset === 'extreme'
        ? { scale: 1.0, quality: 0.42 }
        : opts.preset === 'hq'
          ? { scale: 2.0, quality: 0.84 }
          : { scale: 1.45, quality: 0.65 };

    const bytes = await renderCompressedPass(
      pdfDoc,
      profile.scale,
      profile.quality,
      opts.grayscale,
      opts.onProgress,
    );
    return {
      bytes,
      pageCount,
      note: opts.grayscale ? 'Grayscale boost applied · image-based pages' : 'Image-based pages',
    };
  }

  // Exact Target KB: progressive steps (scale + JPEG quality)
  const targetBytes = Math.max(15, opts.targetKb) * 1024;
  const ladder = [
    { scale: 1.5, quality: 0.78 },
    { scale: 1.3, quality: 0.62 },
    { scale: 1.15, quality: 0.48 },
    { scale: 0.95, quality: 0.36 },
    { scale: 0.8, quality: 0.26 },
    { scale: 0.65, quality: 0.2 },
  ];

  let smallest: Uint8Array | null = null;
  for (const step of ladder) {
    const bytes = await renderCompressedPass(
      pdfDoc,
      step.scale,
      step.quality,
      opts.grayscale,
      opts.onProgress,
    );
    if (!smallest || bytes.byteLength < smallest.byteLength) {
      smallest = bytes;
    }
    if (bytes.byteLength <= targetBytes) {
      return {
        bytes,
        pageCount,
        note: `Hit under ${opts.targetKb} KB (${Math.round(step.quality * 100)}% quality)`,
      };
    }
  }

  return {
    bytes: smallest!,
    pageCount,
    note: `Closest achievable size for ${pageCount} page(s). Try Grayscale Boost or fewer pages.`,
  };
}

/**
 * Helper to compress an image File to target KB & optional exact pixel box.
 */
export async function compressImageToTarget(
  file: File,
  opts: {
    widthPx?: number;
    heightPx?: number;
    maxKb: number;
    format?: 'image/jpeg' | 'image/webp' | 'image/png';
  },
): Promise<Blob> {
  const mime = opts.format ?? 'image/jpeg';
  const url = URL.createObjectURL(file);
  try {
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const el = new Image();
      el.onload = () => resolve(el);
      el.onerror = () => reject(new Error('Could not read image'));
      el.src = url;
    });

    const outW = opts.widthPx ?? img.naturalWidth;
    const outH = opts.heightPx ?? img.naturalHeight;
    const targetBytes = Math.max(5, opts.maxKb) * 1024;

    const render = (w: number, h: number) => {
      const c = document.createElement('canvas');
      c.width = Math.max(16, Math.round(w));
      c.height = Math.max(16, Math.round(h));
      const ctx = c.getContext('2d')!;
      if (mime === 'image/jpeg') {
        ctx.fillStyle = '#ffffff';
        ctx.fillRect(0, 0, c.width, c.height);
      }
      ctx.imageSmoothingEnabled = true;
      ctx.imageSmoothingQuality = 'high';
      if (opts.widthPx && opts.heightPx) {
        const s = Math.min(c.width / img.naturalWidth, c.height / img.naturalHeight);
        const dw = img.naturalWidth * s;
        const dh = img.naturalHeight * s;
        ctx.drawImage(img, (c.width - dw) / 2, (c.height - dh) / 2, dw, dh);
      } else {
        ctx.drawImage(img, 0, 0, c.width, c.height);
      }
      return c;
    };

    const canvas = render(outW, outH);
    if (mime === 'image/png') {
      return canvasToBlob(canvas, mime);
    }

    let lo = 0.08;
    let hi = 0.95;
    let best: Blob | null = null;
    for (let i = 0; i < 8; i++) {
      const mid = (lo + hi) / 2;
      const b = await canvasToBlob(canvas, mime, mid);
      if (b.size <= targetBytes) {
        best = b;
        lo = mid;
      } else {
        hi = mid;
      }
    }
    return best ?? (await canvasToBlob(canvas, mime, 0.08));
  } finally {
    URL.revokeObjectURL(url);
  }
}
