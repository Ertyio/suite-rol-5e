---
id: US-020
title: navegar desde una ficha a todo lo relacionado
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F09, F11]
milestone: M1a
spec: "011"
features: []
created: 2026-12-02
---

# US-020 — Navegar desde una ficha a todo lo relacionado

## Historia

**Como** DM
**quiero** ver en cada ficha sus elementos relacionados, agrupados por tipo de vínculo, y saltar a ellos
**para** recorrer el contexto de algo empezando desde donde ya estoy

## Contexto

"Sé desde dónde empezar": desde Puerto Gris quiero llegar a Elira, al gremio y a la información del
puerto. Es la otra mitad de la búsqueda.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la ficha de Puerto Gris, entonces veo agrupados: ubicaciones contenidas, PNJs que la frecuentan, organizaciones que operan en ella, relaciones libres e información que la menciona o está vinculada.
2. Dado esa ficha, cuando pulso en Elira, entonces se abre la ficha de Elira con sus propios grupos de relacionados.
3. Dado que he navegado por varias fichas, cuando vuelvo atrás, entonces regreso a la ficha anterior en el mismo estado.
4. Dado un grupo con muchos elementos, entonces se muestran los primeros y puedo desplegar el resto.
5. Dado una ficha sin relacionados de un tipo, entonces ese grupo no se muestra si es de solo lectura; si se edita desde la ficha, queda en una línea con su botón de añadir.
6. Dado un elemento relacionado, entonces se indica el tipo de vínculo (relación del mundo, relación libre o referencia).
7. Dado la ficha de Elira, entonces veo sus relaciones libres en solo lectura (destacadas primero) y un enlace que abre la sección "Relaciones" filtrada por Elira; en la ficha del PJ están en la pestaña "Relaciones", y sus relaciones libres destacadas salen también en "Destacadas".
8. Dado la ficha de Puerto Gris, cuando añado un PNJ o un PJ ya existentes, entonces pasan a frecuentarla o a conocerla, y los veo en sus grupos.

## Alcance

- Panel de relacionados en todas las fichas de M1a, agrupado por tipo de vínculo: las secciones actuales de cada
  ficha son sus grupos (decisión del propietario, 2026-12-07); la reorganización visual es de la revisión de M1a.
- Historial de navegación hacia atrás y adelante.

## Fuera de alcance

- Grafo visual (F22, M1d).
- Participaciones en acontecimientos y escenas (M1b).
- Relaciones indirectas a más de un salto.
- Crear o editar relaciones libres desde las fichas (US-018: sección global).

## Notas y preguntas abiertas

- El grupo "Relaciones" de las fichas muestra solo las libres; "Gestionar en Relaciones" abre la sección, que con
  US-034 muestra también las de ficha (doc 39, R09-A).
