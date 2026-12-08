---
id: US-034
title: ver y gestionar todas las relaciones en la sección "Relaciones"
status: done             # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # 1 memoria narrativa | 2 perspectivas del mundo | 3 asistencia — introduction.md > Niveles de valor
product_features: [F09, F11]
milestone: M1a
spec: "010"
features: []
created: 2026-12-07
---

# US-034 — Ver y gestionar todas las relaciones en la sección "Relaciones"

## Historia

**Como** DM
**quiero** ver y gestionar en la sección "Relaciones" también las relaciones de ficha ("miembro de", "frecuenta"…),
junto a las libres, y encontrar cualquier relación buscando su texto
**para** tener en un solo sitio todo lo que une a dos entidades y enriquecer una relación de ficha con lo que tiene
de propio ("Elira es miembro del Gremio y es su maestra")

## Contexto

Surge de la prueba manual de la spec 009 (doc 38, bloque 8) y de la discusión del doc 39 (2026-12-07). Hoy la
sección solo muestra las relaciones libres, y "miembro de" vive solo en las fichas. Los dos tipos siguen separados
en el backend y entre dos entidades puede haber de los dos: la unificación es **solo de la interfaz** (propietario).
La búsqueda encuentra a Varo por "hermano de", pero no por "hermano de Elira".

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado que Elira es miembro del Gremio, entonces la sección "Relaciones" muestra "Elira — miembro de → Gremio" con un chip de ficha "miembro de", distinto de las categorías libres. Aparecen las relaciones de ficha "miembro de", "frecuenta", "conoce", "opera en", "dentro de", "actitud hacia" y los roles; no las menciones ni "Sobre".
2. Dado la sección, entonces el filtro de categoría ofrece arriba, en un grupo "De ficha", los tipos de ficha, y otro filtro elige entre todas, libres o de ficha.
3. Dado que en "Nueva relación" elijo dos extremos, entonces se me ofrecen los tipos de ficha que admiten, y pulsar uno la crea; una relación de ficha se elimina desde la sección con confirmación.
4. Dado una actitud de un PNJ hacia un PJ, entonces la creo, edito su valor y su nota, y la elimino desde la sección.
5. Dado que Elira es miembro del Gremio y además tiene con él la relación libre "maestra de", entonces la sección muestra una sola fila "Elira — maestra de → Gremio" con el chip "miembro de"; si borro la libre, queda la fila "Elira — miembro de → Gremio"; si quito el chip, se me pide confirmación y se borra la de ficha.
6. Dado que elijo dos extremos que ya tienen una relación de ficha, entonces el diálogo me lo dice y me invita a añadir lo que esta relación tiene de propio, sin impedir nada.
7. Dado que busco "hermano de Elira" o solo "hermano de", entonces aparece la relación "Varo — hermano de → Elira", y al abrirla veo la sección filtrada por ese par; buscar "miembro de Gremio" encuentra la relación de ficha del mismo modo.
8. Dado que renombro a Elira, entonces la búsqueda encuentra sus relaciones por el nombre nuevo y no por el viejo.

## Alcance

- Relaciones de ficha en la sección "Relaciones": verlas, filtrarlas, crearlas y eliminarlas; la actitud, además,
  editarla.
- Una fila por par y sentido cuando hay relación libre y de ficha.
- Las relaciones como resultado de la búsqueda general, que abre la sección filtrada por el par.

## Fuera de alcance

- Cambiar el modelo: libres y de ficha siguen separadas en el backend (propietario).
- El aviso de relación de ficha al editar una relación libre (doc 39, R06-A).
- Las relaciones de ficha en el grupo "Relaciones" de las fichas, que muestra solo libres (US-020, doc 39 R09-A).
- Las referencias (menciones y "Sobre") en la sección.
- Varias notas en una actitud (US-033).
- Destacar relaciones de ficha desde la sección: el destacado de una actitud sigue siendo de cada PJ (spec 008).

## Notas y preguntas abiertas

- Decisiones del propietario: doc 39 y su seguimiento en el chat (2026-12-07).

## Supuestos introducidos por el agente

- Las lecturas desde el otro extremo de las relaciones de ficha (S2-A, propuestas por el agente): "tiene como
  miembro", "es frecuentada por", "es conocida por", "tiene operando a", "contiene", "actitud de", "es rol de".
- Los textos "De ficha", el filtro de clase y el aviso del criterio 6, sin ejemplo (doc 39, R05).
