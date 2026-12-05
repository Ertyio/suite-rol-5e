---
id: US-018
title: crear relaciones libres entre dos entidades
status: ready            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F11]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-018 — Crear relaciones libres entre dos entidades

## Historia

**Como** DM
**quiero** relacionar dos entidades cualesquiera con una etiqueta de texto, como "hermana de"
**para** registrar lazos que no encajan en los campos de la ficha, sobre todo entre PNJs

## Contexto

Las relaciones tipadas cubren "frecuenta" o "miembro de", pero no "hermana de", "debe dinero a" o
"rival de". Son las que dan vida al grafo social (M1d).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado Elira y el capitán Varo, cuando creo una relación libre con la etiqueta "hermana de" de Elira a Varo, entonces la ficha de Elira muestra "hermana de: Varo".
2. Dado esa relación, cuando indico la etiqueta inversa "hermano de", entonces la ficha de Varo muestra "hermano de: Elira"; si no la indico, la ficha de Varo muestra la misma relación con su etiqueta original y el sentido indicado.
3. Dado una relación libre, cuando la edito o la elimino, entonces el cambio se ve en las dos fichas.
4. Dado que escribo una etiqueta, entonces se me sugieren las etiquetas ya usadas en la campaña.
5. Dado una relación libre, cuando escribo una descripción ("se cartean desde jóvenes; Aldric no sabe que parte de las cartas acaba en el gremio"), entonces se muestra en las dos fichas junto a la relación.
6. Dado cualquier par de tipos de entidad (PNJ-PNJ, PNJ-PJ, organización-organización, PJ-ubicación, información-información…), entonces puedo crear entre ellas una relación libre.

## Alcance

- Relación libre entre dos entidades de M1a, con etiqueta, etiqueta inversa opcional y descripción opcional.

## Fuera de alcance

- Tipos de relación predefinidos o con reglas (`roadmap.md` §5).
- Relaciones entre más de dos entidades.
- Indicar quién conoce una relación: se registra como información y se revela (US-030). Los vínculos no tienen visibilidad (ADR-0015).
- Grafo de relaciones (F22, M1d).

## Notas y preguntas abiertas

- Ninguna.
