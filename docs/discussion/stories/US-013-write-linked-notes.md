---
id: US-013
title: registrar información narrativa vinculada a lo que importa
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F07, F11]
milestone: M1a
spec: "006"
features: []
created: 2026-12-02
---

# US-013 — Registrar información narrativa vinculada a lo que importa

## Historia

**Como** DM
**quiero** escribir información en texto libre, suelta o vinculada a una o varias entidades
**para** guardar hechos, rumores, lore o ideas sin encajarlos en una ficha y consultarlos desde donde los necesite

## Contexto

La información es la válvula de escape contra la rigidez: todo lo que no tiene sitio propio. Un DM que
usa un mundo existente apunta solo lo que necesita, a medida que lo necesita. Una misma información (el
chantaje de Valther) importa a varias fichas y no debe copiarse en cada una. Sustituye a la "nota"
(decisión del propietario, 2026-12-05).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña, cuando creo una información solo con el texto "La magia de resurrección está empezando a fallar", entonces se guarda sin entidades vinculadas y aparece en el listado de información.
2. Dado una información, cuando le pongo el título "Rumores del puerto", entonces el listado y las fichas la muestran con ese título.
3. Dado una información, cuando la vinculo a Puerto Gris, entonces la ficha de Puerto Gris la muestra entre su información.
4. Dado una información vinculada a Valther y al Gremio de la Marea, cuando abro cualquiera de las dos fichas, entonces veo la misma información, y lo que cambio desde una se ve en la otra.
5. Dado una información, cuando escribo `@Elira` en su texto, entonces queda vinculada a Elira como referencia (US-017).
6. Dado una información, cuando uso formato básico (títulos, listas, negrita, enlaces), entonces se muestra con ese formato.
7. Dado una información nueva, entonces es canon (US-025) y solo la conoce el DM hasta que la revele (US-030, M1b).
8. Dado una información sin vincular, entonces puedo encontrarla por la búsqueda (US-019).

## Alcance

- Información: texto (obligatorio) con Markdown básico, título opcional, vínculos manuales a cualquier número de entidades y menciones `@`.
- Listado de información (la vista transversal con filtros es US-026) e información en cada ficha vinculada.

## Fuera de alcance

- Marcas de borrador y de creencia o rumor (US-025).
- Organizar fragmentos de una ficha como información (US-029).
- Revelar información a los PJs (US-030, M1b).
- Edición colaborativa o en tiempo real.
- Adjuntar ficheros que no sean imágenes.
- Carpetas o jerarquía de información.

## Notas y preguntas abiertas

- Antes "escribir notas libres vinculadas a lo que importa". Las plantillas y la conversión en entidad
  siguen en US-014 y US-015.

## Supuestos introducidos por el agente

- El texto es lo único obligatorio y el título es opcional; sin título, listados, fichas y `@` muestran el principio del texto.
