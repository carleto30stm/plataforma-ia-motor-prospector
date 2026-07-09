# Contracts

> Interfaces de proveedor de la plataforma.
>
> Estas interfaces **pertenecen al dominio**. La infraestructura las implementa; el dominio nunca depende de una implementación concreta.
>
> Ningún Engine instancia un proveedor directamente. Cualquier proveedor debe poder reemplazarse sin tocar el dominio.
>
> Las firmas son **neutrales al lenguaje** (pseudocódigo). Se materializan en el stack que se elija, respetando estos contratos.
>
> Ver capas y dirección de dependencias en `architecture.md`.

---

# Reglas comunes a todos los contratos

- Ningún tipo de un SDK de proveedor aparece en la firma. Solo tipos del dominio.
- Los errores son explícitos: un fallo del proveedor nunca se filtra como excepción propietaria; se traduce a un error del dominio (`ProviderError`).
- Toda salida que alimente una conclusión conserva su **origen** (trazabilidad para explicabilidad).
- Las operaciones se diseñan para ser reintentables; el que llama decide la política de reintento.

```text
ProviderError:
    provider   : string        # identificador lógico, no la marca
    code       : ErrorCode      # TIMEOUT | RATE_LIMIT | INVALID_INPUT | UNAVAILABLE | UNKNOWN
    message    : string
    retryable  : boolean
```

---

# DocumentParser

Usado por: **Ingestion Engine**.

Convierte un documento crudo en contenido normalizado. No interpreta el negocio.

```text
interface DocumentParser:
    supports(type: DocumentType) -> boolean
    parse(document: RawDocument) -> ParsedDocument

DocumentType = MARKDOWN | PDF | HTML | PLAIN_TEXT

RawDocument:
    type    : DocumentType
    content : bytes
    source  : SourceRef        # de dónde vino (url, nombre de archivo, ...)

ParsedDocument:
    text     : string          # texto normalizado, listo para el Knowledge Engine
    sections : Section[]        # estructura detectada (opcional)
    source   : SourceRef        # se preserva el origen

SourceRef:
    kind : FILE | URL | UPLOAD
    ref  : string
    date : timestamp
```

---

# OCRProvider

Usado por: **Ingestion Engine**.

Extrae texto de imágenes o documentos escaneados.

```text
interface OCRProvider:
    extractText(image: ImageInput) -> OcrResult

ImageInput:
    content : bytes
    format  : PNG | JPEG | TIFF | PDF_SCAN
    source  : SourceRef

OcrResult:
    text       : string
    confidence : float          # 0..1
    source     : SourceRef
```

---

# EmbeddingProvider

Usado por: **Knowledge Engine**, **Research Engine**.

Genera representaciones vectoriales de texto. El modelo concreto queda oculto.

```text
interface EmbeddingProvider:
    dimension() -> int                       # tamaño del vector que produce
    embed(text: string) -> Vector
    embedBatch(texts: string[]) -> Vector[]  # orden preservado, 1:1 con la entrada

Vector = float[]                             # longitud == dimension()
```

Regla: todos los vectores almacenados juntos deben provenir de un proveedor con la misma `dimension()`. Cambiar de proveedor implica reindexar.

---

# VectorStore

Usado por: **Knowledge Engine**, **Research Engine**.

Almacena y recupera contenido por similitud. Siempre acotado a un `Workspace`.

```text
interface VectorStore:
    upsert(namespace: Namespace, records: VectorRecord[]) -> void
    query(namespace: Namespace, vector: Vector, topK: int, filter: Filter?) -> SimilarityResult[]
    delete(namespace: Namespace, ids: string[]) -> void

Namespace = WorkspaceId        # aísla el conocimiento por Workspace

VectorRecord:
    id       : string
    vector   : Vector
    metadata : Metadata        # incluye SourceRef para trazabilidad

SimilarityResult:
    id       : string
    score    : float           # 0..1, mayor == más similar
    metadata : Metadata
```

Regla: un `query` nunca cruza `namespace`. El conocimiento de un Workspace no se filtra a otro.

---

# SearchProvider

Usado por: **Discovery Engine**, **Research Engine**.

Busca información en fuentes externas (buscadores, mapas, directorios, redes).

```text
interface SearchProvider:
    supports(kind: SearchKind) -> boolean
    search(query: SearchQuery) -> SearchResult[]

SearchKind = WEB | MAPS | DIRECTORY | SOCIAL

SearchQuery:
    kind     : SearchKind
    terms    : string
    location : string?         # opcional (geográfico)
    limit    : int

SearchResult:
    title    : string
    url      : string
    snippet  : string
    source   : SourceRef        # fuente + fecha, para convertir en Evidence
    metadata : Map<string,string>  # datos crudos adicionales del proveedor (ej. rubro, teléfono)
                                    # sin taxonomía propia; vacío si el proveedor no los da
```

Nota: `SearchProvider` no decide si algo es un buen prospecto. Discovery lo usa para **encontrar** empresas; Research lo usa para **investigarlas**. El juicio vive en Reasoning/Scoring.

Nota sobre `metadata`: es una vía de escape para datos baratos que un proveedor ya trae en la misma respuesta (ej. Google Places: `types`, `nationalPhoneNumber`) y que no vale la pena pagarle a un LLM para redescubrir. No tiene estructura propia — cada Engine que la use decide qué hacer con las claves que reconozca e ignora el resto.

---

# LLMProvider

Usado por: **Knowledge Engine**, **Reasoning Engine**, **Outreach Engine**.

Razonamiento y generación de lenguaje. El modelo concreto (Claude, GPT, Gemini, Llama, ...) queda oculto detrás de la interfaz.

```text
interface LLMProvider:
    complete(request: LlmRequest) -> LlmResponse

LlmRequest:
    instructions : string          # el prompt; NUNCA contiene reglas de negocio ocultas
    context      : ContextBlock[]   # conocimiento y evidencia recuperados
    schema       : OutputSchema?    # si se pide salida estructurada
    parameters   : LlmParameters

ContextBlock:
    content : string
    source  : SourceRef             # para poder citar evidencia en la salida

LlmParameters:
    temperature : float
    maxTokens   : int

LlmResponse:
    content    : string             # texto libre, o
    structured : object?            # objeto validado contra `schema` si se pidió
    usage      : Usage              # tokens de entrada/salida (medible)
    confidence : float?             # cuando el modelo puede expresarla
```

Reglas:

- El prompt guía el razonamiento; **nunca implementa reglas de negocio** (viven en el dominio).
- Cuando se pide `schema`, la aplicación **valida** la salida antes de usarla. Nunca se confía a ciegas.
- Toda conclusión generada debe poder responder: por qué, con qué evidencia, con qué confianza.

---

# Fuera de alcance de los contratos

Estas interfaces cubren la frontera con proveedores externos.

No definen:

- La lógica de cada Engine (vive en `engines.md` y el dominio).
- Cómo se construye el contexto ni cómo se recupera (responsabilidad del AI Engineer / Knowledge Engine).
- El algoritmo de scoring (vive en el Scoring Engine).

Los contratos son la puerta. El valor sigue siendo el conocimiento y el razonamiento detrás de ella.
