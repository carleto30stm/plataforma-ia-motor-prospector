# ADR 0001 — Core en Spring Boot, Workers en Node

- Estado: Aceptada
- Fecha: 2026-07-06

---

## Contexto

La plataforma necesita, por un lado, un núcleo estable que albergue el dominio, los Engines, la seguridad y la persistencia; y por otro, capacidades de extracción e investigación externas (parseo de PDF, scraping web, investigación en redes) que son lentas, frágiles y cambiantes.

Los principios exigen: dominio independiente del framework, proveedores reemplazables, Engines independientes y explicabilidad de punta a punta.

## Decisión

Arquitectura **Core / Workers** poliglota.

**Core — Spring Boot / Java.** Contiene el dominio, todos los Engines (Ingestion, Knowledge, Discovery, Reasoning, Scoring, Outreach), Workspace, Security y Persistence. Es el dueño del conocimiento, el razonamiento y las decisiones.

**Workers — Node.** Servicios pequeños y especializados que implementan las interfaces de `contracts.md`:

- `pdf-worker` → `DocumentParser`, `OCRProvider`
- `playwright-worker` → `SearchProvider` (WEB, MAPS)
- `linkedin-worker` → `SearchProvider` (SOCIAL)

**Regla dura.** El dominio y los Engines son Java plano (POJOs), sin anotaciones de Spring. Spring Boot es solo capa de entrega/infra. El Core habla con los Workers únicamente a través de interfaces del dominio; un adapter en infraestructura traduce hacia el Worker.

**Transporte híbrido.** REST síncrono para `pdf-worker`; cola / async con reintentos para `playwright-worker` y `linkedin-worker`.

**Carpetas.** `backend/` (Core), `frontend/` (UI), `workers/` (Workers Node). No se mezclan.

## Consecuencias

Positivas:

- El dominio queda aislado del framework y de los proveedores externos.
- Cada Worker es reemplazable sin tocar el Core (valida `contracts.md`).
- El scraping frágil se aísla en procesos Node con reintentos, sin comprometer al Core.
- Java aporta tipado fuerte para materializar las interfaces y modelos inmutables.

Costos / riesgos:

- Sistema poliglota: dos ecosistemas (Java + Node) que mantener.
- Hay que disciplinar que Spring no se filtre al dominio.
- El transporte async agrega complejidad operativa (colas, reintentos, idempotencia).

## Alternativas consideradas

- **Todo en un lenguaje (solo Node o solo Java):** más simple de operar, pero pierde lo mejor de cada ecosistema (tipado/dominio en Java; scraping/Playwright en Node).
- **NestJS como Core:** buena estructura, pero acopla más el dominio al framework.
- **Todo REST o todo cola:** se descartó por no ajustarse a la naturaleza de cada Worker.
