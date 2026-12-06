---
id: US-026
title: consultar toda la información en una vista transversal
status: done             # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F07, F09]
milestone: M1a
spec: "006"
features: []
created: 2026-12-05
---

# US-026 — Consultar toda la información en una vista transversal

## Historia

**Como** DM
**quiero** ver toda la información de la campaña en un solo sitio y filtrarla por lo que necesito
**para** localizar borradores, rumores, secretos o lo que toca a una entidad sin recorrer las fichas una a una

## Contexto

La información vive repartida entre fichas. Al preparar, el DM se pregunta "¿qué borradores tengo sobre
el gremio?" o "¿qué sabe ya Kael?". Los filtros representan dimensiones distintas y se combinan.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado información suelta y vinculada, cuando abro la sección de información, entonces la veo toda, con su título (o el principio del texto), sus marcas y sus entidades vinculadas.
2. Dado la vista, cuando filtro por "borrador", entonces veo solo la información en borrador; igual con "canon" y con "creencia o rumor".
3. Dado la vista, cuando filtro por la entidad Valther, entonces veo la información vinculada a Valther y el filtro "Vínculos" queda en "Vinculadas" (decisión del propietario, 2026-12-06; la que solo lo menciona aparece en su bloque "Mencionada en").
4. Dado la vista, cuando filtro por "sin vincular", entonces veo solo la información sin entidades.
5. Dado varios filtros, cuando los combino (borrador y Valther), entonces veo solo lo que cumple todos.
7. Dado un elemento de la vista, cuando lo pulso, entonces se abre la información.

## Alcance

- Sección de información con filtros combinables: canon o borrador, rumor, vinculada o no, y entidad.

## Fuera de alcance

- Búsqueda de texto (US-019).
- Guardar o recordar los filtros.
- Partes secretas de las fichas en esta vista (se ven en su ficha y en la búsqueda).
- Filtrar por quién conoce cada información: llega con las revelaciones (US-030, M1b).

## Notas y preguntas abiertas

- Ninguna.

## Supuestos introducidos por el agente

- La vista se ordena por la última modificación, la más reciente primero.
- ~~El filtro por entidad incluye las menciones `@`, no solo los vínculos manuales.~~ Sustituido el 2026-12-06 por decisión del propietario: solo los vínculos (spec 007 FR-008).
- Los filtros no se recuerdan al salir.
