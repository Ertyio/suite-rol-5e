---
id: US-010
title: gestionar organizaciones, sus miembros y dónde operan
status: draft            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
product_features: [F06, F11]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-010 — Gestionar organizaciones, sus miembros y dónde operan

## Historia

**Como** DM
**quiero** crear organizaciones con sus miembros y las ubicaciones donde operan
**para** entender las facciones y los conflictos que cruzan varios lugares

## Contexto

Integración I5. Gremios, cultos, casas nobles o bandas sostienen los conflictos largos y no encajan en
la jerarquía de ubicaciones: operan en varios sitios a la vez.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña, cuando creo la organización "Gremio de la Marea" solo con su nombre, entonces se guarda.
2. Dado el gremio, cuando añado a Elira como miembro, entonces el gremio la muestra entre sus miembros y la ficha de Elira muestra el gremio.
3. Dado el gremio, cuando indico que opera en Puerto Gris y en Bahía Negra, entonces ambas ubicaciones muestran el gremio.
4. Dado un PNJ, cuando lo añado a un gremio desde su propia ficha, entonces el resultado es el mismo que hacerlo desde el gremio.
5. Dado el gremio, cuando quito a Elira, entonces deja de aparecer como miembro en ambas fichas.
6. Dado una ficha de organización, entonces puede tener descripción breve y parte secreta (US-011).

## Alcance

- Ficha: nombre (obligatorio), descripción breve, parte secreta, miembros (PNJs), ubicaciones donde opera.
- Edición del vínculo desde cualquiera de los dos lados.

## Fuera de alcance

- Cargos o rangos dentro de la organización.
- Relaciones entre organizaciones: se usan relaciones libres (US-018).
- PJs como miembros de una organización.

## Notas y preguntas abiertas

- Pregunta abierta: ¿pueden ser miembros los PJs además de los PNJs?
