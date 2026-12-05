---
id: US-007
title: registrar la actitud de un PNJ hacia cada personaje jugador
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F03, F02]
milestone: M1a
spec: "005"
features: []
created: 2026-12-02
---

# US-007 — Registrar la actitud de un PNJ hacia cada personaje jugador

## Historia

**Como** DM
**quiero** indicar si un PNJ confía, es neutral, desconfía o es hostil con cada PJ, con una nota
**para** interpretar al PNJ de forma coherente con lo que cada personaje le ha hecho

## Contexto

Un PNJ puede adorar a la clériga y odiar al pícaro que le robó. Esa diferencia da vida a las escenas
y suele perderse en las notas.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado un PNJ y los PJs Kael y Mira, cuando indico que el PNJ "desconfía" de Kael con la nota "le pilló mintiendo", entonces se muestra en la ficha del PNJ.
2. Dado esa actitud, cuando abro la ficha de Kael, entonces la veo en solo lectura con el nombre del PNJ y la nota.
3. Dado un PNJ, cuando no indico actitud hacia Mira, entonces no aparece ninguna actitud hacia Mira (ni en el PNJ ni en Mira).
4. Dado una actitud registrada, cuando la cambio a "confía", entonces el cambio se ve en ambas fichas.
5. Dado un PJ inactivo (US-004), entonces sus actitudes se conservan.

## Alcance

- Una actitud (confía / neutral / desconfía / hostil) y una nota por cada par PNJ-PJ.
- Se edita en el PNJ; se ve en el PJ.

## Fuera de alcance

- Actitudes entre PNJs: se usan relaciones libres (US-018).
- Historial de cambios (F26, M1b).

## Notas y preguntas abiertas

- Ninguna.
