---
id: US-015
title: convertir una nota en una entidad
status: ready            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
product_features: [F07, F12]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-015 — Convertir una nota en una entidad

## Historia

**Como** DM
**quiero** convertir una nota en PNJ, ubicación u organización
**para** dar identidad propia a algo que empezó como apunte o que importé de otro sitio

## Contexto

Al importar material o apuntar deprisa, mucho empieza como nota. Cuando una nota describe a alguien
importante, el DM quiere convertirla en ficha sin copiar y pegar.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la nota "Capitán Varo", cuando la convierto en PNJ, entonces se crea un PNJ con ese nombre y el texto de la nota como descripción.
2. Dado esa conversión, entonces los vínculos y menciones que apuntaban a la nota apuntan ahora a la nueva entidad.
3. Dado esa conversión, entonces la nota original deja de existir como nota.
4. Dado que convierto una nota, cuando elijo el tipo, entonces puedo elegir PNJ, ubicación u organización.
5. Dado una nota con la plantilla "Rumor/creencia", cuando intento convertirla, entonces la app me avisa de que convertiría un rumor en una ficha de canon y me pide confirmación.

## Alcance

- Conversión de nota a PNJ, ubicación u organización, conservando vínculos.

## Fuera de alcance

- Conversión inversa (entidad a nota).
- Separar una nota en varias entidades.
- Conversión a PJ, escena o arco.

## Notas y preguntas abiertas

- Ninguna.
