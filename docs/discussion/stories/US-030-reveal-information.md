---
id: US-030
title: revelar a los PJs una información o la parte secreta de una ficha
status: draft            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F10, F07, F19]
milestone: M1b
spec: null
features: []
created: 2026-12-05
---

# US-030 — Revelar a los PJs una información o la parte secreta de una ficha

## Historia

**Como** DM
**quiero** revelar a uno o varios PJs una información o la parte secreta de una ficha
**para** registrar qué dato concreto sabe cada personaje y cuándo lo supo

## Contexto

Antes de la sesión 1 el DM le cuenta a Mira en privado que Elira es hermana del capitán; en la sesión 3
Aria descubre dónde se reúne el gremio. Cada personaje sabe lo que se le ha revelado (conocimiento
individual) y lo revelado no se reescribe al cambiar el mundo (continuidad histórica). La revelación va
al diario del PJ cuando se le entrega (US-031). Sustituye a US-012 junto con US-027; modelo en ADR-0015 §3.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la información "El gremio se reúne en las catacumbas", cuando la revelo a Kael, entonces queda pendiente de entrega en el diario de Kael y la información indica "Pendiente para Kael"; cuando se le entrega (US-031), indica "Conocido por Kael".
2. Dado una información, cuando la revelo a varios PJs con selección múltiple, entonces queda pendiente en el diario de cada uno.
3. Dado tres PJs activos y uno inactivo, cuando revelo una información a "los PJs activos", entonces la reciben los tres activos y no el inactivo; un PJ que se active después no la recibe.
4. Dado una sesión con participantes, cuando revelo una información a "los participantes", entonces la recibe cada participante y nadie más.
5. Dado la parte secreta de Elira, cuando la revelo a Mira, entonces queda pendiente en el diario de Mira y la ficha de Elira indica "Pendiente para Mira".
6. Dado Kael y Mira, miembros del Gremio de la Marea, y una información revelada solo a Kael, cuando consulto el diario de Mira, entonces no la muestra.
7. Dado la sesión 3 ya terminada, cuando revelo a Aria una información indicando que ocurrió en la sesión 3, entonces la revelación queda asociada a la sesión 3.
8. Dado una información revelada a Kael, cuando cambio su texto a "El gremio se reúne en el faro", entonces el diario de Kael sigue mostrando "El gremio se reúne en las catacumbas" y la app no avisa de nada.
9. Dado una revelación a Kael, cuando la retiro, entonces desaparece de su diario y la fuente deja de indicar a Kael.
10. Dado una información revelada a Kael, cuando elimino la información (US-021), entonces el diario de Kael conserva lo que se le reveló.
11. Dado una información en borrador (US-025), cuando la revelo, entonces sigue siendo borrador.
12. Dado una información que no he revelado a nadie, entonces indica "Solo el DM".

## Alcance

- Revelar una información o la parte secreta completa de una ficha a PJs concretos: uno, varios con
  selección múltiple, o los atajos "los PJs activos" y "los participantes", que se convierten en PJs
  concretos.
- Revelar desde la ficha o la información, y desde la pantalla de sesión.
- Indicar la sesión en que ocurrió; por defecto, la sesión en curso o ninguna.
- Indicador derivado "Solo el DM" / "Pendiente para …" / "Conocido por …" en la información y en la parte secreta.
- Retirar una revelación.
- Las revelaciones en la exportación y la importación de la campaña (US-022, US-023).

## Fuera de alcance

- La pestaña del diario y la entrega (US-031): esta historia deja la revelación pendiente de entrega.
- Revelación parcial (US-028).
- Revelar una relación: se registra como información y se revela.
- Conocimiento de PNJs (`roadmap.md` §4).
- La versión del jugador del diario (M2).

## Notas y preguntas abiertas

- Si la vista transversal de información (US-026) gana un filtro por quién la conoce se decide en la spec.
- Que no haya revelación no significa que el PJ no lo sepa: la app nunca indica que un PJ "no sabe" algo.
- Las historias de sesión y participantes de M1b se escriben al cerrar M1a (`roadmap.md`); el criterio 4
  depende de ellas.

## Supuestos introducidos por el agente

- Se puede revelar la parte secreta completa de una ficha, además de una información (ADR-0015).
- "Pendiente para …" mientras la revelación no se ha entregado (criterios 1 y 5).
- Revelada desde la pantalla de sesión, la revelación queda asociada a esa sesión; fuera de ella, el DM
  elige la sesión o ninguna.
- Borrar un PJ borra sus revelaciones, con aviso en el borrado seguro (US-021).
