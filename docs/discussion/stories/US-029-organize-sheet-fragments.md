---
id: US-029
title: organizar un fragmento de una ficha como información
status: ready            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F07, F11]
milestone: M1b
spec: null
features: []
created: 2026-12-05
---

# US-029 — Organizar un fragmento de una ficha como información

## Historia

**Como** DM
**quiero** seleccionar un fragmento de la descripción, las motivaciones o la parte secreta de una ficha y convertirlo en información
**para** reutilizarlo (vincularlo, marcarlo, revelarlo) sin perder su contexto ni mantener copias

## Contexto

El DM escribe libremente la historia de Valther; después, el párrafo de su chantaje importa también al
gremio y a lo que sabe Aria. Narrativa antes que estructura: se organiza solo cuando sirve. La spec va
precedida de un prototipo de UX (decisión del propietario, 2026-12-05).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la descripción de Valther, cuando selecciono el párrafo de su chantaje y elijo "Convertir en información", entonces se crea una información con ese texto, vinculada a Valther, y la descripción la muestra incrustada en el mismo sitio.
2. Dado ese fragmento, cuando lo vinculo también al Gremio de la Marea, entonces lo consulto desde las dos fichas sin reescribirlo.
3. Dado el fragmento incrustado, cuando edito su texto desde la ficha de Valther o desde la información, entonces el cambio se ve en los dos sitios: hay una sola copia.
4. Dado el fragmento, cuando lo marco como borrador (US-025), entonces la ficha muestra la marca junto al fragmento.
5. Dado un fragmento de la parte secreta, cuando lo convierto, entonces sigue mostrándose dentro de la parte secreta.
6. Dado una ficha con fragmentos organizados, cuando exporto la campaña (US-022), entonces la ficha exportada muestra el texto completo en su sitio y la información existe aparte.

## Alcance

- Convertir una selección de un texto largo de una ficha en información vinculada a ella e incrustada en su sitio.
- Edición del fragmento desde la ficha y desde la información.

## Fuera de alcance

- Iconos por párrafo y atajos de canon, borrador y creencia (`roadmap.md` §4).
- Que la IA proponga cómo organizar el texto (M4).
- Deshacer la organización: se decide tras el prototipo.
- Organizar fragmentos de una información o de un acontecimiento.

## Notas y preguntas abiertas

- **2026-12-13 (decisión del propietario):** la spec `fragment-organization` pasa de M1a a M1b, antes de `session-preparation`.
- Necesita un editor de textos largos que admita incrustaciones; se elige en la spec de información.

## Supuestos introducidos por el agente

- Textos que admiten fragmentos: descripción, motivaciones y parte secreta.
- Criterio 5 (el fragmento sigue dentro de la parte secreta) y criterio 6 (exportación con el texto completo en su sitio).
