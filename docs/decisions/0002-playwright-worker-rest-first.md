# ADR 0002 — playwright-worker: REST primero, cola async diferida

- Estado: Aceptada (transitoria)
- Fecha: 2026-07-06
- Relacionada: ADR 0001 (Core y Workers)

---

## Contexto

El ADR 0001 definió que `playwright-worker` y `linkedin-worker` usarían **cola / async** por ser lentos y frágiles. Al construir el primer worker, montar la infraestructura de cola (broker, correlación request/response, reintentos) es un esfuerzo grande y no aporta valor inmediato para validar el patrón Core/Worker.

Además, la interfaz de dominio `SearchProvider.search(query)` es **síncrona**.

## Decisión

El primer `playwright-worker` se implementa con **transporte REST síncrono**, como paso transitorio:

- El worker expone `POST /search` y `GET /health`.
- El Core lo consume con `RemoteSearchProvider` (adapter en `infrastructure/`), que implementa `SearchProvider`. Se activa cuando `prospector.search.worker.url` está seteado; si no, cae al `StubSearchProvider`.
- Los fallos del worker se traducen a `ProviderError` — el dominio no se entera del transporte.

El objetivo de arquitectura sigue siendo la **cola async** para este worker (ADR 0001, `architecture.md`). Migrar a cola no debe requerir tocar el dominio: solo se reemplaza el adapter en `infrastructure/`.

## Consecuencias

Positivas:
- Valida el patrón Core/Worker y `contracts.md` con el mínimo de infra.
- El Core y el dominio quedan intactos ante la futura migración a cola (solo cambia el adapter).

Costos / deuda:
- REST síncrono bloquea al Core mientras el scraping corre (lento/frágil). Aceptable en MVP, no en producción.
- Sin reintentos, rate limiting ni backpressure hasta migrar a cola. Registrado en `PENDING.md`.

## Alternativas consideradas

- **Cola async desde el día 1:** fiel al ADR 0001, pero infra pesada antes de validar el patrón.
- **Todo en el Core (scraping en Java):** rompe la decisión de aislar el scraping en Node; se descartó.
