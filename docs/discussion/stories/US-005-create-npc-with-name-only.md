---
id: US-005
title: crear un PNJ solo con su nombre y completarlo después
status: done             # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F03]
milestone: M1a
spec: "004"
features: []
created: 2026-12-02
---

# US-005 — Crear un PNJ solo con su nombre y completarlo después

## Historia

**Como** DM
**quiero** crear un PNJ escribiendo solo su nombre y enriquecer su ficha cuando quiera
**para** registrar personajes sin el coste de rellenar una ficha completa

## Contexto

El DM inventa PNJs constantemente: algunos se quedan en un nombre y otros se convierten en piezas
centrales. La ficha crece con el personaje (enriquecimiento progresivo).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña, cuando creo un PNJ con el nombre "Elira" y nada más, entonces se guarda y puedo encontrarlo (US-019).
2. Dado el PNJ Elira, cuando añado una descripción breve, motivaciones y roles como etiquetas libres ("mercader", "informante"), entonces se muestran en su ficha.
3. Dado un PNJ con roles, cuando escribo un rol nuevo, entonces la app me sugiere los roles ya usados en la campaña, pero acepta cualquiera.
4. Dado una ficha de PNJ, cuando dejo vacío cualquier campo salvo el nombre, entonces la ficha no muestra avisos de "incompleta".
5. Dado que intento guardar un PNJ sin nombre, entonces no se guarda y se me indica que el nombre es obligatorio.
6. Dado que ya existe un PNJ "Elira", cuando creo otro con el mismo nombre, entonces la app me avisa de que ya existe uno y me ofrece abrirlo.
7. Dado ese aviso, si sigo creando el segundo, entonces la app me pide un **distintivo** breve (dónde o cómo lo conocieron, un apodo o algo característico) y no lo crea sin él.
8. Dado dos PNJs "Elira" con distintivo, entonces en las sugerencias de `@`, en la búsqueda y en los listados se muestra el distintivo junto al nombre.

## Alcance

- Campos: nombre (obligatorio), descripción breve, motivaciones, roles (etiquetas libres), retrato (US-016).
- Distintivo obligatorio solo cuando ya existe otra entidad del mismo tipo con el mismo nombre; la regla vale para todas las entidades de M1a.
- Los demás campos del PNJ se cubren en US-006, US-007, US-009, US-010 y US-011.

## Fuera de alcance

- Captura rápida desde la pantalla de sesión con nota de interacción (F04, M1b).
- Última aparición e interacciones de la crónica (M1b).
- Generación de PNJs, con o sin IA.
- Campos personalizados.

## Notas y preguntas abiertas

- Ninguna.
