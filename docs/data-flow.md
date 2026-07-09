# Data Flow

> Cómo se mueve la información a través de la plataforma.
>
> Cada etapa agrega conocimiento derivado. Ninguna reemplaza el conocimiento fuente.

```text
Raw Documents
    │  Ingestion Engine
    ▼
KnowledgeBase                (fuente, inmutable)
    │  Knowledge Engine
    ▼
Product · Pain · BuyerPersona · Industry
    │
    ▼
Ideal Customer Profile
    │  Discovery Engine
    ▼
Company                      (identidad cruda)
    │  Research Engine
    ▼
ResearchReport ──▶ Evidence
    │
    ▼
Company Profile              (características investigadas)
    │  Reasoning Engine (Reasoning Session)
    ▼
Hypothesis · Signal
    │  Scoring Engine
    ▼
Affinity                     (cálculo)
    │  decisión del usuario
    ▼
Prospect
    │  Outreach Engine
    ▼
Outreach Strategy
```

El conocimiento fuente (`KnowledgeBase`) nunca se modifica.

Cada artefacto posterior es conocimiento derivado y conserva la trazabilidad hasta su evidencia.
