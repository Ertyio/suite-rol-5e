---
id: US-027
title: dar a los PJs el conocimiento común de organizaciones, ubicaciones y clases u oficios
status: draft            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F10, F02, F05, F06]
milestone: M1a
spec: null
features: []
created: 2026-12-05
---

# US-027 — Dar a los PJs el conocimiento común de organizaciones, ubicaciones y clases u oficios

## Historia

**Como** DM
**quiero** escribir el conocimiento común de una organización, una ubicación o una clase u oficio y asignarlo a PJs concretos
**para** saber qué sabe de fondo cada personaje antes de jugar, sin revelárselo dato a dato

## Contexto

Mira es de Puerto Gris y sabe lo que sabe todo el mundo allí: que el gremio controla el puerto. Kael
pertenece al Gremio de la Marea y conoce sus costumbres. Borin es pícaro y reconoce las marcas de los
ladrones. Ese saber de fondo llega en **bloques** y el DM lo ajusta cuando quiere; los secretos concretos
son revelaciones y van al diario (US-030, US-031). La pestaña del PJ cambia solo cuando se le entrega lo
pendiente: al empezar una sesión (M1b) o con "Actualizar". Sustituye a US-012 junto con US-030; modelo en
ADR-0015 §4 y §5.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado el Gremio de la Marea, cuando escribo su conocimiento común "Se reúnen en luna nueva y nadie habla de sus deudas fuera del gremio", entonces la ficha del gremio lo muestra como su conocimiento común.
2. Dado ese bloque, cuando lo asigno a Kael, entonces la pestaña "Conocimiento común" de Kael lo muestra como pendiente de entrega, con el nombre del gremio, y el bloque indica "Asignado a Kael".
3. Dado el bloque pendiente, cuando pulso "Actualizar" en la ficha de Kael, entonces su pestaña lo muestra como conocido.
4. Dado el bloque conocido por Kael, cuando cambio su texto, entonces Kael sigue conociendo el texto anterior y el nuevo aparece como pendiente; al pulsar "Actualizar", el texto conocido pasa a ser el nuevo.
5. Dado Mira, cuando la añado como miembro del Gremio de la Marea (US-010), entonces la app ofrece asignarle el conocimiento común del gremio; si lo acepto se le asigna, y si no, no.
6. Dado Kael con el bloque del gremio, cuando lo quito como miembro, entonces conserva la asignación.
7. Dado tres PJs activos y uno inactivo, cuando asigno el conocimiento común de Puerto Gris a "los PJs activos", entonces se asigna a los tres activos y no al inactivo; un PJ que se active después no lo recibe.
8. Dado una campaña, cuando creo la clase u oficio "Pícaro" con el conocimiento común "Los ladrones marcan con tiza las casas vigiladas" y la asigno a Borin, entonces la pestaña de Borin la muestra como pendiente.
9. Dado Mira con el conocimiento común de Puerto Gris ya conocido, cuando cambio la descripción de Puerto Gris, entonces la pestaña de Mira no cambia y la app no avisa de nada.
10. Dado un bloque conocido por Kael, cuando quito la asignación, entonces queda pendiente su retirada y, al pulsar "Actualizar", desaparece de la pestaña de Kael.

## Alcance

- Un bloque de conocimiento común en la ficha de organizaciones y ubicaciones.
- "Clase u oficio": entidad ligera nueva con nombre y bloque de conocimiento común, sin reglas de juego;
  crear, editar y borrar.
- Asignar un bloque a PJs concretos (uno, varios con selección múltiple, o el atajo "los PJs activos") y
  quitar una asignación.
- Oferta de asignar el bloque al añadir un PJ como miembro de una organización.
- Pestaña "Conocimiento común" del PJ en su versión del DM: lo conocido y, aparte, lo pendiente; botón "Actualizar".
- Indicador derivado de a quién está asignado un bloque.

## Fuera de alcance

- Entrega al empezar la sesión (US-031, M1b).
- Revelaciones, revelación parcial y diario (US-030, US-028, US-031).
- Lo aprendido por un acontecimiento ("aprendió mucho gracias a ello"): con el diario (US-031).
- Otras fuentes de conocimiento común (región, cultura, época) y conocimiento de PNJs (`roadmap.md` §4).
- Nivel, rasgos o cualquier regla de la clase: el MVP no tiene reglas de juego.
- Historial de versiones de un bloque.
- La versión del jugador de la pestaña (M2).

## Notas y preguntas abiertas

- Que un PJ no tenga un bloque asignado no significa que no lo sepa: la app nunca afirma desconocimiento.
- Lo pendiente existe aunque ningún jugador use la app: es lo que el DM ha preparado y todavía no ha
  comunicado.

## Supuestos introducidos por el agente

- Cada organización, ubicación o clase u oficio tiene como mucho un bloque.
- "Clase u oficio" es una entidad ligera nueva; la oferta y la asignación de su bloque son la única
  relación con el PJ en M1a.
- La oferta solo aparece al añadir un PJ (no un PNJ) a una organización que tiene bloque.
- Quitar una asignación queda pendiente hasta la siguiente entrega (criterio 10).
- "Actualizar" entrega todo lo pendiente del PJ; la spec decide si hay también un "Actualizar" para todos.
- Borrar un PJ borra sus asignaciones; borrar una organización, ubicación o clase u oficio borra su
  bloque y sus asignaciones, con aviso en el borrado seguro (US-021).
