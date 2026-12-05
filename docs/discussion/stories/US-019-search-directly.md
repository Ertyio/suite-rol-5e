---
id: US-019
title: buscar cualquier cosa de la campaña
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante, despues]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F09]
milestone: M1a
spec: "004"
features: []
created: 2026-12-02
---

# US-019 — Buscar cualquier cosa de la campaña

## Historia

**Como** DM
**quiero** escribir un texto y encontrar todas las entidades e información que lo contienen, con filtros por tipo
**para** encontrar en segundos lo que necesito, también en plena partida

## Contexto

La búsqueda es la prioridad central del MVP. Muestra solo coincidencias directas, claras y rápidas;
lo relacionado se explora desde la ficha (US-020).

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado la campaña de Elira, cuando busco "elira", entonces encuentro el PNJ Elira, aunque escriba en minúsculas.
2. Dado una información que contiene "Elira" en su texto, cuando busco "Elira", entonces la información aparece también como resultado, indicando que la coincidencia está en el texto.
3. Dado resultados de varios tipos, cuando filtro por "Ubicaciones", entonces solo veo ubicaciones.
4. Dado que busco "Marea", entonces los resultados cuyo nombre coincide aparecen antes que los que solo coinciden en el texto.
5. Dado que busco una palabra con o sin tilde ("Bahia" / "Bahía"), entonces obtengo los mismos resultados.
6. Dado que busco un texto que solo está en una parte secreta, entonces el resultado aparece y se indica que la coincidencia es en la parte secreta.
7. Dado cualquier pantalla de la campaña, cuando uso el atajo de teclado de búsqueda, entonces se abre la búsqueda sin perder lo que estaba viendo.
8. Dado una campaña con 2.000 elementos, cuando busco, entonces los resultados aparecen en menos de 300 ms.
9. Dado el PNJ Elira, cuando busco "Elria" o "Eliar" (mal escrito), entonces la app la encuentra, marcada como coincidencia aproximada y después de las coincidencias exactas.
10. Dado el PNJ Elira con el distintivo "del puerto", cuando busco "elira puerto", entonces la encuentro aunque cada palabra esté en un campo distinto.
11. Dado la ubicación "Bahía del Faro", cuando busco "el faro de la bahía", entonces la encuentro: las palabras demasiado comunes ("el", "de", "la"…) se ignoran.
12. Dado el PNJ Elira, que frecuenta La Sirena Varada dentro de Puerto Gris, cuando busco "elira puerto", entonces la encuentro: un PNJ también se busca por las ubicaciones que frecuenta y las que las contienen.

## Alcance

- Búsqueda de texto en nombres, descripciones, motivaciones, partes secretas, información y etiquetas.
- Filtros por tipo; insensible a mayúsculas y tildes; nombre antes que texto.
- Las palabras buscadas pueden estar en campos distintos de la misma entidad; las palabras demasiado comunes se ignoran.
- Un PNJ también se encuentra por las ubicaciones que frecuenta (y las que las contienen), después de las coincidencias en el nombre.
- Búsqueda aproximada: tolera erratas en las palabras buscadas (los nombres no siempre se recuerdan bien escritos).
- Atajo de teclado global dentro de la campaña.

## Fuera de alcance

- Resultados indirectos o "relacionados" en la búsqueda (`roadmap.md` §5).
- Búsqueda en lenguaje natural o semántica (M4).
- Búsqueda entre varias campañas.

## Notas y preguntas abiertas

- El límite de 300 ms con 2.000 elementos es una propuesta de requisito no funcional; se confirma en la spec.
