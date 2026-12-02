---
id: US-002
title: empezar una campaña vacía sin bloquearme
status: draft            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
product_features: [F13]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-002 — Empezar una campaña vacía sin bloquearme

## Historia

**Como** DM
**quiero** que una campaña vacía me proponga por dónde empezar
**para** no quedarme ante una pantalla en blanco y usar solo la herramienta que necesito hoy

## Contexto

La suite es modular: un DM puede querer solo apuntar PNJs, o traer notas que ya tiene. Una
campaña vacía debe enseñar los caminos posibles sin imponer un orden ni un asistente obligatorio.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña recién creada, cuando la abro, entonces veo tres caminos: crear un primer elemento (PNJ, ubicación, organización, nota o PJ), importar ficheros Markdown (US-024) o abrir la campaña de ejemplo (US-003).
2. Dado esa pantalla, cuando elijo crear un PNJ, entonces puedo crearlo solo con su nombre sin pasar por ningún otro paso.
3. Dado que la campaña ya tiene al menos un elemento, cuando la abro, entonces ya no se muestra la pantalla de arranque sino la vista de preparación.
4. Dado la pantalla de arranque, cuando la ignoro y uso la búsqueda o el menú, entonces todo funciona igual que en una campaña con contenido.

## Alcance

- Pantalla de arranque para campañas sin elementos, con accesos directos.

## Fuera de alcance

- Asistentes paso a paso obligatorios.
- Plantillas de campaña completas (estructuras predefinidas de mundo).
- Tutoriales interactivos.

## Notas y preguntas abiertas

- Pregunta abierta: "arranque guiado con plantillas" (definición de producto) se interpreta como plantillas de **nota** (US-014), no de campaña. Confirmar.
