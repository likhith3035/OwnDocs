import rawRoutes from './seoRoutes.json';

export const SITE_ORIGIN = 'https://owndocsbylikhith.vercel.app';

export interface SeoFaq {
  q: string;
  a: string;
}

export interface SeoRoute {
  slug: string;
  toolId: string | null;
  tab?: string;
  priority: string;
  category: string;
  title: string;
  description: string;
  keywords: string;
  h1: string;
  intro: string;
  bullets: string[];
  faqs: SeoFaq[];
  related: string[];
}

export const SEO_ROUTES = rawRoutes as SeoRoute[];

export function normalizePathSlug(pathname: string): string {
  return pathname.replace(/^\/+|\/+$/g, '').toLowerCase();
}

export function findSeoRouteByPath(pathname: string): SeoRoute | undefined {
  const slug = normalizePathSlug(pathname);
  if (!slug) return undefined;
  return SEO_ROUTES.find((r) => r.slug === slug);
}

export function isStudioPath(pathname: string): boolean {
  const slug = normalizePathSlug(pathname);
  if (!slug) return false;
  if (slug === 'studio' || slug.startsWith('studio/')) return true;
  return Boolean(findSeoRouteByPath(pathname));
}

export function getPrimaryRouteForTool(toolId: string, tab?: string): SeoRoute | undefined {
  if (tab) {
    const exact = SEO_ROUTES.find((r) => r.toolId === toolId && r.tab === tab);
    if (exact) return exact;
  }
  return SEO_ROUTES.find((r) => r.toolId === toolId);
}

export function applySeoMeta(route: {
  title: string;
  description: string;
  canonicalUrl: string;
}): void {
  if (typeof document === 'undefined') return;
  document.title = route.title;
  const setMeta = (selector: string, attr: string, value: string) => {
    const el = document.querySelector(selector);
    if (el) el.setAttribute(attr, value);
  };
  setMeta('meta[name="title"]', 'content', route.title);
  setMeta('meta[name="description"]', 'content', route.description);
  setMeta('meta[property="og:title"]', 'content', route.title);
  setMeta('meta[property="og:description"]', 'content', route.description);
  setMeta('meta[property="og:url"]', 'content', route.canonicalUrl);
  setMeta('meta[name="twitter:title"]', 'content', route.title);
  setMeta('meta[name="twitter:description"]', 'content', route.description);
  setMeta('meta[name="twitter:url"]', 'content', route.canonicalUrl);
  setMeta('link[rel="canonical"]', 'href', route.canonicalUrl);
}

export const HOME_SEO = {
  title: 'OwnDocs by Kami Likhith — Free, Offline Android Document Scanner & PDF Studio',
  description:
    'OwnDocs (OwnDocs by Likhith / Kami Likhith / Likki) is a free, open-source GPL-3.0 offline Android document scanner, exact-KB PDF compressor, pure-Kotlin .docx Word editor, and 2/4/6/8 passport photo studio. Zero ads, zero watermarks, zero cloud uploads.',
  canonicalUrl: `${SITE_ORIGIN}/`,
};
