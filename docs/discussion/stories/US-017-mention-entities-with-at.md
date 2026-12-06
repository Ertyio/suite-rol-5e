---
id: US-017
title: mencionar entidades con @ en cualquier texto
status: done             # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F11]
milestone: M1a
spec: "007"
features: []
created: 2026-12-02
---

# US-017 — Mencionar entidades con @ en cualquier texto

## Historia

**Como** DM
**quiero** escribir `@` y elegir una entidad para mencionarla en cualquier texto
**para** conectar mis apuntes con el mundo mientras escribo, sin pasos aparte

## Contexto

Escribir "Elira prometió ayudar" en una información no debería quedarse en texto muerto. La mención crea
una referencia navegable, pero no afirma ninguna relación entre las entidades mencionadas.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado cualquier campo de texto largo (descripción, motivaciones, parte secreta, información), cuando escribo `@El`, entonces se me sugieren entidades de la campaña en las que una palabra de su nombre empieza por "El" (sin distinguir mayúsculas ni tildes), indicando su tipo. *(Corregido el 2026-12-05, doc 28 Q07: antes decía "cuyo nombre contiene".)*
2. Dado la sugerencia, cuando elijo a Elira, entonces el texto muestra una mención a Elira que puedo pulsar para abrir su ficha.
3. Dado una mención a Elira, cuando renombro a Elira como "Elira Vance", entonces la mención muestra el nuevo nombre.
4. Dado una información que menciona a Elira y al capitán Varo, entonces la ficha de Elira muestra la información como referencia, pero no muestra ninguna relación entre Elira y Varo.
5. Dado una mención, cuando la borro del texto, entonces desaparece la referencia correspondiente.
6. Dado que escribo `@Nadie` y no elijo ninguna sugerencia, entonces el texto queda como texto normal, sin crear entidades.

## Alcance

- Menciones `@` en todos los textos largos de M1a.
- Referencia navegable desde el texto y listado de referencias en la ficha mencionada.

## Fuera de alcance

- Crear una entidad nueva desde `@` al escribir.
- Detectar nombres sin `@` o sugerir vínculos automáticamente (`roadmap.md` §5).

## Notas y preguntas abiertas

- Ninguna.
