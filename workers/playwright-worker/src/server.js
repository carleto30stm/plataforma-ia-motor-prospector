import express from 'express';
import { chromium } from 'playwright';

// playwright-worker — implements the Core's SearchProvider contract over REST.
//
// Contract (see docs/contracts.md → SearchProvider):
//   POST /search  { kind, terms, location, limit }  ->  [{ title, url, snippet }]
//   GET  /health  -> { status: "ok" }
//
// The Core's RemoteSearchProvider maps this response to domain SearchResult objects.
// The Core never knows this is Node/Playwright — it only sees the SearchProvider interface.

const PORT = process.env.PORT || 8090;
const NAV_TIMEOUT_MS = Number(process.env.NAV_TIMEOUT_MS || 30000);

const app = express();
app.use(express.json());

let browserPromise;
async function getBrowser() {
  if (!browserPromise) {
    browserPromise = chromium.launch({ headless: true });
  }
  return browserPromise;
}

// Scrapes DuckDuckGo's HTML endpoint (bot-friendlier than the JS UI) and normalizes
// the redirect links it returns into real target URLs.
async function searchWeb(terms, limit) {
  const browser = await getBrowser();
  const page = await browser.newPage();
  try {
    await page.goto(`https://duckduckgo.com/html/?q=${encodeURIComponent(terms)}`, {
      waitUntil: 'domcontentloaded',
      timeout: NAV_TIMEOUT_MS,
    });
    const results = await page.$$eval('.result', (nodes) =>
      nodes.map((node) => {
        const link = node.querySelector('.result__a');
        const snippet = node.querySelector('.result__snippet');
        let url = link ? link.getAttribute('href') || '' : '';
        try {
          const parsed = new URL(url, 'https://duckduckgo.com');
          const target = parsed.searchParams.get('uddg');
          if (target) url = target; // unwrap DuckDuckGo's redirect
        } catch {
          /* keep url as-is */
        }
        return {
          title: link ? link.textContent.trim() : '',
          url,
          snippet: snippet ? snippet.textContent.trim() : '',
        };
      }),
    );
    return results.filter((r) => r.url && r.title).slice(0, limit);
  } finally {
    await page.close();
  }
}

app.post('/search', async (req, res) => {
  const { terms = '', limit = 20 } = req.body || {};
  if (!String(terms).trim()) {
    return res.json([]);
  }
  try {
    // MAPS and other kinds fall back to web search until dedicated scrapers exist.
    const results = await searchWeb(String(terms), Number(limit) || 20);
    res.json(results);
  } catch (error) {
    res.status(502).json({ error: 'search_failed', message: String(error) });
  }
});

app.get('/health', (_req, res) => res.json({ status: 'ok' }));

app.listen(PORT, () => console.log(`playwright-worker listening on :${PORT}`));
