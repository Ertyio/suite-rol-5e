---
id: US-028
title: revelar una versión parcial de un secreto
status: ready            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F10, F07, F11, F19]
milestone: M1b
spec: null
features: []
created: 2026-12-05
---

# US-028 — Revelar una versión parcial de un secreto

## Historia

**Como** DM
**quiero** comunicar solo una parte de un secreto como una información diferenciada
**para** registrar lo que un PJ sabe sin dar por sabido el secreto completo

## Contexto

Aria sabe que la hija del consejero ha desaparecido, pero no quién la secuestró. Escribir esa versión
como información propia, relacionada con el secreto, deja el original intacto y muestra qué recibió
cada PJ (ADR-0015 §9). Usa la revelación de US-030.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la información "Valther secuestró a la hija del consejero para chantajearlo", cuando pido revelar una versión parcial, escribo "La hija del consejero ha desaparecido" y la revelo a Aria, entonces se crea esa información nueva y queda pendiente de entrega en el diario de Aria (US-031).
2. Dado esa revelación parcial, entonces la información original no cambia y sigue indicando "Solo el DM".
3. Dado la información original, cuando la abro, entonces veo sus versiones parciales y a quién se revelaron.
4. Dado una versión parcial, cuando la abro, entonces veo de qué información procede.
5. Dado la parte secreta de Elira, cuando revelo una versión parcial, entonces funciona igual y la versión parcial queda vinculada a Elira.

## Alcance

- Crear y revelar en un solo paso una información nueva relacionada con la original (una información o
  la parte secreta de una ficha).
- Ver la relación desde los dos lados.

## Fuera de alcance

- Que la IA proponga la versión parcial (M4).
- Elegir un fragmento del texto original como versión parcial (posible con US-029).

## Notas y preguntas abiertas

- El tipo de vínculo entre la versión parcial y la original se fija en la spec (ADR-0015 §9).

## Supuestos introducidos por el agente

- La versión parcial se crea sin marcas aunque la original las tenga; el DM puede ponérselas.
- Crear la versión parcial y revelarla es una sola acción; también se puede crear sin revelarla a nadie todavía.
