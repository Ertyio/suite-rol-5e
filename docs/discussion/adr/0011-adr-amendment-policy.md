---
id: ADR-0011
title: Un ADR aceptado solo se enmienda sin cambiar su decisión; cambiarla exige un ADR nuevo
status: proposed         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-03
deciders: [propietario del proyecto]
related: [ADR-0002, ADR-0006, ADR-0009]
---

# ADR-0011 — Política de enmienda de ADR

## Contexto

- Los ADR aceptados son vinculantes (`CLAUDE.md`), pero no había regla sobre cómo modificarlos.
- Al aceptar ADR-0009 se editó ADR-0002 para añadir `core/entity-graph` a su lista cerrada de
  `core`. Fue un cambio razonable, pero se hizo sin una política y sin dejar constancia en el propio ADR.
- Sin una política, un ADR aceptado puede cambiar de significado sin que quede rastro, o
  multiplicarse en ADR nuevos por cambios triviales.

## Decisión

1. **Enmienda** (se edita el ADR aceptado, que sigue `accepted`): solo cuando **no cambia la
   decisión**. Casos admitidos:
   - corregir erratas, enlaces o referencias;
   - aclarar una redacción ambigua sin alterar su sentido;
   - reflejar una **consecuencia directa de otro ADR aceptado** (p. ej. ampliar una lista que otro
     ADR autoriza), citándolo.
2. **ADR nuevo**: cuando cambia la decisión, total o parcialmente.
   - Si la sustituye entera, el antiguo pasa a `superseded` con `superseded_by`.
   - Si cambia solo una parte, el ADR nuevo lo explica en su contexto y el antiguo recibe una
     enmienda que remite al nuevo en el punto afectado.
3. **Cómo se enmienda:**
   - El texto modificado lleva la marca "(enmienda AAAA-MM-DD, ADR-XXXX)" o "(enmienda AAAA-MM-DD)".
   - El ADR tiene al final una sección `## Enmiendas` con una fila por enmienda: fecha, qué cambia,
     por qué y origen (ADR, pregunta o petición del propietario).
   - Toda enmienda la aprueba el propietario y va en su propio commit:
     `docs(adr): amend ADR-NNNN <resumen>`.
4. Un agente **nunca** enmienda un ADR por iniciativa propia: lo propone y espera aprobación.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **Enmienda para cambios que no alteran la decisión; ADR nuevo para el resto (elegida)** | Rastro completo sin multiplicar ADR | Exige criterio para distinguir aclarar de cambiar |
| ADR inmutables: todo cambio es un ADR nuevo | Máxima trazabilidad | Muchos ADR por erratas o listas; lectura dispersa |
| Edición libre con historial de git | Simple | El significado cambia sin rastro visible en el documento |

## Consecuencias

- **Positivas:** cada ADR muestra en sí mismo cómo ha cambiado; los cambios de decisión siguen
  teniendo su propio ADR.
- **Negativas / costes asumidos:** una sección más que mantener; casos frontera entre aclarar y cambiar.
- **Qué cambia para los agentes:** no editar un ADR aceptado salvo como enmienda aprobada por el
  propietario, con marca en el texto, fila en `## Enmiendas` y commit propio.

## Supuestos introducidos por el agente

- El formato de la marca y del mensaje de commit (punto 3) es una propuesta.
- Se aplica de forma retroactiva a la enmienda de ADR-0002 del 2026-12-03.

## Fuera de alcance

- Revisión periódica de ADR obsoletos.
- Enmiendas de historias y specs (las rige su propio ciclo de estado).
