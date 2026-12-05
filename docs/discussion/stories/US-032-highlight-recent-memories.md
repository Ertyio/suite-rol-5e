---
id: US-032
title: ver y destacar los recuerdos recientes de un PJ
status: ready            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F19, F10, F17]
milestone: M1b
spec: null
features: []
created: 2026-12-05
---

# US-032 — Ver y destacar los recuerdos recientes de un PJ

## Historia

**Como** DM
**quiero** ver los recuerdos recientes de cada PJ (lo que se le entregó al empezar la sesión y lo que yo destaco)
**para** recordar al jugador lo nuevo y lo que vuelve a importar, sin buscarlo en todo su diario

## Contexto

El diario ordena por cuándo ocurrieron las cosas; los recuerdos recientes, por cuándo le llegaron al
personaje o se le recordaron. Una revelación de la sesión 3 registrada tarde está en la sesión 3 del
diario, pero es una novedad en la sesión 5. Y un detalle de la sesión 1 puede volver a ser relevante
hoy. Es una vista del diario (ADR-0015 §10), sin caducidad visible.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado que al empezar la sesión 4 se entregan a Aria dos revelaciones y un cambio del conocimiento común del gremio, cuando abro sus recuerdos recientes, entonces muestran los tres.
2. Dado una revelación asociada a la sesión 3 y entregada al empezar la sesión 5, entonces aparece en los recuerdos recientes de la sesión 5 y en la sesión 3 del diario.
3. Dado una revelación de la sesión 1 en el diario de Aria, cuando la destaco, entonces aparece en sus recuerdos recientes y sigue en la sesión 1 del diario, sin cambios.
4. Dado un recuerdo destacado, cuando quito el destacado, entonces desaparece de los recuerdos recientes.
5. Dado los recuerdos recientes de la sesión 4, cuando empiezo la sesión 5, entonces se sustituyen por lo entregado al empezar la sesión 5.
6. Dado la pantalla de sesión, entonces puedo consultar los recuerdos recientes de cada participante.

## Alcance

- Vista "Recuerdos recientes" del PJ: lo entregado en la última entrega y los recuerdos destacados.
- Destacar y quitar el destacado de una entrada del diario.
- Acceso desde la ficha del PJ y desde la pantalla de sesión.

## Fuera de alcance

- Caducidad o vigencia visibles de los recuerdos.
- Buscador del diario (`roadmap.md` §4).
- Que la IA sugiera recuerdos pertinentes (M4).
- Que el jugador destaque recuerdos o los vea en su móvil (M2).

## Notas y preguntas abiertas

- La versión completa (búsqueda, sugerencias) queda sin hito (`roadmap.md` §4).

## Supuestos introducidos por el agente

- Lo entregado con "Actualizar" entre sesiones se añade a los recuerdos recientes del momento.
- Un destacado dura hasta que empieza la sesión siguiente (criterio 5) o el DM lo quita.
- Se puede destacar una revelación del diario; destacar un bloque de conocimiento común se decide en la spec.
