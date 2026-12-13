---
id: US-033
title: llevar varias notas en la actitud de un PNJ hacia un PJ
status: draft            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [durante, despues] # [antes, durante, despues] — introduction.md > Los tres momentos del DM
value_level: 1           # 1 memoria narrativa | 2 perspectivas del mundo | 3 asistencia — introduction.md > Niveles de valor
product_features: [F03, F26] # ids de modules.md, p. ej. [F03, F11]
milestone: M1b           # p. ej. M1a (roadmap.md)
spec: null               # p. ej. 003-dice-roller cuando exista
features: []             # p. ej. [tests/acceptance/features/dice/roll.feature]
created: 2026-12-05
---

# US-033 — Llevar varias notas en la actitud de un PNJ hacia un PJ

## Historia

**Como** DM
**quiero** añadir varias notas a la actitud de un PNJ hacia un PJ, en lugar de una sola
**para** ver cómo ha evolucionado la relación y por qué está como está

## Contexto

Surge de las pruebas manuales de la spec 005 (owner, 2026-12-05). Con una sola nota, cada cambio de la
relación sobrescribe el anterior y se pierde el porqué. US-007 dejó fuera el historial de cambios y lo
remitió a F26 (historial narrativo); esta historia es su primer caso concreto.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado que Elira desconfía de Kael con la nota "le pilló mintiendo", cuando añado la nota "le salvó en el
   puerto", entonces las dos notas se ven en la ficha de Elira, de la más reciente a la más antigua.
2. Dado esas notas, cuando abro la ficha de Kael, entonces veo las notas de la actitud de Elira en solo
   lectura.
3. Dado una actitud con notas, cuando cambio el valor a "confía", entonces las notas anteriores se conservan.
4. Dado una nota, cuando la edito o la borro, entonces el cambio afecta solo a esa nota.

## Alcance

- Varias notas por cada par PNJ-PJ, con su orden temporal.
- Editar y borrar cada nota.

## Fuera de alcance

- Registrar automáticamente cada cambio de valor como nota.
- Vincular la nota a una sesión (F14), salvo que se decida al especificarla.

## Notas y preguntas abiertas

- **2026-12-13 (decisión del propietario):** pasa de `m1a-should` (M1a) a M1b, spec `continuity`, con el historial narrativo del PNJ (F26).
- ¿La nota guarda la fecha real, la sesión en que ocurrió, o ambas?
- ¿Qué pasa con las notas al poner la actitud en "Sin indicar"? (En la spec 005, "Sin indicar" pide
  confirmación y borra la actitud con su nota.)

## Supuestos introducidos por el agente

- Prioridad `should`, momentos `durante` y `despues`, y funcionalidades F03 y F26.
- Orden de las notas de la más reciente a la más antigua.
- Los criterios 3 y 4 (conservar notas al cambiar el valor; editar o borrar una nota suelta).
