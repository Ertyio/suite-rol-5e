---
id: US-014
title: usar plantillas de información
status: ready            # draft | ready | in-spec | done | discarded
priority: could          # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F07, F13]
milestone: M1b
spec: null
features: []
created: 2026-12-02
---

# US-014 — Usar plantillas de información

## Historia

**Como** DM
**quiero** crear una información a partir de una plantilla, como "Rumor/creencia" o "Gancho"
**para** registrar rápido cosas recurrentes y empezar sin pantalla en blanco

## Contexto

Las plantillas dan una estructura inicial que el DM puede cambiar. "Rumor/creencia" deja claro que un
rumor no es una verdad poniendo la marca de creencia o rumor (US-025); "Gancho" ayuda a pensar cuándo y
por qué puede servir una oportunidad narrativa.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado que creo una información, cuando elijo la plantilla "Rumor/creencia", entonces empieza con una estructura que indica quién lo cree o lo cuenta y lleva la marca "creencia o rumor" (US-025).
2. Dado una información creada con "Rumor/creencia", entonces en listados y fichas se distingue como rumor, igual que cualquier información con esa marca.
3. Dado una información creada con plantilla, cuando edito su texto, entonces puedo cambiar cualquier parte de la estructura.
4. Dado la lista de plantillas, entonces incluye exactamente: "En blanco", "Rumor/creencia", "Lore" (cultura, historia, religión) y "Gancho".

## Alcance

- Conjunto fijo de cuatro plantillas: En blanco, Rumor/creencia, Lore y Gancho.
- "Rumor/creencia" pone la marca de US-025.

## Fuera de alcance

- Crear o editar plantillas propias.
- Plantillas de campaña o de fichas de entidad.
- El espacio propio de los ganchos (F27, M1b).

## Notas y preguntas abiertas

- **2026-12-13 (decisión del propietario):** pasa de `m1a-should` (M1a) a M1b, spec `session-preparation`, con los ganchos, y baja de
  *should* a *could*: la marca de rumor, los conceptos del mundo y los ganchos cubren casi todo.
- En M1b los ganchos tendrán su propio espacio (F27). La historia de ganchos decidirá cómo se relaciona
  con esta plantilla, que se mantiene (decisión del propietario, 2026-12-05).

## Supuestos introducidos por el agente

- La plantilla "Nota en blanco" pasa a llamarse "En blanco".
