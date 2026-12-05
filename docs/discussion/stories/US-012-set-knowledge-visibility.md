---
id: US-012
title: indicar quién conoce un secreto o una relación
status: discarded        # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F10]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-012 — Indicar quién conoce un secreto o una relación

> **Descartada (2026-12-05):** la sustituyen US-027 (conocimiento común) y US-030 (revelaciones). Lo que
> sabe un personaje ya no es una visibilidad editable de cada elemento, sino lo que se le asigna o se le
> revela (ADR-0015).

## Historia

**Como** DM
**quiero** marcar si un elemento lo conoce solo el DM, toda la party o algunos PJs concretos
**para** recordar qué sabe cada personaje y no revelar dos veces ni dar por sabido lo que no se ha descubierto

## Contexto

En campañas con intriga cada PJ sabe cosas distintas. En el MVP solo se registra; los jugadores lo
verán desde M2. Visibilidad significa "quién lo sabe dentro de la ficción", no quién puede ver la pantalla.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una parte secreta nueva, entonces su visibilidad es "solo el DM".
2. Dado la parte secreta de Elira, cuando la marco como conocida por "la party", entonces la ficha lo indica.
3. Dado la parte secreta de Elira, cuando la marco como conocida por "Kael" y "Mira", entonces la ficha indica esos dos PJs.
4. Dado una relación del mundo o libre (p. ej. Elira miembro del Gremio de la Marea), cuando la marco como conocida por la party, entonces la ficha lo indica junto a esa relación.
5. Dado varios elementos con visibilidad, cuando filtro por "conocido por la party", entonces veo solo esos elementos.
6. Dado la nota "El tesoro del faro" creada con la plantilla "Rumor/creencia", cuando la marco como conocida solo por Mira, entonces la nota lo indica y aparece al filtrar por lo que conoce Mira.
7. Dado un PJ eliminado, entonces desaparece de las visibilidades que lo incluían y, si era el único, la visibilidad vuelve a "solo el DM".

## Alcance

- Tres niveles: solo el DM (por defecto) / la party / PJs concretos.
- Se aplica a partes secretas, a notas y a vínculos (relaciones del mundo y libres, y actitudes). Por defecto, "solo el DM".
- Indicador visible y filtro.

## Fuera de alcance

- Perspectiva de un personaje (F19, M1b).
- Sesión en la que se reveló (llega con las sesiones, M1b).
- Visibilidad de acontecimientos y asuntos pendientes (M1b).
- Qué ve cada jugador en su móvil (M2).

## Notas y preguntas abiertas

- Ninguna.
