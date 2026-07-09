# ADR 0003 — Persistencia: agregados JSON sobre H2 embebido

Fecha: 2026-07-06

Estado: aceptada

## Contexto

El Core era completamente stateless. Había que persistir la cadena calificada
(`Workspace`, `KnowledgeBase` fuente, y el resultado del pipeline: ICP usado +
assessments con reasoning, evidencia y afinidad) sin violar dos reglas de
`architecture.md`:

- El dominio no depende de la tecnología de persistencia.
- La explicabilidad es una restricción: un score sin su cadena de evidencia
  persistida es una caja negra.

## Decisión

1. **Puertos en el dominio/aplicación** (POJOs, sin Spring):
   `WorkspaceRepository`, `KnowledgeBaseRepository`, `ProspectingRunRepository`.
2. **Agregados como documentos JSON.** El dominio es un árbol de records
   inmutables; se serializa con Jackson sin anotaciones y el round-trip es
   exacto. Descartado JPA: mapear la cadena completa serían ~15 entidades
   anotadas sin ningún beneficio de query hoy.
3. **H2 embebido en modo archivo** (`./data/prospector`) vía Spring JDBC.
   Cero infraestructura para desarrollo. Las implementaciones viven en
   `infrastructure/persistence/`.
4. Cada ejecución del pipeline se persiste como un `ProspectingRun` completo,
   **incluyendo el ICP con el que se calculó**: si el conocimiento del usuario
   cambia después, los resultados viejos siguen siendo explicables.

## Consecuencias

- Migrar a Postgres = cambiar datasource + dialecto del upsert (`MERGE` es H2).
  El dominio no se toca.
- No se puede consultar "dentro" del JSON con SQL. Cuando haga falta
  (filtrar por score, buscar por empresa), se promueven columnas o se pasa a
  `jsonb` de Postgres. Hasta entonces, YAGNI.
- `Prospect` (decisión del usuario) todavía no se persiste: llega con el flujo
  "elevar a Prospect" (ver `PENDING.md`).
