---
id: US-040
title: añadir una relación libre desde una ficha
status: done             # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # 1 memoria narrativa | 2 perspectivas del mundo | 3 asistencia — introduction.md > Niveles de valor
product_features: [F09, F11]
milestone: M1a
spec: "017"
features: []
created: 2026-12-10
---

# US-040 — Añadir una relación libre desde una ficha

## Historia

**Como** DM
**quiero** crear una relación libre desde la ficha que estoy mirando
**para** registrarla en el momento sin perder la ficha de vista

## Contexto

Las relaciones libres se crean en la sección "Relaciones" (spec 009). Desde una ficha, "Añadir en Relaciones" solo
aparece cuando no hay ninguna y lleva a la sección (spec 011 FR-006). El propietario decidió un acceso discreto que
reutiliza el mismo diálogo (doc 49 §4.4) y que abre el diálogo sobre la ficha (doc 51 Q5).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado cualquier ficha, entonces su grupo "Relaciones" tiene siempre un botón discreto "Añadir relación", haya o no
   relaciones.
2. Dado la ficha de Elira, cuando pulso "Añadir relación", entonces se abre sobre la ficha el diálogo de relación libre
   de la sección, con "Desde" puesto en Elira.
3. Dado ese diálogo, cuando guardo, entonces sigo en la ficha de Elira y la relación aparece en su grupo
   "Relaciones"; si cancelo, nada cambia.
4. Dado una ficha, entonces las relaciones libres se siguen editando y borrando en la sección "Relaciones"
   ("Gestionar en Relaciones").

## Alcance

- Botón en el grupo "Relaciones" de todas las fichas (en el PJ, en su pestaña) que abre el diálogo existente.

## Fuera de alcance

- Editar o borrar relaciones libres desde la ficha.
- Un formulario distinto del de la sección.

## Notas y preguntas abiertas

- Decisiones del propietario: doc 49 §4.4 y §9.1; doc 51 Q5.
- Cambia la spec 011 FR-006 y FR-007 ("Añadir en Relaciones").

## Supuestos introducidos por el agente

- El nombre del botón, "Añadir relación", sale del doc 49; su sitio, en el grupo "Relaciones", es del agente.
