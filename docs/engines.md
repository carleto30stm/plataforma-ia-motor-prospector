# Engines

> Este documento describe los motores principales que componen la plataforma.
>
> Un Engine representa una capacidad del sistema con una única responsabilidad.
>
> Los Engines colaboran entre sí para transformar información en conocimiento accionable.
>
> Ningún Engine depende de una tecnología específica ni de un proveedor de IA.

---

# Flujo General

```text
Raw Documents
    │
    ▼
Ingestion Engine
    │
    ▼
KnowledgeBase
    │
    ▼
Knowledge Engine
    │
    ▼
Ideal Customer Profile
    │
    ▼
Discovery Engine
    │
    ▼
Candidate Companies
    │
    ▼
Research Engine
    │
    ▼
ResearchReport ──▶ Evidence
    │
    ▼
Company Profile
    │
    ▼
Reasoning Engine  (Reasoning Session)
    │
    ▼
Hypotheses
    │
    ▼
Scoring Engine
    │
    ▼
Affinity
    │
    ▼
Prospects  (decisión del usuario)
    │
    ▼
Outreach Engine
```

Cada Engine agrega conocimiento al resultado anterior.

Ningún Engine reemplaza la información recibida.

---

# Ingestion Engine

## Propósito

Convertir los documentos crudos del usuario en contenido normalizado y utilizable.

Es el primer paso de toda la plataforma.

No interpreta el negocio. Solo extrae, limpia y normaliza.

Su salida conforma la KnowledgeBase: el conocimiento fuente, inmutable.

## Entradas

- Markdown
- PDF
- Sitios web
- Imágenes (OCR)
- Documentación

## Salidas

- Contenido normalizado
- Texto extraído
- Metadatos de origen
- KnowledgeBase (conocimiento fuente)

---

# Knowledge Engine

## Propósito

Comprender el negocio del usuario.

Toma el conocimiento fuente normalizado por el Ingestion Engine y lo transforma en una representación estructurada que puede ser utilizada por el resto del sistema.

## Entradas

- KnowledgeBase (contenido normalizado por el Ingestion Engine)

## Salidas

- Perfil del producto
- Problemas que resuelve
- Buyer Personas
- Industrias objetivo
- Geografía y tamaño de empresa objetivo (firmographics)
- Señales de afinidad
- Base de conocimiento estructurada

---

# Discovery Engine

## Propósito

Encontrar empresas potencialmente compatibles con el perfil generado por el Knowledge Engine.

No determina si una empresa es un buen prospecto.

Únicamente construye un conjunto inicial de candidatos.

## Posibles fuentes

- Google
- Google Maps
- Directorios empresariales
- Cámaras industriales
- LinkedIn
- Bases públicas

## Salidas

- Lista de empresas candidatas

---

# Research Engine

## Propósito

Investigar cada empresa candidata.

Obtiene toda la información pública disponible para enriquecer el perfil de la empresa.

## Fuentes

- Sitio web
- Redes sociales
- Google Maps
- Noticias
- Ofertas laborales
- Documentación pública

## Salidas

- ResearchReport (resumen, metadatos, fuentes, fecha, contenido)
- Evidence (contenida en el ResearchReport)
- CompanyProfile (características estructuradas de la empresa)

---

# Reasoning Engine

## Propósito

Comparar el conocimiento del producto con la información obtenida sobre una empresa.

Genera hipótesis sobre el nivel de compatibilidad entre ambos.

No calcula puntajes.

Razona.

## Reasoning Session

El razonamiento vive en una Reasoning Session.

Toma como entrada un Ideal Customer Profile y un Company Profile.

Produce hipótesis, y con ellas el material para la afinidad y su explicación.

## Ejemplos

- Esta empresa probablemente fabrica internamente.
- Es probable que utilice materias primas.
- Podría sufrir problemas de trazabilidad.
- Podría beneficiarse del control de producción.

## Salidas

- Hipótesis
- Explicaciones
- Nivel de confianza

---

# Scoring Engine

## Propósito

Transformar las hipótesis generadas por el Reasoning Engine en un modelo cuantitativo.

Su función es priorizar empresas.

Nunca reemplaza el razonamiento.

## Considera

- Afinidad por industria
- Evidencias encontradas
- Señales positivas
- Señales negativas
- Nivel de confianza
- Calidad de la información disponible

## Salidas

- Affinity Score
- Prioridad
- Justificación

---

# Outreach Engine

## Propósito

Generar recomendaciones para el primer contacto comercial.

No automatiza ventas.

Sugiere la mejor estrategia inicial según el perfil del prospecto.

## Puede generar

- Primer correo
- Primer mensaje de LinkedIn
- Llamado sugerido
- Guion para una demo
- Preguntas recomendadas

## Salidas

- Estrategia de contacto
- Mensaje inicial
- Argumentos comerciales

---

# Memoria

Cada Engine puede utilizar información generada por Engines anteriores.

Sin embargo, ningún Engine debe modificar el conocimiento original del usuario.

Toda información derivada debe mantenerse separada del conocimiento fuente.

---

# Independencia

Cada Engine debe poder evolucionar de manera independiente.

Debe ser posible reemplazar un Engine sin afectar el comportamiento general de la plataforma.

Ejemplos:

- Cambiar el proveedor de búsqueda.
- Cambiar el modelo de IA.
- Cambiar el algoritmo de scoring.

---

# Filosofía

Los Engines no generan valor por separado.

El valor surge de la colaboración entre ellos.

Cada Engine responde una única pregunta:

Ingestion Engine

> ¿Qué dice, en texto limpio, lo que aportó el usuario?

Knowledge Engine

> ¿Qué vende el usuario?

Discovery Engine

> ¿Qué empresas podrían necesitarlo?

Research Engine

> ¿Qué sabemos realmente sobre esas empresas?

Reasoning Engine

> ¿Qué problemas probablemente tenga esta empresa?

Scoring Engine

> ¿Qué tan compatible es con la solución?

Outreach Engine

> ¿Cómo deberíamos iniciar la conversación?