---
id: US-015
title: convertir una información en una entidad
status: draft            # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F07, F12]
milestone: M1a
spec: null
features: []
created: 2026-12-02
---

# US-015 — Convertir una información en una entidad

## Historia

**Como** DM
**quiero** convertir una información en PNJ, ubicación u organización
**para** dar identidad propia a algo que empezó como apunte o que importé de otro sitio

## Contexto

Al importar material o apuntar deprisa, mucho empieza como información. Cuando una información describe
a alguien importante, el DM quiere convertirla en ficha sin copiar y pegar.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la información "Capitán Varo", cuando la convierto en PNJ, entonces se crea un PNJ con ese nombre y el texto de la información como descripción.
2. Dado esa conversión, entonces los vínculos y menciones que apuntaban a la información apuntan ahora a la nueva entidad.
3. Dado esa conversión, entonces la información original deja de existir como información.
4. Dado que convierto una información, cuando elijo el tipo, entonces puedo elegir PNJ, ubicación u organización.
5. Dado una información con la marca "creencia o rumor" o "borrador" (US-025), cuando intento convertirla, entonces la app me avisa de que convertiría un rumor o un borrador en una ficha de canon y me pide confirmación.

## Alcance

- Conversión de información a PNJ, ubicación u organización, conservando vínculos.

## Fuera de alcance

- Conversión inversa (entidad a información).
- Separar una información en varias entidades.
- Conversión a PJ, escena o arco.

## Notas y preguntas abiertas

- Ninguna.

## Supuestos introducidos por el agente

- El aviso del criterio 5 se extiende a los borradores.
