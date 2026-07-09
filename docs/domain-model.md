# Domain Model

> Este documento define el dominio de la plataforma.
>
> El dominio manda. La tecnología es reemplazable; el dominio no.
>
> Cada entidad responde una única pregunta del negocio.
>
> Toda conclusión debe ser trazable hasta su evidencia.

---

# Principios del modelo

**Conocimiento fuente vs. conocimiento derivado.**

El conocimiento que aporta el usuario es **fuente** y es **inmutable**.

Todo lo que la plataforma genera es **derivado** y vive separado del original.

Ningún Engine modifica el conocimiento fuente. Solo produce conocimiento derivado.

**Cálculo vs. decisión.**

`Affinity` es un cálculo. Lo produce el sistema.

`Prospect` es una decisión. La toma el usuario.

La plataforma recomienda. Nunca decide por el usuario.

**Trazabilidad.**

Toda `Hypothesis`, `Signal` y `Affinity` debe poder reconstruirse hasta la `Evidence` que la sostiene.

Nada opaco.

---

# Mapa de entidades por ciclo de vida

```text
Workspace
    │
    ▼
KnowledgeBase                (fuente, inmutable)
    │
    ▼  Knowledge Engine
Product · Pain · BuyerPersona · Industry
    │
    ▼
IdealCustomerProfile
    │
    ▼  Discovery Engine
Company                      (identidad cruda)
    │
    ▼  Research Engine
ResearchReport ── contiene ──▶ Evidence
    │
    ▼
CompanyProfile               (características investigadas)
    │
    ▼  Reasoning Engine
ReasoningSession ── produce ──▶ Hypothesis · Signal
    │
    ▼  Scoring Engine
Affinity                     (cálculo + justificación)
    │
    ▼  decisión del usuario
Prospect
    │
    ▼  Outreach Engine
OutreachStrategy
```

---

# Entidades

## Workspace

**Pregunta:** ¿De quién es este análisis?

Contenedor raíz. Aísla el conocimiento y los resultados de un usuario o cliente.

| Atributo | Descripción |
|---|---|
| id | Identificador único |
| owner | Usuario o cuenta dueña |
| name | Nombre del análisis |

Relaciones: un `Workspace` tiene una `KnowledgeBase` y muchas `Company`.

---

## KnowledgeBase — conocimiento fuente

**Pregunta:** ¿Qué sabe la plataforma del negocio del usuario?

Conocimiento **fuente**. **Inmutable**. Pertenece al usuario.

La plataforma nunca lo modifica: solo lo lee para generar conocimiento derivado.

| Atributo | Descripción |
|---|---|
| documents | Markdown, PDF, sitios web, FAQs, casos de éxito |
| raw content | Contenido original sin transformar |
| sources | Origen de cada documento |

---

## Conocimiento derivado — salida del Knowledge Engine

Generado a partir de la `KnowledgeBase`. Vive separado del conocimiento fuente.

### Product

**Pregunta:** ¿Qué vende el usuario?

Producto o servicio, con lo que lo caracteriza.

### Pain

**Pregunta:** ¿Qué problema resuelve?

Dolor o necesidad que el producto atiende.

### BuyerPersona

**Pregunta:** ¿Quién compra?

Perfil de la persona o rol que decide la compra.

### Industry

**Pregunta:** ¿En qué industrias?

Sectores objetivo donde el producto tiene sentido.

### IdealCustomerProfile

**Pregunta:** ¿Cómo es la empresa ideal?

Síntesis del conocimiento derivado en un perfil objetivo.

Es la salida del Knowledge Engine y la entrada de Discovery y Reasoning.

| Atributo | Descripción |
|---|---|
| target industries | Industrias donde encaja |
| buyer personas | Perfiles de comprador |
| pains addressed | Dolores que resuelve el producto |
| affinity signals | Señales que indican compatibilidad |
| target locations | Geografía objetivo (país, región, ciudad) |
| company size | Rango ideal de empleados (opcional, si el conocimiento lo define) |

Reglas de uso de los firmographics:

- La geografía **guía las queries** de Discovery (dónde buscar).
- El tamaño de empresa **nunca es un filtro duro** en Discovery: ninguna fuente lo da de
  forma confiable por adelantado. Se estima en Research a partir de evidencia, se expresa
  como hipótesis con confianza en Reasoning y se pondera en Scoring.

---

## Company — identidad cruda

**Pregunta:** ¿Qué empresa candidata encontramos?

La produce Discovery. Es solo identidad, sin juicio ni investigación.

Se mantiene **limpia**: nunca se ensucia con datos de investigación.

| Atributo | Descripción |
|---|---|
| name | Nombre |
| website | Sitio web |
| location | Ubicación |

Relaciones: pertenece a un `Workspace`. Puede tener uno o más `ResearchReport`.

---

## ResearchReport

**Pregunta:** ¿Qué encontramos al investigar esta empresa?

Artefacto que produce Research. Research entrega **más** que evidencia: entrega un informe.

Contiene y da origen a la `Evidence`.

| Atributo | Descripción |
|---|---|
| summary | Resumen de lo investigado |
| metadata | Metadatos del reporte |
| sources | Fuentes consultadas |
| date | Fecha de la investigación |
| content | Contenido recopilado |
| evidence | Colección de `Evidence` extraída |

Una `Company` puede tener varios `ResearchReport` a lo largo del tiempo (historial).

---

## Evidence

**Pregunta:** ¿Qué sabemos, y de qué fuente?

Información obtenida de fuentes externas que respalda una hipótesis.

**Inmutable.** Siempre conserva su origen.

| Atributo | Descripción |
|---|---|
| content | El dato observado |
| source | De dónde salió |
| date | Cuándo se obtuvo |

Pertenece a un `ResearchReport`. Sostiene `Signal` e `Hypothesis`.

---

## CompanyProfile — características investigadas

**Pregunta:** ¿Qué sabemos realmente de esta empresa?

Representación estructurada de la empresa, derivada del `ResearchReport`.

Separa las características investigadas de la identidad cruda de `Company`.

| Atributo | Descripción |
|---|---|
| products | Qué produce o vende |
| employees | Tamaño / personal |
| production | Si fabrica y cómo |
| distributors | Canales de distribución |
| raw materials | Materias primas que utiliza |
| processes | Procesos de fabricación |
| certifications | Certificaciones |
| ... | Otras características detectadas |

Cada atributo debe ser trazable a la `Evidence` que lo respalda.

---

## Signal

**Pregunta:** ¿Qué indicio aumenta o disminuye la afinidad?

Indicio derivado de la `Evidence` o del `CompanyProfile`.

Ejemplos: tiene planta industrial, habla de producción, publica procesos de fabricación.

| Atributo | Descripción |
|---|---|
| description | Qué indica |
| direction | Suma o resta afinidad |
| evidence | Evidencia que lo respalda |

---

## ReasoningSession

**Pregunta:** ¿Dónde vive el razonamiento?

Es el corazón de la plataforma: todo gira alrededor de `Knowledge → Reasoning`.

Compara el perfil ideal con lo investigado sobre una empresa y produce hipótesis explicables.

**Entrada:**

`IdealCustomerProfile` + `CompanyProfile`

**Produce:**

`Hypothesis` → `Affinity` → `Explanation`

| Atributo | Descripción |
|---|---|
| input.icp | Perfil ideal usado |
| input.companyProfile | Perfil investigado usado |
| hypotheses | Hipótesis generadas |
| explanation | Explicación del razonamiento |

No inventa reglas: razona sobre evidencia.

---

## Hypothesis

**Pregunta:** ¿Qué concluimos, y con cuánta confianza?

Conclusión generada por el sistema a partir del conocimiento y la evidencia.

| Atributo | Descripción |
|---|---|
| statement | La conclusión |
| confidence | Nivel de confianza |
| evidence | Evidencias que la sostienen |

Sin evidencia, se trata como incertidumbre, no como hecho.

---

## Affinity — cálculo

**Pregunta:** ¿Qué tan compatible es esta empresa con la solución?

Valor cuantitativo que representa la compatibilidad estimada.

Es un **cálculo**, no una decisión. Lo produce el Scoring Engine a partir de hipótesis y señales.

Nunca es una caja negra: cada punto se reconstruye desde la evidencia.

| Atributo | Descripción |
|---|---|
| score | Valor de afinidad |
| justification | Por qué ese valor |
| confidence | Confianza del cálculo |
| signals | Señales consideradas |

---

## Prospect — decisión

**Pregunta:** ¿A qué empresa vale la pena contactar?

Una `Company` que se eleva a candidato real para el contacto comercial.

Es una **decisión**, no un cálculo. La toma el usuario, apoyado en la `Affinity` y su justificación.

| Atributo | Descripción |
|---|---|
| company | Empresa elegida |
| affinity | Afinidad que respaldó la decisión |
| reasoningSession | Razonamiento que la justifica |
| status | Estado en el flujo comercial |

---

## OutreachStrategy

**Pregunta:** ¿Cómo iniciamos la conversación?

Recomendación de primer contacto que produce el Outreach Engine para un `Prospect`.

No automatiza la venta: sugiere la mejor estrategia inicial.

| Atributo | Descripción |
|---|---|
| channel | Correo, LinkedIn, llamada, demo |
| message | Mensaje inicial sugerido |
| arguments | Argumentos comerciales |

---

# Relaciones

```text
Workspace 1 ──── 1 KnowledgeBase
Workspace 1 ──── 1 IdealCustomerProfile
Workspace 1 ──── * Company

Company   1 ──── * ResearchReport
ResearchReport 1 ── * Evidence
Company   1 ──── 1 CompanyProfile        (última síntesis investigada)

ReasoningSession  entrada: IdealCustomerProfile + CompanyProfile
ReasoningSession  1 ──── * Hypothesis
ReasoningSession  1 ──── 1 Affinity

Affinity  respalda ──▶ Prospect          (decisión del usuario)
Prospect  1 ──── 1 OutreachStrategy
```

---

# Reglas del dominio

El conocimiento fuente (`KnowledgeBase`) es inmutable.

`Company` no se ensucia: la investigación vive en `ResearchReport` y `CompanyProfile`.

`Evidence` siempre conserva su origen y es inmutable.

`Affinity` es un cálculo reconstruible; `Prospect` es una decisión del usuario.

Toda conclusión se traza hasta su evidencia.

Ningún Engine modifica la salida de otro: solo agrega conocimiento derivado.
