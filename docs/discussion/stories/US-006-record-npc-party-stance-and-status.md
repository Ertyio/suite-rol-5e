---
id: US-006
title: registrar la relación de un PNJ con la party y su estado narrativo
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F03]
milestone: M1a
spec: "005"
features: []
created: 2026-12-02
---

# US-006 — Registrar la relación de un PNJ con la party y su estado narrativo

## Historia

**Como** DM
**quiero** indicar si un PNJ es desconocido, aliado, acompañante, ex-acompañante o enemigo de la party, y si está vivo, herido, desaparecido o muerto
**para** saber de un vistazo en qué punto está cada PNJ respecto al grupo

## Contexto

Tras varias sesiones es fácil olvidar que un PNJ se volvió enemigo o que murió. Son dos datos que el
DM consulta al preparar y al decidir qué PNJ puede aparecer.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado un PNJ nuevo, entonces su relación con la party y su estado narrativo están sin indicar.
2. Dado un PNJ, cuando elijo "aliado" como relación con la party, entonces se muestra en su ficha y en los listados de PNJs.
3. Dado un PNJ, cuando elijo el estado "muerto", entonces se muestra en su ficha y en los listados.
4. Dado varios PNJs, cuando filtro el listado por relación con la party o por estado narrativo, entonces veo solo los que coinciden.
5. Dado un PNJ con relación o estado indicados, cuando los dejo sin indicar de nuevo, entonces se guardan así.

## Alcance

- Relación con la party: desconocido, aliado, acompañante, ex-acompañante, enemigo (o sin indicar).
- Estado narrativo: vivo, herido, desaparecido, muerto (o sin indicar).
- Filtros en el listado de PNJs.

## Fuera de alcance

- Historial de cambios de estos valores (F26, M1b).
- Valores personalizados.

## Notas y preguntas abiertas

- Ninguna.
