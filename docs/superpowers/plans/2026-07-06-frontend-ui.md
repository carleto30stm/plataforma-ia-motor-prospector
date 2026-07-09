# Frontend UI v1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the React UI in `frontend/` covering the full backend-supported journey: workspaces → knowledge → understanding (ICP) → prospecting runs → explainable results at scale.

**Architecture:** Vite SPA (React 18 + TypeScript + Tailwind v4 + React Router). A thin typed `fetch` client mirrors the backend JSON contracts; journey progress (docs, cached ICP, confirmation) lives in `localStorage` per workspace. One tiny backend addition: `GET /api/workspaces`.

**Tech Stack:** Vite 6, React 18, TypeScript 5, Tailwind CSS v4 (`@tailwindcss/vite`), react-router-dom 7, Vitest + Testing Library, @fontsource (Archivo Black, IBM Plex Sans, IBM Plex Mono). Backend: Spring Boot (existing).

## Global Constraints

- Spec: `docs/superpowers/specs/2026-07-06-frontend-ui-design.md`. It wins over this plan on conflict.
- Design tokens verbatim: `paper #F2F4F5`, `ink #212629`, `steel #0E5460`, `amber #DB8B2D`, `mist #C8D0D3`.
- Type roles: Archivo Black = titles + affinity number; IBM Plex Sans = body; IBM Plex Mono = EVERY evidence quote.
- Never render a bare score: affinity always appears with its contributions (or a link to them in dense tables plus Prioridad/Confianza columns).
- Confidence/priority always show a text label, never color alone. Spanish labels: HIGH→ALTA/Alta, MEDIUM→MEDIA/Media, LOW→BAJA/Baja.
- All UI copy in Spanish (rioplatense, direct). Glossary terms: Conocimiento, Evidencia, Hipótesis, Afinidad, Prospecto.
- No business logic client-side: never recompute scores/confidence; present API data as-is.
- All `fetch` calls go to `/api/...` relative paths (Vite dev proxy → `http://localhost:8080`).
- Frontend commands run from `frontend/`; backend commands from `backend/`.
- Quality floor: keyboard focus visible, responsive to ~375px, `prefers-reduced-motion` respected (no animations beyond default transitions anyway).

---

### Task 1: Backend — `GET /api/workspaces`

**Files:**
- Modify: `backend/src/main/java/group/ayi/prospector/domain/workspace/WorkspaceRepository.java`
- Modify: `backend/src/main/java/group/ayi/prospector/infrastructure/persistence/JdbcWorkspaceRepository.java`
- Modify: `backend/src/main/java/group/ayi/prospector/api/WorkspaceController.java`
- Test: `backend/src/test/java/group/ayi/prospector/infrastructure/persistence/JdbcPersistenceTest.java`

**Interfaces:**
- Produces: `GET /api/workspaces` → `200 [{"id":"...","owner":"...","name":"..."}]` ordered by name. Frontend Task 3 consumes it as `Workspace[]`.

- [x] **Step 1: Write the failing test** — add to `JdbcPersistenceTest`:

```java
@Test
void findAllListsWorkspacesOrderedByName() {
    JdbcWorkspaceRepository workspaces = new JdbcWorkspaceRepository(jdbc);
    workspaces.save(new Workspace("ws-b", "carlos@ayi.group", "Beta"));
    workspaces.save(new Workspace("ws-a", "carlos@ayi.group", "Alfa"));

    List<Workspace> all = workspaces.findAll();

    int alfa = all.indexOf(workspaces.findById("ws-a").orElseThrow());
    int beta = all.indexOf(workspaces.findById("ws-b").orElseThrow());
    assertTrue(alfa >= 0 && beta >= 0 && alfa < beta);
}
```

- [x] **Step 2: Run to verify it fails**

Run: `cd backend && mvn test -Dtest=JdbcPersistenceTest`
Expected: COMPILATION ERROR — `findAll()` undefined.

- [x] **Step 3: Implement** — in `WorkspaceRepository` add:

```java
import java.util.List;
// ...
    /** All workspaces, ordered by name. */
    List<Workspace> findAll();
```

In `JdbcWorkspaceRepository` add:

```java
import java.util.List;
// ...
    @Override
    public List<Workspace> findAll() {
        return jdbc.query("SELECT id, owner, name FROM workspace ORDER BY name",
                (rs, i) -> new Workspace(rs.getString("id"), rs.getString("owner"), rs.getString("name")));
    }
```

In `WorkspaceController` add:

```java
import java.util.List;
// ...
    @GetMapping
    public List<Workspace> list() {
        return workspaces.findAll();
    }
```

- [x] **Step 4: Run full backend suite**

Run: `cd backend && mvn test`
Expected: BUILD SUCCESS, all tests pass.

- [x] **Step 5: Commit**

```bash
git add backend/src
git commit -m "feat(api): list workspaces endpoint for the frontend"
```

---

### Task 2: Frontend scaffold (Vite + TS + Tailwind v4 + Vitest)

**Files:**
- Create: `frontend/package.json`, `frontend/vite.config.ts`, `frontend/tsconfig.json`, `frontend/index.html`, `frontend/.gitignore`, `frontend/src/main.tsx`, `frontend/src/index.css`, `frontend/src/App.tsx`, `frontend/src/setupTests.ts`, `frontend/src/App.test.tsx`

**Interfaces:**
- Produces: Tailwind utility classes `bg-paper text-ink bg-steel text-amber border-mist`, `font-display`, `font-mono`; dev proxy `/api → localhost:8080`; `npm test` (vitest) and `npm run dev` working. All later tasks build on this.

- [x] **Step 1: Write config files**

`frontend/package.json`:

```json
{
  "name": "prospector-frontend",
  "private": true,
  "version": "0.1.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "tsc -b && vite build",
    "preview": "vite preview",
    "test": "vitest run",
    "test:watch": "vitest"
  },
  "dependencies": {
    "@fontsource/archivo-black": "^5.1.0",
    "@fontsource/ibm-plex-mono": "^5.1.0",
    "@fontsource/ibm-plex-sans": "^5.1.0",
    "react": "^18.3.1",
    "react-dom": "^18.3.1",
    "react-router-dom": "^7.1.0"
  },
  "devDependencies": {
    "@tailwindcss/vite": "^4.0.0",
    "@testing-library/jest-dom": "^6.6.0",
    "@testing-library/react": "^16.1.0",
    "@testing-library/user-event": "^14.5.0",
    "@types/react": "^18.3.0",
    "@types/react-dom": "^18.3.0",
    "@vitejs/plugin-react": "^4.3.0",
    "jsdom": "^25.0.0",
    "tailwindcss": "^4.0.0",
    "typescript": "~5.6.0",
    "vite": "^6.0.0",
    "vitest": "^2.1.0"
  }
}
```

`frontend/vite.config.ts`:

```ts
/// <reference types="vitest/config" />
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    proxy: { "/api": "http://localhost:8080" },
  },
  test: {
    environment: "jsdom",
    setupFiles: "./src/setupTests.ts",
    globals: true,
  },
});
```

`frontend/tsconfig.json`:

```json
{
  "compilerOptions": {
    "target": "ES2022",
    "lib": ["ES2022", "DOM", "DOM.Iterable"],
    "module": "ESNext",
    "moduleResolution": "bundler",
    "jsx": "react-jsx",
    "strict": true,
    "noEmit": true,
    "skipLibCheck": true,
    "isolatedModules": true,
    "types": ["vitest/globals", "@testing-library/jest-dom"]
  },
  "include": ["src", "vite.config.ts"]
}
```

`frontend/index.html`:

```html
<!doctype html>
<html lang="es">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>Prospector</title>
  </head>
  <body>
    <div id="root"></div>
    <script type="module" src="/src/main.tsx"></script>
  </body>
</html>
```

`frontend/.gitignore`:

```
node_modules/
dist/
```

`frontend/src/index.css`:

```css
@import "tailwindcss";

@theme {
  --color-paper: #f2f4f5;
  --color-ink: #212629;
  --color-steel: #0e5460;
  --color-amber: #db8b2d;
  --color-mist: #c8d0d3;
  --font-display: "Archivo Black", sans-serif;
  --font-sans: "IBM Plex Sans", sans-serif;
  --font-mono: "IBM Plex Mono", monospace;
}

body {
  @apply bg-paper text-ink font-sans;
}

@media (prefers-reduced-motion: reduce) {
  * {
    transition: none !important;
    animation: none !important;
  }
}
```

`frontend/src/main.tsx`:

```tsx
import "@fontsource/archivo-black";
import "@fontsource/ibm-plex-sans/400.css";
import "@fontsource/ibm-plex-sans/600.css";
import "@fontsource/ibm-plex-mono/400.css";
import "./index.css";
import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import App from "./App";

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </StrictMode>,
);
```

`frontend/src/App.tsx` (placeholder, replaced in Task 4):

```tsx
export default function App() {
  return <h1 className="font-display p-8 text-2xl">Prospector</h1>;
}
```

`frontend/src/setupTests.ts`:

```ts
import "@testing-library/jest-dom/vitest";
```

- [x] **Step 2: Write the smoke test** — `frontend/src/App.test.tsx`:

```tsx
import { render, screen } from "@testing-library/react";
import App from "./App";

test("renders the app title", () => {
  render(<App />);
  expect(screen.getByText("Prospector")).toBeInTheDocument();
});
```

- [x] **Step 3: Install and run**

Run: `cd frontend && npm install && npm test`
Expected: 1 test PASS. (If a dependency version 404s, drop to its latest published major.)

- [x] **Step 4: Verify dev server**

Run: `cd frontend && npm run dev` — open http://localhost:5173, see "Prospector" on paper background. Stop the server.

- [ ] **Step 5: Commit**

```bash
git add frontend
git commit -m "feat(frontend): Vite + React + TS + Tailwind v4 scaffold with vitest"
```

---

### Task 3: Types, API client and journey storage

**Files:**
- Create: `frontend/src/lib/types.ts`, `frontend/src/lib/api.ts`, `frontend/src/lib/journey.ts`
- Test: `frontend/src/lib/api.test.ts`, `frontend/src/lib/journey.test.ts`

**Interfaces:**
- Produces (consumed by every page):
  - Types: `Workspace, DocumentInput, IdealCustomerProfile, ProspectingRun, ProspectingResult, ProspectAssessment, Affinity, ScoreContribution, ReasoningSession, Hypothesis, Evidence, CompanyProfile, CompanyAttribute, Company, RunSummary, Confidence, Priority`
  - API: `api.listWorkspaces(): Promise<Workspace[]>`, `api.createWorkspace(owner, name)`, `api.understand(wsId, docs)`, `api.listRuns(wsId): Promise<RunSummary[]>`, `api.getRun(wsId, runId): Promise<ProspectingRun>`, `api.runProspecting(wsId, docs): Promise<ProspectingRun>` (10-min timeout), `ApiError` with `message`.
  - Journey: `loadDocs(wsId): StoredDoc[]`, `saveDocs(wsId, docs)`, `loadIcp(wsId): IdealCustomerProfile | null`, `saveIcp(wsId, icp)`, `isConfirmed(wsId): boolean`, `setConfirmed(wsId)`. `StoredDoc = { name: string; content: string }`.

- [x] **Step 1: Write `types.ts`**

```ts
export type Confidence = "LOW" | "MEDIUM" | "HIGH";
export type Priority = "LOW" | "MEDIUM" | "HIGH";

export interface Workspace { id: string; owner: string; name: string; }
export interface DocumentInput { type: "MARKDOWN"; name: string; content: string; }

export interface Industry { name: string; }
export interface BuyerPersona { role: string; description: string; }
export interface Pain { description: string; }
export interface CompanySizeRange { minEmployees: number; maxEmployees: number; }
export interface IdealCustomerProfile {
  targetIndustries: Industry[];
  buyerPersonas: BuyerPersona[];
  painsAddressed: Pain[];
  affinitySignals: string[];
  targetLocations: string[];
  companySize: CompanySizeRange | null;
}

export interface SourceRef { kind: string; ref: string; date: string; }
export interface Evidence { content: string; source: SourceRef; }
export interface Company { name: string; website: string; location: string; }
export interface CompanyAttribute { name: string; value: string; evidence: Evidence[]; }
export interface CompanyProfile { companyName: string; attributes: CompanyAttribute[]; }
export interface Hypothesis { statement: string; confidence: Confidence; evidence: Evidence[]; }
export interface ReasoningSession {
  idealCustomerProfile: IdealCustomerProfile;
  companyProfile: CompanyProfile;
  hypotheses: Hypothesis[];
  explanation: string;
}
export interface ScoreContribution {
  hypothesis: string; confidence: Confidence; points: number; evidenceCount: number;
}
export interface Affinity {
  score: number; priority: Priority; confidence: Confidence; contributions: ScoreContribution[];
}
export interface ProspectAssessment {
  company: Company; companyProfile: CompanyProfile; reasoning: ReasoningSession; affinity: Affinity;
}
export interface ProspectingResult {
  idealCustomerProfile: IdealCustomerProfile; assessments: ProspectAssessment[];
}
export interface ProspectingRun {
  id: string; workspaceId: string; createdAt: string; result: ProspectingResult;
}
export interface RunSummary { id: string; createdAt: string; assessments: number; }
```

- [x] **Step 2: Write the failing API test** — `api.test.ts`:

```ts
import { api, ApiError } from "./api";

afterEach(() => vi.unstubAllGlobals());

function okJson(body: unknown) {
  return vi.fn().mockResolvedValue(
    new Response(JSON.stringify(body), { status: 200, headers: { "Content-Type": "application/json" } }),
  );
}

test("listWorkspaces GETs /api/workspaces", async () => {
  const fetchMock = okJson([{ id: "w1", owner: "o", name: "n" }]);
  vi.stubGlobal("fetch", fetchMock);

  const result = await api.listWorkspaces();

  expect(fetchMock).toHaveBeenCalledWith("/api/workspaces", expect.objectContaining({ method: "GET" }));
  expect(result[0].id).toBe("w1");
});

test("runProspecting POSTs documents and returns the run", async () => {
  const run = { id: "r1", workspaceId: "w1", createdAt: "2026-07-06T00:00:00Z", result: { idealCustomerProfile: {}, assessments: [] } };
  const fetchMock = okJson(run);
  vi.stubGlobal("fetch", fetchMock);

  const result = await api.runProspecting("w1", [{ type: "MARKDOWN", name: "a.md", content: "hola" }]);

  const [url, init] = fetchMock.mock.calls[0];
  expect(url).toBe("/api/workspaces/w1/prospects");
  expect(init.method).toBe("POST");
  expect(JSON.parse(init.body).documents[0].name).toBe("a.md");
  expect(result.id).toBe("r1");
});

test("non-2xx becomes ApiError with status message", async () => {
  vi.stubGlobal("fetch", vi.fn().mockResolvedValue(new Response("boom", { status: 500 })));

  await expect(api.listWorkspaces()).rejects.toBeInstanceOf(ApiError);
});
```

- [x] **Step 3: Run to verify it fails**

Run: `cd frontend && npx vitest run src/lib/api.test.ts`
Expected: FAIL — cannot resolve `./api`.

- [x] **Step 4: Implement `api.ts`**

```ts
import type { DocumentInput, IdealCustomerProfile, ProspectingRun, RunSummary, Workspace } from "./types";

export class ApiError extends Error {
  constructor(message: string, readonly status?: number) {
    super(message);
  }
}

const RUN_TIMEOUT_MS = 600_000; // la corrida usa LLM + búsqueda: minutos

async function request<T>(method: "GET" | "POST", url: string, body?: unknown, timeoutMs?: number): Promise<T> {
  let response: Response;
  try {
    response = await fetch(url, {
      method,
      headers: body === undefined ? undefined : { "Content-Type": "application/json" },
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: timeoutMs === undefined ? undefined : AbortSignal.timeout(timeoutMs),
    });
  } catch (e) {
    throw new ApiError("No se pudo conectar con el servidor. ¿Está corriendo el backend?");
  }
  if (!response.ok) {
    throw new ApiError(`El servidor respondió ${response.status}. Probá de nuevo.`, response.status);
  }
  return (await response.json()) as T;
}

export const api = {
  listWorkspaces: () => request<Workspace[]>("GET", "/api/workspaces"),
  createWorkspace: (owner: string, name: string) =>
    request<Workspace>("POST", "/api/workspaces", { owner, name }),
  understand: (wsId: string, documents: DocumentInput[]) =>
    request<IdealCustomerProfile>("POST", `/api/workspaces/${wsId}/understand`, { documents }, RUN_TIMEOUT_MS),
  listRuns: (wsId: string) => request<RunSummary[]>("GET", `/api/workspaces/${wsId}/prospects`),
  getRun: (wsId: string, runId: string) =>
    request<ProspectingRun>("GET", `/api/workspaces/${wsId}/prospects/${runId}`),
  runProspecting: (wsId: string, documents: DocumentInput[]) =>
    request<ProspectingRun>("POST", `/api/workspaces/${wsId}/prospects`, { documents }, RUN_TIMEOUT_MS),
};
```

- [x] **Step 5: Run API tests**

Run: `cd frontend && npx vitest run src/lib/api.test.ts`
Expected: 3 PASS.

- [x] **Step 6: Write the failing journey test** — `journey.test.ts`:

```ts
import { isConfirmed, loadDocs, loadIcp, saveDocs, saveIcp, setConfirmed } from "./journey";

beforeEach(() => localStorage.clear());

test("docs round-trip per workspace", () => {
  saveDocs("w1", [{ name: "a.md", content: "hola" }]);
  expect(loadDocs("w1")).toEqual([{ name: "a.md", content: "hola" }]);
  expect(loadDocs("w2")).toEqual([]);
});

test("icp round-trip and confirmation flag", () => {
  expect(loadIcp("w1")).toBeNull();
  const icp = { targetIndustries: [], buyerPersonas: [], painsAddressed: [], affinitySignals: [], targetLocations: [], companySize: null };
  saveIcp("w1", icp);
  expect(loadIcp("w1")).toEqual(icp);
  expect(isConfirmed("w1")).toBe(false);
  setConfirmed("w1");
  expect(isConfirmed("w1")).toBe(true);
});
```

- [x] **Step 7: Run to verify it fails, then implement `journey.ts`**

```ts
import type { IdealCustomerProfile } from "./types";

export interface StoredDoc { name: string; content: string; }

const key = (wsId: string, suffix: string) => `prospector.${wsId}.${suffix}`;

export function loadDocs(wsId: string): StoredDoc[] {
  const raw = localStorage.getItem(key(wsId, "docs"));
  return raw ? (JSON.parse(raw) as StoredDoc[]) : [];
}
export function saveDocs(wsId: string, docs: StoredDoc[]): void {
  localStorage.setItem(key(wsId, "docs"), JSON.stringify(docs));
}
export function loadIcp(wsId: string): IdealCustomerProfile | null {
  const raw = localStorage.getItem(key(wsId, "icp"));
  return raw ? (JSON.parse(raw) as IdealCustomerProfile) : null;
}
export function saveIcp(wsId: string, icp: IdealCustomerProfile): void {
  localStorage.setItem(key(wsId, "icp"), JSON.stringify(icp));
}
export function isConfirmed(wsId: string): boolean {
  return localStorage.getItem(key(wsId, "confirmed")) === "true";
}
export function setConfirmed(wsId: string): void {
  localStorage.setItem(key(wsId, "confirmed"), "true");
}
```

- [x] **Step 8: Run all frontend tests**

Run: `cd frontend && npm test`
Expected: all PASS.

- [ ] **Step 9: Commit**

```bash
git add frontend/src/lib
git commit -m "feat(frontend): typed API client and journey storage"
```

---

### Task 4: App shell — routes, sidebar with gating, shared badges

**Files:**
- Create: `frontend/src/ui/AppLayout.tsx`, `frontend/src/ui/Sidebar.tsx`, `frontend/src/ui/badges.tsx`, `frontend/src/pages/stubs.tsx` (temporary page stubs)
- Modify: `frontend/src/App.tsx`, `frontend/src/App.test.tsx`
- Test: `frontend/src/ui/Sidebar.test.tsx`

**Interfaces:**
- Consumes: `loadIcp`, `isConfirmed` from `lib/journey`.
- Produces:
  - Routes: `/`, `/w/:wsId/knowledge`, `/w/:wsId/understanding`, `/w/:wsId/runs`, `/w/:wsId/runs/:runId`, `/w/:wsId/runs/:runId/companies/:index`. Pages replace stubs in Tasks 5-10; each page is the default export of its file and receives no props (uses router params).
  - `<ConfidenceTag value={Confidence} />` renders `Alta|Media|Baja`; `<PriorityTag value={Priority} />` renders `ALTA|MEDIA|BAJA`; both with label text always visible.
  - `<ScoreNumber value={number} />` renders the affinity number in `font-display text-steel`.
  - `Sidebar` props: `{ wsId: string }` — reads journey state itself.

- [x] **Step 1: Write the failing sidebar gating test** — `Sidebar.test.tsx`:

```tsx
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { saveIcp, setConfirmed } from "../lib/journey";
import Sidebar from "./Sidebar";

beforeEach(() => localStorage.clear());

const icp = { targetIndustries: [], buyerPersonas: [], painsAddressed: [], affinitySignals: [], targetLocations: [], companySize: null };

function renderSidebar() {
  return render(
    <MemoryRouter>
      <Sidebar wsId="w1" />
    </MemoryRouter>,
  );
}

test("without ICP, Entendimiento and Prospección are disabled", () => {
  renderSidebar();
  expect(screen.getByRole("link", { name: /conocimiento/i })).toBeInTheDocument();
  expect(screen.queryByRole("link", { name: /entendimiento/i })).not.toBeInTheDocument();
  expect(screen.queryByRole("link", { name: /prospección/i })).not.toBeInTheDocument();
});

test("with ICP but unconfirmed, Prospección stays disabled", () => {
  saveIcp("w1", icp);
  renderSidebar();
  expect(screen.getByRole("link", { name: /entendimiento/i })).toBeInTheDocument();
  expect(screen.queryByRole("link", { name: /prospección/i })).not.toBeInTheDocument();
});

test("confirmed unlocks Prospección", () => {
  saveIcp("w1", icp);
  setConfirmed("w1");
  renderSidebar();
  expect(screen.getByRole("link", { name: /prospección/i })).toBeInTheDocument();
});
```

- [x] **Step 2: Run to verify it fails**

Run: `cd frontend && npx vitest run src/ui/Sidebar.test.tsx`
Expected: FAIL — cannot resolve `./Sidebar`.

- [x] **Step 3: Implement**

`frontend/src/ui/Sidebar.tsx`:

```tsx
import { NavLink } from "react-router-dom";
import { isConfirmed, loadIcp } from "../lib/journey";

interface Step { label: string; to: string; enabled: boolean; hint: string; }

export default function Sidebar({ wsId }: { wsId: string }) {
  const hasIcp = loadIcp(wsId) !== null;
  const confirmed = isConfirmed(wsId);
  const steps: Step[] = [
    { label: "① Conocimiento", to: `/w/${wsId}/knowledge`, enabled: true, hint: "" },
    { label: "② Entendimiento", to: `/w/${wsId}/understanding`, enabled: hasIcp, hint: "Analizá tu conocimiento primero" },
    { label: "③ Prospección", to: `/w/${wsId}/runs`, enabled: confirmed, hint: "Confirmá el entendimiento primero" },
  ];
  return (
    <nav aria-label="Etapas" className="flex w-56 shrink-0 flex-col gap-1 bg-steel p-4 text-paper max-md:w-full max-md:flex-row max-md:overflow-x-auto">
      <NavLink to="/" className="font-display mb-4 block text-lg text-paper max-md:mb-0 max-md:mr-4">
        Prospector
      </NavLink>
      {steps.map((step) =>
        step.enabled ? (
          <NavLink
            key={step.to}
            to={step.to}
            className={({ isActive }) =>
              `rounded px-3 py-2 focus-visible:outline focus-visible:outline-2 focus-visible:outline-amber ${isActive ? "bg-paper/15 font-semibold" : "hover:bg-paper/10"}`
            }
          >
            {step.label}
          </NavLink>
        ) : (
          <span key={step.to} title={step.hint} className="cursor-not-allowed rounded px-3 py-2 text-paper/45">
            {step.label} 🔒
          </span>
        ),
      )}
    </nav>
  );
}
```

`frontend/src/ui/AppLayout.tsx`:

```tsx
import { Outlet, useParams } from "react-router-dom";
import Sidebar from "./Sidebar";

export default function AppLayout() {
  const { wsId } = useParams<{ wsId: string }>();
  return (
    <div className="flex min-h-screen max-md:flex-col">
      <Sidebar wsId={wsId!} />
      <main className="min-w-0 flex-1 p-6">
        <Outlet />
      </main>
    </div>
  );
}
```

`frontend/src/ui/badges.tsx`:

```tsx
import type { Confidence, Priority } from "../lib/types";

const CONFIDENCE_LABEL: Record<Confidence, string> = { HIGH: "Alta", MEDIUM: "Media", LOW: "Baja" };
const CONFIDENCE_CLASS: Record<Confidence, string> = {
  HIGH: "bg-steel text-paper",
  MEDIUM: "bg-amber text-ink",
  LOW: "bg-mist text-ink",
};
const PRIORITY_LABEL: Record<Priority, string> = { HIGH: "ALTA", MEDIUM: "MEDIA", LOW: "BAJA" };

export function ConfidenceTag({ value }: { value: Confidence }) {
  return (
    <span className={`inline-block rounded px-2 py-0.5 text-xs font-semibold ${CONFIDENCE_CLASS[value]}`}>
      {CONFIDENCE_LABEL[value]}
    </span>
  );
}

export function PriorityTag({ value }: { value: Priority }) {
  return (
    <span className={`inline-block rounded px-2 py-0.5 text-xs font-semibold ${CONFIDENCE_CLASS[value]}`}>
      {PRIORITY_LABEL[value]}
    </span>
  );
}

export function ScoreNumber({ value, big = false }: { value: number; big?: boolean }) {
  return <span className={`font-display text-steel ${big ? "text-5xl" : "text-xl"}`}>{value}</span>;
}
```

`frontend/src/pages/stubs.tsx` (each stub gets replaced by its task):

```tsx
export function KnowledgePage() { return <h2 className="font-display text-xl">Conocimiento</h2>; }
export function UnderstandingPage() { return <h2 className="font-display text-xl">Entendimiento</h2>; }
export function RunsPage() { return <h2 className="font-display text-xl">Prospección</h2>; }
export function RunResultsPage() { return <h2 className="font-display text-xl">Resultados</h2>; }
export function CompanyDetailPage() { return <h2 className="font-display text-xl">Expediente</h2>; }
export function WorkspacesPage() { return <h2 className="font-display text-xl">Workspaces</h2>; }
```

`frontend/src/App.tsx`:

```tsx
import { Route, Routes } from "react-router-dom";
import AppLayout from "./ui/AppLayout";
import { CompanyDetailPage, KnowledgePage, RunResultsPage, RunsPage, UnderstandingPage, WorkspacesPage } from "./pages/stubs";

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<WorkspacesPage />} />
      <Route path="/w/:wsId" element={<AppLayout />}>
        <Route path="knowledge" element={<KnowledgePage />} />
        <Route path="understanding" element={<UnderstandingPage />} />
        <Route path="runs" element={<RunsPage />} />
        <Route path="runs/:runId" element={<RunResultsPage />} />
        <Route path="runs/:runId/companies/:index" element={<CompanyDetailPage />} />
      </Route>
    </Routes>
  );
}
```

Update `frontend/src/App.test.tsx` (App now needs a router):

```tsx
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import App from "./App";

test("renders the workspaces page at /", () => {
  render(
    <MemoryRouter initialEntries={["/"]}>
      <App />
    </MemoryRouter>,
  );
  expect(screen.getByText("Workspaces")).toBeInTheDocument();
});
```

- [x] **Step 4: Run all tests**

Run: `cd frontend && npm test`
Expected: all PASS (3 sidebar + 1 app + lib tests).

- [ ] **Step 5: Commit**

```bash
git add frontend/src
git commit -m "feat(frontend): app shell with journey-gated sidebar and shared badges"
```

---

### Task 5: Workspaces page (`/`)

**Files:**
- Create: `frontend/src/pages/WorkspacesPage.tsx`
- Modify: `frontend/src/App.tsx` (import from the new file), `frontend/src/pages/stubs.tsx` (remove WorkspacesPage), `frontend/src/App.test.tsx` (the stub text changes)
- Test: `frontend/src/pages/WorkspacesPage.test.tsx`

**Interfaces:**
- Consumes: `api.listWorkspaces`, `api.createWorkspace`; navigates to `/w/:id/knowledge`.

- [x] **Step 1: Write the failing test**

```tsx
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import WorkspacesPage from "./WorkspacesPage";
import { api } from "../lib/api";

vi.mock("../lib/api", () => ({
  api: { listWorkspaces: vi.fn(), createWorkspace: vi.fn() },
  ApiError: class extends Error {},
}));

test("lists existing workspaces", async () => {
  vi.mocked(api.listWorkspaces).mockResolvedValue([{ id: "w1", owner: "carlos", name: "MES Argentina" }]);
  render(<MemoryRouter><WorkspacesPage /></MemoryRouter>);
  expect(await screen.findByText("MES Argentina")).toBeInTheDocument();
});

test("creates a workspace and shows it", async () => {
  vi.mocked(api.listWorkspaces).mockResolvedValue([]);
  vi.mocked(api.createWorkspace).mockResolvedValue({ id: "w2", owner: "carlos", name: "Nuevo" });
  render(<MemoryRouter><WorkspacesPage /></MemoryRouter>);

  await userEvent.type(screen.getByLabelText(/dueño/i), "carlos");
  await userEvent.type(screen.getByLabelText(/nombre/i), "Nuevo");
  await userEvent.click(screen.getByRole("button", { name: /crear workspace/i }));

  await waitFor(() => expect(api.createWorkspace).toHaveBeenCalledWith("carlos", "Nuevo"));
});

test("shows empty state inviting to create", async () => {
  vi.mocked(api.listWorkspaces).mockResolvedValue([]);
  render(<MemoryRouter><WorkspacesPage /></MemoryRouter>);
  expect(await screen.findByText(/todavía no hay workspaces/i)).toBeInTheDocument();
});
```

- [x] **Step 2: Run to verify it fails**

Run: `cd frontend && npx vitest run src/pages/WorkspacesPage.test.tsx`
Expected: FAIL — module not found.

- [x] **Step 3: Implement `WorkspacesPage.tsx`**

```tsx
import { FormEvent, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import type { Workspace } from "../lib/types";

export default function WorkspacesPage() {
  const [workspaces, setWorkspaces] = useState<Workspace[] | null>(null);
  const [owner, setOwner] = useState("");
  const [name, setName] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);

  const refresh = () => {
    api.listWorkspaces().then(setWorkspaces).catch((e) => setError(e instanceof ApiError ? e.message : String(e)));
  };
  useEffect(refresh, []);

  async function create(event: FormEvent) {
    event.preventDefault();
    setCreating(true);
    setError(null);
    try {
      await api.createWorkspace(owner.trim(), name.trim());
      setOwner("");
      setName("");
      refresh();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : String(e));
    } finally {
      setCreating(false);
    }
  }

  return (
    <main className="mx-auto max-w-2xl p-6">
      <h1 className="font-display text-3xl">Prospector</h1>
      <p className="mt-1 text-ink/70">Cada workspace aísla el conocimiento y los resultados de un análisis.</p>

      <form onSubmit={create} className="mt-6 flex flex-wrap items-end gap-3 rounded border border-mist bg-white p-4">
        <label className="flex flex-col text-sm">
          Dueño
          <input value={owner} onChange={(e) => setOwner(e.target.value)} required className="mt-1 rounded border border-mist px-2 py-1" />
        </label>
        <label className="flex flex-col text-sm">
          Nombre
          <input value={name} onChange={(e) => setName(e.target.value)} required className="mt-1 rounded border border-mist px-2 py-1" />
        </label>
        <button disabled={creating} className="rounded bg-steel px-4 py-2 text-paper focus-visible:outline focus-visible:outline-2 focus-visible:outline-amber disabled:opacity-50">
          {creating ? "Creando…" : "Crear workspace"}
        </button>
      </form>

      {error && <p role="alert" className="mt-4 rounded border border-amber bg-amber/10 p-3 text-sm">{error}</p>}

      <ul className="mt-6 divide-y divide-mist rounded border border-mist bg-white">
        {workspaces?.length === 0 && (
          <li className="p-4 text-ink/60">Todavía no hay workspaces. Creá el primero para empezar a cargar tu conocimiento.</li>
        )}
        {workspaces?.map((ws) => (
          <li key={ws.id}>
            <Link to={`/w/${ws.id}/knowledge`} className="block p-4 hover:bg-paper focus-visible:outline focus-visible:outline-2 focus-visible:outline-amber">
              <span className="font-semibold">{ws.name}</span>
              <span className="ml-2 text-sm text-ink/60">{ws.owner}</span>
            </Link>
          </li>
        ))}
      </ul>
    </main>
  );
}
```

Update `App.tsx`: replace `WorkspacesPage` import with `import WorkspacesPage from "./pages/WorkspacesPage";` and remove it from the stubs import and from `stubs.tsx`.

Replace `frontend/src/App.test.tsx` (the stub it asserted on is gone; the real page fetches):

```tsx
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import App from "./App";

test("renders the workspaces page at /", async () => {
  vi.stubGlobal("fetch", vi.fn().mockResolvedValue(
    new Response("[]", { status: 200, headers: { "Content-Type": "application/json" } }),
  ));
  render(
    <MemoryRouter initialEntries={["/"]}>
      <App />
    </MemoryRouter>,
  );
  expect(await screen.findByRole("heading", { name: "Prospector" })).toBeInTheDocument();
  vi.unstubAllGlobals();
});
```

- [x] **Step 4: Run all tests**

Run: `cd frontend && npm test`
Expected: all PASS.

- [ ] **Step 5: Commit**

```bash
git add frontend/src
git commit -m "feat(frontend): workspaces page with create and list"
```

---

### Task 6: Knowledge page (`/w/:wsId/knowledge`)

**Files:**
- Create: `frontend/src/pages/KnowledgePage.tsx`
- Modify: `frontend/src/App.tsx`, `frontend/src/pages/stubs.tsx`
- Test: `frontend/src/pages/KnowledgePage.test.tsx`

**Interfaces:**
- Consumes: `loadDocs/saveDocs/saveIcp` from journey; `api.understand`; navigates to `/w/:wsId/understanding` on success.

- [x] **Step 1: Write the failing test**

```tsx
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import KnowledgePage from "./KnowledgePage";
import { api } from "../lib/api";
import { loadDocs, saveDocs } from "../lib/journey";

vi.mock("../lib/api", () => ({ api: { understand: vi.fn() }, ApiError: class extends Error {} }));
beforeEach(() => localStorage.clear());

const icp = { targetIndustries: [], buyerPersonas: [], painsAddressed: [], affinitySignals: [], targetLocations: [], companySize: null };

function renderPage() {
  return render(
    <MemoryRouter initialEntries={["/w/w1/knowledge"]}>
      <Routes>
        <Route path="/w/:wsId/knowledge" element={<KnowledgePage />} />
        <Route path="/w/:wsId/understanding" element={<p>pantalla entendimiento</p>} />
      </Routes>
    </MemoryRouter>,
  );
}

test("adds a document and persists it", async () => {
  renderPage();
  await userEvent.click(screen.getByRole("button", { name: /agregar documento/i }));
  await userEvent.type(screen.getByLabelText(/nombre del documento/i), "pains.md");
  await userEvent.type(screen.getByLabelText(/contenido/i), "les cuesta trazar lotes");
  await waitFor(() => expect(loadDocs("w1")).toEqual([{ name: "pains.md", content: "les cuesta trazar lotes" }]));
});

test("analyze sends docs, caches ICP and navigates", async () => {
  saveDocs("w1", [{ name: "a.md", content: "vendo un MES" }]);
  vi.mocked(api.understand).mockResolvedValue(icp);
  renderPage();

  await userEvent.click(screen.getByRole("button", { name: /analizar conocimiento/i }));

  await screen.findByText("pantalla entendimiento");
  expect(api.understand).toHaveBeenCalledWith("w1", [{ type: "MARKDOWN", name: "a.md", content: "vendo un MES" }]);
});

test("without documents, analyze is disabled and empty state directs", () => {
  renderPage();
  expect(screen.getByText(/subí o pegá los documentos/i)).toBeInTheDocument();
  expect(screen.getByRole("button", { name: /analizar conocimiento/i })).toBeDisabled();
});
```

- [x] **Step 2: Run to verify it fails**

Run: `cd frontend && npx vitest run src/pages/KnowledgePage.test.tsx`
Expected: FAIL — module not found.

- [x] **Step 3: Implement `KnowledgePage.tsx`**

```tsx
import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import { loadDocs, saveDocs, saveIcp, StoredDoc } from "../lib/journey";

export default function KnowledgePage() {
  const { wsId } = useParams<{ wsId: string }>();
  const navigate = useNavigate();
  const [docs, setDocs] = useState<StoredDoc[]>(() => loadDocs(wsId!));
  const [analyzing, setAnalyzing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  function update(next: StoredDoc[]) {
    setDocs(next);
    saveDocs(wsId!, next);
  }

  function updateDoc(index: number, patch: Partial<StoredDoc>) {
    update(docs.map((d, i) => (i === index ? { ...d, ...patch } : d)));
  }

  async function addFile(file: File) {
    update([...docs, { name: file.name, content: await file.text() }]);
  }

  async function analyze() {
    setAnalyzing(true);
    setError(null);
    try {
      const icp = await api.understand(
        wsId!,
        docs.map((d) => ({ type: "MARKDOWN" as const, name: d.name, content: d.content })),
      );
      saveIcp(wsId!, icp);
      navigate(`/w/${wsId}/understanding`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : String(e));
    } finally {
      setAnalyzing(false);
    }
  }

  const ready = docs.length > 0 && docs.every((d) => d.name.trim() && d.content.trim());

  return (
    <section>
      <h2 className="font-display text-2xl">Conocimiento</h2>
      <p className="mt-1 max-w-prose text-ink/70">
        Subí o pegá los documentos que describen tu negocio: qué vendés, qué problemas resuelve, a quién apunta
        (business, pain-points, casos de éxito…). La plataforma primero entiende; recién después busca.
      </p>

      <div className="mt-6 flex flex-col gap-4">
        {docs.map((doc, i) => (
          <div key={i} className="rounded border border-mist bg-white p-4">
            <div className="flex items-center gap-2">
              <label className="flex-1 text-sm">
                Nombre del documento
                <input value={doc.name} onChange={(e) => updateDoc(i, { name: e.target.value })} className="mt-1 w-full rounded border border-mist px-2 py-1" />
              </label>
              <button onClick={() => update(docs.filter((_, j) => j !== i))} aria-label={`Quitar ${doc.name || "documento"}`} className="self-end rounded border border-mist px-2 py-1 text-sm hover:bg-paper">
                Quitar
              </button>
            </div>
            <label className="mt-2 block text-sm">
              Contenido
              <textarea value={doc.content} onChange={(e) => updateDoc(i, { content: e.target.value })} rows={6} className="mt-1 w-full rounded border border-mist px-2 py-1 font-mono text-sm" />
            </label>
          </div>
        ))}
      </div>

      <div className="mt-4 flex flex-wrap gap-3">
        <button onClick={() => update([...docs, { name: "", content: "" }])} className="rounded border border-steel px-4 py-2 text-steel hover:bg-steel/5">
          Agregar documento
        </button>
        <label className="cursor-pointer rounded border border-steel px-4 py-2 text-steel hover:bg-steel/5">
          Subir archivo (.md, .txt)
          <input type="file" accept=".md,.txt,text/plain,text/markdown" className="sr-only"
                 onChange={(e) => e.target.files?.[0] && void addFile(e.target.files[0])} />
        </label>
        <button onClick={() => void analyze()} disabled={!ready || analyzing} className="rounded bg-steel px-4 py-2 text-paper disabled:opacity-50">
          {analyzing ? "Analizando…" : "Analizar conocimiento"}
        </button>
      </div>

      {analyzing && <p className="mt-3 text-sm text-ink/70">Esto puede tardar un rato: el sistema está leyendo y comprendiendo tus documentos.</p>}
      {error && <p role="alert" className="mt-3 rounded border border-amber bg-amber/10 p-3 text-sm">{error}</p>}
    </section>
  );
}
```

Update `App.tsx` import and remove the stub from `stubs.tsx`.

- [x] **Step 4: Run all tests**

Run: `cd frontend && npm test` — Expected: all PASS.

- [ ] **Step 5: Commit**

```bash
git add frontend/src
git commit -m "feat(frontend): knowledge page with document editor and analyze"
```

---

### Task 7: Understanding page (`/w/:wsId/understanding`)

**Files:**
- Create: `frontend/src/pages/UnderstandingPage.tsx`
- Modify: `frontend/src/App.tsx`, `frontend/src/pages/stubs.tsx`
- Test: `frontend/src/pages/UnderstandingPage.test.tsx`

**Interfaces:**
- Consumes: `loadIcp`, `setConfirmed`; navigates to `/w/:wsId/runs`.

- [x] **Step 1: Write the failing test**

```tsx
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import UnderstandingPage from "./UnderstandingPage";
import { isConfirmed, saveIcp } from "../lib/journey";

beforeEach(() => localStorage.clear());

const icp = {
  targetIndustries: [{ name: "Manufactura de alimentos" }],
  buyerPersonas: [{ role: "Jefe de planta", description: "maneja la producción" }],
  painsAddressed: [{ description: "Trazabilidad manual" }],
  affinitySignals: ["tiene líneas de producción"],
  targetLocations: ["Argentina"],
  companySize: { minEmployees: 2, maxEmployees: 18 },
};

function renderPage() {
  return render(
    <MemoryRouter initialEntries={["/w/w1/understanding"]}>
      <Routes>
        <Route path="/w/:wsId/understanding" element={<UnderstandingPage />} />
        <Route path="/w/:wsId/runs" element={<p>pantalla prospección</p>} />
      </Routes>
    </MemoryRouter>,
  );
}

test("renders every ICP section including firmographics", () => {
  saveIcp("w1", icp);
  renderPage();
  expect(screen.getByText("Manufactura de alimentos")).toBeInTheDocument();
  expect(screen.getByText("Jefe de planta")).toBeInTheDocument();
  expect(screen.getByText("Trazabilidad manual")).toBeInTheDocument();
  expect(screen.getByText("tiene líneas de producción")).toBeInTheDocument();
  expect(screen.getByText("Argentina")).toBeInTheDocument();
  expect(screen.getByText(/2.*18 empleados/)).toBeInTheDocument();
});

test("confirm sets the flag and navigates to runs", async () => {
  saveIcp("w1", icp);
  renderPage();
  await userEvent.click(screen.getByRole("button", { name: /confirmar y prospectar/i }));
  expect(isConfirmed("w1")).toBe(true);
  expect(await screen.findByText("pantalla prospección")).toBeInTheDocument();
});

test("without ICP, directs back to knowledge", () => {
  renderPage();
  expect(screen.getByText(/analizá tu conocimiento primero/i)).toBeInTheDocument();
});
```

- [x] **Step 2: Run to verify it fails** — `npx vitest run src/pages/UnderstandingPage.test.tsx` → module not found.

- [x] **Step 3: Implement `UnderstandingPage.tsx`**

```tsx
import { Link, useNavigate, useParams } from "react-router-dom";
import { loadIcp, setConfirmed } from "../lib/journey";

function Block({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="rounded border border-mist bg-white p-4">
      <h3 className="text-xs font-semibold uppercase tracking-wide text-ink/60">{title}</h3>
      <div className="mt-2">{children}</div>
    </section>
  );
}

export default function UnderstandingPage() {
  const { wsId } = useParams<{ wsId: string }>();
  const navigate = useNavigate();
  const icp = loadIcp(wsId!);

  if (!icp) {
    return (
      <p>
        Analizá tu conocimiento primero. <Link to={`/w/${wsId}/knowledge`} className="text-steel underline">Ir a Conocimiento</Link>
      </p>
    );
  }

  return (
    <section className="max-w-3xl">
      <h2 className="font-display text-2xl">Entendimiento</h2>
      <p className="mt-1 text-ink/70">
        Esto es lo que la plataforma entendió de tu negocio. Revisalo: define qué empresas va a buscar y cómo va a razonar.
      </p>

      <div className="mt-6 grid gap-4 md:grid-cols-2">
        <Block title="Industrias objetivo">
          <ul>{icp.targetIndustries.map((i) => <li key={i.name}>{i.name}</li>)}</ul>
        </Block>
        <Block title="Buyer personas">
          <ul>{icp.buyerPersonas.map((p) => <li key={p.role}><b>{p.role}</b> — {p.description}</li>)}</ul>
        </Block>
        <Block title="Dolores que resolvés">
          <ul>{icp.painsAddressed.map((p) => <li key={p.description}>{p.description}</li>)}</ul>
        </Block>
        <Block title="Señales de afinidad">
          <ul>{icp.affinitySignals.map((s) => <li key={s}>{s}</li>)}</ul>
        </Block>
        <Block title="Geografía objetivo">
          {icp.targetLocations.length > 0 ? <ul>{icp.targetLocations.map((l) => <li key={l}>{l}</li>)}</ul> : <p className="text-ink/60">Sin especificar</p>}
        </Block>
        <Block title="Tamaño de empresa ideal">
          {icp.companySize ? <p>{icp.companySize.minEmployees} a {icp.companySize.maxEmployees} empleados</p> : <p className="text-ink/60">Sin especificar</p>}
        </Block>
      </div>

      <div className="mt-6 flex gap-3">
        <Link to={`/w/${wsId}/knowledge`} className="rounded border border-steel px-4 py-2 text-steel hover:bg-steel/5">
          Ajustar conocimiento
        </Link>
        <button
          onClick={() => { setConfirmed(wsId!); navigate(`/w/${wsId}/runs`); }}
          className="rounded bg-steel px-4 py-2 text-paper focus-visible:outline focus-visible:outline-2 focus-visible:outline-amber"
        >
          Confirmar y prospectar
        </button>
      </div>
    </section>
  );
}
```

Update `App.tsx` import and remove the stub.

- [x] **Step 4: Run all tests** — `cd frontend && npm test` → all PASS.

- [ ] **Step 5: Commit**

```bash
git add frontend/src
git commit -m "feat(frontend): understanding page with ICP review and confirmation"
```

---

### Task 8: Runs page (`/w/:wsId/runs`)

**Files:**
- Create: `frontend/src/pages/RunsPage.tsx`
- Modify: `frontend/src/App.tsx`, `frontend/src/pages/stubs.tsx`
- Test: `frontend/src/pages/RunsPage.test.tsx`

**Interfaces:**
- Consumes: `api.listRuns`, `api.runProspecting`, `loadDocs`; links to `/w/:wsId/runs/:runId`.

- [x] **Step 1: Write the failing test**

```tsx
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import RunsPage from "./RunsPage";
import { api } from "../lib/api";
import { saveDocs } from "../lib/journey";

vi.mock("../lib/api", () => ({ api: { listRuns: vi.fn(), runProspecting: vi.fn() }, ApiError: class extends Error {} }));
beforeEach(() => localStorage.clear());

const run = { id: "r1", workspaceId: "w1", createdAt: "2026-07-06T12:00:00Z", result: { idealCustomerProfile: {} as never, assessments: [] } };

function renderPage() {
  return render(
    <MemoryRouter initialEntries={["/w/w1/runs"]}>
      <Routes>
        <Route path="/w/:wsId/runs" element={<RunsPage />} />
        <Route path="/w/:wsId/runs/:runId" element={<p>pantalla resultados</p>} />
      </Routes>
    </MemoryRouter>,
  );
}

test("lists previous runs with assessment count", async () => {
  vi.mocked(api.listRuns).mockResolvedValue([{ id: "r1", createdAt: "2026-07-06T12:00:00Z", assessments: 87 }]);
  renderPage();
  expect(await screen.findByText(/87 empresas/)).toBeInTheDocument();
});

test("new run posts stored docs and navigates to its results", async () => {
  vi.mocked(api.listRuns).mockResolvedValue([]);
  vi.mocked(api.runProspecting).mockResolvedValue(run);
  saveDocs("w1", [{ name: "a.md", content: "vendo un MES" }]);
  renderPage();

  await userEvent.click(await screen.findByRole("button", { name: /nueva corrida/i }));

  expect(await screen.findByText("pantalla resultados")).toBeInTheDocument();
  expect(api.runProspecting).toHaveBeenCalledWith("w1", [{ type: "MARKDOWN", name: "a.md", content: "vendo un MES" }]);
});

test("empty state directs to run the first prospecting", async () => {
  vi.mocked(api.listRuns).mockResolvedValue([]);
  renderPage();
  expect(await screen.findByText(/todavía no hay corridas/i)).toBeInTheDocument();
});
```

- [x] **Step 2: Run to verify it fails** — module not found.

- [x] **Step 3: Implement `RunsPage.tsx`**

```tsx
import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import { loadDocs } from "../lib/journey";
import type { RunSummary } from "../lib/types";

export default function RunsPage() {
  const { wsId } = useParams<{ wsId: string }>();
  const navigate = useNavigate();
  const [runs, setRuns] = useState<RunSummary[] | null>(null);
  const [running, setRunning] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api.listRuns(wsId!).then(setRuns).catch((e) => setError(e instanceof ApiError ? e.message : String(e)));
  }, [wsId]);

  async function newRun() {
    setRunning(true);
    setError(null);
    try {
      const docs = loadDocs(wsId!).map((d) => ({ type: "MARKDOWN" as const, name: d.name, content: d.content }));
      const run = await api.runProspecting(wsId!, docs);
      navigate(`/w/${wsId}/runs/${run.id}`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : String(e));
    } finally {
      setRunning(false);
    }
  }

  return (
    <section>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-display text-2xl">Prospección</h2>
        <button onClick={() => void newRun()} disabled={running} className="rounded bg-steel px-4 py-2 text-paper disabled:opacity-50">
          {running ? "Corriendo…" : "Nueva corrida"}
        </button>
      </div>

      {running && (
        <p className="mt-3 rounded border border-steel/30 bg-white p-3 text-sm" role="status">
          La plataforma está buscando empresas, investigándolas y razonando sobre cada una.
          Puede tardar varios minutos. No cierres esta pestaña.
        </p>
      )}
      {error && <p role="alert" className="mt-3 rounded border border-amber bg-amber/10 p-3 text-sm">{error}</p>}

      <ul className="mt-6 divide-y divide-mist rounded border border-mist bg-white">
        {runs?.length === 0 && !running && (
          <li className="p-4 text-ink/60">Todavía no hay corridas. Lanzá la primera con "Nueva corrida".</li>
        )}
        {runs?.map((run) => (
          <li key={run.id}>
            <Link to={`/w/${wsId}/runs/${run.id}`} className="flex justify-between p-4 hover:bg-paper">
              <span>{new Date(run.createdAt).toLocaleString("es-AR")}</span>
              <span className="text-ink/60">{run.assessments} empresas</span>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
```

Update `App.tsx` import and remove the stub.

- [x] **Step 4: Run all tests** — `cd frontend && npm test` → all PASS.

- [ ] **Step 5: Commit**

```bash
git add frontend/src
git commit -m "feat(frontend): runs page with history and long-running new run"
```

---

### Task 9: Results page (`/w/:wsId/runs/:runId`) — ranked table at scale

**Files:**
- Create: `frontend/src/pages/RunResultsPage.tsx`
- Modify: `frontend/src/App.tsx`, `frontend/src/pages/stubs.tsx`
- Test: `frontend/src/pages/RunResultsPage.test.tsx`

**Interfaces:**
- Consumes: `api.getRun`, badges from `ui/badges.tsx`; links to `companies/:index`.

- [x] **Step 1: Write the failing test**

```tsx
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import RunResultsPage from "./RunResultsPage";
import { api } from "../lib/api";
import type { ProspectAssessment } from "../lib/types";

vi.mock("../lib/api", () => ({ api: { getRun: vi.fn() }, ApiError: class extends Error {} }));

const icp = { targetIndustries: [], buyerPersonas: [], painsAddressed: [], affinitySignals: [], targetLocations: [], companySize: null };

function assessment(name: string, location: string, score: number, priority: "HIGH" | "MEDIUM" | "LOW"): ProspectAssessment {
  return {
    company: { name, website: `${name}.com`, location },
    companyProfile: { companyName: name, attributes: [] },
    reasoning: { idealCustomerProfile: icp, companyProfile: { companyName: name, attributes: [] }, hypotheses: [], explanation: "" },
    affinity: { score, priority, confidence: "MEDIUM", contributions: [] },
  };
}

function renderPage() {
  vi.mocked(api.getRun).mockResolvedValue({
    id: "r1", workspaceId: "w1", createdAt: "2026-07-06T12:00:00Z",
    result: {
      idealCustomerProfile: icp,
      assessments: [
        assessment("Metalurgica Sur", "Quilmes", 91, "HIGH"),
        assessment("Textil Norte", "Cordoba", 62, "MEDIUM"),
        assessment("Distribuidora Andina", "Mendoza", 31, "LOW"),
      ],
    },
  });
  return render(
    <MemoryRouter initialEntries={["/w/w1/runs/r1"]}>
      <Routes>
        <Route path="/w/:wsId/runs/:runId" element={<RunResultsPage />} />
      </Routes>
    </MemoryRouter>,
  );
}

test("renders every company with score, priority and confidence labels", async () => {
  renderPage();
  expect(await screen.findByText("Metalurgica Sur")).toBeInTheDocument();
  expect(screen.getByText("91")).toBeInTheDocument();
  expect(screen.getByText("ALTA")).toBeInTheDocument();
  expect(screen.getAllByText("Media").length).toBeGreaterThan(0);
});

test("priority filter narrows the table", async () => {
  renderPage();
  await screen.findByText("Metalurgica Sur");
  await userEvent.selectOptions(screen.getByLabelText(/prioridad/i), "HIGH");
  expect(screen.getByText("Metalurgica Sur")).toBeInTheDocument();
  expect(screen.queryByText("Textil Norte")).not.toBeInTheDocument();
});

test("text search filters by name or location", async () => {
  renderPage();
  await screen.findByText("Metalurgica Sur");
  await userEvent.type(screen.getByPlaceholderText(/filtrar/i), "mendoza");
  expect(screen.getByText("Distribuidora Andina")).toBeInTheDocument();
  expect(screen.queryByText("Metalurgica Sur")).not.toBeInTheDocument();
});
```

- [x] **Step 2: Run to verify it fails** — module not found.

- [x] **Step 3: Implement `RunResultsPage.tsx`**

```tsx
import { useEffect, useMemo, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import { ConfidenceTag, PriorityTag, ScoreNumber } from "../ui/badges";
import type { ProspectingRun } from "../lib/types";

// ponytail: render directo; virtualizar recién si >500 filas duele.
export default function RunResultsPage() {
  const { wsId, runId } = useParams<{ wsId: string; runId: string }>();
  const [run, setRun] = useState<ProspectingRun | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [priority, setPriority] = useState("ALL");
  const [confidence, setConfidence] = useState("ALL");
  const [query, setQuery] = useState("");

  useEffect(() => {
    api.getRun(wsId!, runId!).then(setRun).catch((e) => setError(e instanceof ApiError ? e.message : String(e)));
  }, [wsId, runId]);

  const rows = useMemo(() => {
    if (!run) return [];
    const q = query.trim().toLowerCase();
    return run.result.assessments
      .map((a, index) => ({ a, index }))
      .filter(({ a }) => priority === "ALL" || a.affinity.priority === priority)
      .filter(({ a }) => confidence === "ALL" || a.affinity.confidence === confidence)
      .filter(({ a }) => !q || a.company.name.toLowerCase().includes(q) || a.company.location.toLowerCase().includes(q));
  }, [run, priority, confidence, query]);

  if (error) return <p role="alert" className="rounded border border-amber bg-amber/10 p-3">{error}</p>;
  if (!run) return <p role="status">Cargando corrida…</p>;

  return (
    <section>
      <h2 className="font-display text-2xl">Resultados</h2>
      <p className="mt-1 text-ink/70">
        Corrida del {new Date(run.createdAt).toLocaleString("es-AR")} · {run.result.assessments.length} empresas,
        ordenadas por afinidad. Entrá a una empresa para ver por qué.
      </p>

      <div className="mt-4 flex flex-wrap gap-3">
        <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Filtrar por nombre o ubicación…" className="min-w-56 flex-1 rounded border border-mist px-3 py-1.5" />
        <label className="text-sm">
          Prioridad
          <select value={priority} onChange={(e) => setPriority(e.target.value)} className="ml-2 rounded border border-mist px-2 py-1.5">
            <option value="ALL">Todas</option><option value="HIGH">Alta</option><option value="MEDIUM">Media</option><option value="LOW">Baja</option>
          </select>
        </label>
        <label className="text-sm">
          Confianza
          <select value={confidence} onChange={(e) => setConfidence(e.target.value)} className="ml-2 rounded border border-mist px-2 py-1.5">
            <option value="ALL">Todas</option><option value="HIGH">Alta</option><option value="MEDIUM">Media</option><option value="LOW">Baja</option>
          </select>
        </label>
      </div>

      <div className="mt-4 overflow-x-auto rounded border border-mist bg-white">
        <table className="w-full text-left text-sm">
          <thead className="bg-paper">
            <tr>
              <th className="px-4 py-2">Afinidad</th>
              <th className="px-4 py-2">Empresa</th>
              <th className="px-4 py-2">Ubicación</th>
              <th className="px-4 py-2">Prioridad</th>
              <th className="px-4 py-2">Confianza</th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 && (
              <tr><td colSpan={5} className="px-4 py-6 text-ink/60">Ninguna empresa coincide con los filtros.</td></tr>
            )}
            {rows.map(({ a, index }) => (
              <tr key={index} className="border-t border-mist hover:bg-paper/60">
                <td className="px-4 py-2"><ScoreNumber value={a.affinity.score} /></td>
                <td className="px-4 py-2">
                  <Link to={`/w/${wsId}/runs/${runId}/companies/${index}`} className="font-semibold text-steel underline-offset-2 hover:underline">
                    {a.company.name}
                  </Link>
                </td>
                <td className="px-4 py-2">{a.company.location || "—"}</td>
                <td className="px-4 py-2"><PriorityTag value={a.affinity.priority} /></td>
                <td className="px-4 py-2"><ConfidenceTag value={a.affinity.confidence} /></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
```

Update `App.tsx` import and remove the stub.

- [x] **Step 4: Run all tests** — `cd frontend && npm test` → all PASS.

- [ ] **Step 5: Commit**

```bash
git add frontend/src
git commit -m "feat(frontend): ranked results table with filters"
```

---

### Task 10: Company detail — the Expediente (`companies/:index`)

**Files:**
- Create: `frontend/src/pages/CompanyDetailPage.tsx`, `frontend/src/ui/AffinityBreakdown.tsx`, `frontend/src/ui/EvidenceQuote.tsx`
- Modify: `frontend/src/App.tsx`, `frontend/src/pages/stubs.tsx` (delete the file once empty)
- Test: `frontend/src/ui/AffinityBreakdown.test.tsx`

**Interfaces:**
- Consumes: `api.getRun`, badges.
- Produces: `<AffinityBreakdown affinity={Affinity} />` — the signature "score que se arma"; `<EvidenceQuote evidence={Evidence} />` — mono quote with source + date.

- [x] **Step 1: Write the failing test** — `AffinityBreakdown.test.tsx`:

```tsx
import { render, screen } from "@testing-library/react";
import AffinityBreakdown from "./AffinityBreakdown";

const affinity = {
  score: 84,
  priority: "HIGH" as const,
  confidence: "MEDIUM" as const,
  contributions: [
    { hypothesis: "Probablemente fabrica internamente", confidence: "HIGH" as const, points: 30, evidenceCount: 2 },
    { hypothesis: "Podría sufrir problemas de trazabilidad", confidence: "MEDIUM" as const, points: 24, evidenceCount: 1 },
  ],
};

test("shows the score as the sum of its contributions", () => {
  render(<AffinityBreakdown affinity={affinity} />);
  expect(screen.getByText("84")).toBeInTheDocument();
  expect(screen.getByText("= 30 + 24")).toBeInTheDocument();
  expect(screen.getByText("Probablemente fabrica internamente")).toBeInTheDocument();
  expect(screen.getByText("+30")).toBeInTheDocument();
  expect(screen.getByText(/2 evidencias/)).toBeInTheDocument();
});

test("never renders the score alone: empty contributions get an explicit note", () => {
  render(<AffinityBreakdown affinity={{ ...affinity, contributions: [] }} />);
  expect(screen.getByText(/sin contribuciones registradas/i)).toBeInTheDocument();
});
```

- [x] **Step 2: Run to verify it fails** — module not found.

- [x] **Step 3: Implement**

`frontend/src/ui/AffinityBreakdown.tsx`:

```tsx
import type { Affinity } from "../lib/types";
import { ConfidenceTag, PriorityTag, ScoreNumber } from "./badges";

export default function AffinityBreakdown({ affinity }: { affinity: Affinity }) {
  return (
    <section className="rounded border border-mist bg-white p-4">
      <div className="flex flex-wrap items-baseline gap-3">
        <ScoreNumber value={affinity.score} big />
        {affinity.contributions.length > 0 && (
          <span className="text-ink/60">= {affinity.contributions.map((c) => c.points).join(" + ")}</span>
        )}
        <PriorityTag value={affinity.priority} />
        <ConfidenceTag value={affinity.confidence} />
      </div>
      <ul className="mt-4 flex flex-col gap-2">
        {affinity.contributions.length === 0 && (
          <li className="text-ink/60">Sin contribuciones registradas para este puntaje.</li>
        )}
        {affinity.contributions.map((c, i) => (
          <li key={i} className={`border-l-4 py-1 pl-3 ${c.confidence === "HIGH" ? "border-steel" : c.confidence === "MEDIUM" ? "border-amber" : "border-mist"}`}>
            <span className="font-display mr-2">+{c.points}</span>
            <span>{c.hypothesis}</span>
            <span className="ml-2 text-sm text-ink/60">
              <ConfidenceTag value={c.confidence} /> · {c.evidenceCount} {c.evidenceCount === 1 ? "evidencia" : "evidencias"}
            </span>
          </li>
        ))}
      </ul>
    </section>
  );
}
```

`frontend/src/ui/EvidenceQuote.tsx`:

```tsx
import type { Evidence } from "../lib/types";

export default function EvidenceQuote({ evidence }: { evidence: Evidence }) {
  return (
    <blockquote className="font-mono text-sm text-steel">
      «{evidence.content}» — {evidence.source.ref} · {new Date(evidence.source.date).toLocaleDateString("es-AR")}
    </blockquote>
  );
}
```

`frontend/src/pages/CompanyDetailPage.tsx`:

```tsx
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import AffinityBreakdown from "../ui/AffinityBreakdown";
import EvidenceQuote from "../ui/EvidenceQuote";
import { ConfidenceTag } from "../ui/badges";
import type { ProspectingRun } from "../lib/types";

export default function CompanyDetailPage() {
  const { wsId, runId, index } = useParams<{ wsId: string; runId: string; index: string }>();
  const [run, setRun] = useState<ProspectingRun | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api.getRun(wsId!, runId!).then(setRun).catch((e) => setError(e instanceof ApiError ? e.message : String(e)));
  }, [wsId, runId]);

  if (error) return <p role="alert" className="rounded border border-amber bg-amber/10 p-3">{error}</p>;
  if (!run) return <p role="status">Cargando expediente…</p>;

  const i = Number(index);
  const assessment = run.result.assessments[i];
  if (!assessment) return <p>No existe esa empresa en esta corrida. <Link className="text-steel underline" to={`/w/${wsId}/runs/${runId}`}>Volver a resultados</Link></p>;

  const { company, companyProfile, reasoning, affinity } = assessment;
  const total = run.result.assessments.length;

  return (
    <article className="max-w-3xl">
      <nav className="flex items-center justify-between text-sm">
        <Link to={`/w/${wsId}/runs/${runId}`} className="text-steel underline-offset-2 hover:underline">← Resultados</Link>
        <span className="flex gap-3">
          {i > 0 && <Link className="text-steel hover:underline" to={`/w/${wsId}/runs/${runId}/companies/${i - 1}`}>← Anterior</Link>}
          <span className="text-ink/50">{i + 1} de {total}</span>
          {i < total - 1 && <Link className="text-steel hover:underline" to={`/w/${wsId}/runs/${runId}/companies/${i + 1}`}>Siguiente →</Link>}
        </span>
      </nav>

      <header className="mt-4">
        <h2 className="font-display text-3xl">{company.name}</h2>
        <p className="text-ink/70">
          {company.website && <a href={company.website.startsWith("http") ? company.website : `https://${company.website}`} target="_blank" rel="noreferrer" className="text-steel underline-offset-2 hover:underline">{company.website}</a>}
          {company.location && <span> · {company.location}</span>}
        </p>
      </header>

      <h3 className="mt-6 text-xs font-semibold uppercase tracking-wide text-ink/60">Por qué este puntaje</h3>
      <div className="mt-2"><AffinityBreakdown affinity={affinity} /></div>

      <h3 className="mt-6 text-xs font-semibold uppercase tracking-wide text-ink/60">Hipótesis y su evidencia</h3>
      <ul className="mt-2 flex flex-col gap-3">
        {reasoning.hypotheses.length === 0 && <li className="text-ink/60">El razonamiento no produjo hipótesis para esta empresa.</li>}
        {reasoning.hypotheses.map((h, j) => (
          <li key={j} className="rounded border border-mist bg-white p-4">
            <p><span className="font-semibold">{h.statement}</span> <ConfidenceTag value={h.confidence} /></p>
            <div className="mt-2 flex flex-col gap-1 border-l-2 border-mist pl-3">
              {h.evidence.length === 0 && <p className="text-sm text-ink/60">Sin evidencia directa: tratala como incertidumbre.</p>}
              {h.evidence.map((e, k) => <EvidenceQuote key={k} evidence={e} />)}
            </div>
          </li>
        ))}
      </ul>

      <h3 className="mt-6 text-xs font-semibold uppercase tracking-wide text-ink/60">Perfil investigado</h3>
      <ul className="mt-2 flex flex-col gap-3">
        {companyProfile.attributes.length === 0 && <li className="text-ink/60">La investigación no encontró atributos estructurados.</li>}
        {companyProfile.attributes.map((attr, j) => (
          <li key={j} className="rounded border border-mist bg-white p-4">
            <p><span className="text-xs font-semibold uppercase text-ink/60">{attr.name}</span> — {attr.value}</p>
            <div className="mt-1 flex flex-col gap-1 pl-3">
              {attr.evidence.map((e, k) => <EvidenceQuote key={k} evidence={e} />)}
            </div>
          </li>
        ))}
      </ul>

      {reasoning.explanation && (
        <>
          <h3 className="mt-6 text-xs font-semibold uppercase tracking-wide text-ink/60">Explicación del razonamiento</h3>
          <p className="mt-2 rounded border border-mist bg-white p-4">{reasoning.explanation}</p>
        </>
      )}
    </article>
  );
}
```

Update `App.tsx` to import `CompanyDetailPage` from its file; `stubs.tsx` should now be empty — delete it.

- [x] **Step 4: Run all tests** — `cd frontend && npm test` → all PASS.

- [ ] **Step 5: Commit**

```bash
git add frontend/src
git commit -m "feat(frontend): company expediente with affinity breakdown and evidence"
```

---

### Task 11: End-to-end verification, README and PENDING update

**Files:**
- Create: `frontend/README.md`
- Modify: `PENDING.md`

- [ ] **Step 1: Full test suites**

Run: `cd backend && mvn test` → BUILD SUCCESS.
Run: `cd frontend && npm test && npm run build` → all PASS, build OK (tsc + vite).

- [ ] **Step 2: Manual smoke test against the real backend**

1. `cd backend && mvn spring-boot:run` (with `ANTHROPIC_API_KEY` set if available).
2. `cd frontend && npm run dev` → http://localhost:5173.
3. Create a workspace → add a document ("Vendemos un MES para fábricas de alimentos de 2 a 18 empleados en Argentina…") → Analizar → review ICP (industries/locations/size visible) → Confirmar → Nueva corrida → results table → open one expediente.
4. Verify: sidebar unlocks in order; no bare scores anywhere; evidence renders in mono with source + date; layout usable at 375px width; tab-navigation shows focus.

Without an API key or search credentials the run returns an empty list — the empty states must direct, not error.

- [ ] **Step 3: Write `frontend/README.md`**

```markdown
# Prospector — Frontend

React UI (Vite + TypeScript + Tailwind v4). Presenta el razonamiento explicable
de la plataforma; no contiene lógica de negocio (ver `.ai/frontend.md`).

## Correr

```bash
npm install
npm run dev        # http://localhost:5173, proxy /api -> localhost:8080
```

Requiere el Core corriendo: `cd ../backend && mvn spring-boot:run`.

## Tests

```bash
npm test
```

## Diseño

Spec: `../docs/superpowers/specs/2026-07-06-frontend-ui-design.md`.
Tokens: paper/ink/steel/amber/mist · Archivo Black + IBM Plex Sans/Mono.
Regla central: ningún score aparece sin sus contribuciones y evidencia.
```

- [ ] **Step 4: Update `PENDING.md`** — replace the line
`- [ ] Frontend — carpeta `frontend/` vacía. Sin UI todavía (ver `.ai/frontend.md`).` with:

```markdown
- [x] ✅ Frontend v1 (React + Vite + TS + Tailwind): workspaces, conocimiento, entendimiento (ICP), corridas y resultados explicables con expediente por empresa. Spec: `docs/superpowers/specs/2026-07-06-frontend-ui-design.md`.
  - [ ] Frontend v2: favoritos/elevar a Prospect + estrategia de contacto (bloqueado por endpoints de Outreach), export CRM, auth.
```

- [ ] **Step 5: Commit**

```bash
git add frontend/README.md PENDING.md
git commit -m "docs: frontend README and PENDING update for UI v1"
```
