---
id: US-024
title: importar ficheros Markdown sueltos como información
status: ready            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F12, F07]
milestone: M1b
spec: null
features: []
created: 2026-12-02
---

# US-024 — Importar ficheros Markdown sueltos como información

## Historia

**Como** DM
**quiero** importar uno o varios ficheros Markdown como información de la campaña
**para** traer material que ya tengo (apuntes, lore de un mundo existente) a medida que lo necesito

## Contexto

El público dirige aventuras propias en mundos existentes y ya tiene notas en otros sitios. Importarlas
como información, y convertir después las relevantes en entidades (US-015), evita copiar y pegar.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado tres ficheros `.md`, cuando los importo en una campaña, entonces se crean tres informaciones con el título del primer encabezado o, si no hay, el nombre del fichero.
2. Dado un fichero con formato Markdown, entonces la información conserva títulos, listas, negritas y enlaces.
3. Dado un fichero con imágenes enlazadas que no se incluyen en la importación, entonces la información se crea y la app me indica qué imágenes faltan.
4. Dado un fichero que no es Markdown ni texto, entonces la app lo omite y me indica cuál.
5. Dado información importada, entonces no se crean vínculos ni entidades automáticamente.

## Alcance

- Importar uno o varios ficheros `.md` o `.txt` como información.

## Fuera de alcance

- Detectar entidades o vínculos en el texto importado.
- Importar PDFs, Word u otros formatos.
- Importar carpetas completas con su estructura.

## Notas y preguntas abiertas

- **2026-12-13 (decisión del propietario):** pasa de `m1a-should` (M1a) a M1b, spec `fragment-organization`, recortable. El formato v2 y su
  guía para IA cubren parte de la necesidad.
