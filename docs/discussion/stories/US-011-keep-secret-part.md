---
id: US-011
title: guardar la parte secreta de una ficha
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F03, F05, F06, F10]
milestone: M1a
spec: "005"
features: []
created: 2026-12-02
---

# US-011 — Guardar la parte secreta de una ficha

## Historia

**Como** DM
**quiero** escribir en cada PNJ, ubicación y organización una parte secreta separada de lo visible
**para** tener juntas la cara pública y la verdad oculta sin confundirlas

## Contexto

Elira es en realidad hermana del antagonista: eso es canon aunque los jugadores no lo sepan. Separar lo
secreto evita revelarlo por accidente al leer en voz alta.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la ficha de Elira, cuando escribo en su parte secreta "Es hermana del capitán Varo", entonces se guarda separada de su descripción.
2. Dado una ficha con parte secreta, entonces la parte secreta se muestra claramente diferenciada de la descripción.
3. Dado una ficha con parte secreta, cuando la abro, entonces la parte secreta aparece plegada y la despliego con una acción explícita.
4. Dado una parte secreta, cuando escribo `@Varo` en ella, entonces la mención funciona como en cualquier texto (US-017).

## Alcance

- Parte secreta en PNJs, ubicaciones y organizaciones.
- Plegada por defecto en la ficha.

## Fuera de alcance

- Indicador "Solo el DM" / "Conocido por …": llega con las revelaciones (US-030, M1b). La parte secreta no tiene visibilidad propia (ADR-0015).
- Varias partes secretas por ficha: para revelar solo una parte se revela una versión parcial (US-028) o se organiza el fragmento como información (US-029).
- Ocultar la parte secreta a otras personas: en el MVP solo usa la app el DM.
- Configurar si la parte secreta se muestra plegada o desplegada (mejora futura, `roadmap.md` §5).

## Notas y preguntas abiertas

- Ninguna.
