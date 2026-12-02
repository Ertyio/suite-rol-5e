---
id: ADR-0007
title: Español para documentación de producto y Gherkin; inglés para código y artefactos técnicos
status: accepted
superseded_by: null
date: 2026-12-02
deciders: [propietario del proyecto]
related: [ADR-0006]
---

# ADR-0007 — Política de idiomas

## Contexto

La documentación de producto la escribe y revisa una persona hispanohablante; el código
y los artefactos técnicos los consumen sobre todo agentes y herramientas.

## Decisión

| Contenido | Idioma |
|-----------|--------|
| Nombres de archivos y carpetas | Inglés |
| Código, comentarios, identificadores, mensajes de commit | Inglés |
| `docs/discussion/**` (introducción, glosario, historias, ADRs) | Español |
| `docs/initial-drafts/**`, `docs/didactic/**` | Español |
| `specs/**` (spec, plan, tasks), `docs/reports/**`, `CLAUDE.md` | Inglés |
| Archivos `.feature` | **Gherkin en español** (`# language: es`) |
| Step definitions de los `.feature` | Inglés (el texto del paso en español) |
| Textos de la interfaz | Internacionalizados; idioma inicial por decidir |

El glosario (`docs/discussion/glossary.md`) fija la correspondencia entre cada término
en español y su nombre en código.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| Todo en inglés | Homogéneo | La parte de producto deja de ser cómoda de revisar |
| Gherkin en inglés | Coincide con el código | Los escenarios dejan de ser legibles como "negocio" |

## Consecuencias

- **Positivas:** las especificaciones de comportamiento se revisan en el idioma de quien decide.
- **Negativas / costes asumidos:** los step definitions mezclan texto en español con
  código en inglés; el glosario debe mantenerse al día.
- **Qué cambia para los agentes:** `scripts/check-docs.sh` exige `# language: es` en
  cada `.feature`.

## Fuera de alcance

- Idiomas soportados por la interfaz de la app.
