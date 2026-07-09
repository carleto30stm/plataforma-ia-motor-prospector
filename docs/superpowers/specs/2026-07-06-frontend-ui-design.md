# Spec — Frontend UI v1 (React)

Fecha: 2026-07-06
Estado: aprobada en brainstorming (pendiente de review final del usuario)

## Contexto y objetivo

Primera UI de la plataforma, en `frontend/` (hoy vacía). Cubre **solo lo que el backend
soporta hoy**, funcionando de verdad contra la API:

crear workspace → subir conocimiento → ver/confirmar el ICP generado → correr la
prospección → explorar resultados explicables (muchas empresas por corrida) + historial.

Reglas de `.ai/frontend.md` que gobiernan todo: nunca un score pelado; evidencia y
confianza nunca se descartan; el orden del journey es un principio de producto; la UI no
contiene lógica de negocio; terminología del glosario (Knowledge, Evidence, Hypothesis,
Affinity, Prospect).

## Stack

- Vite + React 18 + TypeScript + **Tailwind v4** + React Router.
- Sin librería de estado ni de data-fetching: cliente `api.ts` con `fetch` y tipos TS que
  espejan los contratos JSON del backend.
- Proxy de dev de Vite: `/api` → `http://localhost:8080`.
- Tests: Vitest + Testing Library.

## Identidad visual — "expediente industrial"

La plataforma produce dossiers de inteligencia sobre fábricas; la estética sale de ese mundo.

Tokens (tema Tailwind):

| Token | Hex | Uso |
|---|---|---|
| `paper` | `#F2F4F5` | fondo |
| `ink` | `#212629` | texto |
| `steel` | `#0E5460` | primario: sidebar, acciones, confianza alta |
| `amber` | `#DB8B2D` | prioridad alta, confianza media, señales |
| `mist` | `#C8D0D3` | bordes, divisores |

- Tipografía: **Archivo** (Expanded/Black) para títulos y el número de afinidad;
  **IBM Plex Sans** para cuerpo; **IBM Plex Mono** para toda cita de evidencia
  (distinción visual instantánea: mono = dato observado, sans = conclusión del sistema).
  Fuentes via Fontsource (self-hosted, sin CDN).
- Confianza SIEMPRE con etiqueta de texto además del color (Alta = steel, Media = amber,
  Baja = gris).
- **Elemento firma**: el score que se arma — la afinidad se muestra en toda la app como
  suma de contribuciones (`84 = 30 + 30 + 24`), cada una anclada a su evidencia citada en
  mono con fuente y fecha. Es la regla de explicabilidad hecha diseño.
- Piso de calidad: responsive hasta mobile, focus visible, `prefers-reduced-motion` respetado.

## Navegación

Sidebar por workspace (elección del usuario para soportar muchas empresas + historial),
con las secciones en el orden del journey y **gating**: cada sección se habilita al
completar la anterior. El gating es de UX (guía), la regla de negocio vive en el backend.

```
┌──────────┬──────────────────────────────┐
│ Workspace│  [contenido de la sección]   │
│  ────────│                              │
│ ① Conoci-│                              │
│   miento │                              │
│ ② Entendi│                              │
│   miento │                              │
│ ③ Prospec│                              │
│   ción   │                              │
└──────────┴──────────────────────────────┘
```

## Páginas y datos

### `/` — Workspaces
- Crear workspace (owner, name) → `POST /api/workspaces`.
- Listar existentes → `GET /api/workspaces` ⚠️ **requiere agregado backend** (ver abajo).
- Entrar → navega a `/w/:id/knowledge`.

### `/w/:id/knowledge` — Conocimiento
- Editor de documentos: agregar N documentos (nombre + contenido markdown/texto pegado o
  archivo .md/.txt leído en el cliente). Persisten en `localStorage` por workspace hasta
  correr la prospección (el backend persiste la KnowledgeBase al ingerir).
- Botón "Analizar conocimiento" → `POST /api/workspaces/{id}/understand`.

### `/w/:id/understanding` — Entendimiento
- Muestra el `IdealCustomerProfile` devuelto: industrias, buyer personas, pains,
  señales de afinidad, **geografía y tamaño objetivo** (firmographics).
- El ICP devuelto se cachea en `localStorage` junto a los documentos: recargar la página
  no obliga a re-analizar (re-analizar es explícito, con botón).
- CTA: "Confirmar y prospectar" (habilita sección ③). No hay endpoint de confirmación:
  la confirmación es un flag de UX en `localStorage` por workspace, para validar el
  entendimiento antes de gastar en búsqueda. El backend no la exige.

### `/w/:id/runs` — Prospección
- Historial → `GET /api/workspaces/{id}/prospects` (RunSummary: id, fecha, # empresas).
- "Nueva corrida" → `POST /api/workspaces/{id}/prospects` con los documentos del paso ①.
  Es un request largo (minutos, LLM + búsqueda): estado "corriendo…" con indicador
  indeterminado, aviso de no cerrar la pestaña, y timeout de cliente generoso (10 min).
- Vacío: "Todavía no hay corridas" + CTA según el estado del journey.

### `/w/:id/runs/:runId` — Resultados (muchas empresas)
- `GET /api/workspaces/{id}/prospects/{runId}` → tabla rankeada por afinidad.
- Columnas: Afinidad (número grande), Empresa, Ubicación, Prioridad, Confianza.
- Filtros: prioridad, confianza, búsqueda por nombre/ubicación. Orden client-side.
- Renderizado directo hasta ~500 filas (sin virtualización; se agrega si duele).
- Header de la corrida: fecha, ICP usado (resumen colapsable), # empresas.

### `/w/:id/runs/:runId/companies/:index` — Expediente (detalle, opción C)
- La empresa se identifica por índice dentro de la corrida (el dominio no tiene company id).
- Secciones: identidad (nombre, web, ubicación) → afinidad con el **score-que-se-arma**
  (cada `ScoreContribution` con hipótesis, confianza, puntos, # evidencias) → hipótesis
  con sus evidencias citadas → perfil investigado (`CompanyProfile.attributes` con
  evidencia por atributo) → explicación del razonamiento (`ReasoningSession.explanation`).
- Navegación anterior/siguiente empresa sin volver a la tabla.

## Tipos TS (espejo de la API)

`Workspace`, `DocumentInput`, `IdealCustomerProfile` (+ `Industry`, `BuyerPersona`,
`Pain`, `CompanySizeRange`), `ProspectingRun`, `ProspectingResult`, `ProspectAssessment`,
`Company`, `CompanyProfile`, `CompanyAttribute`, `ReasoningSession`, `Hypothesis`,
`Evidence`, `SourceRef`, `Affinity`, `ScoreContribution`, `RunSummary`.
Nota: `companySize` llega como `CompanySizeRange | null` (Optional de Java serializado).

## Manejo de errores y vacíos

- Errores HTTP: mensaje concreto de qué falló + botón reintentar. Sin jerga interna.
- El POST largo distingue: corriendo / falló (con causa si el backend la da) / listo.
- Estados vacíos siempre dirigen la próxima acción.
- La UI nunca recalcula ni redondea scores/confianzas: presenta lo que la API devuelve.

## Testing

- `AffinityBreakdown` renderiza todas las contribuciones con puntos y confianza.
- Filtros de la tabla de resultados filtran por prioridad/confianza.
- Gating del sidebar: sin ICP confirmado, Prospección deshabilitada.

## Agregado backend requerido (mínimo)

`GET /api/workspaces` (listado). Un método `findAll()` en `WorkspaceRepository`
(dominio) + implementación JDBC + endpoint en `WorkspaceController`. Sin tocar engines.

## Fuera de alcance v1 (documentado en PENDING.md)

Favoritos / elevar a `Prospect`, `OutreachStrategy`, export CRM, autenticación,
virtualización de tabla, i18n (UI en español rioplatense directamente).
