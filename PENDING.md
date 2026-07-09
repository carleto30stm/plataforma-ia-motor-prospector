# PENDING — Registro de lo que falta

> Documento vivo. Registra lo pendiente para retomar en próximas sesiones.
>
> Cuando algo se completa, se marca ✅ y se mueve a "Hecho".
>
> Regla del proyecto: la documentación es la fuente de verdad. Antes de construir algo de acá, releer `docs/` y `AGENTS.md`.

Última actualización: 2026-07-07

---

## PENDIENTE — alta prioridad

### Workers Node
El Core habla con los workers **solo** a través de las interfaces de `contracts.md`.

- [ ] Ejecutar `playwright-worker` de verdad: `npm install` (baja chromium) + `npm start`, apuntar el Core con `PROSPECTOR_SEARCH_WORKER_URL`. No se ejecutó todavía (requiere red + chromium). Ajustar selectores de scraping si hace falta. Nota: ya no es el bloqueante que era — `GoogleSearchProvider` (ver Hecho) trae datos reales sin necesidad de este worker; queda como alternativa/fallback.
  - ⚠️ Hoy (`src/server.js`) el worker **ignora `kind`**: scrapea DuckDuckGo HTML vía Playwright para cualquier request, incluido `MAPS`. No trae dirección estructurada como `GoogleSearchProvider`/Places. Si se activa como fallback, hace falta un scraper dedicado para `MAPS` (o aceptar que ese fallback pierde la ubicación).
- [ ] Migrar `playwright-worker` a **cola async** (objetivo del ADR 0001): reintentos, rate limiting, backpressure. Solo cambia el adapter en `infrastructure/`, no el dominio.
- [ ] `pdf-worker` (Node, REST síncrono) → `DocumentParser` + `OCRProvider` para PDF/imágenes. Hoy solo existe `MarkdownDocumentParser` (in-process, texto/markdown).
- [ ] `linkedin-worker` (Node, cola async) → `SearchProvider` (SOCIAL).
- [ ] Infra de cola compartida para los workers async (playwright migrado + linkedin). Definir tecnología.

### Búsqueda con datos reales
- [ ] `GOOGLE_SEARCH_CX` (id del Programmable Search Engine, para Custom Search JSON API / `WEB`) no configurado. Hoy solo se validó `MAPS` (Places, ver Hecho) — `WEB` sigue sin probar contra datos reales. En progreso: el usuario está agregando la key.

### Eficiencia: filtrar antes de gastar LLM
El costo operativo más grande es el LLM — hay que llamarlo solo cuando hace falta. Ver Hecho para lo ya aplicado (Research/Reasoning se saltan cuando no hay evidencia; teléfono/rubro de Places vienen gratis como metadata).

- [ ] Filtro por rubro para candidatos que SÍ tienen resultados de búsqueda pero son obviamente de otro rubro (hoy solo se salta el LLM cuando hay CERO evidencia; si hay evidencia — aunque sea irrelevante — todavía se gasta Research+Reasoning). El dato para este filtro ya está disponible (`SearchResult.metadata()["category"]`, ver Hecho); falta el matcheo determinista contra `targetIndustries`/`affinitySignals` del ICP antes de llamar al LLM.
- [ ] Redes sociales: `docs/engines.md` documenta "Redes sociales" como fuente de Research, todavía no implementada. A diferencia del teléfono (gratis vía Places), no hay atajo sin costo — Places no las da. Requiere `GOOGLE_SEARCH_CX` configurado (en progreso) para que la consulta `WEB` de Research encuentre menciones, y depende de que el snippet realmente las mencione (no hay garantía).

---

## PENDIENTE — media prioridad

> Nota API: `POST /api/workspaces/{id}/prospects` devuelve un `ProspectingRun` (con `id`, `createdAt` y `result` adentro), no el `ProspectingResult` pelado.

### Persistencia
- [ ] Migrar a Postgres cuando haga falta querear dentro del resultado (score, empresa) o concurrencia real — solo cambia datasource + upsert (ADR 0003).

### Retrieval / RAG
- [ ] `EmbeddingProvider` + `VectorStore` (definidos en `contracts.md`) **no se usan todavía**. Hoy el Knowledge Engine manda el documento entero como contexto. Cuando la KnowledgeBase crezca, hace falta retrieval (embeddings + vector store) en vez de contexto completo.

### Security (Core responsibility, no construido)
- [ ] Autenticación / autorización. Aislar Workspaces por dueño.

---

## PENDIENTE — baja prioridad / deuda

- [ ] `Product` — el Knowledge Engine hoy produce solo `IdealCustomerProfile`; `Product` (documentado) aún no se extrae ni devuelve.
- [ ] `Signal` — entidad documentada (indicio +/- que alimenta el Scoring). Hoy el Reasoning produce `Hypothesis` pero no `Signal` explícitas, y el Scoring no considera señales negativas.
- [ ] Frontend v3: export CRM, autenticación.
- [ ] Harness de evaluación / métricas (principio 16: "todo medible"). No hay forma sistemática de medir la calidad de la comprensión/razonamiento.
- [ ] Ajuste de prompts (Knowledge, Reasoning) contra Claude (`ANTHROPIC_API_KEY`) — ya probado end-to-end con Gemini (`prospector.llm.provider=gemini`), falta comparar.
- [ ] Manejo de errores HTTP en la API (respuestas de error, validación de entrada, mapear `ProviderError` a códigos HTTP).
- [ ] Ponderar el encaje de tamaño de empresa (`CompanySizeRange` del ICP) como señal en Scoring — hoy el Reasoning recibe los firmographics en contexto y puede hipotetizar sobre tamaño, pero el Scoring no lo pondera explícitamente (se relaciona con la entidad `Signal` pendiente).

---

## Hecho

### Motor completo (roadmap 18)
Cadena de razonamiento completa, cableada y testeada (backend Spring Boot, Java 21):

- Ingestion, Knowledge, Reasoning, Scoring (determinista, sin LLM), Discovery, Research y Outreach Engines.
- `LLMProvider` real: Claude (`claude-opus-4-8`) o Gemini (`gemini-2.5-flash`), seleccionable por `prospector.llm.provider`.
- Orquestador `ProspectingPipeline` + endpoint `POST /api/workspaces/{id}/prospects`, end-to-end.
- Tests: verdes. `cd backend && mvn test`.

### Eficiencia: saltar el LLM sin evidencia
- `ResearchEngine`: si la búsqueda no devuelve ningún resultado, no llama al LLM (ni para extraer perfil) — devuelve un `ResearchReport`/`CompanyProfile` vacío explícito.
- `ProspectingPipeline`: si Research no encontró evidencia, tampoco llama a Reasoning (otro LLM call) — construye una `ReasoningSession` vacía con explicación explícita ("No se investigó...") y reusa `ScoringEngine.score(List.of())` para la afinidad 0. Mismo resultado visible que antes, sin pagar las dos llamadas al LLM cuando no hay nada para razonar.
- Hallazgo que motivó el fix: con `GOOGLE_SEARCH_CX` vacío, `GoogleSearchProvider.supports(WEB)` da `false`, así que Research (que hoy solo consulta `WEB`, hardcodeado) siempre encontraba cero evidencia — y aun así se pagaban las dos llamadas al LLM para procesar la nada. Confirmado en vivo con "Textil Patagonia".
- `SearchResult` (`docs/contracts.md`) ahora tiene `metadata: Map<string,string>` — datos crudos baratos del proveedor, sin taxonomía propia. `GoogleSearchProvider` pide `places.types` y `places.nationalPhoneNumber` al field mask de Places (gratis en el mismo request) y los expone como `metadata["category"]` / `metadata["phone"]`.
- `ResearchEngine` ahora también consulta `MAPS` (además de su `WEB` de siempre) para conseguir teléfono/rubro sin gastar LLM, y los pliega en el texto de la `Evidence` para que la extracción los pueda citar como cualquier otro atributo (`CompanyAttribute`, sin cambios al dominio). Redes sociales: instrucción del LLM actualizada para buscarlas si aparecen en la evidencia, pero no hay fuente dedicada todavía (ver Pendiente).

### Búsqueda con datos reales
- `GoogleSearchProvider` (in-process, sin worker): Places Text Search v1 para `MAPS` (ideal para PyMEs argentinas sin web indexada; trae dirección estructurada) + Custom Search JSON API para `WEB`. Precedencia de proveedor: Google > playwright-worker > stub (`SearchConfiguration`).
- API key de Google configurada y **validada en vivo** contra `MAPS`/Places (ej.: empresa real encontrada en Bariloche, Río Negro).
- `playwright-worker` (Node, REST transitorio — ADR 0002) implementado como alternativa/fallback: `SearchProvider` (WEB/MAPS) vía `RemoteSearchProvider`.

### Persistencia
- Tecnología: agregados JSON sobre H2 embebido (archivo `./data/`), puertos en dominio + impl JDBC en `infrastructure/persistence/` — ADR 0003.
- `Workspace` persistido (repositorio + endpoints `POST /api/workspaces`, `GET /api/workspaces/{id}`).
- `KnowledgeBase` (fuente, inmutable) persistida separada del derivado.
- Cada corrida se persiste como `ProspectingRun` (ICP usado + assessments con reasoning/evidencia/afinidad) — `GET /api/workspaces/{id}/prospects` (lista) y `GET .../prospects/{runId}` (detalle).
- `Prospect` (decisión del usuario) persistido vía `SavedProspect` / `ProspectRepository` → `JdbcProspectRepository`. Nota: `Prospect` en el dominio no tiene id (ver `domain-model.md`); la identidad para persistencia vive en el wrapper de aplicación, no en el record de dominio.

### Outreach — flujo comercial completo
- `OutreachEngine`: `Prospect` → `OutreachStrategy`.
- `ProspectDecisionController`: `POST .../runs/{runId}/companies/{index}/decision` (elevar a Prospect), `GET/GET{id} .../saved-prospects` (lista/detalle), `POST .../saved-prospects/{id}/outreach` (genera y persiste la `OutreachStrategy`).

### Frontend
- v1: workspaces, conocimiento, entendimiento (ICP con firmographics), corridas, resultados explicables (tabla rankeada) y expediente por empresa (score-que-se-arma + evidencia). Spec: `docs/superpowers/specs/2026-07-06-frontend-ui-design.md`.
- v2: botón "Guardar" en la tabla de resultados (elevar a Prospect), vista de guardados (`④ Guardados`, `SavedProspectsPage`) con botón "Generar estrategia de contacto" (`OutreachStrategyView`), y el estado "guardado" persiste entre recargas (matchea por `name+website` de `Company`, que no tiene id propio).
- Probado en vivo, end-to-end, contra el backend real con Gemini (no mockeado).

### Deuda resuelta
- `Company.location` se llena cuando Discovery usa `MAPS` (la dirección estructurada viaja en el snippet del `SearchResult`). Sigue vacío en búsquedas `WEB`.

---

## Decisiones ya tomadas (referencia)

- Stack: Core Spring Boot/Java, Workers Node — ver `docs/decisions/0001-core-and-workers.md`.
- Transporte híbrido: REST para pdf-worker, cola async para playwright/linkedin.
- Scoring es determinista (sin LLM) por el principio "el score nunca es una caja negra".
- El dominio y los Engines son POJOs sin anotaciones de framework; Spring vive solo en `infrastructure/`.
