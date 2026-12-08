---
id: US-022
title: exportar mi campaña completa a Markdown
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F12]
milestone: M1a
spec: "013"
features: []
created: 2026-12-02
---

# US-022 — Exportar mi campaña completa a Markdown

## Historia

**Como** DM
**quiero** exportar toda la campaña a ficheros Markdown con sus imágenes
**para** tener una copia de seguridad legible y no depender de la app

## Contexto

Principio "sin dependencia": los datos del DM son suyos. Un DM confía más en la app si puede sacar
todo en un formato que lee cualquier editor.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña, cuando la exporto, entonces obtengo un único fichero `.zip` que contiene un fichero Markdown por entidad e información, y una carpeta con las imágenes.
2. Dado el contenido exportado, entonces cada fichero tiene el nombre de la entidad legible y, al principio, sus datos estructurados (identificador estable, tipo, campos) en formato legible.
3. Dado una información con `@Elira`, entonces en el Markdown exportado la mención es un enlace al fichero de Elira.
4. Dado una entidad con parte secreta, entonces la parte secreta se exporta en una sección propia identificada como secreta.
5. Dado el fichero exportado, cuando lo abro con un editor de Markdown cualquiera, entonces puedo leer y navegar el contenido sin la app.
6. Dado un bloque de conocimiento común asignado a un PJ (US-027), entonces la exportación incluye el bloque, a quién está asignado y el texto que el PJ ya conoce.

## Alcance

- Exportación completa de la campaña: entidades, información, vínculos, conocimiento de los personajes e imágenes.
- Identificadores estables que permiten reimportar sin pérdidas (US-023).

## Fuera de alcance

- Exportación parcial (`roadmap.md` §5).
- Formatos distintos de Markdown (PDF, Word, JSON público).
- Exportación automática o programada.

## Notas y preguntas abiertas

- El formato exacto (estructura de carpetas, cabecera YAML) se fija en la spec y será estable: es un contrato con el usuario.
