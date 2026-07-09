# playwright-worker

Node worker that implements the Core's `SearchProvider` contract (WEB/MAPS) by scraping the
web with Playwright. The Core talks to it over REST; the Core never knows it is Node —
it only sees the `SearchProvider` interface (`docs/contracts.md`).

> Transport is **REST (synchronous)** for now — a transitional step. The target is an async
> queue (ADR 0001). See `docs/decisions/0002-playwright-worker-rest-first.md`.

## Contract

```
POST /search   { "kind": "WEB", "terms": "...", "location": null, "limit": 20 }
             -> [ { "title": "...", "url": "https://...", "snippet": "..." }, ... ]
GET  /health -> { "status": "ok" }
```

## Run

```bash
cd workers/playwright-worker
npm install          # also installs the chromium browser (postinstall)
npm start            # listens on :8090 (override with PORT)
```

## Point the Core at it

Set the worker URL so the Core wires `RemoteSearchProvider` instead of the placeholder stub:

```bash
# backend
export ANTHROPIC_API_KEY=sk-ant-...
export PROSPECTOR_SEARCH_WORKER_URL=http://localhost:8090
mvn spring-boot:run
```

`prospector.search.worker.url` (env `PROSPECTOR_SEARCH_WORKER_URL`) is read by
`SearchConfiguration`. Without it, Discovery/Research use the stub (return nothing).

## Notes / limitations

- Scrapes DuckDuckGo's HTML endpoint and unwraps its redirect links. Selectors (`.result`,
  `.result__a`, `.result__snippet`) may need tuning if the page changes.
- Single shared browser instance; requests open a fresh page each. No queue, retries, or
  rate limiting yet — see `PENDING.md`.
- Not yet run in CI. Requires network access and a chromium install.
