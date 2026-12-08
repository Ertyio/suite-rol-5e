---
id: US-023
title: importar una campaña exportada
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F12]
milestone: M1a
spec: "013"
features: []
created: 2026-12-02
---

# US-023 — Importar una campaña exportada

## Historia

**Como** DM
**quiero** importar un fichero exportado por la app y recuperar la campaña tal como estaba
**para** restaurar una copia de seguridad, moverla a otro ordenador o compartirla con otro DM

## Contexto

La exportación solo da confianza si se puede volver atrás. También es la forma de pasar material
entre campañas o DMs mientras no exista una biblioteca compartida.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado un fichero exportado de la campaña "La Costa Rota", cuando lo importo, entonces se crea una campaña nueva con todas sus entidades, información, vínculos, conocimiento de los personajes e imágenes.
2. Dado la campaña importada, entonces exportarla de nuevo produce el mismo contenido que el fichero original.
3. Dado que ya existe una campaña con ese nombre, cuando importo, entonces la nueva se crea con un nombre distinto (p. ej. "La Costa Rota (importada)") sin tocar la existente.
4. Dado un fichero que no es una exportación válida o está dañado, cuando lo importo, entonces la app no crea nada y me explica el problema.
5. Dado un fichero exportado y editado a mano en un editor de Markdown, cuando lo importo, entonces se aplican los cambios de texto; si algo no se puede interpretar, la app me indica qué fichero y qué línea.

## Alcance

- Importación completa como campaña nueva, sin pérdidas.
- Validación y mensajes de error comprensibles.

## Fuera de alcance

- Fusionar una importación con una campaña existente.
- Importar desde otras herramientas (World Anvil, Kanka, Obsidian…) con su formato propio.

## Notas y preguntas abiertas

- Ninguna.
