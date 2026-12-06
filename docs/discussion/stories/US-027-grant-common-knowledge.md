---
id: US-027
title: dar a los PJs el conocimiento común de organizaciones, ubicaciones y clases u oficios
status: ready            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F10, F02, F05, F06]
milestone: M1a
spec: "008"
features: []
created: 2026-12-05
---

# US-027 — Dar a los PJs el conocimiento común de organizaciones, ubicaciones y clases u oficios

## Historia

**Como** DM
**quiero** escribir el conocimiento común de una organización, una ubicación o una clase u oficio y dárselo a PJs concretos
**para** saber qué sabe de fondo cada personaje antes de jugar, sin revelárselo dato a dato

## Contexto

Mira es de Puerto Gris y sabe lo que sabe todo el mundo allí: que el gremio controla el puerto. Kael
pertenece al Gremio de la Marea y conoce sus costumbres. Borin es pícaro y reconoce las marcas de los
ladrones. Ese saber de fondo llega en **bloques**. Cada PJ guarda **su copia**, que solo cambia cuando el DM
la actualiza: lo que sabe el PJ y lo que tiene el DM son versiones separadas. Los secretos concretos son
revelaciones y van al diario (US-030, US-031). Sustituye a US-012 junto con US-030; modelo en ADR-0015 y
ADR-0016 (doc 31, 2026-12-06).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado el Gremio de la Marea, cuando escribo su conocimiento común "Se reúnen en luna nueva y nadie habla de sus deudas fuera del gremio", entonces la ficha del gremio lo muestra como su conocimiento común, "Sin asignar".
2. Dado Kael miembro del gremio, cuando pulso "Añadir conocimiento común" en el gremio de la pestaña "Organizaciones" de Kael, entonces el conocimiento común de Kael tiene una pestaña "Gremio de la Marea" con ese texto, y el bloque del gremio indica "Asignado a 1 PJ".
3. Dado esa copia, cuando cambio el texto del bloque, entonces la copia de Kael no cambia y se marca "Desactualizado"; al pulsar "Actualizar conocimiento común" en el gremio de Kael, su copia pasa a ser el texto nuevo.
4. Dado tres PJs activos y uno inactivo, cuando en el bloque de Puerto Gris pulso "Actualizar conocimiento común", elijo "Los activos" y confirmo, entonces los tres activos tienen la copia y el inactivo no; un PJ que se active después no la recibe.
5. Dado la clase u oficio "Pícaro" con el conocimiento común "Los ladrones marcan con tiza las casas vigiladas", cuando la añado a los roles de Borin y pulso "Actualizar conocimiento común" junto a sus roles, entonces Borin tiene la copia de "Pícaro".
6. Dado el PNJ Elira, cuando añado "Pícaro" a sus roles, entonces su ficha lo muestra como su clase u oficio y no tiene conocimiento común.
7. Dado Kael con la copia del gremio, cuando lo quito como miembro, entonces conserva la copia.
8. Dado Mira con la copia de Puerto Gris, cuando cambio la descripción de Puerto Gris, entonces su copia no cambia y la app no avisa de nada.
9. Dado Kael con la copia del gremio, cuando pulso "Quitar" en ella y confirmo, entonces desaparece de su conocimiento común.
10. Dado Kael con la copia del gremio, cuando borro el gremio, entonces Kael conserva la copia con el nombre del gremio como texto.
11. Dado Mira, cuando añado Puerto Gris a sus "Ubicaciones conocidas", entonces la fila ofrece "Añadir conocimiento común".

## Alcance

- Un bloque de conocimiento común en la ficha de organizaciones, ubicaciones y clases u oficios, con el indicador
  "Asignado a N PJs" y el botón "Actualizar conocimiento común" (diálogo para elegir PJs, "Todos" o "Los activos").
- "Clase u oficio": entidad ligera nueva con nombre y bloque, sin reglas de juego; sección propia; crear, editar y
  borrar. PJs y PNJs la tienen en su campo "Roles"; el PJ gana ese campo.
- "Ubicaciones conocidas" en la ficha del PJ.
- En la ficha del PJ: "Añadir" o "Actualizar conocimiento común" en cada organización y ubicación, y uno junto a
  sus roles para sus clases u oficios.
- Conocimiento común del PJ (versión del DM): un desplegable secundario con una pestaña por fuente; "Quitar".

## Fuera de alcance

- Pendiente, entrega y actualización automática, también al empezar la sesión (ADR-0016).
- Oferta de asignar al añadir un miembro (doc 31 Q06).
- Revelaciones, revelación parcial y diario (US-030, US-028, US-031).
- Lo aprendido por un acontecimiento ("aprendió mucho gracias a ello"): con el diario (US-031).
- Otras fuentes de conocimiento común (región, cultura, época) y conocimiento de PNJs (`roadmap.md` §4).
- Nivel, rasgos o cualquier regla de la clase: el MVP no tiene reglas de juego.
- Historial de versiones de un bloque o de una copia.
- La versión del jugador (M2).

## Notas y preguntas abiertas

- Que un PJ no tenga una copia no significa que no lo sepa: la app nunca afirma desconocimiento.
- Criterios rehechos el 2026-12-06 con el modelo de ADR-0016 (doc 31); desaparecen el pendiente, la entrega y la
  oferta al añadir un miembro.

## Supuestos introducidos por el agente

- Cada organización, ubicación o clase u oficio tiene como mucho un bloque.
- Un PJ tiene como mucho una copia por fuente.
- "Desactualizado" se calcula comparando la copia con el bloque actual; sin bloque o sin fuente, no se marca.
- Borrar un PJ borra sus copias; borrar o vaciar una fuente no toca las copias.
