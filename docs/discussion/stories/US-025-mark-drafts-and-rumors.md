---
id: US-025
title: distinguir borradores y rumores del canon
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F07]
milestone: M1a
spec: "006"
features: []
created: 2026-12-05
---

# US-025 — Distinguir borradores y rumores del canon

## Historia

**Como** DM
**quiero** marcar una información como borrador o como creencia o rumor
**para** no confundir ideas sin confirmar ni lo que alguien cree con el canon de mi mundo, sin rellenar campos

## Contexto

Al crear la campaña muchas ideas son posibilidades ("quizá el capitán fingió su muerte"), y pulir u
organizar un texto no lo confirma. Un rumor puede ser falso y aun así importar. Por defecto, lo que el
DM escribe es canon (decisión del propietario, 2026-12-05); las dos marcas lo matizan sin taxonomías.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una información nueva, entonces es canon y no lleva ninguna marca.
2. Dado una información, cuando la marco como borrador, entonces el listado, las fichas vinculadas y la búsqueda la distinguen como borrador.
3. Dado una información en borrador, cuando le quito la marca, entonces pasa a ser canon sin cambiar su texto.
4. Dado una información en borrador, cuando la edito o la vinculo a una entidad, entonces sigue siendo borrador: organizar no confirma el canon.
5. Dado una información, cuando la marco como "creencia o rumor", entonces se distingue como rumor allí donde aparece.
6. Dado una información, entonces puede llevar las dos marcas a la vez (un rumor que aún es solo una idea).

## Alcance

- Marca "borrador" (condición canónica) y marca "creencia o rumor" en la información.
- Indicador visible en el listado, en las fichas vinculadas y en la búsqueda.

## Fuera de alcance

- Marcas por párrafo dentro de las fichas y atajos (`roadmap.md` §4).
- Otros matices (hecho, interpretación, motivación…): se expresan en el texto.
- Fichas de entidad en borrador.
- Revelar una información no cambia sus marcas (US-030).

## Notas y preguntas abiertas

- Ninguna.

## Supuestos introducidos por el agente

- Las dos marcas pueden coexistir (criterio 6).
- La búsqueda también muestra las marcas (criterio 2).
