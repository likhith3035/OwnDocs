import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const webRoot = path.resolve(__dirname, '..');
const distDir = path.join(webRoot, 'dist');
const publicDir = path.join(webRoot, 'public');
const routesPath = path.join(webRoot, 'src', 'data', 'seoRoutes.json');

const SITE_ORIGIN = 'https://owndocsbylikhith.vercel.app';
const TODAY = new Date().toISOString().slice(0, 10);

function escHtml(str) {
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

function replaceMeta(html, pattern, replacement) {
  return pattern.test(html) ? html.replace(pattern, replacement) : html;
}

function buildJsonLd(route, routeBySlug) {
  const canonical = `${SITE_ORIGIN}/${route.slug}`;
  const isHub = route.slug === 'studio';

  const appNode = isHub
    ? {
        '@type': 'CollectionPage',
        '@id': `${canonical}#page`,
        name: route.title,
        url: canonical,
        description: route.description,
        isPartOf: { '@id': `${SITE_ORIGIN}/#website` },
        author: { '@id': `${SITE_ORIGIN}/#creator` },
        inLanguage: ['en', 'te'],
      }
    : {
        '@type': 'WebApplication',
        '@id': `${canonical}#app`,
        name: route.h1,
        alternateName: ['OwnDocs', 'OwnDocs by Likhith', 'OwnDocs Web Studio'],
        url: canonical,
        applicationCategory: 'ProductivityApplication',
        operatingSystem: 'Any (modern web browser)',
        browserRequirements: 'Requires JavaScript',
        isAccessibleForFree: true,
        offers: {
          '@type': 'Offer',
          price: '0',
          priceCurrency: 'INR',
        },
        description: route.description,
        isPartOf: { '@id': `${SITE_ORIGIN}/#website` },
        author: { '@id': `${SITE_ORIGIN}/#creator` },
        inLanguage: ['en', 'te'],
      };

  const breadcrumbs = [
    {
      '@type': 'ListItem',
      position: 1,
      name: 'OwnDocs',
      item: `${SITE_ORIGIN}/`,
    },
  ];
  if (!isHub) {
    breadcrumbs.push({
      '@type': 'ListItem',
      position: 2,
      name: 'Web Studio',
      item: `${SITE_ORIGIN}/studio`,
    });
    breadcrumbs.push({
      '@type': 'ListItem',
      position: 3,
      name: route.h1,
      item: canonical,
    });
  } else {
    breadcrumbs.push({
      '@type': 'ListItem',
      position: 2,
      name: 'Web Studio',
      item: canonical,
    });
  }

  const graph = [
    {
      '@type': 'WebSite',
      '@id': `${SITE_ORIGIN}/#website`,
      name: 'OwnDocs',
      alternateName: ['OwnDocs by Likhith', 'OwnDocs by Kami Likhith', 'OwnDocs by Likki'],
      url: `${SITE_ORIGIN}/`,
      inLanguage: ['en', 'te'],
      author: { '@id': `${SITE_ORIGIN}/#creator` },
    },
    {
      '@type': 'Person',
      '@id': `${SITE_ORIGIN}/#creator`,
      name: 'Kami Likhith',
      alternateName: ['Likhith', 'Likki', 'likhith3035'],
      url: 'https://devlikhith.vercel.app/',
    },
    appNode,
    {
      '@type': 'BreadcrumbList',
      itemListElement: breadcrumbs,
    },
    {
      '@type': 'FAQPage',
      mainEntity: route.faqs.map((f) => ({
        '@type': 'Question',
        name: f.q,
        acceptedAnswer: {
          '@type': 'Answer',
          text: f.a,
        },
      })),
    },
  ];

  // Reference check to avoid unused param lint warning
  void routeBySlug;

  return JSON.stringify({ '@context': 'https://schema.org', '@graph': graph }, null, 2);
}

/**
 * Rich, semantic, matte-dark HTML rendered inside #root so Googlebot / Bingbot / AI crawlers
 * read complete tool headings, feature descriptions, FAQs, and internal links immediately.
 * Replaced seamlessly when React mounts the interactive tool client-side.
 */
function buildStaticRootHtml(route, routeBySlug) {
  const relatedLinks = (route.related || [])
    .map((slug) => routeBySlug.get(slug))
    .filter(Boolean)
    .map(
      (r) =>
        `<a href="/${escHtml(r.slug)}" style="display:inline-block;padding:8px 14px;border:1px solid #27272a;border-radius:10px;color:#e4e4e7;text-decoration:none;font-size:13px;background:#111113;">${escHtml(r.h1)}</a>`,
    )
    .join('\n          ');

  const bulletItems = route.bullets
    .map((b) => `<li style="margin:8px 0;color:#d4d4d8;">${escHtml(b)}</li>`)
    .join('\n          ');

  const faqItems = route.faqs
    .map(
      (f) =>
        `<div style="padding:14px 0;border-top:1px solid #27272a;">
          <h3 style="margin:0 0 6px;font-size:15px;color:#fafafa;">${escHtml(f.q)}</h3>
          <p style="margin:0;font-size:14px;line-height:1.6;color:#a1a1aa;">${escHtml(f.a)}</p>
        </div>`,
    )
    .join('\n        ');

  return `<div style="min-height:100vh;background:#0a0a0c;color:#f4f4f5;font-family:Geist,system-ui,-apple-system,sans-serif;padding:32px 20px;">
      <header style="max-width:920px;margin:0 auto 28px;display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid #27272a;padding-bottom:16px;">
        <a href="/" style="color:#fafafa;text-decoration:none;font-weight:600;font-size:16px;">OwnDocs</a>
        <nav style="display:flex;gap:16px;font-size:13px;">
          <a href="/studio" style="color:#22c55e;text-decoration:none;">All 25 Tools</a>
          <a href="/#download" style="color:#a1a1aa;text-decoration:none;">Android APK</a>
        </nav>
      </header>
      <main style="max-width:920px;margin:0 auto;">
        <p style="font-family:'Geist Mono',ui-monospace,monospace;font-size:11px;letter-spacing:0.16em;text-transform:uppercase;color:#22c55e;margin:0 0 10px;">${escHtml(route.category)} · Zero Uploads</p>
        <h1 style="font-size:34px;line-height:1.15;letter-spacing:-0.02em;margin:0 0 14px;color:#fafafa;">${escHtml(route.h1)}</h1>
        <p style="font-size:16px;line-height:1.65;color:#a1a1aa;max-width:68ch;margin:0 0 24px;">${escHtml(route.intro)}</p>
        <section style="background:#111113;border:1px solid #27272a;border-radius:16px;padding:20px 24px;margin-bottom:24px;">
          <h2 style="font-size:14px;letter-spacing:0.1em;text-transform:uppercase;color:#71717a;margin:0 0 10px;">Key Features</h2>
          <ul style="margin:0;padding-left:20px;font-size:14px;line-height:1.6;">
          ${bulletItems}
          </ul>
        </section>
        <section style="margin-bottom:28px;">
          <h2 style="font-size:18px;margin:0 0 10px;color:#fafafa;">Frequently Asked Questions</h2>
          ${faqItems}
        </section>
        <section style="margin-bottom:32px;">
          <h2 style="font-size:14px;letter-spacing:0.1em;text-transform:uppercase;color:#71717a;margin:0 0 12px;">Related Tools</h2>
          <div style="display:flex;flex-wrap:wrap;gap:8px;">
          ${relatedLinks}
          </div>
        </section>
        <footer style="border-top:1px solid #27272a;padding-top:16px;font-size:12px;color:#71717a;">
          OwnDocs by Kami Likhith (Likki) · Free, open-source GPL-3.0 · Runs locally in your browser with zero uploads.
        </footer>
      </main>
    </div>`;
}

function buildSitemapXml(routes) {
  const urls = [
    { loc: `${SITE_ORIGIN}/`, priority: '1.0', changefreq: 'weekly' },
    ...routes.map((r) => ({
      loc: `${SITE_ORIGIN}/${r.slug}`,
      priority: r.priority || '0.80',
      changefreq: r.slug === 'studio' ? 'weekly' : 'monthly',
    })),
  ];

  const entries = urls
    .map(
      (u) => `  <url>
    <loc>${u.loc}</loc>
    <lastmod>${TODAY}</lastmod>
    <changefreq>${u.changefreq}</changefreq>
    <priority>${u.priority}</priority>
  </url>`,
    )
    .join('\n');

  return `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
${entries}
</urlset>
`;
}

function main() {
  const baseHtmlPath = path.join(distDir, 'index.html');
  if (!fs.existsSync(baseHtmlPath)) {
    throw new Error(`dist/index.html not found at ${baseHtmlPath}. Run vite build first.`);
  }

  const baseHtml = fs.readFileSync(baseHtmlPath, 'utf8');
  const routes = JSON.parse(fs.readFileSync(routesPath, 'utf8'));
  const routeBySlug = new Map(routes.map((r) => [r.slug, r]));

  for (const route of routes) {
    const canonical = `${SITE_ORIGIN}/${route.slug}`;
    let html = baseHtml;

    html = replaceMeta(html, /<title>[\s\S]*?<\/title>/, `<title>${escHtml(route.title)}</title>`);
    html = replaceMeta(
      html,
      /<meta name="title" content="[^"]*" \/>/,
      `<meta name="title" content="${escHtml(route.title)}" />`,
    );
    html = replaceMeta(
      html,
      /<meta\s+name="description"\s+content="[^"]*"\s*\/>/,
      `<meta name="description" content="${escHtml(route.description)}" />`,
    );
    html = replaceMeta(
      html,
      /<meta\s+name="keywords"\s+content="[^"]*"\s*\/>/,
      `<meta name="keywords" content="${escHtml(route.keywords)}" />`,
    );
    html = replaceMeta(
      html,
      /<link rel="canonical" href="[^"]*" \/>/,
      `<link rel="canonical" href="${canonical}" />`,
    );
    html = replaceMeta(
      html,
      /<meta property="og:url" content="[^"]*" \/>/,
      `<meta property="og:url" content="${canonical}" />`,
    );
    html = replaceMeta(
      html,
      /<meta property="og:title" content="[^"]*" \/>/,
      `<meta property="og:title" content="${escHtml(route.title)}" />`,
    );
    html = replaceMeta(
      html,
      /<meta\s+property="og:description"\s+content="[^"]*"\s*\/>/,
      `<meta property="og:description" content="${escHtml(route.description)}" />`,
    );
    html = replaceMeta(
      html,
      /<meta name="twitter:url" content="[^"]*" \/>/,
      `<meta name="twitter:url" content="${canonical}" />`,
    );
    html = replaceMeta(
      html,
      /<meta name="twitter:title" content="[^"]*" \/>/,
      `<meta name="twitter:title" content="${escHtml(route.title)}" />`,
    );
    html = replaceMeta(
      html,
      /<meta\s+name="twitter:description"\s+content="[^"]*"\s*\/>/,
      `<meta name="twitter:description" content="${escHtml(route.description)}" />`,
    );

    const jsonLd = buildJsonLd(route, routeBySlug);
    html = replaceMeta(
      html,
      /<script type="application\/ld\+json">[\s\S]*?<\/script>/,
      `<script type="application/ld+json">\n${jsonLd}\n    </script>`,
    );

    const staticRoot = buildStaticRootHtml(route, routeBySlug);
    html = html.replace('<div id="root"></div>', `<div id="root">${staticRoot}</div>`);

    const outDir = path.join(distDir, route.slug);
    fs.mkdirSync(outDir, { recursive: true });
    fs.writeFileSync(path.join(outDir, 'index.html'), html, 'utf8');
  }

  // Generate clean canonical sitemap.xml (zero ?tool= query params!)
  const sitemapXml = buildSitemapXml(routes);
  fs.writeFileSync(path.join(publicDir, 'sitemap.xml'), sitemapXml, 'utf8');
  fs.writeFileSync(path.join(distDir, 'sitemap.xml'), sitemapXml, 'utf8');

  console.log(`Prerendered ${routes.length} static SEO tool pages + updated sitemap.xml (${routes.length + 1} clean URLs).`);
}

main();
