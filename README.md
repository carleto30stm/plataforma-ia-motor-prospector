# Prospector — Prospect Intelligence Platform

> No es un scraper. No es un CRM. No es un wrapper de un LLM.
>
> Es un sistema que **comprende** un producto, **investiga** empresas y determina compatibilidad comercial mediante **razonamiento explicable**.

**El objetivo no es automatizar la prospección. El objetivo es automatizar el entendimiento.**

Primero comprendemos el producto del usuario. Después comprendemos a las empresas. Y recién entonces emitimos una recomendación explicable: *qué empresas tienen alta probabilidad de necesitar el producto, y por qué*.

---

## Cómo funciona

De documentos a prospectos priorizados con afinidad explicable, en un pipeline de 7 capacidades (Engines):

```
Documentos
   │  Ingestion    normaliza el material del usuario
   ▼
KnowledgeBase
   │  Knowledge    ¿qué vende el usuario? → Ideal Customer Profile
   ▼
Ideal Customer Profile
   │  Discovery    ¿qué empresas podrían necesitarlo? → Company (candidatas)
   ▼
Company
   │  Research     ¿qué sabemos de esta empresa? → ResearchReport → Evidence → CompanyProfile
   ▼
CompanyProfile
   │  Reasoning    ¿qué problemas probablemente tiene? → Hypothesis (con evidencia y confianza)
   ▼
Hypotheses
   │  Scoring      ¿qué tan compatible es? → Affinity (score reconstruible, sin caja negra)
   ▼
Prospecto priorizado
   │  Outreach     ¿cómo iniciamos la conversación? → OutreachStrategy
   ▼
Estrategia de contacto
```

Toda conclusión (hipótesis, señal, afinidad) es **trazable hasta su evidencia**. Nada de "Score: 91" a secas: el porqué, con qué evidencia y con qué confianza.

---

## Arquitectura

Dos piezas (ver `docs/decisions/0001-core-and-workers.md`):

- **Core** — Spring Boot / Java. Dominio, los 7 Engines, orquestación, (futuro) seguridad y persistencia. Es el dueño del conocimiento, el razonamiento y las decisiones.
- **Workers** — Node. Servicios especializados (scraping, extracción) que implementan las interfaces del dominio. El Core **nunca sabe que existen**: los ve como interfaces (`contracts.md`) y son reemplazables sin tocar el dominio.

Principios que se respetan en el código:

- **El dominio manda.** Entidades y Engines son POJOs inmutables (records), **sin anotaciones de framework**. Spring vive solo en `infrastructure/`.
- **Todo proveedor es reemplazable.** LLM, búsqueda, parsing, embeddings, etc. detrás de interfaces (`LLMProvider`, `SearchProvider`, `DocumentParser`, ...). La IA es un detalle: Claude hoy, otro mañana, sin tocar el dominio.
- **El score nunca es una caja negra.** El Scoring Engine es determinista y reconstruible (sin LLM).

Arquitectura de capas y dirección de dependencias: `docs/architecture.md`.

---

## Estructura

```
prospector_motor/
├── AGENTS.md              Punto de entrada para agentes de IA (leer primero)
├── PENDING.md             Registro vivo de lo que falta
├── README.md              Este archivo
├── docs/                  Fuente de verdad (vision, principles, engines, domain-model, ...)
│   └── decisions/         ADRs
├── .ai/                   Roles de IA (architect, backend, frontend, ai-engineer, ...)
├── backend/               Core — Spring Boot / Java 21
│   └── src/main/java/group/ayi/prospector/
│       ├── domain/            entidades + interfaces de proveedor (POJOs, sin Spring)
│       ├── engines/           los 7 Engines (lógica de negocio, POJOs)
│       ├── pipeline/          orquestador que compone los Engines
│       ├── infrastructure/    adapters (Claude, playwright-worker), config Spring
│       └── api/               controllers HTTP
├── workers/               Workers Node
│   └── playwright-worker/     SearchProvider (WEB/MAPS) vía Playwright, REST
└── frontend/              UI (pendiente)
```

---

## Stack

- **Core:** Java 21, Spring Boot 3.3, Maven. LLM vía SDK oficial `com.anthropic:anthropic-java` (`claude-opus-4-8`, adaptive thinking, structured outputs).
- **Workers:** Node 22, Express, Playwright.

---

## Cómo correrlo

### Backend (Core)

```bash
cd backend
export ANTHROPIC_API_KEY=sk-ant-...      # necesaria para Knowledge/Reasoning/Research/Outreach
mvn spring-boot:run                       # :8080
```

Comprender un producto (Ingestion → Knowledge → Ideal Customer Profile):

```bash
curl -X POST localhost:8080/api/workspaces/demo/understand \
  -H "Content-Type: application/json" \
  -d '{"documents":[{"type":"MARKDOWN","name":"pitch.md",
       "content":"Vendemos un MES para fábricas de alimentos: trazabilidad de lote, control de materias primas y tablero de líneas."}]}'
```

Pipeline completo (→ prospectos priorizados con afinidad explicable):

```bash
curl -X POST localhost:8080/api/workspaces/demo/prospects \
  -H "Content-Type: application/json" \
  -d '{"documents":[{"type":"MARKDOWN","name":"pitch.md","content":"..."}]}'
```

Sin un worker de búsqueda configurado, Discovery/Research usan un stub y no traen empresas (el pipeline corre igual).

### playwright-worker (búsqueda real)

```bash
cd workers/playwright-worker
npm install            # instala también chromium
npm start              # :8090
```

Apuntar el Core al worker:

```bash
export PROSPECTOR_SEARCH_WORKER_URL=http://localhost:8090
```

### Tests

```bash
cd backend && mvn test
```

---

## Estado

Core completo y testeado: los **7 Engines**, el orquestador del pipeline y la API. `LLMProvider` real (Claude) y primer worker Node (`playwright-worker`, REST transitorio) con su adapter en el Core.

Lo que falta (ejecutar el worker end-to-end, migrar workers a cola async, `pdf-worker`/`linkedin-worker`, persistencia, seguridad, frontend) está en **`PENDING.md`**.

---

## Para contribuir (humanos y agentes)

La documentación es la fuente de verdad; el código la implementa. Antes de tocar código, leer `AGENTS.md` y `docs/`. Si falta una regla de negocio: no se inventa — se documenta primero.
