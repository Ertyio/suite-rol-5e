---
id: US-008
title: construir la jerarquía de ubicaciones
status: done             # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F05]
milestone: M1a
spec: "004"
features: []
created: 2026-12-02
---

# US-008 — Construir la jerarquía de ubicaciones

## Historia

**Como** DM
**quiero** crear ubicaciones y colocarlas unas dentro de otras
**para** navegar el mundo de lo general a lo concreto (reino › ciudad › barrio › taberna) y saber dónde está cada lugar

## Contexto

El DM usa mundos existentes y solo documenta los lugares que necesita. La jerarquía es para
navegar y dar contexto; no tiene que estar completa.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña, cuando creo la ubicación "Puerto Gris" solo con su nombre, entonces se guarda como ubicación sin ubicación superior.
2. Dado Puerto Gris, cuando creo "La Sirena Varada" dentro de Puerto Gris, entonces la ficha de Puerto Gris muestra La Sirena Varada como ubicación contenida y la de La Sirena muestra la ruta "Puerto Gris › La Sirena Varada".
3. Dado una ubicación, cuando la muevo dentro de otra, entonces sus ubicaciones contenidas se mueven con ella.
4. Dado que intento colocar una ubicación dentro de sí misma o de una de sus contenidas, entonces la app no lo permite y explica por qué.
5. Dado la lista de ubicaciones, cuando la abro, entonces la veo como un árbol que puedo desplegar y plegar.
6. Dado una ubicación, cuando añado descripción breve y etiquetas de tipo libres ("ciudad", "taberna"), entonces se muestran en su ficha.

## Alcance

- Ficha: nombre (obligatorio), descripción breve, tipo como etiquetas libres, parte secreta (US-011), ubicación superior (una como máximo).
- Vista en árbol, ruta de la ubicación, mover ubicaciones (con el campo "Dentro de" o arrastrando y soltando en el árbol).

## Fuera de alcance

- Coordenadas, distancias o rutas de viaje.
- Mapas (F20, M1c).
- Una ubicación con varias ubicaciones superiores.

## Notas y preguntas abiertas

- Ninguna.
