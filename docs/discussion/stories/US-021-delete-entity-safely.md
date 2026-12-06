---
id: US-021
title: eliminar un elemento sin dejar vínculos rotos
status: done             # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F11, F03, F05, F06, F07]
milestone: M1a
spec: "007"
features: []
created: 2026-12-02
---

# US-021 — Eliminar un elemento sin dejar vínculos rotos

## Historia

**Como** DM
**quiero** eliminar un PNJ, PJ, ubicación, organización o información sabiendo qué se verá afectado
**para** limpiar la campaña sin romper lo que está conectado

## Contexto

Al estar todo conectado, borrar algo afecta a otras fichas. El DM debe saber qué pierde antes de
confirmar, y la campaña debe quedar coherente.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado Elira con 3 vínculos y 2 menciones, cuando pido eliminarla, entonces la app me muestra cuántos vínculos y menciones se verán afectados y me pide confirmación.
2. Dado que confirmo, entonces Elira desaparece y también todos sus vínculos.
3. Dado una información que mencionaba a Elira, después de eliminarla, entonces la mención se muestra como texto normal con el nombre que tenía Elira, sin enlace.
4. Dado una ubicación con ubicaciones contenidas, cuando pido eliminarla, entonces la app me pregunta si elimino también las contenidas o las subo un nivel.
5. Dado que cancelo, entonces no cambia nada.

## Alcance

- Eliminación con resumen del impacto y confirmación, para todas las entidades de M1a.
- Las menciones a un elemento eliminado quedan como texto sin enlace.

## Fuera de alcance

- Papelera o deshacer después de confirmar (mejora futura, `roadmap.md` §5). La exportación (US-022) sirve de copia de seguridad.
- Eliminación de campañas (US-001).

## Notas y preguntas abiertas

- Ninguna.
