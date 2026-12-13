---
id: US-002
title: seguir unos primeros pasos guiados
status: ready            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F13]
milestone: M1
spec: null
features: []
created: 2026-12-02
---

# US-002 — Seguir unos primeros pasos guiados

## Historia

**Como** DM
**quiero** una lista de primeros pasos con las funcionalidades básicas, que me enseñe cada una con un ejemplo y me lleve directamente a hacerla en mi campaña
**para** aprender la app usándola, sin pantalla en blanco ni manual

## Contexto

La suite es modular y un DM nuevo no sabe qué puede hacer ni por dónde empezar. Los primeros pasos
son un mini tutorial en dos tiempos por funcionalidad: **ver el ejemplo** en la campaña de ejemplo
(US-003) y **hacerlo** en su propia campaña. No impone un orden ni un asistente obligatorio.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado una campaña recién creada, cuando la abro, entonces veo la lista de primeros pasos y, además, los accesos para importar ficheros Markdown (US-024) y para abrir la campaña de ejemplo (US-003).
2. Dado la lista, entonces incluye como mínimo estos pasos: registrar un PJ; crear un PNJ; crear una ubicación dentro de otra; indicar dónde frecuenta un PNJ; crear una organización con un miembro; escribir una información con una mención `@`; guardar una parte secreta; dar a un PJ el conocimiento común de una organización; crear una relación libre; buscar; exportar la campaña.
3. Dado un paso, cuando pulso "Ver ejemplo", entonces se abre la campaña de ejemplo (creándola si no existe) en la ficha o pantalla que muestra ese paso ya hecho, con una forma clara de volver a mi campaña.
4. Dado un paso, cuando pulso "Hacerlo", entonces se abre en mi campaña la acción correspondiente (p. ej. el formulario de nuevo PNJ) sin pasos intermedios.
5. Dado que realizo en mi campaña la acción de un paso, por la lista o por cualquier otro camino, entonces ese paso queda marcado como hecho.
6. Dado la lista, cuando la cierro, entonces deja de mostrarse en esa campaña y puedo volver a abrirla desde el menú de ayuda; el progreso se conserva.
7. Dado que la lista está abierta, entonces el resto de la app funciona con normalidad y puedo ignorarla.

## Alcance

- Lista de primeros pasos por campaña, con progreso, "Ver ejemplo" y "Hacerlo" en cada paso.
- Se muestra al abrir una campaña nueva; se cierra y se reabre desde la ayuda.
- Los pasos cubren solo funcionalidades de M1a; crecerá con cada incremento.

## Fuera de alcance

- Asistentes paso a paso obligatorios o tutoriales interactivos superpuestos a la interfaz.
- Plantillas de campaña (estructuras predefinidas de mundo).
- Vídeos o documentación de ayuda.

## Notas y preguntas abiertas

- **2026-12-13 (decisión del propietario):** pasa de `m1a-should` (M1a) al cierre del MVP, spec `first-steps`, con US-003. Los pasos
  se revisan entonces: cubrirán las funcionalidades de todo M1, no solo las de M1a.
- Depende de US-003: el contenido de ejemplo debe tener un elemento que ilustre cada paso.
