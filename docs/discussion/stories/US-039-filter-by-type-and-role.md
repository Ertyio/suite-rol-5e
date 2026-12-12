---
id: US-039
title: filtrar listados y búsqueda por tipo y por rol
status: done             # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
value_level: 1           # 1 memoria narrativa | 2 perspectivas del mundo | 3 asistencia — introduction.md > Niveles de valor
product_features: [F09]
milestone: M1a
spec: "017"
features: []
created: 2026-12-10
---

# US-039 — Filtrar listados y búsqueda por tipo y por rol

## Historia

**Como** DM
**quiero** filtrar cada listado y la búsqueda por los tipos y roles que yo mismo he escrito
**para** ver solo las religiones, los dioses o las ruinas de una campaña grande sin que la app me imponga categorías

## Contexto

Ubicaciones, organizaciones, conceptos y objetos tienen tipos libres; PNJs y PJs, roles. Hoy ningún listado filtra
por ellos y la búsqueda solo filtra por tipo de entidad. Con 101 organizaciones o 35 dioses entre 53 personas
(Azgaarnoth, doc 47) los listados no se pueden usar. Era una nota para la revisión final de M1a (doc 47 Q2 A) y el
doc 49 la incluye en el alcance.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado los listados de ubicaciones, organizaciones, conceptos y objetos, entonces puedo filtrar por uno o varios de
   los tipos usados en la campaña.
2. Dado los listados de PNJs y PJs, entonces puedo filtrar por uno o varios roles, también por sus clases u oficios.
3. Dado la búsqueda, entonces puedo combinar el tipo de entidad con un tipo o rol ("Organización · religión", "PNJ ·
   divinidad").
4. Dado un rol "Herrero", entonces el filtro no incluye a quien solo tiene una especialización de Herrero.
5. Dado una campaña con muchos roles distintos, entonces dentro del filtro puedo buscar un valor y veo cuántas
   entidades tiene cada uno.
6. Dado un filtro, entonces los tipos y roles no cambian de significado ni de comportamiento: solo clasifican.

## Alcance

- Filtros por tipo (ubicaciones, organizaciones, conceptos, objetos) y por rol (PNJs, PJs) en los listados y en la
  búsqueda, junto a los filtros actuales.

## Fuera de alcance

- Vistas fijadas por el DM ("Panteón", "Religiones"): M3 (doc 47 Q2).
- Tipos en la información (doc 49 §3.4).

## Notas y preguntas abiertas

- Decisiones del propietario: doc 47 Q2 A; doc 49 §2 y §5.4.
- Sustituye a la nota "Filtrar por tipo y por rol" de las notas de revisión de M1a.

## Supuestos introducidos por el agente

- Filtro estricto, sin especializaciones (doc 51 H13).
- Búsqueda dentro del filtro y recuento por valor (doc 51 H14).
