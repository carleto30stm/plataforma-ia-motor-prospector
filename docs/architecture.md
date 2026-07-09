# Architecture

> Arquitectura núcleo de la plataforma.
>
> La arquitectura organiza responsabilidades, no código.
>
> El dominio manda. La tecnología —frameworks, bases de datos, proveedores de IA— es reemplazable.
>
> Para el flujo de Engines ver `engines.md`. Para el flujo de datos ver `data-flow.md`. Para las entidades ver `domain-model.md`.

---

# Capas

La plataforma se organiza en tres capas. Las dependencias apuntan **siempre hacia adentro**.

```text
┌─────────────────────────────────────────────┐
│  Infraestructura / Proveedores               │  ← reemplazable
│  LLM, Embeddings, Vector, Search, OCR, Parse │
├─────────────────────────────────────────────┤
│  Engines                                     │  ← capacidades
│  Ingestion · Knowledge · Discovery ·         │
│  Research · Reasoning · Scoring · Outreach   │
├─────────────────────────────────────────────┤
│  Dominio                                     │  ← estable, el corazón
│  Entidades, reglas de negocio, interfaces    │
└─────────────────────────────────────────────┘
```

**Dominio.** Entidades y reglas de negocio (`domain-model.md`). No depende de nada externo. Define las interfaces que necesita.

**Engines.** Cada Engine implementa una capacidad y responde una única pregunta. Colaboran sin acoplarse entre sí.

**Infraestructura / Proveedores.** Implementaciones concretas de las interfaces del dominio. Reemplazables sin tocar el dominio.

---

# Dirección de dependencias

Las dependencias apuntan hacia el dominio. Nunca al revés.

La lógica de negocio nunca depende de:

- Frameworks
- Proveedores de IA
- Bases de datos
- APIs externas

La infraestructura depende del dominio. Nunca el dominio de la infraestructura.

Cada dependencia externa se accede a través de una interfaz que **pertenece al dominio**.

---

# Interfaces de proveedor

Ningún Engine instancia un proveedor directamente.

Todos los proveedores se acceden a través de interfaces. El resto de la aplicación nunca sabe qué proveedor hay detrás, y cualquiera puede reemplazarse sin tocar el dominio.

| Interfaz | Responsabilidad | Usada principalmente por |
|---|---|---|
| `DocumentParser` | Parsear documentos (Markdown, PDF, web) | Ingestion |
| `OCRProvider` | Extraer texto de imágenes | Ingestion |
| `EmbeddingProvider` | Generar embeddings | Knowledge, Research |
| `VectorStore` | Almacenar y recuperar por similitud | Knowledge, Research |
| `SearchProvider` | Buscar empresas en fuentes externas | Discovery, Research |
| `LLMProvider` | Razonamiento y generación de lenguaje | Knowledge, Reasoning, Outreach |

Las firmas formales de cada interfaz se definen en `contracts.md`.

---

# Despliegue: Core y Workers

La plataforma se despliega como un **Core** y un conjunto de **Workers**.

```text
┌──────────────── CORE (Spring Boot / Java) ────────────────┐
│  Dominio + Engines                                        │
│  Ingestion · Knowledge · Discovery · Reasoning ·          │
│  Scoring · Outreach                                       │
│  Workspace · Security · Persistence                       │
│  El dueño del conocimiento, el razonamiento y la decisión.│
└───────────────────────────────────────────────────────────┘
        │  habla SOLO a través de las interfaces de contracts.md
        ▼
┌──────────── WORKERS (Node) — infra reemplazable ──────────┐
│  pdf-worker        → DocumentParser · OCRProvider         │
│  playwright-worker → SearchProvider (WEB · MAPS)          │
│  linkedin-worker   → SearchProvider (SOCIAL)              │
└───────────────────────────────────────────────────────────┘
```

**El Core no sabe que los Workers existen.** Ve interfaces de dominio. Un adapter en la capa de infraestructura (ej. `RemotePdfParser implements DocumentParser`) traduce la llamada hacia el Worker. Reemplazar un Worker por otro proveedor no toca el dominio.

## Spring Boot no es el dominio

Spring Boot es la capa de entrega e infraestructura: inyección de dependencias, HTTP, seguridad, persistencia.

El dominio y los Engines son **Java plano (POJOs)**. No llevan anotaciones de framework y se testean sin levantar el contexto de Spring.

Nunca se diseña alrededor de Spring. El dominio permanece independiente del framework.

## Transporte Core ↔ Workers

Transporte **híbrido**, según la naturaleza del Worker:

| Worker | Transporte | Por qué |
|---|---|---|
| `pdf-worker` | REST síncrono | Rápido, request/response. |
| `playwright-worker` | Cola / async | Scraping lento y frágil; jobs con reintentos. |
| `linkedin-worker` | Cola / async | Investigación lenta; jobs con reintentos. |

El transporte es un detalle de infraestructura. El dominio solo conoce la interfaz.

## Organización en carpetas

```text
backend/    → Core (Spring Boot / Java). Dominio, Engines, infra.
frontend/   → UI. Nunca se mezcla con backend.
workers/    → Workers (Node), uno por carpeta. Fuera de backend y frontend.
docs/       → Fuente de verdad.
```

---

# Independencia de Engines

Cada Engine debe poder evolucionar y reemplazarse por separado.

Debe ser posible cambiar el proveedor de búsqueda, el modelo de IA o el algoritmo de scoring sin afectar al resto de la plataforma.

Ningún Engine conoce la implementación interna de otro. Colaboran a través de las entidades del dominio.

---

# Memoria: fuente vs. derivado

El conocimiento fuente (`KnowledgeBase`) es inmutable y pertenece al usuario.

Todo lo que la plataforma genera es conocimiento derivado y vive separado del original.

Un Engine puede leer la salida de Engines anteriores, pero nunca modifica el conocimiento fuente ni la salida de otro Engine. Solo agrega conocimiento derivado.

---

# Explicabilidad como requisito de arquitectura

La explicabilidad no es una feature: es una restricción de arquitectura.

Toda conclusión (`Hypothesis`, `Signal`, `Affinity`) debe conservar, a lo largo de todas las capas, la evidencia y la confianza que la sostienen.

Ninguna capa puede descartar la trazabilidad de un resultado.
