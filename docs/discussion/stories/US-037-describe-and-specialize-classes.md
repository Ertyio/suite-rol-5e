---
id: US-037
title: describir clases u oficios y relacionar sus especializaciones
status: done             # draft | ready | in-spec | done | discarded
priority: should         # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes]
value_level: 1           # 1 memoria narrativa | 2 perspectivas del mundo | 3 asistencia — introduction.md > Niveles de valor
product_features: [F10, F11]
milestone: M1a
spec: "014"
features: []
created: 2026-12-10
---

# US-037 — Describir clases u oficios y relacionar sus especializaciones

## Historia

**Como** DM
**quiero** escribir la descripción de una clase u oficio aparte de su conocimiento común, e indicar de qué otros
oficios es especialización
**para** tener en su ficha lo que el oficio es en mi mundo y navegar entre oficios emparentados

## Contexto

Hoy una clase u oficio solo tiene nombre y bloque de conocimiento común (spec 008). En Valdris, la página de la
profesión Gear-Wright acabó repartida en 9 informaciones y su gremio tiene cinco especialidades (doc 50, doc 51 §6). El
propietario decidió una descripción propia y una especialización con varios padres y sin ciclos (doc 49 §3.3).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la ficha de una clase u oficio, entonces puedo escribir una descripción en Markdown, opcional y separada de su
   bloque de conocimiento común; copiar el bloque a un PJ no copia la descripción.
2. Dado los oficios Herrero, Grabador y Forjador de ecos, cuando hago Forjador de ecos especialización de Herrero y de
   Grabador, entonces las dos relaciones existen y se ven desde los tres oficios ("Es especialización de",
   "Especializaciones").
3. Dado que Forjador de ecos es especialización de Herrero, cuando intento hacer Herrero especialización de Forjador
   de ecos, o de sí mismo, entonces la app lo rechaza con un mensaje y las relaciones válidas no cambian.
4. Dado un PJ con el oficio Forjador de ecos, entonces no recibe nada de Herrero ni de Grabador: ni conocimiento común,
   ni roles, ni descripción.
5. Dado un paquete importado con un ciclo de especialización, entonces la importación lo rechaza y nombra los oficios
   del ciclo.

## Alcance

- Descripción de la clase u oficio (con menciones `@`), en búsqueda y exportación.
- Relación básica **Es especialización de** (clase → clase), con inversa "Tiene como especialización", varios padres,
  sin autorrelaciones ni ciclos; editable desde la ficha y desde la sección "Relaciones".

## Fuera de alcance

- Herencia de cualquier tipo entre oficios; sistema de competencias o de clases mecánicas.
- Parte secreta en las clases u oficios.
- Que el filtro por rol "Herrero" incluya a quien tiene una especialización (US-039).

## Notas y preguntas abiertas

- Decisiones del propietario: doc 49 §3.3, §4 y §9.5 (escenario 3).

## Supuestos introducidos por el agente

- La importación rechaza el paquete con un ciclo, como cualquier valor no admitido (doc 51 H12).
