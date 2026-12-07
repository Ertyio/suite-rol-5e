---
id: US-018
title: crear relaciones libres entre dos entidades
status: done              # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F11]
milestone: M1a
spec: "009"
features: []
created: 2026-12-02
---

# US-018 — Crear relaciones libres entre dos entidades

## Historia

**Como** DM
**quiero** relacionar dos entidades cualesquiera con una etiqueta de texto, como "hermana de", y enriquecerla si quiero
**para** registrar lazos que no encajan en los campos de la ficha, sobre todo entre PNJs, y consultarlos juntos

## Contexto

Las relaciones tipadas cubren "frecuenta" o "miembro de", pero no "hermana de", "debe dinero a" o
"rival de". Son las que dan vida al grafo social (M1d). Relacionar es una tarea distinta de rellenar una ficha: el
DM la hace mirando las relaciones que ya existen, así que se crean y editan en una **sección global "Relaciones"**,
no en cada ficha (decisión del propietario, 2026-12-07). Las fichas las muestran en solo lectura (US-020).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado Elira y el capitán Varo, cuando en la sección "Relaciones" creo una relación de Elira a Varo con solo la etiqueta "hermana de", entonces la sección la muestra como "Elira — hermana de → Varo".
2. Dado esa relación, cuando indico la etiqueta inversa "hermano de", entonces, vista desde Varo, se lee "hermano de: Elira"; si no la indico, se lee la etiqueta original con su sentido ("Elira → hermana de").
3. Dado una relación libre, cuando la edito, invierto su sentido o la elimino, entonces el cambio se ve desde las dos entidades.
4. Dado que escribo una etiqueta, una etiqueta inversa o una categoría, entonces se me sugieren las ya usadas en la campaña, sin rellenar nada por mí.
5. Dado una relación libre, cuando la enriquezco con categorías (p. ej. "parentesco"), vigencia (vigente, pasada, futura o sin indicar), la marca de borrador o una descripción, entonces todo ello se muestra con la relación, y nada de ello es obligatorio.
6. Dado cualquier par de tipos de entidad (PNJ-PNJ, PNJ-PJ, organización-organización, PJ-ubicación, información-información…), entonces puedo crear entre ellas una relación libre, y varias entre el mismo par.
7. Dado la sección "Relaciones", cuando filtro por una entidad, una categoría o una vigencia, entonces solo veo las relaciones que cumplen el filtro, y al volver atrás el filtro se conserva.
8. Dado una relación, cuando la destaco, entonces aparece antes que las demás.
9. Dado que escribo "miembro de" entre un PNJ y una organización, entonces se me sugiere usar la relación tipada, sin impedirme guardarla como libre.

## Alcance

- Relación libre entre dos entidades de M1a: etiqueta, etiqueta inversa, categorías, vigencia, borrador, descripción
  y destacada; todo opcional salvo los extremos y la etiqueta.
- Sección global "Relaciones" con filtros, para crear, editar, destacar y eliminar.

## Fuera de alcance

- Tipos de relación con reglas o inferencias (p. ej. genealogía); las categorías no implican nada.
- Relaciones entre más de dos entidades.
- Indicar quién conoce una relación: se registra como información y se revela (US-030). Los vínculos no tienen visibilidad (ADR-0015).
- Inicio y final por sesión o acontecimiento, y "Revelar esta relación" (M1b).
- Las relaciones en las fichas y la navegación (US-020); el grafo (F22, M1d).

## Notas y preguntas abiertas

- Decisiones del propietario: `docs/initial-drafts` doc 34 (ambas rondas) y doc 37 (2026-12-07). Categorías
  "narrativa" y "causal" fuera: son planificación, no mundo.
- Ampliada por US-034 (doc 39, 2026-12-07): la sección muestra también las relaciones de ficha, y la búsqueda
  encuentra la relación en lugar de la entidad por su etiqueta.
