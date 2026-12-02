---
id: US-009
title: indicar qué ubicaciones frecuenta un PNJ
status: draft            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
product_features: [F03, F05, F11]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-009 — Indicar qué ubicaciones frecuenta un PNJ

## Historia

**Como** DM
**quiero** vincular un PNJ con las ubicaciones que frecuenta y crear PNJs directamente desde una ubicación
**para** saber quién puede aparecer cuando los jugadores llegan a un lugar

## Contexto

Integración I1. La pregunta típica en mesa es "¿quién hay en la taberna?". El DM quiere verlo desde
la ubicación, sin agendas ni simulación de movimiento.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado Elira y Puerto Gris, cuando indico en Elira que frecuenta Puerto Gris, entonces Puerto Gris muestra a Elira entre sus PNJs.
2. Dado Puerto Gris, cuando creo un PNJ desde su ficha, entonces el nuevo PNJ queda vinculado como que frecuenta Puerto Gris sin que tenga que indicarlo.
3. Dado un PNJ que frecuenta La Sirena Varada (dentro de Puerto Gris), cuando abro Puerto Gris, entonces puedo ver también los PNJs de sus ubicaciones contenidas, indicando en cuál está cada uno.
4. Dado un PNJ, cuando le quito una ubicación, entonces deja de aparecer en ella.
5. Dado un PNJ, cuando lo vinculo a dos ubicaciones, entonces aparece en ambas.

## Alcance

- Relación del mundo "frecuenta" (PNJ → ubicación), una o varias por PNJ.
- Vínculo automático contextual al crear un PNJ desde una ubicación.
- PNJs de las ubicaciones contenidas, a petición.

## Fuera de alcance

- Horarios, rutas o simulación de dónde está un PNJ en cada momento.
- Ubicación actual de la escena (F17, M1b).

## Notas y preguntas abiertas

- Pregunta abierta: la definición dice "un PNJ frecuenta una ubicación". La historia propone permitir varias. Confirmar.
