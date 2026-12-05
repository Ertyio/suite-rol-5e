---
id: US-031
title: consultar el diario de un PJ y entregarle lo pendiente
status: draft            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F19, F10, F14, F15]
milestone: M1b
spec: null
features: []
created: 2026-12-05
---

# US-031 — Consultar el diario de un PJ y entregarle lo pendiente

## Historia

**Como** DM
**quiero** consultar la versión del DM del diario de cada PJ, ordenada por las sesiones en que ocurrieron las cosas, y entregarle lo pendiente al empezar cada sesión
**para** saber qué sabe cada personaje y desde cuándo, sin que lo que preparo entre sesiones cuente ya como sabido

## Contexto

El diario reúne las revelaciones de un PJ (US-030) en orden cronológico, con una estética sencilla,
cercana a un diario real. No cambia por su cuenta entre sesiones: lo nuevo se entrega al empezar la
sesión, junto con los cambios del conocimiento común (US-027), o cuando el DM pulsa "Actualizar".
Al entregarse, lo pendiente pasa a conocido. La versión del DM muestra lo conocido y, aparte, lo
pendiente; la del jugador (M2), solo lo conocido. Modelo en ADR-0015 §5.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado revelaciones pendientes de Aria, cuando empiezo la sesión 4, entonces se le entregan y pasan a conocidas en su diario.
2. Dado una campaña sin sesiones y la revelación a Mira "Elira es hermana del capitán", cuando empiezo la sesión 1, entonces el diario de Mira la muestra en la sesión 1.
3. Dado una revelación a Aria asociada a la sesión 3 y registrada durante la sesión 5, cuando se le entrega, entonces el diario la muestra en la sesión 3.
4. Dado revelaciones pendientes de Kael entre dos sesiones, cuando pulso "Actualizar" en su ficha, entonces se le entregan sin esperar a la siguiente sesión.
5. Dado el diario de Kael, entonces su versión del DM muestra lo conocido y, aparte, lo pendiente de entrega.
6. Dado un cambio pendiente en un bloque de conocimiento común asignado a Kael (US-027), cuando empiezo la sesión, entonces la pestaña "Conocimiento común" de Kael también se actualiza.
7. Dado el acontecimiento "Borin se une al Gremio de la Marea" de la sesión 5, cuando asigno a Borin el conocimiento común del gremio desde ese acontecimiento, entonces el bloque queda asignado a Borin y su diario muestra el acontecimiento en la sesión 5 seguido de "aprendió mucho gracias a ello".
8. Dado una revelación en el diario de Kael cuya fuente existe, cuando la abro, entonces puedo ir a la fuente; si la fuente se ha borrado, el diario conserva el texto.

## Alcance

- Pestaña "Diario" del PJ en su versión del DM, ordenada por la sesión en que ocurrió cada cosa.
- Entrega de lo pendiente (diario y conocimiento común) al empezar una sesión y con "Actualizar".
- Lo pendiente, aparte de lo conocido.
- Lo aprendido por un acontecimiento: mensaje genérico en el diario y asignación del bloque.

## Fuera de alcance

- Recuerdos recientes (US-032).
- Mensajes específicos para lo aprendido por un acontecimiento, en lugar del genérico (K09: opción
  posterior; `roadmap.md` §4).
- Buscador del diario y filtros (`roadmap.md` §4).
- Comunicar a otros PJs lo que figura en un diario: historia propia de M1b.
- La versión del jugador del diario y que el jugador escriba en él (M2).
- Resúmenes del diario con IA (M4).

## Notas y preguntas abiertas

- Depende de las historias de sesiones y acontecimientos de M1b, que se escriben al cerrar M1a
  (`roadmap.md`): "empezar la sesión" lo definen ellas.

## Supuestos introducidos por el agente

- Al empezar una sesión se entrega lo pendiente de todos los PJs, participen o no.
- Una revelación sin sesión se sitúa en la sesión en cuyo inicio se entrega; si se entrega con
  "Actualizar", tras la última sesión jugada (o antes de la sesión 1 si no hay ninguna).
- El texto del mensaje genérico, "aprendió mucho gracias a ello".
- Dentro de una sesión, el diario ordena por el momento del registro.
