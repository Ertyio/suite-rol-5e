---
id: US-014
title: usar plantillas de nota
status: draft            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
product_features: [F07, F13]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-014 — Usar plantillas de nota

## Historia

**Como** DM
**quiero** crear una nota a partir de una plantilla, como "Rumor/creencia"
**para** registrar rápido cosas recurrentes y dejar claro que un rumor no es una verdad

## Contexto

Distinguir rumor de canon no requiere un campo nuevo: basta con que la nota lo diga claramente
(`modules.md` §2). Las plantillas también ayudan a empezar sin pantalla en blanco.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado que creo una nota, cuando elijo la plantilla "Rumor/creencia", entonces la nota empieza con una estructura que indica quién lo cree o lo cuenta y que no es verdad confirmada.
2. Dado una nota creada con "Rumor/creencia", entonces en listados y fichas se distingue visualmente como rumor.
3. Dado una nota creada con plantilla, cuando edito su texto, entonces puedo cambiar cualquier parte de la estructura.
4. Dado la lista de plantillas, entonces incluye al menos "Rumor/creencia" y "Nota en blanco".

## Alcance

- Conjunto fijo de plantillas de nota incluido en la app.
- Marca visual de las notas de tipo rumor.

## Fuera de alcance

- Crear o editar plantillas propias.
- Plantillas de campaña o de fichas de entidad.

## Notas y preguntas abiertas

- Pregunta abierta: ¿qué plantillas además de "Rumor/creencia" y "Nota en blanco"? Propuesta: "Lore" (cultura, historia, religión) y "Gancho".
