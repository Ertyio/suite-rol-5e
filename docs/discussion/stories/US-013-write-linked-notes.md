---
id: US-013
title: escribir notas libres vinculadas a lo que importa
status: ready            # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante, despues]
product_features: [F07, F11]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-013 — Escribir notas libres vinculadas a lo que importa

## Historia

**Como** DM
**quiero** escribir notas de texto libre y vincularlas a PNJs, ubicaciones, organizaciones o PJs
**para** guardar ganchos, rumores, lore o ideas sin tener que encajarlos en una ficha

## Contexto

Las notas son la válvula de escape contra la rigidez: todo lo que no tiene sitio propio. Un DM que
usa un mundo existente apunta solo lo que necesita de él, a medida que lo necesita.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña, cuando creo una nota con título "Rumores del puerto" y texto, entonces se guarda.
2. Dado una nota, cuando la vinculo a Puerto Gris, entonces la ficha de Puerto Gris la muestra entre sus notas.
3. Dado una nota, cuando escribo `@Elira` en su texto, entonces la nota queda vinculada a Elira como referencia (US-017).
4. Dado una nota vinculada a varias entidades, cuando abro cualquiera de ellas, entonces veo la nota.
5. Dado una nota, cuando uso formato básico (títulos, listas, negrita, enlaces), entonces se muestra con ese formato.
6. Dado una nota nueva, entonces su visibilidad es "solo el DM" y puedo cambiarla (US-012).
7. Dado una nota sin vincular, entonces puedo encontrarla por la búsqueda (US-019) y en el listado de notas.

## Alcance

- Nota: título (obligatorio), texto con formato Markdown básico, vínculos manuales, menciones `@` y visibilidad.
- Listado de notas y notas en cada ficha vinculada.

## Fuera de alcance

- Edición colaborativa o en tiempo real.
- Adjuntar ficheros que no sean imágenes.
- Carpetas o jerarquía de notas.

## Notas y preguntas abiertas

- Ninguna.
